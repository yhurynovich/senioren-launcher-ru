package com.seniorenlauncher.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.seniorenlauncher.R
import com.seniorenlauncher.service.NotificationHistory
import com.seniorenlauncher.service.NotificationListener
import com.seniorenlauncher.service.PastNotification
import com.seniorenlauncher.ui.components.ScreenHeader
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.ui.components.orTight
import com.seniorenlauncher.ui.components.tapGuard
import com.seniorenlauncher.util.Dates
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What came in the last days, newest first, also what was already cleared. */
@Composable
fun NotificationHistoryScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val list by NotificationHistory.list.collectAsState()
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { NotificationHistory.load(context) } }
    NotificationHistoryContent(
        list, onBack,
        onOpen = { open(context, it, onNavigate) },
        onClear = { NotificationHistory.clear(context) }
    )
}

@Composable
fun NotificationHistoryContent(list: List<PastNotification>, onBack: () -> Unit, onOpen: (PastNotification) -> Unit, onClear: () -> Unit) {
    val context = LocalContext.current
    var asking by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 12.dp.orTight(8.dp), vertical = 8.dp)) {
        ScreenHeader(title = i18n(R.string.history_title), onBack = onBack)
        if (list.isEmpty()) Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            WholeWordsText(i18n(R.string.history_empty), 22f, MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        } else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(list) { n ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp.orTight(12.dp)), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WholeWordsText(remember(n.packageName) { appLabel(context, n.packageName) }, 16f, MaterialTheme.colorScheme.primary, weight = FontWeight.Bold)
                        WholeWordsText(n.title, 22f, MaterialTheme.colorScheme.onSurface, weight = FontWeight.Black)
                        WholeWordsText("🕒 " + Dates.recent(n.time).replace(Regex("(?<=\\d) (?=\\p{L}[\\p{L}.]{0,4}$)"), "\u00A0"), // "2:28 PM" stays together
                             18f, MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { onOpen(n) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 60.dp), shape = RoundedCornerShape(20.dp)) {
                            WholeWordsText(i18n(R.string.history_open), 20f, LocalContentColor.current, weight = FontWeight.Black)
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { asking = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 60.dp), shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.error)
                ) { WholeWordsText(i18n(R.string.history_clear), 18f, LocalContentColor.current, weight = FontWeight.Black) }
            }
        }
    }
    if (asking) AlertDialog(
        onDismissRequest = { asking = false }, modifier = Modifier.tapGuard(),
        title = { Text(i18n(R.string.history_clear), fontWeight = FontWeight.Black) },
        text = { Text(i18n(R.string.history_clear_ask), fontSize = 18.sp) },
        confirmButton = {
            Button(onClick = { asking = false; onClear() }, Modifier.heightIn(min = 56.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))) {
                Text(i18n(R.string.history_clear), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = { asking = false }, Modifier.heightIn(min = 56.dp)) { Text(i18n(R.string.nee_terug), fontSize = 18.sp) } }
    )
}

/** As a tap on the notification itself while it is still there, otherwise the app it came from. */
private fun open(context: Context, n: PastNotification, onNavigate: (String) -> Unit) {
    val still = NotificationListener.activeNotificationsFlow.value.firstOrNull { it.key == n.key }
    if (still == null && n.packageName == context.packageName) onNavigate("sms") // the launcher's own: a message
    else handleNotificationClick(context, n.packageName, SingleNotification(n.key, n.title, "", still?.notification?.contentIntent, n.time), onNavigate)
}
