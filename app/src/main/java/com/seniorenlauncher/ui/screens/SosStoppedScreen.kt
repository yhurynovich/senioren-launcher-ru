package com.seniorenlauncher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.seniorenlauncher.R
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.util.i18n

/** Somebody stopped the SOS from a distance (#SOS_STOP): the senior must not go on waiting for a call. */
@Composable
fun SosStoppedScreen(by: String, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFF0F172A)).verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
    ) {
        Spacer(Modifier.height(24.dp))
        WholeWordsText(i18n(R.string.sos_stopped_title, by), 34f, Color.White, weight = FontWeight.Black, textAlign = TextAlign.Center)
        WholeWordsText(i18n(R.string.sos_stopped_text), 24f, Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
        Button(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = Color.White),
            shape = RoundedCornerShape(40.dp)
        ) { WholeWordsText(i18n(R.string.begrepen), 26f, Color.White, weight = FontWeight.Black, textAlign = TextAlign.Center) }
        Spacer(Modifier.height(24.dp))
    }
}
