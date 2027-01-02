package com.seniorenlauncher.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.AlarmEntry
import com.seniorenlauncher.data.model.BlockedNumber
import com.seniorenlauncher.data.model.QuickContact
import com.seniorenlauncher.util.AlarmScheduler
import com.seniorenlauncher.util.ContactTile
import com.seniorenlauncher.util.PhoneMatch
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The senior's lists from a distance: contacts, alarms and blocked numbers. Two contacts can have the same name, so
 * each has a number of its own: the one in the database, which is never used again for somebody else.
 *
 * The Nanny app reads these lines (`ListReplies.kt` there), whatever the language of the words:
 * ```
 * 👥 Contacts: 14 (1/2)            all of them, in this many messages
 * 👤 12 🆘 📷 Anna: +31612345678   one contact: 🆘 gets the SOS, 📷 has a photo
 * ↕️ 12: 2                         contact 12 is now the second one
 * 8:30 (Pills) [7]                 an alarm (also in #WEKKERS_LIJST)
 * 🚫 Blocked numbers: 1
 * ⛔ +31612345678
 * 🗑️ 👤 12: Anna    🗑️ ⏰ 7: 8:30    🗑️ ⛔ +31612345678        removed
 * ```
 */
object ListCommands {
    /** Entries in one message: an SMS in Cyrillic has room for 67 letters, and few phones like messages of more than ten SMS. */
    internal const val PAGE = 12
    private const val PHOTO_DIR = "contact_photos"
    private const val PHOTO_SIZE = 512

    private val contacts get() = LauncherApp.instance.database.contactDao()

    /** Every command is about one contact by its number; null when [cmd] is not one of these. */
    suspend fun run(context: Context, cmd: String, source: CommandSource): List<String>? {
        val keyword = cmd.substringBefore(' ').uppercase()
        val words = cmd.substringAfter(' ', "").trim()
        return when (keyword) {
            "#CONTACTEN" -> pages(i18n(R.string.rl_contacts), "👥", contacts.getAllSync().map(::line))
            "#CONTACT" -> listOf(add(context, words))
            "#CONTACT_WIJZIG" -> listOf(change(context, words, source))
            "#CONTACT_WEG" -> listOf(withContact(words, "#CONTACT_WEG 12") { c, _ -> remove(c) })
            "#CONTACT_PLAATS" -> listOf(withContact(words, "#CONTACT_PLAATS 12 1") { c, rest -> move(c, rest) })
            "#CONTACT_SOS" -> listOf(withContact(words, "#CONTACT_SOS 12 ON") { c, rest -> sos(c, rest, source) })
            "#CONTACT_FOTO" -> listOf(withContact(words, "#CONTACT_FOTO 12") { c, rest -> photo(context, c, rest, source) })
            "#WEKKER_WEG" -> listOf(removeAlarm(context, words))
            "#GEBLOKKEERD" -> pages(i18n(R.string.rl_blocked), "🚫", LauncherApp.instance.database.blockedDao().getAllSync().map { "⛔ ${it.phoneNumber}" })
            "#DEBLOKKEER" -> listOf(unblock(context, words))
            else -> null
        }
    }

    /** The helper doesn't change anything by asking for these. */
    fun onlyReads(cmdUpper: String) = cmdUpper.substringBefore(' ') in setOf("#CONTACTEN", "#GEBLOKKEERD")

    private fun pages(title: String, emoji: String, lines: List<String>): List<String> {
        val pages = lines.chunked(PAGE).ifEmpty { listOf(emptyList()) }
        return pages.mapIndexed { i, page ->
            (listOf("$emoji $title: ${lines.size}" + if (pages.size > 1) " (${i + 1}/${pages.size})" else "") + page).joinToString("\n")
        }
    }

    private fun oneLine(text: String) = text.replace(Regex("\\s+"), " ").trim()

    internal fun line(c: QuickContact) =
        "👤 ${c.id} " + (if (c.isSosContact) "🆘 " else "") + (if (c.photoUri != null) "📷 " else "") + "${oneLine(c.name)}: ${oneLine(c.phoneNumber)}"

    fun line(a: AlarmEntry) = "${a.hour}:${"%02d".format(java.util.Locale.ROOT, a.minute)} (${oneLine(a.label)}) [${a.id}]"

    /** "Anna Maria +31 6 1234 5678" -> name and number. Null without a name or a number. */
    internal fun nameAndNumber(text: String): Pair<String, String>? {
        val last = text.substringAfterLast(' ')
        fun end(pattern: String) = Regex("\\s($pattern[\\d\\s().-]*)$").find(text)?.groupValues?.get(1)
        // "Room 12 0612345678": a whole number by itself; "Anna 613 555-0199": one written with spaces.
        val number = end("\\+\\d") ?: end("\\(\\d") ?: last.takeIf { l -> l.count { it.isDigit() } >= 9 && l.none { it.isLetter() } } ?: end("\\d") ?: return null
        if (number.count { it.isDigit() } < 3) return null
        val name = oneLine(text.removeSuffix(number))
        return if (name.isEmpty()) null else name to number.filter { it.isDigit() || it == '+' }
    }

    private suspend fun add(context: Context, words: String): String {
        val (name, number) = nameAndNumber(words) ?: return i18n(R.string.rc_contact_usage)
        val all = contacts.getAllSync()
        all.firstOrNull { PhoneMatch.same(context, it.phoneNumber, number) }?.let { return i18n(R.string.rl_known) + "\n" + line(it) }
        val new = QuickContact(name = name, phoneNumber = number, sortOrder = (all.maxOfOrNull { it.sortOrder } ?: 0) + 1)
        return i18n(R.string.rc_contact_added) + "\n" + line(new.copy(id = contacts.insert(new)))
    }

    private suspend fun withContact(words: String, example: String, action: suspend (QuickContact, String) -> String): String {
        val id = words.substringBefore(' ').toLongOrNull() ?: return "❌ $example"
        val contact = contacts.getAllSync().firstOrNull { it.id == id } ?: return i18n(R.string.rl_no_contact, id)
        return action(contact, words.substringAfter(' ', "").trim())
    }

    /** Who gets the SOS may also send commands: not for somebody who read the PIN in an SMS, or fakes the sender of one. */
    private fun refuseReadable(source: CommandSource): String? =
        if (source.sealedBy != null || source is CommandSource.Telegram) null else i18n(R.string.rl_needs_safe_way)

    private suspend fun change(context: Context, words: String, source: CommandSource) = withContact(words, "#CONTACT_WIJZIG 12 Anna +31612345678") { c, rest ->
        val (name, number) = nameAndNumber(rest) ?: return@withContact "❌ #CONTACT_WIJZIG 12 Anna +31612345678"
        val otherNumber = !PhoneMatch.same(context, number, c.phoneNumber) && number != c.phoneNumber
        if (c.isSosContact && otherNumber) refuseReadable(source)?.let { return@withContact it }
        if (otherNumber) contacts.getAllSync().firstOrNull { it.id != c.id && PhoneMatch.same(context, it.phoneNumber, number) }
            ?.let { return@withContact i18n(R.string.rl_known) + "\n" + line(it) }
        val new = c.copy(name = name, phoneNumber = number)
        contacts.insert(new)
        updateTiles(context, c.phoneNumber, new)
        "✅ " + i18n(R.string.rl_changed) + "\n" + line(new)
    }

    internal suspend fun isLastSos(c: QuickContact) = c.isSosContact && contacts.getSosContactsSync().size <= 1

    private suspend fun remove(c: QuickContact): String {
        if (isLastSos(c)) return i18n(R.string.rl_last_sos)
        contacts.delete(c)
        deletePhoto(c.photoUri)
        return "🗑️ 👤 ${c.id}: ${oneLine(c.name)}"
    }

    private suspend fun move(c: QuickContact, words: String): String {
        val place = words.toIntOrNull() ?: return "❌ #CONTACT_PLAATS ${c.id} 1"
        val order = contacts.getAllSync().filter { it.id != c.id }.toMutableList()
        val at = (place - 1).coerceIn(0, order.size)
        order.add(at, c)
        order.forEachIndexed { i, one -> if (one.sortOrder != i + 1) contacts.insert(one.copy(sortOrder = i + 1)) }
        return "↕️ ${c.id}: ${at + 1}"
    }

    private suspend fun sos(c: QuickContact, words: String, source: CommandSource): String {
        val on = when (words.uppercase()) { "ON", "AAN" -> true; "OFF", "UIT" -> false; else -> return "❌ #CONTACT_SOS ${c.id} ON" }
        refuseReadable(source)?.let { return it }
        if (!on && isLastSos(c)) return i18n(R.string.rl_last_sos)
        val new = c.copy(isSosContact = on)
        contacts.insert(new)
        return "✅ " + i18n(R.string.rl_changed) + "\n" + line(new)
    }

    // ---- photos

    private suspend fun photo(context: Context, c: QuickContact, words: String, source: CommandSource): String {
        val off = words.uppercase() in setOf("OFF", "UIT")
        val picture = if (off) null else (source as? CommandSource.Telegram)?.photo?.invoke() ?: return i18n(R.string.rl_photo_how, c.id)
        val uri = picture?.let { store(context, c.id, it) ?: return i18n(R.string.rl_photo_how, c.id) }
        val new = c.copy(photoUri = uri)
        contacts.insert(new)
        updateTiles(context, c.phoneNumber, new)
        deletePhoto(c.photoUri)
        return "✅ " + i18n(R.string.rl_changed) + "\n" + line(new)
    }

    /** A small copy in the launcher's own files; a new name each time, so that no screen shows the old one from its memory. */
    private suspend fun store(context: Context, id: Long, path: String): String? = withContext(Dispatchers.IO) {
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(path, it) }
        if (size.outWidth <= 0 || size.outHeight <= 0) return@withContext null
        var sample = 1
        while (minOf(size.outWidth, size.outHeight) / (sample * 2) >= PHOTO_SIZE) sample *= 2
        val bitmap = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return@withContext null
        val file = File(File(context.filesDir, PHOTO_DIR).apply { mkdirs() }, "$id-${System.currentTimeMillis()}.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        Uri.fromFile(file).toString()
    }

    /** Only a photo that came this way, never one of the phone's own contacts. */
    private fun deletePhoto(uri: String?) {
        val file = uri?.takeIf { it.startsWith("file:") }?.let { Uri.parse(it).path }?.let(::File) ?: return
        if (file.parentFile?.name == PHOTO_DIR) file.delete()
    }

    /** The person's own tiles on Home call the number, so they follow. */
    private suspend fun updateTiles(context: Context, oldNumber: String, c: QuickContact) {
        val repository = LauncherApp.instance.settingsRepository
        val tiles = repository.settingsFlow.first().appMappings
        val new = tiles.mapValues { (id, value) ->
            if (!ContactTile.isId(id)) return@mapValues value
            val number = ContactTile.decode(value).number
            if (number == oldNumber || PhoneMatch.same(context, number, oldNumber)) ContactTile(c.name, c.phoneNumber, c.photoUri).encode() else value
        }
        if (new != tiles) repository.setAppMappings(new)
    }

    // ---- alarms and blocked numbers

    private suspend fun removeAlarm(context: Context, words: String): String {
        val dao = LauncherApp.instance.database.alarmDao()
        val alarm = words.toLongOrNull()?.let { id -> dao.getAllSync().firstOrNull { it.id == id } } ?: return i18n(R.string.rl_no_alarm)
        AlarmScheduler.cancelAlarm(context, alarm)
        dao.delete(alarm)
        return "🗑️ ⏰ ${alarm.id}: ${alarm.hour}:${"%02d".format(java.util.Locale.ROOT, alarm.minute)}"
    }

    private suspend fun unblock(context: Context, words: String): String {
        val dao = LauncherApp.instance.database.blockedDao()
        val number = words.replace(" ", "")
        val found: List<BlockedNumber> = dao.getAllSync().filter { it.phoneNumber == number || PhoneMatch.same(context, it.phoneNumber, number) }
        if (found.isEmpty()) return i18n(R.string.rl_not_blocked)
        found.forEach { dao.delete(it) }
        return found.joinToString("\n") { "🗑️ ⛔ ${it.phoneNumber}" }
    }
}
