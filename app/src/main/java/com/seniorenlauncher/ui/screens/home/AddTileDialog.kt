package com.seniorenlauncher.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.components.ContactPhoto
import com.seniorenlauncher.ui.components.PhoneContactsMissing
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.ui.components.rememberPhoneContacts
import com.seniorenlauncher.ui.screens.DeviceContact
import com.seniorenlauncher.ui.screens.fetchAllDeviceContacts
import com.seniorenlauncher.util.ContactTile
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun TileDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) = Dialog(onDismissRequest = onDismiss) {
    Card(
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun DialogButton(label: String, color: Color, onClick: () -> Unit) = Button(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
    shape = RoundedCornerShape(32.dp),
    colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    contentPadding = PaddingValues(12.dp)
) { WholeWordsText(label, 20f, Color.White, weight = FontWeight.Black) }

@Composable
private fun CancelButton(onClick: () -> Unit) = TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
    WholeWordsText(i18n(R.string.annuleren_2), 20f, Color.White, weight = FontWeight.Bold)
}

/** The "+" on Home: an app, or a person whose tile calls them. */
@Composable
fun AddTileDialog(onApp: () -> Unit, onPerson: () -> Unit, onDismiss: () -> Unit) = TileDialog(onDismiss) {
    Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(i18n(R.string.tile_add_title), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center)
        DialogButton("📱 " + i18n(R.string.tile_add_app), Color(0xFF2563EB), onApp)
        DialogButton("👤 " + i18n(R.string.tile_add_person), Color(0xFF15803D), onPerson)
        CancelButton(onDismiss)
    }
}

/** Who should be on Home? A tap on a name puts them there. */
@Composable
fun ContactPickerDialog(onPicked: (ContactTile) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val access = rememberPhoneContacts()
    // With their photos, which the shared list doesn't have.
    val people by produceState<List<DeviceContact>?>(null, access.allowed, access.list) {
        if (access.allowed) value = withContext(Dispatchers.IO) { fetchAllDeviceContacts(context) }
    }
    ContactPickerContent(people, onPicked, onDismiss, missing = { PhoneContactsMissing(access) })
}

@Composable
fun ContactPickerContent(people: List<DeviceContact>?, onPicked: (ContactTile) -> Unit, onDismiss: () -> Unit, missing: @Composable () -> Unit = {}) = TileDialog(onDismiss) {
    var search by remember { mutableStateOf("") }
    if (people == null) missing()
    else {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(i18n(R.string.zoek_op_naam), color = Color(0xFF94A3B8)) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFF94A3B8)) },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
            items(people.filter { it.name.contains(search.trim(), ignoreCase = true) }) { person ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPicked(ContactTile(person.name, person.number, person.photoUri)) }.heightIn(min = 64.dp).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ContactPhoto(person.name, person.photoUri, 48.dp)
                    Column(Modifier.weight(1f)) {
                        WholeWordsText(person.name, 20f, Color.White, weight = FontWeight.Black)
                        Text(person.number, fontSize = 16.sp, color = Color(0xFFCBD5E1))
                    }
                }
            }
        }
    }
    CancelButton(onDismiss)
}
