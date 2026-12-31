package com.seniorenlauncher.ui.screens

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.ui.components.tapGuard
import com.seniorenlauncher.util.Dates
import com.seniorenlauncher.util.LocaleHelper
import com.seniorenlauncher.util.SettingsFile
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

/** What the dialog of [SettingsFileRows] is about. */
sealed interface FileDialog {
    /** Which part goes into the file? */
    data object What : FileDialog
    data class Replace(val content: SettingsFile.Read.Content) : FileDialog
    data class Told(val title: String, val lines: List<String> = emptyList(), val otherLanguage: Boolean = false) : FileDialog
}

/** Settings → "Save the settings to a file" and "Load the settings from a file". */
@Composable
fun SettingsFileRows() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf<FileDialog?>(null) }
    var withPeople by remember { mutableStateOf(false) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(SettingsFile.MIME)) { uri ->
        if (uri != null) scope.launch { dialog = FileDialog.Told(i18n(if (write(context, uri, withPeople)) R.string.file_saved else R.string.file_not_saved)) }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            dialog = when (val r = read(context, uri)) {
                is SettingsFile.Read.Content -> FileDialog.Replace(r)
                SettingsFile.Read.TooNew -> FileDialog.Told(i18n(R.string.file_too_new))
                SettingsFile.Read.NotOurs -> FileDialog.Told(i18n(R.string.file_not_ours))
            }
        }
    }

    SettRow(i18n(R.string.file_save)) { dialog = FileDialog.What }
    // Any type: file managers and mail apps don't all know what a .json file is.
    SettRow(i18n(R.string.file_load)) { open.launch(arrayOf("*/*")) }
    WholeWordsText(i18n(R.string.file_hint), 14f, MaterialTheme.colorScheme.onSurfaceVariant)

    dialog?.let { d ->
        SettingsFileDialog(
            d,
            onSave = { people -> withPeople = people; dialog = null; save.launch(SettingsFile.name()) },
            onReplace = { content ->
                dialog = null
                scope.launch {
                    val before = LocaleHelper.saved(context)
                    dialog = try {
                        val todo = withContext(Dispatchers.IO) { SettingsFile.load(context.applicationContext, content) }
                        FileDialog.Told(i18n(R.string.file_loaded), todo, LocaleHelper.saved(context) != before)
                    } catch (e: Exception) {
                        Log.w("SettingsFile", "load", e)
                        FileDialog.Told(i18n(R.string.file_failed))
                    }
                }
            },
            onClose = {
                dialog = null
                if (d is FileDialog.Told && d.otherLanguage) (context as? android.app.Activity)?.recreate()
            }
        )
    }
}

@Composable
fun SettingsFileDialog(dialog: FileDialog, onSave: (Boolean) -> Unit, onReplace: (SettingsFile.Read.Content) -> Unit, onClose: () -> Unit) {
    val title: String
    val lines: List<String>
    when (dialog) {
        FileDialog.What -> { title = i18n(R.string.file_what); lines = listOf(i18n(R.string.file_what_text)) }
        is FileDialog.Replace -> { title = i18n(R.string.file_load_ask); lines = whatIsInIt(dialog.content) }
        is FileDialog.Told -> { title = dialog.title; lines = dialog.lines }
    }
    AlertDialog(
        onDismissRequest = onClose, modifier = Modifier.tapGuard(),
        title = { WholeWordsText(title, 22f, LocalContentColor.current, weight = FontWeight.Black) },
        text = if (lines.isEmpty()) null else ({
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { lines.forEach { Text(it, fontSize = 18.sp, lineHeight = 24.sp) } }
        }),
        confirmButton = {
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                when (dialog) {
                    FileDialog.What -> {
                        Choice(R.string.file_all) { onSave(true) }
                        FilledTonalButton(onClick = { onSave(false) }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Label(R.string.file_only_settings) }
                    }
                    is FileDialog.Replace -> Choice(R.string.file_replace) { onReplace(dialog.content) }
                    is FileDialog.Told -> Choice(R.string.begrepen, onClose)
                }
                if (dialog !is FileDialog.Told) TextButton(onClick = onClose, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Label(R.string.annuleren) }
            }
        }
    )
}

@Composable
private fun Choice(label: Int, onClick: () -> Unit) = Button(onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Label(label) }

@Composable
private fun Label(text: Int) = WholeWordsText(i18n(text), 18f, LocalContentColor.current, weight = FontWeight.Bold, textAlign = TextAlign.Center)

private fun whatIsInIt(c: SettingsFile.Read.Content): List<String> {
    val lines = mutableListOf(i18n(R.string.file_load_text, Dates.monthAndYear(Date(c.saved))))
    if (!c.hasPeople) return lines
    lines += i18n(R.string.file_load_people)
    if (c.contacts.isNotEmpty()) lines += i18n(R.string.file_count_contacts, c.contacts.size, c.contacts.count { it.isSosContact })
    if (c.medicines.isNotEmpty()) lines += i18n(R.string.file_count_meds, c.medicines.size)
    if (c.alarms.isNotEmpty()) lines += i18n(R.string.file_count_alarms, c.alarms.size)
    if (c.blocked.isNotEmpty()) lines += i18n(R.string.file_count_blocked, c.blocked.size)
    if (c.medical != null) lines += i18n(R.string.file_count_medical)
    return lines
}

private suspend fun write(context: Context, uri: Uri, withPeople: Boolean): Boolean = withContext(Dispatchers.IO) {
    try {
        val text = SettingsFile.write(context, withPeople)
        // "wt": over an older file, without a rest of it at the end.
        context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
        true
    } catch (e: Exception) { Log.w("SettingsFile", "save", e); false }
}

private suspend fun read(context: Context, uri: Uri): SettingsFile.Read = withContext(Dispatchers.IO) {
    try {
        val bytes = context.contentResolver.openInputStream(uri)!!.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            while (out.size() <= SettingsFile.MAX_BYTES) { val n = input.read(buffer); if (n < 0) break; out.write(buffer, 0, n) }
            out.toByteArray()
        }
        if (bytes.size > SettingsFile.MAX_BYTES) SettingsFile.Read.NotOurs else SettingsFile.read(bytes.decodeToString())
    } catch (e: Exception) { Log.w("SettingsFile", "read", e); SettingsFile.Read.NotOurs }
}
