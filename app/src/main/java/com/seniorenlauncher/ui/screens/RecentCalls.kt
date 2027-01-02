package com.seniorenlauncher.ui.screens

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.components.ContactPhoto
import com.seniorenlauncher.ui.components.FittedTitle
import com.seniorenlauncher.ui.components.FittedWord
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.util.CallHistory
import com.seniorenlauncher.util.CallLogEntry
import com.seniorenlauncher.util.Dates
import com.seniorenlauncher.util.PersonCalls
import com.seniorenlauncher.util.i18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Red = Color(0xFFEF4444)
private val Green = Color(0xFF10B981)
private const val DAYS = 30

/**
 * Recents: one row per person, with "New" on whoever called and was not looked at or called back. A tap opens the
 * person ([onOpen] gets their key), and only the big button there calls: a wrong tap in the list calls nobody.
 */
@Composable
fun RecentsList(contacts: List<DeviceContact>, opened: String?, onOpen: (String) -> Unit, onCall: (String) -> Unit) {
    val context = LocalContext.current
    val people = rememberRecentCalls(context)
    val person = people?.firstOrNull { it.key == opened }
    fun contactOf(p: PersonCalls) = p.number?.let { n -> contacts.firstOrNull { !it.isMe && callKey(it.number) == callKey(n) } }

    when {
        people == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        person != null -> {
            LaunchedEffect(person) {
                val others = people.any { it.key != person.key && it.new.isNotEmpty() }
                withContext(Dispatchers.IO) { CallHistory.markSeen(context, person, others) }
            }
            PersonCallsView(person, contactOf(person), onCall = {
                val tg = person.last.tgUserId
                val number = person.number
                if (tg != null) com.seniorenlauncher.data.telegram.TgCallManager.start(context, tg, person.name ?: "")
                else if (number != null) onCall(number)
            })
        }
        people.isEmpty() -> Text(
            i18n(R.string.calls_none),
            Modifier.fillMaxWidth().padding(vertical = 32.dp),
            fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFCBD5E1), textAlign = TextAlign.Center
        )
        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(people, key = { it.key }) { p -> PersonRow(p, contactOf(p)) { onOpen(p.key) } }
        }
    }
}

/** Null until the calls are read; read again when a call is added or marked as seen. */
@Composable
private fun rememberRecentCalls(context: Context): List<PersonCalls>? {
    var changes by remember { mutableIntStateOf(0) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { changes++ }
        }
        val watching = try { context.contentResolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, observer); true }
        catch (_: SecurityException) { false }
        onDispose { if (watching) context.contentResolver.unregisterContentObserver(observer) }
    }
    return produceState<List<PersonCalls>?>(null, changes) {
        value = withContext(Dispatchers.IO) {
            CallHistory.perPerson(CallHistory.read(context, System.currentTimeMillis() - DAYS * CallHistory.DAY).orEmpty())
        }
    }.value
}

private fun PersonCalls.title(contact: DeviceContact?) = contact?.name ?: name ?: number ?: i18n(R.string.call_hidden_number)

@Composable
private fun PersonRow(person: PersonCalls, contact: DeviceContact?, onClick: () -> Unit) {
    val isNew = person.new.isNotEmpty()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(32.dp),
        color = if (isNew) Red.copy(alpha = 0.15f) else Color(0xFF1E293B).copy(alpha = 0.5f),
        border = BorderStroke(if (isNew) 2.dp else 1.dp, if (isNew) Red else Color.White.copy(alpha = 0.1f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints {
            val narrow = maxWidth < 260.dp
            Row(Modifier.padding(if (narrow) 12.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
                CallTypeIcon(person.last, if (narrow) 40.dp else 56.dp)
                Spacer(Modifier.width(if (narrow) 10.dp else 16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    WholeWordsText(person.title(contact), 22f, MaterialTheme.colorScheme.onSurface, weight = FontWeight.Black)
                    Text(Dates.recent(person.last.date), fontSize = 16.sp, color = Color(0xFFCBD5E1))
                    if (person.calls.size > 1) Text(i18n(R.string.calls_count, person.calls.size), fontSize = 16.sp, color = Color(0xFFCBD5E1))
                    if (isNew) Surface(color = Red, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            i18n(R.string.nieuw).uppercase(com.seniorenlauncher.util.Str.language()),
                            Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                            fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CallTypeIcon(call: CallLogEntry, size: Dp) {
    val missed = call.type == CallLog.Calls.MISSED_TYPE
    Box(Modifier.size(size).background((if (missed) Red else Green).copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
        Icon(
            when (call.type) {
                CallLog.Calls.MISSED_TYPE -> Icons.AutoMirrored.Filled.CallMissed
                CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Filled.CallMade
                else -> Icons.AutoMirrored.Filled.CallReceived
            },
            null, tint = if (missed) Red else Green, modifier = Modifier.size(size * 0.57f)
        )
    }
}

/** The person that was tapped: who it is, a big Call button that is always in sight, and their calls below it. */
@Composable
private fun PersonCallsView(person: PersonCalls, contact: DeviceContact?, onCall: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val low = maxHeight < 420.dp
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val title = person.title(contact)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (!low) ContactPhoto(title, contact?.photoUri, 72.dp)
                Column(Modifier.weight(1f)) {
                    FittedTitle(title, maxSize = 32f)
                    val number = person.number
                    if (number != null && number != title && !low) FittedWord(number, 18f, Color(0xFFCBD5E1), weight = FontWeight.Normal)
                }
            }
            if (person.canCall) Button(
                onClick = onCall,
                modifier = Modifier.fillMaxWidth().height(if (low) 72.dp else 96.dp),
                shape = RoundedCornerShape(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857), contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Icon(Icons.Default.Call, null, modifier = Modifier.size(if (low) 32.dp else 44.dp))
                Spacer(Modifier.width(12.dp))
                FittedWord(
                    i18n(R.string.tgc_call).uppercase(com.seniorenlauncher.util.Str.language()), 30f, Color.White,
                    Modifier.weight(1f, fill = false), FontWeight.Black
                )
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(person.calls) { call ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CallTypeIcon(call, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                i18n(
                                    when (call.type) {
                                        CallLog.Calls.MISSED_TYPE -> R.string.call_was_missed
                                        CallLog.Calls.OUTGOING_TYPE -> R.string.call_was_outgoing
                                        else -> R.string.call_was_incoming
                                    }
                                ),
                                fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White
                            )
                            Text(Dates.recent(call.date) + if (call.tgUserId != null) " • Telegram" else "", fontSize = 16.sp, color = Color(0xFFCBD5E1))
                        }
                    }
                }
            }
        }
    }
}
