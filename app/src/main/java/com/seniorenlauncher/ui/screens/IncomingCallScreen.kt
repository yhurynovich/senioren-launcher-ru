package com.seniorenlauncher.ui.screens
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import android.app.Activity
import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorenlauncher.ui.components.FittedTitle
import com.seniorenlauncher.ui.components.FittedWord
import com.seniorenlauncher.ui.components.tapGuard
import com.seniorenlauncher.util.rememberCallVolume
import com.seniorenlauncher.service.SeniorInCallService

/**
 * Scherm voor inkomende en actieve gesprekken.
 * Geoptimaliseerd voor senioren en Android 16 compatibiliteit.
 * Vereist permissie: android.permission.WAKE_LOCK in Manifest voor proximity sensor.
 */
@Composable
fun IncomingCallScreen(onEnd: () -> Unit = {}) {
    val currentCall by SeniorInCallService.currentCall.collectAsState()
    val callState by SeniorInCallService.callState.collectAsState()
    val audioState by SeniorInCallService.audioState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity

    // Back must not close this screen during a call: the senior would have no way left to hang up.
    BackHandler(enabled = currentCall != null && callState != Call.STATE_DISCONNECTED) {}

    LaunchedEffect(currentCall, callState) {
        // Alleen afsluiten als het gesprek echt beëindigd is
        if (callState == Call.STATE_DISCONNECTED) {
            onEnd()
        }
    }
    
    DisposableEffect(activity) {
        activity?.let { act ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    act.setShowWhenLocked(true)
                    act.setTurnScreenOn(true)
                }
                act.window.addFlags(
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        onDispose {
            activity?.let { act ->
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        act.setShowWhenLocked(false)
                        act.setTurnScreenOn(false)
                    }
                    act.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val proximityWakeLock = remember {
        try {
            if (powerManager.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                powerManager.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "SeniorenLauncher:ProximityLock")
            } else null
        } catch (e: Exception) {
            null
        }
    }

    DisposableEffect(callState) {
        // Activeer wang-preventie alleen tijdens een actief gesprek
        if (callState == Call.STATE_ACTIVE) {
            try {
                if (proximityWakeLock?.isHeld == false) {
                    proximityWakeLock.acquire(30 * 60 * 1000L /* 30 min timeout */)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            try {
                if (proximityWakeLock?.isHeld == true) {
                    proximityWakeLock.release()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        onDispose {
            try {
                if (proximityWakeLock?.isHeld == true) {
                    proximityWakeLock.release()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // --- Taak 3: Veilige Ringtone Cleanup ---
    DisposableEffect(callState) {
        var ringtone: Ringtone? = null
        if (callState == Call.STATE_RINGING) {
            try {
                val notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ringtone = RingtoneManager.getRingtone(context, notification)
                ringtone?.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                ringtone?.play()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        onDispose {
            try {
                if (ringtone?.isPlaying == true) {
                    ringtone?.stop()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                ringtone = null
            }
        }
    }

    val rawNumber = currentCall?.details?.handle?.schemeSpecificPart ?: ""
    val contactName = remember(rawNumber) {
        if (rawNumber.isNotEmpty()) {
            getContactName(context, rawNumber)
        } else null
    }
    
    val displayName = contactName ?: rawNumber.ifEmpty { i18n(R.string.onbekend_nummer) }
    val isRinging = callState == Call.STATE_RINGING
    val isSpeakerOn = audioState?.route == CallAudioState.ROUTE_SPEAKER

    val (loudest, louder) = rememberCallVolume()

    BoxWithConstraints(
        Modifier
            // Answer and Decline work at once; Hang up not yet, so that tapping Answer twice doesn't end the call.
            .tapGuard(enabled = !isRinging)
            .fillMaxSize()
            .background(Color(0xFF1A202C))
    ) {
        // The buttons take at most 60% of the height, so there is room for the name and nothing needs scrolling.
        val gap = if (maxHeight < 560.dp) 8.dp else 16.dp
        val side = if (maxWidth < 300.dp) 12.dp else 24.dp
        val rowHeight = ((maxHeight * 0.6f - gap * 2) / 3).coerceIn(56.dp, 110.dp)
        val nameSize = if (maxWidth < 300.dp || maxHeight < 560.dp) 28f else 45f

        Column(
            Modifier.fillMaxSize().padding(horizontal = side, vertical = gap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (isRinging) i18n(R.string.inkomende_oproep) else i18n(R.string.in_gesprek),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(gap))
                FittedTitle(displayName, textAlign = TextAlign.Center, maxSize = nameSize)
                if (contactName != null) {
                    FittedWord(rawNumber, maxSize = 24f, color = Color.White.copy(alpha = 0.6f), weight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(gap))

            if (isRinging) {
                Row(Modifier.fillMaxWidth().padding(bottom = gap), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    val height = (rowHeight * 1.3f).coerceAtMost(130.dp)
                    CallScreenButton(i18n(R.string.weigeren), Icons.Default.CallEnd, Color(0xFFE53E3E), Modifier.weight(1f).height(height)) { SeniorInCallService.endCall() }
                    CallScreenButton(i18n(R.string.opnemen), Icons.Default.Call, Color(0xFF38A169), Modifier.weight(1f).height(height)) { SeniorInCallService.acceptCall() }
                }
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
                    CallScreenButton(
                        if (loudest) i18n(R.string.call_loudest) else i18n(R.string.call_louder), Icons.AutoMirrored.Filled.VolumeUp,
                        if (loudest) Color(0xFF2D3748) else Color(0xFF2563EB), Modifier.fillMaxWidth().height(rowHeight), wide = true, onClick = louder
                    )
                    CallScreenButton(
                        if (isSpeakerOn) i18n(R.string.luidspreker_aan) else i18n(R.string.luidspreker_uit),
                        if (isSpeakerOn) Icons.Default.Campaign else Icons.Default.PhoneInTalk,
                        if (isSpeakerOn) Color(0xFF4A5568) else Color(0xFF2D3748), Modifier.fillMaxWidth().height(rowHeight), wide = true
                    ) { SeniorInCallService.toggleSpeaker() }
                    CallScreenButton(
                        i18n(R.string.ophangen), Icons.Default.CallEnd, Color(0xFFE53E3E), Modifier.fillMaxWidth().height(rowHeight), wide = true
                    ) { SeniorInCallService.endCall() }
                }
            }
        }
    }
}

/** [wide]: the icon in front of the label, otherwise above it. The label gets smaller rather than being cut off. */
@Composable
private fun CallScreenButton(label: String, icon: ImageVector, color: Color, modifier: Modifier, wide: Boolean = false, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
    ) {
        if (wide) {
            Icon(icon, null, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(12.dp))
            FittedWord(label, maxSize = 24f, color = Color.White, modifier = Modifier.weight(1f, fill = false), weight = FontWeight.Black)
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, modifier = Modifier.size(36.dp))
                Spacer(Modifier.height(4.dp))
                FittedWord(label, maxSize = 20f, color = Color.White, weight = FontWeight.Black)
            }
        }
    }
}

private fun getContactName(context: android.content.Context, phoneNumber: String): String? {
    try {
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
        val cursor = context.contentResolver.query(
            uri, 
            arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), 
            null, null, null
        )
        cursor?.use {
            if (it.moveToFirst()) {
                val idx = it.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                if (idx >= 0) return it.getString(idx)
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return null
}
