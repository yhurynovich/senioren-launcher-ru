package com.seniorenlauncher.ui.screens
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.ui.components.orTight
import com.seniorenlauncher.ui.components.isTight
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import com.seniorenlauncher.ui.components.FittedWord
import androidx.compose.ui.text.style.TextAlign
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.data.model.Note
import com.seniorenlauncher.ui.components.ScreenHeader
import kotlinx.coroutines.launch
import java.util.*

@Composable
fun NotesScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val dao = LauncherApp.instance.database.noteDao()
    val notes by dao.getAll().collectAsState(initial = emptyList())
    
    var showAddDialog by remember { mutableStateOf(false) }
    var noteToEdit by remember { mutableStateOf<Note?>(null) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 12.dp, vertical = 8.dp)) {
        ScreenHeader(title = i18n(R.string.notities), onBack = onBack)
        
        if (notes.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📝", fontSize = if (isTight()) 40.sp else 80.sp)
                    Spacer(Modifier.height(16.dp.orTight(4.dp)))
                    WholeWordsText(i18n(R.string.nog_geen_notities), 20f, MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    WholeWordsText(i18n(R.string.druk_op_de_knop_om), 16f, MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 80.dp, top = 8.dp)
            ) {
                items(notes) { note ->
                    NoteCard(
                        note = note,
                        onClick = { noteToEdit = note },
                        onDelete = { scope.launch { dao.delete(note) } }
                    )
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        LargeFloatingActionButton(
            onClick = {
                noteToEdit = null
                showAddDialog = true
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp.orTight(8.dp)).size(96.dp.orTight(60.dp)),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(20.dp)
        ) {
            Icon(Icons.Default.Add, i18n(R.string.nieuwe_notitie), modifier = Modifier.size(40.dp.orTight(32.dp)))
        }
    }

    if (showAddDialog || noteToEdit != null) {
        NoteDialog(
            note = noteToEdit,
            onDismiss = { 
                showAddDialog = false
                noteToEdit = null
            },
            onSave = { title, content ->
                scope.launch {
                    val newNote = noteToEdit?.copy(title = title, content = content, updatedAt = System.currentTimeMillis())
                        ?: Note(title = title, content = content)
                    dao.insert(newNote)
                }
                showAddDialog = false
                noteToEdit = null
            }
        )
    }
}

@Composable
fun NoteCard(note: Note, onClick: () -> Unit, onDelete: () -> Unit) {
    val dateStr = com.seniorenlauncher.util.Dates.month(Date(note.updatedAt)) + ", " + com.seniorenlauncher.util.Clock.format(note.updatedAt)
    
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
    ) {
        Row(Modifier.padding(16.dp.orTight(10.dp)), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                WholeWordsText(note.title.ifBlank { i18n(R.string.geen_titel_2) }, 20f, weight = FontWeight.Bold, maxLines = 2)
                Text(note.content, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(dateStr, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(width = 56.dp.orTight(44.dp), height = 56.dp)) {
                Icon(Icons.Default.Delete, i18n(R.string.verwijder_2), tint = Color.Red.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
fun NoteDialog(note: Note?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by remember { mutableStateOf(note?.title ?: "") }
    var content by remember { mutableStateOf(note?.content ?: "") }

    // The whole screen: room for the text, and Save stays in sight above the keyboard.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            modifier = Modifier.fillMaxSize().padding(16.dp.orTight(4.dp)),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(24.dp.orTight(12.dp)), verticalArrangement = Arrangement.spacedBy(12.dp.orTight(6.dp))) {
                WholeWordsText(
                    if (note == null) i18n(R.string.nieuwe_notitie_2) else i18n(R.string.notitie_bewerken),
                    if (isTight()) 22f else 28f, MaterialTheme.colorScheme.primary, weight = FontWeight.Black
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(i18n(R.string.titel)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(i18n(R.string.uw_tekst)) },
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(60.dp), contentPadding = PaddingValues(4.dp)) {
                        FittedWord(i18n(R.string.annuleren_2), 18f, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = { if (content.isNotBlank() || title.isNotBlank()) onSave(title, content) },
                        modifier = Modifier.weight(1f).height(60.dp),
                        contentPadding = PaddingValues(4.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) { FittedWord(i18n(R.string.opslaan_2), 18f, LocalContentColor.current) }
                }
            }
        }
    }
}
