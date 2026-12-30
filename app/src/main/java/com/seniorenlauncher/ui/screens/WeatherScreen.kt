package com.seniorenlauncher.ui.screens
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.ui.components.FittedWord
import com.seniorenlauncher.ui.components.orTight
import com.seniorenlauncher.ui.components.isTight
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seniorenlauncher.data.model.WeatherLocation
import com.seniorenlauncher.data.model.SafetyStatus
import com.seniorenlauncher.data.model.DayPartForecast
import com.seniorenlauncher.ui.components.ScreenHeader
import java.util.*

@Composable
fun WeatherScreen(onBack: () -> Unit, viewModel: WeatherViewModel = viewModel()) {
    val context = LocalContext.current
    val weatherData by viewModel.currentWeather.collectAsState()
    val safetyStatus by viewModel.safetyStatus.collectAsState()
    val dayParts by viewModel.dayParts.collectAsState()
    val selectedLocation by viewModel.selectedLocation.collectAsState()
    val savedLocations by viewModel.savedLocations.collectAsState()
    
    var showLocationDialog by remember { mutableStateOf(false) }

    var hasLocationPermission by remember { 
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) 
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasLocationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasLocationPermission) viewModel.refreshWeather()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        tts = TextToSpeech(context) { status -> if (status == TextToSpeech.SUCCESS) tts?.language = com.seniorenlauncher.util.Str.locale() }
        onDispose { tts?.stop(); tts?.shutdown() }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF0F172A)
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp.orTight(12.dp))
        ) {
            ScreenHeader(title = i18n(R.string.weer_in, selectedLocation?.cityName ?: i18n(R.string.uw_regio)), onBack = onBack)

            if (!hasLocationPermission) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    color = Color(0xFFEF4444).copy(alpha = 0.1f),
                    shape = RoundedCornerShape(40.dp),
                    border = BorderStroke(2.dp, Color(0xFFEF4444)),
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = Uri.fromParts("package", context.packageName, null) })
                    }
                ) {
                    Row(Modifier.padding(20.dp.orTight(12.dp)), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOff, null, tint = Color(0xFFEF4444), modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(16.dp.orTight(8.dp)))
                        WholeWordsText(i18n(R.string.locatie_toegang_nodig), 20f, Color.White, Modifier.weight(1f), FontWeight.Black)
                    }
                }
            }

            // Location Selection Button (Glass Pill)
            val interactionSourceLoc = remember { MutableInteractionSource() }
            val pressedLoc by interactionSourceLoc.collectIsPressedAsState()
            val scaleLoc by animateFloatAsState(if (pressedLoc) 0.94f else 1f, spring(dampingRatio = 0.7f), label = "scale")

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp.orTight(4.dp))
                    .heightIn(min = 80.dp.orTight(56.dp))
                    .scale(scaleLoc)
                    .clickable(
                        interactionSource = interactionSourceLoc,
                        indication = null,
                        onClick = { showLocationDialog = true }
                    ),
                shape = RoundedCornerShape(40.dp),
                color = Color(0xFF1E293B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp.orTight(12.dp), vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.LocationOn, null, tint = Color(0xFF60A5FA), modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    WholeWordsText(i18n(R.string.andere_stad_kiezen), 18f, Color.White, Modifier.weight(1f, fill = false), FontWeight.Black, TextAlign.Center)
                }
            }

            if (weatherData == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { 
                    CircularProgressIndicator(color = Color.White) 
                }
            } else {
                val data = weatherData!!
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp.orTight(12.dp))) {
                    SafetyTrafficLight(safetyStatus, data.temp)
                    
                    // Main Weather Display (Bento Style)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(40.dp),
                        color = Color(0xFF1E293B),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                    ) {
                        Column(Modifier.padding(32.dp.orTight(12.dp)), horizontalAlignment = Alignment.CenterHorizontally) {
                            WholeWordsText(i18n(R.string.kledingadvies), 16f, Color(0xFF60A5FA), weight = FontWeight.Black, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(12.dp))
                            ClothingIcons(data.clothingIcons)
                        }
                    }

                    // Large Audio Orb
                    val interactionSourceAudio = remember { MutableInteractionSource() }
                    val pressedAudio by interactionSourceAudio.collectIsPressedAsState()
                    val scaleAudio by animateFloatAsState(if (pressedAudio) 0.94f else 1f, spring(dampingRatio = 0.7f), label = "scale")

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 110.dp.orTight(72.dp))
                            .scale(scaleAudio)
                            .clickable(
                                interactionSource = interactionSourceAudio,
                                indication = null,
                                onClick = {
                                    val statusText = when(safetyStatus) {
                                        SafetyStatus.RED -> if (data.temp > 30) i18n(R.string.blijf_binnen_extreem_warm) else i18n(R.string.blijf_binnen_gevaarlijk_weer)
                                        SafetyStatus.ORANGE -> i18n(R.string.let_op_kans_op_regen)
                                        SafetyStatus.GREEN -> i18n(R.string.heerlijk_weer_om_buiten_te)
                                    }
                                    val speech = i18n(R.string.het_is_nu_graden, data.temp.toInt(), statusText, data.gardenAdvice, data.windowAdvice, data.activityAdvice, data.uvAdvice)
                                    tts?.speak(speech, TextToSpeech.QUEUE_FLUSH, null, "WeatherSpeak")
                                }
                            ),
                        shape = RoundedCornerShape(40.dp),
                        color = Color(0xFF2563EB), // Blue
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            Modifier.padding(horizontal = 24.dp.orTight(12.dp), vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, modifier = Modifier.size(44.dp.orTight(32.dp)), tint = Color.White)
                            Spacer(Modifier.width(20.dp.orTight(8.dp)))
                            WholeWordsText(i18n(R.string.luister_naar_advies), if (isTight()) 20f else 24f, Color.White, Modifier.weight(1f, fill = false), FontWeight.Black, TextAlign.Center)
                        }
                    }

                    if (data.gardenAdvice.isNotEmpty()) AdviceCard(data.gardenAdvice, Color(0xFF10B981), "🌱")
                    if (data.windowAdvice.isNotEmpty()) AdviceCard(data.windowAdvice, Color(0xFF3B82F6), "🪟")
                    if (data.activityAdvice.isNotEmpty()) AdviceCard(data.activityAdvice, Color(0xFF8B5CF6), "🚶")
                    if (data.uvAdvice.isNotEmpty()) AdviceCard(data.uvAdvice, Color(0xFFF59E0B), "☀️")

                    Text(i18n(R.string.dagdelen), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(top = 8.dp))
                    dayParts.forEach { part -> DayPartCard(part) }
                    
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }

    if (showLocationDialog) {
        LocationDialog(
            savedLocations = savedLocations,
            onDismiss = { showLocationDialog = false },
            onSelect = { loc -> viewModel.selectLocation(loc); showLocationDialog = false },
            onSearch = { viewModel.searchAndAddCity(it) },
            onDelete = { viewModel.deleteLocation(it) }
        )
    }
}

/**
 * The icons on one line: large, or smaller to fit (three in cold weather). Where that would make them tiny
 * (very large text on a small phone) they go below each other instead.
 */
@Composable
fun ClothingIcons(icons: String) {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val measurer = rememberTextMeasurer()
        val base = LocalTextStyle.current
        val width = constraints.maxWidth
        val size = remember(icons, width, base, measurer) {
            fun fits(text: String, sp: Int) =
                measurer.measure(text, base.copy(fontSize = sp.sp), softWrap = false).size.width <= width
            (80 downTo 24 step 2).firstOrNull { fits(icons, it) }
                ?: (80 downTo 8 step 2).firstOrNull { sp -> icons.split(' ').all { fits(it, sp) } }
                ?: 8
        }
        Text(icons, fontSize = size.sp, lineHeight = (size * 1.25f).sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun AdviceCard(text: String, accentColor: Color, icon: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(40.dp),
        color = accentColor.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
    ) {
        val tight = isTight()
        val picture: @Composable () -> Unit = {
            Box(
                Modifier.size(if (tight) 40.dp else 64.dp).background(accentColor.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, fontSize = if (tight) 20.sp else 32.sp)
            }
        }
        // Little room: the picture above the text, which then has the whole width.
        if (tight) Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            picture()
            WholeWordsText(text, 18f, Color.White, weight = FontWeight.Black)
        } else Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            picture()
            Spacer(Modifier.width(20.dp))
            WholeWordsText(text, 18f, Color.White, Modifier.weight(1f), FontWeight.Black)
        }
    }
}

@Composable
fun SafetyTrafficLight(status: SafetyStatus, temp: Double) {
    val (color, text) = when(status) {
        SafetyStatus.RED -> Color(0xFFEF4444) to if (temp > 30) i18n(R.string.extreme_hitte_blijf_binnen) else i18n(R.string.gevaarlijk_weer_blijf_binnen)
        SafetyStatus.ORANGE -> Color(0xFFF59E0B) to i18n(R.string.pas_op_kans_op_regen)
        SafetyStatus.GREEN -> Color(0xFF10B981) to i18n(R.string.veilig_heerlijk_weer_om_buiten)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(40.dp),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(3.dp, color)
    ) {
        Row(Modifier.padding(24.dp.orTight(12.dp)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Box(Modifier.size(16.dp).background(color, CircleShape))
            Spacer(Modifier.width(16.dp.orTight(8.dp)))
            WholeWordsText(text.uppercase(com.seniorenlauncher.util.Str.language()), 18f, color, Modifier.weight(1f, fill = false), FontWeight.Black, TextAlign.Center)
        }
    }
}

@Composable
fun DayPartCard(part: DayPartForecast) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(40.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            Modifier.padding(24.dp.orTight(12.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                WholeWordsText(part.label.uppercase(com.seniorenlauncher.util.Str.language()), 14f, MaterialTheme.colorScheme.primary, weight = FontWeight.Black)
                WholeWordsText(part.condition, if (isTight()) 18f else 22f, Color.White, weight = FontWeight.Black)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(getWeatherEmoji(part.icon), fontSize = if (isTight()) 24.sp else 44.sp)
                Spacer(Modifier.width(20.dp.orTight(4.dp)))
                Text("${part.temp}°", fontSize = if (isTight()) 22.sp else 32.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1)
            }
        }
    }
}

@Composable
fun LocationDialog(
    savedLocations: List<WeatherLocation>,
    onDismiss: () -> Unit,
    onSelect: (WeatherLocation) -> Unit,
    onSearch: (String) -> Unit,
    onDelete: (WeatherLocation) -> Unit
) {
    var query by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            Modifier.fillMaxWidth().fillMaxHeight(0.8f),
            shape = RoundedCornerShape(40.dp),
            color = Color(0xFF1E293B), // Slate 800
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(Modifier.padding(24.dp.orTight(12.dp))) {
                WholeWordsText(i18n(R.string.locatie_kiezen), if (isTight()) 22f else 28f, Color.White, weight = FontWeight.Black)
                Spacer(Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = query, 
                    onValueChange = { query = it }, 
                    modifier = Modifier.fillMaxWidth(), 
                    label = { FittedWord(i18n(R.string.zoek_stad), 16f, LocalContentColor.current, weight = FontWeight.Bold) },
                    shape = RoundedCornerShape(40.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                
                Button(
                    onClick = { onSearch(query); query = "" }, 
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 70.dp.orTight(56.dp)),
                    shape = RoundedCornerShape(40.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) { 
                    WholeWordsText(i18n(R.string.zoeken_toevoegen), 18f, weight = FontWeight.Black, textAlign = TextAlign.Center) 
                }
                
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(savedLocations) { loc: WeatherLocation ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSelect(loc) },
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.05f)
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationCity, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                WholeWordsText(loc.cityName, 20f, Color.White, Modifier.weight(1f), FontWeight.Black)
                                IconButton(onClick = { onDelete(loc) }) { 
                                    Icon(Icons.Default.Delete, null, tint = Color.White.copy(alpha = 0.3f)) 
                                }
                            }
                        }
                    }
                }
                
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(60.dp)) { 
                    Text(i18n(R.string.sluiten), color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

fun getWeatherEmoji(codeStr: String): String {
    val code = codeStr.toIntOrNull() ?: return "⛅"
    return when (code) {
        0 -> "☀️"; 1, 2, 3 -> "🌤️"; 45, 48 -> "🌫️"; 51, 53, 55 -> "🌦️"; 61, 63, 65 -> "🌧️"; 71, 73, 75 -> "❄️"; 80, 81, 82 -> "🌦️"; 95, 96, 99 -> "⛈️"; else -> "⛅"
    }
}
