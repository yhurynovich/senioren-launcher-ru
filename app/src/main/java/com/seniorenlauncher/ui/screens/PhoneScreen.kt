package com.seniorenlauncher.ui.screens
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.ui.components.FittedWord
import com.seniorenlauncher.ui.components.orTight
import com.seniorenlauncher.ui.components.isTight
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.PhoneNumberFormattingTextWatcher
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.text.Selection
import android.text.SpannableStringBuilder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.data.model.QuickContact
import com.seniorenlauncher.ui.components.ScreenHeader
import com.seniorenlauncher.util.DialLookup
import com.seniorenlauncher.util.PhoneMatch
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.seniorenlauncher.ui.components.tapGuard
import java.util.*

/** [onlyHere]: not in the phone's address book, only in the launcher's own contacts. */
data class DeviceContact(val name: String, val number: String, val photoUri: String? = null, val isMe: Boolean = false, val onlyHere: Boolean = false)

/**
 * The phone's address book and the launcher's [own] contacts (also those a caregiver added from a distance), each number
 * once. The own name and photo win: that is what the caregiver chose for this phone.
 */
fun withOwnContacts(device: List<DeviceContact>, own: List<QuickContact>): List<DeviceContact> {
    val byKey = own.filter { callKey(it.phoneNumber).isNotEmpty() }.associateBy { callKey(it.phoneNumber) }
    val known = device.map { callKey(it.number) }.toSet()
    return device.map { d -> byKey[callKey(d.number)]?.takeIf { !d.isMe }?.let { d.copy(name = it.name, photoUri = it.photoUri ?: d.photoUri) } ?: d } +
        byKey.filterKeys { it !in known }.values.map { DeviceContact(it.name, it.phoneNumber, it.photoUri, onlyHere = true) }
}

@Composable
fun PhoneScreen(onNavigate: (String) -> Unit, onBack: () -> Unit, settingsVm: SettingsViewModel = viewModel()) {
    val localContext = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by settingsVm.settings.collectAsState()
    
    val telecomManager = localContext.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
    var isDefaultDialer by remember { 
        mutableStateOf(telecomManager.defaultDialerPackage == localContext.packageName) 
    }

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefaultDialer = telecomManager.defaultDialerPackage == localContext.packageName
    }

    val requiredPermissions = arrayOf(
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.WRITE_CALL_LOG
    )

    var permissionsGranted by remember {
        mutableStateOf(
            requiredPermissions.all { 
                ContextCompat.checkSelfPermission(localContext, it) == PackageManager.PERMISSION_GRANTED 
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        permissionsGranted = results.values.all { it }
    }

    val dao = remember { LauncherApp.instance.database.contactDao() }
    val favorieten by dao.getAll().collectAsState(initial = emptyList())
    
    var allContacts by remember { mutableStateOf(emptyList<DeviceContact>()) }
    // Calls per number (key: last 9 digits), for the "Most used" sort
    var callCounts by remember { mutableStateOf(emptyMap<String, Int>()) }
    
    LaunchedEffect(settings.userPhoneNumber, permissionsGranted) {
        if (permissionsGranted) {
            val deviceContacts = withContext(Dispatchers.IO) { fetchAllDeviceContacts(localContext) }
            callCounts = withContext(Dispatchers.IO) { fetchCallCounts(localContext) }
            val myNumber = settings.userPhoneNumber ?: tryGetMyNumber(localContext)
            
            allContacts = if (myNumber != null) {
                val me = DeviceContact(i18n(R.string.ik_mijn_nummer), myNumber, isMe = true)
                listOf(me) + deviceContacts.filter { !isNumberMatch(it.number, myNumber) }
            } else {
                deviceContacts
            }
        }
    }

    var phoneNumber by remember { mutableStateOf("") }
    // "Most used" is the first tab and the default
    var activeTab by rememberSaveable { mutableStateOf(PhoneTab.MostUsed) }
    
    // Whose number is being typed; made in the background, because reading some hundred numbers takes a moment.
    val lookup by produceState<DialLookup?>(null, favorieten, allContacts) {
        value = withContext(Dispatchers.Default) {
            DialLookup(favorieten.map { it.name to it.phoneNumber } + allContacts.map { it.name to it.number }, PhoneMatch.countryIso(localContext))
        }
    }

    val people = remember(allContacts, favorieten) { withOwnContacts(allContacts, favorieten) }

    // Recents: a tap on a person opens them; Back then goes to the list, not Home.
    var openedPerson by rememberSaveable { mutableStateOf<String?>(null) }
    val inPerson = activeTab == PhoneTab.Recents && openedPerson != null
    val closePerson = { openedPerson = null }
    androidx.activity.compose.BackHandler(enabled = inPerson, onBack = closePerson)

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
            ScreenHeader(
                title = when(activeTab) {
                    PhoneTab.MostUsed -> i18n(R.string.sort_most_used)
                    PhoneTab.Dialer -> i18n(R.string.telefoon_2)
                    PhoneTab.Recents -> i18n(R.string.recent)
                    PhoneTab.Contacts -> i18n(R.string.contacten)
                },
                onBack = if (inPerson) closePerson else onBack,
                inner = inPerson
            )
            
            // The keypad needs all the height of a small screen; the other tabs still show this.
            if (!isDefaultDialer && !(isTight() && activeTab == PhoneTab.Dialer && permissionsGranted)) {
                DefaultDialerBanner {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val roleManager = localContext.getSystemService(RoleManager::class.java)
                        val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                        roleLauncher.launch(intent)
                    }
                }
            }

            // Android 17 Glass Tab Switcher
            Surface(
                color = Color(0xFF1E293B).copy(alpha = 0.5f),
                shape = RoundedCornerShape(40.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp.orTight(4.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(40.dp))
            ) {
                Row(
                    modifier = Modifier.padding(8.dp.orTight(4.dp)),
                    horizontalArrangement = Arrangement.spacedBy(8.dp.orTight(2.dp))
                ) {
                    PhoneTabButton(
                        icon = Icons.Default.Star,
                        label = i18n(R.string.sort_most_used),
                        isSelected = activeTab == PhoneTab.MostUsed,
                        modifier = Modifier.weight(if (activeTab == PhoneTab.MostUsed) 2f else 1f),
                        onClick = { activeTab = PhoneTab.MostUsed }
                    )
                    PhoneTabButton(
                        icon = Icons.Default.Dialpad,
                        label = i18n(R.string.toetsen),
                        isSelected = activeTab == PhoneTab.Dialer,
                        modifier = Modifier.weight(if (activeTab == PhoneTab.Dialer) 2f else 1f),
                        onClick = { activeTab = PhoneTab.Dialer }
                    )
                    PhoneTabButton(
                        icon = Icons.Default.History,
                        label = i18n(R.string.recent_2),
                        isSelected = activeTab == PhoneTab.Recents,
                        modifier = Modifier.weight(if (activeTab == PhoneTab.Recents) 2f else 1f),
                        onClick = { activeTab = PhoneTab.Recents; openedPerson = null }
                    )
                    PhoneTabButton(
                        icon = Icons.Default.Person,
                        label = i18n(R.string.lijst),
                        isSelected = activeTab == PhoneTab.Contacts,
                        modifier = Modifier.weight(if (activeTab == PhoneTab.Contacts) 2f else 1f),
                        onClick = { activeTab = PhoneTab.Contacts }
                    )
                }
            }

            if (!permissionsGranted) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Button(
                        onClick = { permissionLauncher.launch(requiredPermissions) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .heightIn(min = 72.dp),
                        shape = RoundedCornerShape(32.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        WholeWordsText(i18n(R.string.toestemming_geven), 22f, weight = FontWeight.Black, textAlign = TextAlign.Center)
                    }
                }
            } else {
                Box(Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            fadeIn() togetherWith fadeOut()
                        },
                        label = "TabContent"
                    ) { tab ->
                        when (tab) {
                            PhoneTab.Dialer -> DialerContent(
                                phoneNumber = phoneNumber,
                                match = remember(lookup, phoneNumber) { lookup?.find(phoneNumber) },
                                onNumberChange = { phoneNumber = it },
                                onCall = { makeDirectCall(localContext, phoneNumber) },
                                onSendMessage = { 
                                    val trimmed = phoneNumber.trim()
                                    if (trimmed.isNotEmpty()) {
                                        onNavigate("sms_detail/${Uri.encode(trimmed)}")
                                    } else {
                                        onNavigate("sms")
                                    }
                                }
                            )
                            PhoneTab.Recents -> RecentsList(
                                contacts = people,
                                opened = openedPerson,
                                onOpen = { openedPerson = it },
                                onCall = { number -> makeDirectCall(localContext, number) }
                            )
                            PhoneTab.MostUsed, PhoneTab.Contacts -> AllContactsList(
                                favorieten = favorieten,
                                initialContacts = people,
                                myNumber = settings.userPhoneNumber,
                                callCounts = callCounts,
                                sort = if (tab == PhoneTab.MostUsed) ContactSort.MostUsed else ContactSort.Alphabetical,
                                onToggleFavorite = { contact ->
                                    scope.launch {
                                        val existing = favorieten.find { isNumberMatch(it.phoneNumber, contact.number) }
                                        if (existing != null) {
                                            dao.delete(existing)
                                        } else {
                                            dao.insert(QuickContact(name = contact.name, phoneNumber = contact.number, photoUri = contact.photoUri))
                                        }
                                    }
                                },
                                onContactSelected = { selectedNumber ->
                                    phoneNumber = selectedNumber
                                    activeTab = PhoneTab.Dialer
                                },
                                onSetMyNumber = { settingsVm.setUserPhoneNumber(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class PhoneTab { MostUsed, Dialer, Recents, Contacts }

enum class ContactSort { MostUsed, Alphabetical }

@Composable
fun PhoneTabButton(icon: ImageVector, label: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.height(56.dp).scale(scale),
        color = containerColor,
        shape = RoundedCornerShape(40.dp)
    ) {
        BoxWithConstraints(contentAlignment = Alignment.Center) {
            // The name of the open tab is also in the header: without room for it the icon is enough.
            val withLabel = isSelected && maxWidth >= 100.dp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = if (withLabel) 12.dp else 2.dp)
            ) {
                Icon(icon, label, modifier = Modifier.size(24.dp), tint = contentColor)
                if (withLabel) {
                    Spacer(Modifier.width(8.dp))
                    WholeWordsText(label, 14f, contentColor, Modifier.weight(1f, fill = false), FontWeight.Black, TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

@Composable
fun DialerContent(
    phoneNumber: String,
    /** Whose number it is, or will be: that name can be tapped. */
    match: DialLookup.Match?,
    onNumberChange: (String) -> Unit,
    onCall: () -> Unit,
    onSendMessage: () -> Unit
) {
    val context = LocalContext.current
    var showEmergencyConfirm by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    // The local emergency number (911 in North America, 112 elsewhere).
    val emergency = remember { emergencyNumber(context) }
    // The app's own language has no country, so without a SIM or network take the phone's region.
    val country = remember { PhoneMatch.countryIso(context).ifBlank { Resources.getSystem().configuration.locales[0].country } }

    // Size the keys from the space we really have, so the call row always fits on screen
    // (the whole UI scales with the text-size setting). Keys never grow past 85dp.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    // On a small phone everything gets lower before a key gets smaller than a finger.
    val low = maxHeight < 560.dp
    val keyGap = if (low) 4.dp else 12.dp
    val margin = if (low) 4.dp else 16.dp
    val displayH = if (low) 56.dp else 90.dp
    val displayPad = if (low) 4.dp else 12.dp
    val nameH = if (low) 24.dp else 44.dp
    val fixedH = displayH + displayPad * 2 + nameH + margin * 2
    val byHeight = (maxHeight - fixedH - keyGap * 3) / 5.3f   // 4 key rows + call row (1.3 key)
    val byWidth = (maxWidth - keyGap * 4) / 3
    // Lower than wide when there is little height: all keys and the call button stay in sight.
    val keyWidth = minOf(85.dp, byWidth).coerceAtLeast(48.dp)
    val keySize = minOf(85.dp, byHeight, byWidth).coerceAtLeast(36.dp)
    val callSize = minOf(110.dp, keySize * 1.3f)
    val sideSize = minOf(80.dp, keySize)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Display with "Glass-Cut" look
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = displayPad)
                .height(displayH),
            shape = RoundedCornerShape(40.dp),
            color = Color(0xFF1E293B).copy(alpha = 0.5f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = if (low) 4.dp else 12.dp)) {
                // Same width as the delete button on the right, so the number stays centred.
                val suggestion = match?.takeIf { !it.whole }
                if (!low && suggestion == null) Spacer(Modifier.width(56.dp))
                if (suggestion != null) Column(
                    Modifier.weight(1f).fillMaxHeight().padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF15803D))
                        .clickable(role = Role.Button) { vibrate(context); onNumberChange(suggestion.number) }.padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    WholeWordsText(remember(phoneNumber, country) { formatPhoneNumberDisplay(phoneNumber, country) } + "…",
                        if (low) 14f else 20f, Color.White, weight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                    WholeWordsText(suggestion.name, if (low) 18f else 26f, Color.White, weight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 1)
                } else BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val shown = remember(phoneNumber, country) { formatPhoneNumberDisplay(phoneNumber, country) }
                    // Bold digits are about 0.62 em wide: pick the largest size that fits on one line.
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val fit = with(density) { (maxWidth / (shown.length.coerceAtLeast(1) * 0.62f)).toSp() }
                    val size = if (fit.value < 42f) fit else 42.sp
                    Text(
                        text = shown,
                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr), // also in Arabic
                        fontSize = size,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    if (phoneNumber.isNotEmpty()) {
                        IconButton(onClick = { onNumberChange(phoneNumber.dropLast(1)) }, modifier = Modifier.size(56.dp)) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        Box(Modifier.fillMaxWidth().height(nameH), contentAlignment = Alignment.TopCenter) {
            // Fits its height too: with large text the letters grow more than the space
            WholeWordsText(
                when {
                    match != null -> if (match.whole) match.name else i18n(R.string.dial_fill_in)
                    phoneNumber.isEmpty() -> i18n(R.string.toets_een_nummer)
                    else -> i18n(R.string.onbekend_2)
                },
                if (low) 16f else 20f, MaterialTheme.colorScheme.primary, weight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 1
            )
        }

        // Keypad with 3D Depth
        val keys = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("*", "0", "#")
        )

        Column(verticalArrangement = Arrangement.spacedBy(keyGap)) {
            keys.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { key ->
                        DialerButton(
                            text = key,
                            width = keyWidth,
                            height = keySize,
                            onClick = { if (phoneNumber.length < 15) onNumberChange(phoneNumber + key) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(margin))

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // SMS Orb
            val interactionSourceSms = remember { MutableInteractionSource() }
            val isPressedSms by interactionSourceSms.collectIsPressedAsState()
            val scaleSms by animateFloatAsState(
                targetValue = if (isPressedSms) 0.88f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "scale"
            )
            Surface(
                onClick = onSendMessage,
                interactionSource = interactionSourceSms,
                modifier = Modifier.size(sideSize).scale(scaleSms),
                shape = CircleShape,
                color = Color(0xFF2563EB), // Blue
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                shadowElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.Message, null, modifier = Modifier.size(sideSize * 0.45f), tint = Color.White)
                }
            }

            // Call Orb (Large)
            val interactionSourceCall = remember { MutableInteractionSource() }
            val isPressedCall by interactionSourceCall.collectIsPressedAsState()
            val scaleCall by animateFloatAsState(
                targetValue = if (isPressedCall) 0.88f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "scale"
            )
            Surface(
                onClick = onCall,
                interactionSource = interactionSourceCall,
                modifier = Modifier.size(callSize).scale(scaleCall),
                shape = CircleShape,
                color = Color(0xFF10B981), // Emerald
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                shadowElevation = 12.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Call, null, modifier = Modifier.size(callSize * 0.47f), tint = Color.White)
                }
            }

            // 112 Orb
            val interactionSource112 = remember { MutableInteractionSource() }
            val isPressed112 by interactionSource112.collectIsPressedAsState()
            val scale112 by animateFloatAsState(
                targetValue = if (isPressed112) 0.88f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "scale"
            )
            Surface(
                onClick = { showEmergencyConfirm = true },
                interactionSource = interactionSource112,
                modifier = Modifier.size(sideSize).scale(scale112),
                shape = CircleShape,
                color = Color(0xFFEF4444), // Red
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                shadowElevation = 8.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.LocalHospital, null, modifier = Modifier.size(sideSize * 0.32f), tint = Color.White)
                    Text(emergency, fontWeight = FontWeight.Black, fontSize = (sideSize.value * 0.25f).sp, color = Color.White, lineHeight = (sideSize.value * 0.28f).sp)
                }
            }
        }
        
        Spacer(Modifier.height(margin))
    }
    }

    if (showEmergencyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmergencyConfirm = false },
            modifier = Modifier.tapGuard(),
            containerColor = Color(0xFF1E293B),
            title = { Text(i18n(R.string.noodnummer_bellen), color = Color.White, fontWeight = FontWeight.Black) },
            text = { Text(i18n(R.string.weet_u_zeker_dat_u_2, emergency), fontSize = 20.sp, color = Color.White.copy(alpha = 0.8f)) },
            confirmButton = {
                Button(
                    onClick = {
                        showEmergencyConfirm = false
                        makeDirectCall(context, emergency, allowTelegram = false)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                    modifier = Modifier.height(64.dp).fillMaxWidth(0.6f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(i18n(R.string.ja_bel_nu), fontWeight = FontWeight.Black, fontSize = 20.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyConfirm = false }) {
                    Text(i18n(R.string.annuleren), fontSize = 18.sp, color = Color.White)
                }
            }
        )
    }
}

@Composable
fun DialerButton(text: String, width: androidx.compose.ui.unit.Dp = 85.dp, height: androidx.compose.ui.unit.Dp = 85.dp, onClick: () -> Unit) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    Surface(
        onClick = { 
            vibrate(context)
            onClick() 
        },
        interactionSource = interactionSource,
        modifier = Modifier
            .size(width, height)
            .scale(scale),
        shape = RoundedCornerShape(40.dp),
        color = Color(0xFF1E293B).copy(alpha = 0.5f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text, 
                fontSize = minOf(36f, height.value * 0.6f).sp,
                lineHeight = minOf(40f, height.value * 0.7f).sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun AllContactsList(
    favorieten: List<QuickContact>,
    initialContacts: List<DeviceContact>,
    myNumber: String?,
    callCounts: Map<String, Int> = emptyMap(),
    sort: ContactSort = ContactSort.MostUsed,
    onToggleFavorite: (DeviceContact) -> Unit,
    onContactSelected: (String) -> Unit,
    onSetMyNumber: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val context = LocalContext.current
    // Nobody called yet: the launcher's own contacts first, in the order the caregiver gave them.
    val places = remember(favorieten) { favorieten.withIndex().associate { (i, c) -> callKey(c.phoneNumber) to i } }

    val filteredContacts = initialContacts.filter { 
        it.name.contains(searchQuery, ignoreCase = true) || isNumberMatch(it.number, searchQuery)
    }.let { list ->
        // "Me" always stays on top; the list arrives sorted A–Z from the contacts provider.
        when (sort) {
            ContactSort.Alphabetical -> list.sortedWith(compareByDescending<DeviceContact> { it.isMe }.thenBy { it.name.lowercase() })
            ContactSort.MostUsed -> list.sortedWith(
                compareByDescending<DeviceContact> { it.isMe }
                    .thenByDescending { callCounts[callKey(it.number)] ?: 0 }
                    .thenBy { places[callKey(it.number)] ?: Int.MAX_VALUE }
                    .thenBy { it.name.lowercase() }
            )
        }
    }

    Column(Modifier.fillMaxSize()) {
        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp.orTight(8.dp)),
            placeholder = { FittedWord(i18n(R.string.zoek_op_naam_of_nummer), 16f, Color.White.copy(alpha = 0.6f), weight = FontWeight.Bold) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary) },
            shape = RoundedCornerShape(40.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF1E293B).copy(alpha = 0.5f),
                unfocusedContainerColor = Color(0xFF1E293B).copy(alpha = 0.3f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            singleLine = true
        )

        Button(
            onClick = {
                val intent = Intent(Intent.ACTION_INSERT).apply {
                    type = ContactsContract.Contacts.CONTENT_TYPE
                }
                context.startActivity(intent)
            },
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp.orTight(8.dp)).heightIn(min = 60.dp.orTight(56.dp)),
            shape = RoundedCornerShape(40.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            WholeWordsText(i18n(R.string.nieuw_contact_toevoegen), 18f, modifier = Modifier.weight(1f, fill = false), weight = FontWeight.Black, textAlign = TextAlign.Center)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(filteredContacts) { contact ->
                val own = favorieten.firstOrNull { isNumberMatch(it.phoneNumber, contact.number) }
                // Taking the star away removes the launcher's contact. One tap must not remove somebody who gets the SOS,
                // or who is only in the launcher: that is done under Settings or from a distance.
                val fixed = own?.isSosContact == true || contact.onlyHere
                ContactListItem(
                    contact = contact,
                    isFavorite = own != null,
                    onToggleFavorite = if (fixed) null else { { onToggleFavorite(contact) } },
                    onClick = { onContactSelected(contact.number) }
                )
            }
        }
    }
}

@Composable
fun ContactListItem(contact: DeviceContact, isFavorite: Boolean, onToggleFavorite: (() -> Unit)?, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(40.dp),
        color = if (contact.isMe) Color(0xFF60A5FA).copy(alpha = 0.2f) else Color(0xFF1E293B).copy(alpha = 0.5f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier.fillMaxWidth().scale(scale)
    ) {
        val tight = isTight()
        val face = if (tight) 44.dp else 60.dp
        Row(Modifier.padding(if (tight) 10.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (contact.photoUri != null) {
                AsyncImage(
                    model = contact.photoUri,
                    contentDescription = null,
                    modifier = Modifier.size(face).clip(CircleShape).border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    Modifier.size(face).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(contact.name.take(1).uppercase(), color = Color.White, fontSize = if (tight) 22.sp else 28.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.width(if (tight) 8.dp else 20.dp))
            Column(Modifier.weight(1f)) {
                WholeWordsText(contact.name, if (tight) 20f else 22f, MaterialTheme.colorScheme.onSurface, weight = FontWeight.Black)
                FittedWord(contact.number, 16f, MaterialTheme.colorScheme.onSurfaceVariant, weight = FontWeight.Normal)
            }
            IconButton(onClick = { onToggleFavorite?.invoke() }, enabled = onToggleFavorite != null, modifier = Modifier.size(width = if (tight) 44.dp else 56.dp, height = 56.dp)) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = null,
                    tint = if (isFavorite) Color(0xFFFFB100) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

/** The number while it is being typed, grouped as in [iso] (the phone's country): "(202) 555-0143" in North America. */
fun formatPhoneNumberDisplay(number: String, iso: String): String {
    val text = SpannableStringBuilder(number.replace(Regex("[^0-9+]"), ""))
    Selection.setSelection(text, text.length)
    PhoneNumberFormattingTextWatcher(iso).afterTextChanged(text)
    return text.toString()
}

fun normalizeNumber(number: String): String = number.replace(Regex("[^0-9]"), "")

fun isNumberMatch(num1: String, num2: String): Boolean {
    val n1 = normalizeNumber(num1)
    val n2 = normalizeNumber(num2)
    if (n1.isEmpty() || n2.isEmpty()) return false
    if (n1 == n2) return true
    if (n1.length >= 9 && n2.length >= 9) return n1.takeLast(9) == n2.takeLast(9)
    return n1.contains(n2) || n2.contains(n1)
}

private fun tryGetMyNumber(context: Context): String? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sm = context.getSystemService(SubscriptionManager::class.java)
            sm.activeSubscriptionInfoList?.firstOrNull()?.let { sm.getPhoneNumber(it.subscriptionId) }
        } else {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            tm.line1Number
        }
    } catch (e: Exception) { null }
}

/** Key used to match numbers between the call log and contacts: the last 9 digits. */
fun callKey(number: String): String = normalizeNumber(number).takeLast(9)

/** Number of calls per number (outgoing, and incoming that were answered) over the recent call log. */
fun fetchCallCounts(context: Context): Map<String, Int> {
    val counts = mutableMapOf<String, Int>()
    try {
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.TYPE),
            "${CallLog.Calls.TYPE} IN (${CallLog.Calls.OUTGOING_TYPE}, ${CallLog.Calls.INCOMING_TYPE})",
            null, CallLog.Calls.DATE + " DESC"
        )?.use {
            var n = 0
            while (it.moveToNext() && n++ < 1000) {
                val num = it.getString(0) ?: continue
                if (num.startsWith("tg:")) continue
                val key = callKey(num)
                if (key.isNotEmpty()) counts[key] = (counts[key] ?: 0) + 1
            }
        }
    } catch (e: Exception) { }
    return counts
}

fun fetchAllDeviceContacts(context: Context): List<DeviceContact> {
    val contacts = mutableListOf<DeviceContact>()
    val cursor = context.contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, null, null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")
    cursor?.use {
        val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
        val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
        val photoIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
        while (it.moveToNext()) {
            val name = it.getString(nameIdx) ?: i18n(R.string.onbekend)
            val number = it.getString(numIdx) ?: ""
            val photo = if (photoIdx != -1) it.getString(photoIdx) else null
            if (number.isNotEmpty()) contacts.add(DeviceContact(name, number, photo))
        }
    }
    return contacts.distinctBy { normalizeNumber(it.number) }
}

fun makeDirectCall(context: Context, number: String, allowTelegram: Boolean = true) {
    if (number.isEmpty()) return
    // Telegram first when there is no SIM or the settings ask for it (in-app call, then the official
    // Telegram app); otherwise a normal call. Emergency/short numbers always use the phone network.
    if (allowTelegram) {
        com.seniorenlauncher.util.TelegramCalls.placeCall(context, number) { placePhoneCall(context, number) }
        return
    }
    placePhoneCall(context, number)
}

private fun placePhoneCall(context: Context, number: String) {
    // Emergency call: the call-back must ring even if the phone was on silent.
    val digits = number.filter { it.isDigit() }
    if (digits in setOf("112", "911", "999", "000", "110", "101", "102", "103", "15", "17", "18", "155", "190", "193", "197", "08", "100", // then Colombia, Chile, Argentina, Spain
            "123", "131", "132", "133", "107", "061", "091") ||
        digits == emergencyNumber(context)
    ) com.seniorenlauncher.util.EmergencyAudio.enable(context)
    val uri = Uri.parse("tel:${Uri.encode(number)}")
    try {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                telecomManager.placeCall(uri, null)
            } else {
                context.startActivity(Intent(Intent.ACTION_CALL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        } else {
            context.startActivity(Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    } catch (e: Exception) {
        context.startActivity(Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

fun vibrate(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        vibrator.vibrate(50)
    }
}

@Composable
fun DefaultDialerBanner(onRequest: () -> Unit) {
    Surface(
        color = Color(0xFFEF4444).copy(alpha = 0.2f),
        shape = RoundedCornerShape(40.dp),
        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
        // Little room: the whole card is the button.
        if (isTight()) WholeWordsText(
            i18n(R.string.stel_in_als_standaard_beller), 15f, Color.White,
            Modifier.fillMaxWidth().clickable(onClick = onRequest).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp), FontWeight.Black, TextAlign.Center
        ) else Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, null, tint = Color(0xFFEF4444))
            Spacer(Modifier.width(16.dp))
            WholeWordsText(i18n(R.string.stel_in_als_standaard_beller), 15f, Color.White, Modifier.weight(1f), FontWeight.Black)
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onRequest, shape = RoundedCornerShape(20.dp), modifier = Modifier.widthIn(max = 120.dp).heightIn(min = 56.dp),
                contentPadding = PaddingValues(horizontal = 16.dp.orTight(10.dp), vertical = 4.dp)
            ) { FittedWord(i18n(R.string.fix), 16f, LocalContentColor.current, weight = FontWeight.Black) }
        }
    }
}
