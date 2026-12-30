package com.seniorenlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/** The person's photo in a circle, or the first letter of their name (also when the photo is gone). */
@Composable
fun ContactPhoto(name: String, photo: String?, size: Dp, color: Color = Color(0xFF2563EB)) {
    Box(Modifier.size(size).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        val first = name.firstOrNull { it.isLetter() }?.uppercase() ?: "☎"
        Text(first, color = Color.White, fontSize = (size.value * 0.5f).sp, lineHeight = (size.value * 0.6f).sp, fontWeight = FontWeight.Black)
        if (photo != null) AsyncImage(photo, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}
