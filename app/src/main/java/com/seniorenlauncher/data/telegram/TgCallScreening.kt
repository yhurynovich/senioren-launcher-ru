package com.seniorenlauncher.data.telegram

import android.content.Context
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.util.CallFilter
import com.seniorenlauncher.util.CallFilter.Verdict
import com.seniorenlauncher.util.EmergencyAudio
import com.seniorenlauncher.util.PhoneMatch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * May a Telegram call ring? The same Anti-Scam Filter and blocked numbers as for calls over the SIM card
 * ([CallFilter]). Many people hide their number on Telegram: such a caller is known when the senior has them in their
 * Telegram contacts, or when one of the launcher's contacts turns out to be that Telegram account.
 * Never by name: anyone can call themselves "Anna".
 */
object TgCallScreening {
    /** A caller as Telegram knows them; [phone] is empty when they hide it. */
    class Caller(val userId: Long, val phone: String, val isContact: Boolean)

    /** Numbers looked up on Telegram for one call; more would keep the caller waiting, and Telegram limits it. */
    private const val MAX_LOOKUPS = 30

    suspend fun check(context: Context, userId: Long): Verdict {
        val app = LauncherApp.instance
        val filterOn = app.settingsRepository.settingsFlow.first().scamProtectionEnabled
        val blocked = app.database.blockedDao().getAllSync().map { it.phoneNumber }
        if (!filterOn && blocked.isEmpty()) return Verdict.RING
        val contacts = app.database.contactDao().getAllSync().sortedByDescending { it.isSosContact }.map { it.phoneNumber }
        val iso = PhoneMatch.countryIso(context)
        return decide(
            caller = withTimeoutOrNull(4000) { TelegramClient.caller(userId) } ?: Caller(userId, "", false),
            filterOn = filterOn, emergency = EmergencyAudio.isActive(context), blocked = blocked, saved = contacts, iso = iso,
            inPhoneBook = { CallFilter.isKnown(context, it, contacts, iso) },
            accountOf = { number -> withTimeoutOrNull(4000) { TelegramClient.userIdForPhone(PhoneMatch.normalize(number, iso).filter { it.isDigit() }) } }
        )
    }

    internal suspend fun decide(
        caller: Caller, filterOn: Boolean, emergency: Boolean, blocked: List<String>, saved: List<String>, iso: String,
        inPhoneBook: suspend (String) -> Boolean, accountOf: suspend (String) -> Long?
    ): Verdict {
        val phone = if (caller.phone.isBlank()) "" else "+" + caller.phone.filter { it.isDigit() }
        suspend fun isOneOf(numbers: List<String>) = coroutineScope {
            numbers.distinct().take(MAX_LOOKUPS).map { async { accountOf(it) == caller.userId } }.awaitAll().any { it }
        }
        if (phone.isEmpty() && isOneOf(blocked)) return Verdict.BLOCKED
        return CallFilter.decide(phone, filterOn, emergency, blocked, iso) {
            caller.isContact || (phone.isNotEmpty() && inPhoneBook(phone)) || (phone.isEmpty() && isOneOf(saved))
        }
    }
}
