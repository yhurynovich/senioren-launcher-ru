package com.seniorenlauncher.ui.screens.home

import com.seniorenlauncher.ui.components.isTight
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.util.PermissionUtils
import com.seniorenlauncher.util.i18n

/**
 * On Home while an SOS may not use everything it could (location, SMS, calls): a tap asks for it. Asked here,
 * at a calm moment, because the SOS itself never waits for a permission.
 */
@Composable
fun SosPermissionCard() {
    val context = LocalContext.current
    var missing by remember { mutableStateOf(PermissionUtils.missingForSos(context)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        // Also after a visit to Android's settings, or when a SIM card was put in.
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) missing = PermissionUtils.missingForSos(context) }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        missing = PermissionUtils.missingForSos(context)
        // Refused twice before: Android no longer asks, only its settings page helps.
        if (missing.isNotEmpty()) try {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
        } catch (_: Exception) { }
    }
    if (missing.isEmpty()) return

    val names = missing.map {
        i18n(when (it) {
            Manifest.permission.SEND_SMS -> R.string.sos_perm_sms
            Manifest.permission.CALL_PHONE -> R.string.sos_perm_call
            else -> R.string.sos_perm_location
        })
    }
    Surface(
        onClick = { ask.launch(missing.toTypedArray()) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF78350F), // Amber 900: white text in every theme
        border = BorderStroke(2.dp, Color(0xFFF59E0B))
    ) {
        BoxWithConstraints { Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Large text on a small phone: the words need the room.
            if (this@BoxWithConstraints.maxWidth >= 240.dp) {
                Icon(Icons.Default.Warning, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(36.dp))
                Spacer(Modifier.width(14.dp))
            }
            Column {
                WholeWordsText(i18n(R.string.sos_perm_title), if (isTight()) 13f else 18f, Color.White, weight = FontWeight.Black)
                // On a small screen this would leave no room for the tiles; the tap itself shows what is missing.
                if (!isTight()) WholeWordsText(i18n(R.string.sos_perm_text, names.joinToString(", ")), 16f, Color.White)
            }
        } }
    }
}
