package com.seniorenlauncher.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.util.DisplaySettings
import com.seniorenlauncher.util.TelegramApp
import com.seniorenlauncher.util.i18n

/** Setup wizard step "Extras": what the phone also works without. Next is always possible. */
@Composable
fun OptionalSetupScreen(onNext: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 24.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            WholeWordsText(i18n(R.string.setup_extra_title), 32f, MaterialTheme.colorScheme.onBackground, weight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            WholeWordsText(i18n(R.string.setup_extra_desc), 18f, MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            DisplayPermissionCard()
            TelegramAppCard()
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(70.dp), shape = RoundedCornerShape(20.dp)) {
            WholeWordsText(i18n(R.string.volgende_2), 20f, weight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** Lets a helper change the brightness and the screen timeout remotely. Also in Settings → Advanced. */
@Composable
fun DisplayPermissionCard() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(DisplaySettings.allowed(context)) }
    // Back from Android's own page
    LifecycleResumeEffect(Unit) { allowed = DisplaySettings.allowed(context); onPauseOrDispose { } }
    OptionalCard(
        Icons.Default.BrightnessMedium, i18n(R.string.setup_display_title), i18n(R.string.setup_display_desc),
        done = if (allowed) i18n(R.string.setup_allowed) else null,
        button = if (allowed) null else i18n(R.string.setup_allow)
    ) { DisplaySettings.askPermission(context) }
}

@Composable
private fun TelegramAppCard() {
    val context = LocalContext.current
    var installed by remember { mutableStateOf(TelegramApp.installed(context) != null) }
    LifecycleResumeEffect(Unit) { installed = TelegramApp.installed(context) != null; onPauseOrDispose { } }
    OptionalCard(
        Icons.AutoMirrored.Filled.Send, "Telegram",
        if (installed) i18n(R.string.setup_tg_next, i18n(R.string.berichten), i18n(R.string.tg_connect)) else i18n(R.string.setup_tg_desc),
        done = if (installed) i18n(R.string.setup_tg_installed) else null,
        button = i18n(if (installed) R.string.setup_tg_open else R.string.setup_tg_install)
    ) { if (installed) TelegramApp.open(context) else TelegramApp.install(context) }
}

/** Not red like the rows that have to be switched on: nothing is wrong when this stays off. */
@Composable
private fun OptionalCard(icon: ImageVector, title: String, text: String, done: String?, button: String?, onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
        border = BorderStroke(2.dp, if (done != null) Color(0xFF10B981) else MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                WholeWordsText(title, 20f, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f), FontWeight.Bold)
            }
            if (done != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, null, Modifier.size(24.dp), tint = Color(0xFF10B981))
                Spacer(Modifier.width(8.dp))
                WholeWordsText(done, 17f, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f), FontWeight.Bold)
            }
            WholeWordsText(text, 16f, MaterialTheme.colorScheme.onSurface)
            if (button != null) Button(onClick, Modifier.fillMaxWidth().heightIn(min = 60.dp), shape = RoundedCornerShape(20.dp)) {
                WholeWordsText(button, 18f, weight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}
