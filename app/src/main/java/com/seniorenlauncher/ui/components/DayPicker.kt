package com.seniorenlauncher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

/** The days of the week to switch on and off (1 = Sunday): one row, or two where the buttons would get too narrow. */
@Composable
fun DayPicker(selected: List<Int>, onToggle: (Int) -> Unit) {
    val names = listOf(R.string.zo, R.string.ma, R.string.di, R.string.wo, R.string.do_day, R.string.vr, R.string.za)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val perRow = if (maxWidth >= 48.dp * 7 + 4.dp * 6) 7 else 4
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..7).chunked(perRow).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { day ->
                        val on = day in selected
                        Surface(
                            onClick = { onToggle(day) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = if (on) MaterialTheme.colorScheme.primary else Color(0xFFCBD5E1)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                FittedWord(i18n(names[day - 1]), 16f, if (on) MaterialTheme.colorScheme.onPrimary else Color.Black, weight = FontWeight.Black)
                            }
                        }
                    }
                    repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
