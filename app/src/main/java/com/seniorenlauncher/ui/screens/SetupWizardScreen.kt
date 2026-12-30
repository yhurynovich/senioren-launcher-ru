package com.seniorenlauncher.ui.screens
import com.seniorenlauncher.util.i18n

import android.content.Context
import android.os.Build
import android.provider.ContactsContract
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.data.model.*
import com.seniorenlauncher.ui.screens.setup.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.seniorenlauncher.ui.components.tapGuard
import com.seniorenlauncher.R

/** Height the wizard screens were designed for; shorter screens get everything scaled down to fit. */
private const val WIZARD_DESIGN_HEIGHT_DP = 800f

@Composable
fun SetupWizardScreen(
    onFinished: () -> Unit,
    settingsVm: SettingsViewModel
) {
    WizardFrame { SetupWizardContent(onFinished, settingsVm) }
}

/**
 * Fits every wizard screen on any phone:
 * - keeps clear of the navigation bar, camera cutout and keyboard (the app draws edge-to-edge, and
 *   without this the bottom button sat under the 3-button navigation bar);
 * - scales all sizes (dp and sp) with the available height, so small screens, a large "Display size"
 *   or a large system font don't push the button off screen. Never scales up;
 * - in the colours of the theme: with the Light theme (setting up again) the text was dark on dark blue.
 */
@Composable
private fun WizardFrame(content: @Composable () -> Unit) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val d = androidx.compose.ui.platform.LocalDensity.current
        val font = d.fontScale.coerceAtMost(1.15f)
        // Big system fonts take extra height too: count them in.
        val needed = WIZARD_DESIGN_HEIGHT_DP * (0.6f + 0.4f * font)
        val scale = (maxHeight.value / needed).coerceIn(0.6f, 1f)
        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density * scale, font),
            LocalContentColor provides MaterialTheme.colorScheme.onBackground
        ) {
            Box(Modifier.fillMaxSize()) { content() }
        }
    }
}

/** The caregiver steps end with handing the phone over to the senior. */
private const val CAREGIVER_LAST_STEP = 8

/**
 * The senior step before [step], or null when Back leaves the senior steps (to the handover, or to the role
 * choice when the senior started without a caregiver: [seniorDirect]). Steps 2 and 3 are only in the direct flow.
 */
internal fun seniorStepBefore(step: Int, seniorDirect: Boolean): Int? = when (step) {
    1 -> null
    2 -> 1
    3 -> 2
    5 -> if (seniorDirect) 3 else 1
    else -> step - 1
}

@Composable
private fun SetupWizardContent(
    onFinished: () -> Unit,
    settingsVm: SettingsViewModel
) {
    val settings by settingsVm.settings.collectAsState()
    
    // Saveable: Android may stop the app while the helper is in Android's own settings (Xiaomi does so readily);
    // the wizard then goes on where it was.
    var flow by rememberSaveable { mutableStateOf(WizardSetupFlow.NONE) }
    var caregiverStep by rememberSaveable { mutableIntStateOf(1) }
    var seniorStep by rememberSaveable { mutableIntStateOf(1) }
    // True when the user chose "I am the user" without a caregiver first: then the permission
    // and default-app steps must be part of the senior flow, because nobody else has done them.
    var seniorDirect by rememberSaveable { mutableStateOf(false) }

    val ctx = LocalContext.current
    if (!settings.privacyAccepted && !com.seniorenlauncher.util.LocaleHelper.isChosen(ctx)) {
        LanguageSelectionScreen(onSelected = { code ->
            com.seniorenlauncher.util.LocaleHelper.save(ctx, code)
            com.seniorenlauncher.util.Str.refresh(ctx)
            settingsVm.updateLanguage(code)
            (ctx as? android.app.Activity)?.recreate()
        })
        return
    }

    if (!settings.privacyAccepted) {
        // Right after the choice of a language: that tap must not agree to anything.
        Box(Modifier.fillMaxSize().tapGuard()) { PrivacyConsentScreen(onAccepted = { settingsVm.acceptPrivacy() }) }
        return
    }

    // Back goes one step back. (Once the launcher is the Home app, Back would otherwise do nothing here.)
    BackHandler(enabled = flow != WizardSetupFlow.NONE) {
        when (flow) {
            WizardSetupFlow.CAREGIVER -> if (caregiverStep > 1) caregiverStep-- else flow = WizardSetupFlow.NONE
            WizardSetupFlow.SENIOR -> {
                val before = seniorStepBefore(seniorStep, seniorDirect)
                when {
                    before != null -> seniorStep = before
                    seniorDirect -> flow = WizardSetupFlow.NONE
                    else -> { flow = WizardSetupFlow.CAREGIVER; caregiverStep = CAREGIVER_LAST_STEP }
                }
            }
            WizardSetupFlow.NONE -> {}
        }
    }

    // Pressing Next twice must not skip a step unseen.
    Box(Modifier.fillMaxSize().tapGuard(key = Triple(flow, caregiverStep, seniorStep))) {
        when (flow) {
            WizardSetupFlow.NONE -> {
                FlowSelectionScreen(onFlowSelected = {
                    seniorDirect = (it == WizardSetupFlow.SENIOR)
                    seniorStep = 1
                    flow = it
                })
            }
            WizardSetupFlow.CAREGIVER -> {
                when (caregiverStep) {
                    1 -> PermissionsSetupScreen(onNext = { caregiverStep = 2 }, isSenior = false)
                    2 -> SystemPermissionsSetupScreen(onNext = { caregiverStep = 3 }, isSenior = false)
                    3 -> TidySetupScreen(onNext = { caregiverStep = 4 }, settingsVm = settingsVm)
                    4 -> DefaultAppsSetupScreen(onNext = { caregiverStep = 5 }, isSenior = false)
                    5 -> SosSetupScreen(onNext = { caregiverStep = 6 }, settingsVm = settingsVm)
                    6 -> FallDetectionSetupScreen(onNext = { caregiverStep = 7 }, settingsVm = settingsVm)
                    7 -> SecuritySetupScreen(onNext = { caregiverStep = 8 }, settingsVm = settingsVm)
                    CAREGIVER_LAST_STEP -> HandoverScreen(onNext = {
                        flow = WizardSetupFlow.SENIOR
                        seniorStep = 1
                    })
                    else -> {}
                }
            }
            WizardSetupFlow.SENIOR -> {
                val contactDao = remember { LauncherApp.instance.database.contactDao() }
                val sosCount by contactDao.getSosContacts().collectAsState(initial = emptyList())

                when (seniorStep) {
                    1 -> SeniorWelcomeStep(onNext = { seniorStep = if (seniorDirect) 2 else 5 })
                    2 -> PermissionsSetupScreen(onNext = { seniorStep = 3 }, isSenior = true)
                    3 -> DefaultAppsSetupScreen(onNext = { seniorStep = 5 }, isSenior = true)
                    5 -> SeniorReadingStep(onNext = { seniorStep = 6 }, settingsVm = settingsVm)
                    6 -> SeniorColorsStep(onNext = { seniorStep = 7 }, settingsVm = settingsVm)
                    7 -> {
                        if (sosCount.isNotEmpty()) {
                            LaunchedEffect(Unit) {
                                settingsVm.completeSetup()
                                onFinished()
                            }
                        } else {
                            SeniorEmergencyStep(onNext = { 
                                settingsVm.completeSetup()
                                onFinished()
                            })
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}

@Composable
fun LanguageSelectionScreen(onSelected: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))
        Icon(Icons.Default.Language, null, modifier = Modifier.size(72.dp), tint = Color(0xFF3B82F6))
        Spacer(Modifier.height(16.dp))
        Text(
            "Language / Langue / Язык / Taal",
            fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        com.seniorenlauncher.util.LocaleHelper.supportedPhoneFirst().forEach { (code, name) ->
            Button(
                onClick = { onSelected(code) },
                modifier = Modifier.fillMaxWidth().height(76.dp).padding(vertical = 4.dp),
                shape = RoundedCornerShape(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
            ) {
                Text(name, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun PrivacyConsentScreen(onAccepted: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)) // Slate 900
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(40.dp))
        
        Icon(
            Icons.Default.PrivacyTip,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = Color(0xFF3B82F6)
        )
        
        Spacer(Modifier.height(32.dp))
        
        Text(
            text = i18n(R.string.privacy_title).uppercase(),
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            color = Color.White,
            lineHeight = 40.sp
        )
        
        Spacer(Modifier.height(32.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), // Slate 800
            shape = RoundedCornerShape(40.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(Modifier.padding(24.dp)) {
                PrivacyPoint(
                    icon = Icons.Default.Lock,
                    title = i18n(R.string.privacy_promise_title),
                    description = i18n(R.string.privacy_promise_desc)
                )
                
                Spacer(Modifier.height(20.dp))
                
                PrivacyPoint(
                    icon = Icons.Default.Gavel,
                    title = i18n(R.string.privacy_processing_title),
                    description = i18n(R.string.privacy_processing_desc)
                )
                
                Spacer(Modifier.height(20.dp))
                
                PrivacyPoint(
                    icon = Icons.Default.Info,
                    title = i18n(R.string.privacy_rights_title),
                    description = i18n(R.string.privacy_rights_desc)
                )
            }
        }
        
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(32.dp))
        
        Text(
            text = i18n(R.string.door_op_de_knop_hieronder),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            color = Color(0xFFCBD5E1),
            modifier = Modifier.padding(horizontal = 16.dp),
            fontWeight = FontWeight.Medium
        )
        
        Spacer(Modifier.height(24.dp))
        
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f)
        )

        Button(
            onClick = onAccepted,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
                .scale(scale),
            shape = RoundedCornerShape(40.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6))
        ) {
            Text(i18n(R.string.privacy_accept).uppercase(), fontSize = 24.sp, fontWeight = FontWeight.Black)
        }
        
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun FlowSelectionScreen(onFlowSelected: (WizardSetupFlow) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)) // Slate 900
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = i18n(R.string.welkom_nwie_stelt_deze_telefoon),
            fontSize = 32.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            color = Color.White,
            modifier = Modifier.padding(bottom = 32.dp)
        )
        
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), // Slate 800
            shape = RoundedCornerShape(40.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    i18n(R.string.de_setup_bestaat_uit_twee),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = Color.White
                )
                // People read "caregiver" as "the caregiver's app": both buttons set up this same launcher.
                Text(
                    i18n(R.string.setup_same_app_note),
                    modifier = Modifier.padding(top = 12.dp),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    color = Color(0xFF60A5FA)
                )
            }
        }

        SetupOptionCard(
            title = i18n(R.string.ik_ben_de_mantelzorger),
            description = i18n(R.string.ik_stel_dit_toestel_technisch),
            icon = Icons.Default.VolunteerActivism,
            color = Color(0xFF3B82F6),
            onClick = { onFlowSelected(WizardSetupFlow.CAREGIVER) }
        )

        Spacer(Modifier.height(24.dp))

        SetupOptionCard(
            title = i18n(R.string.ik_ben_de_gebruiker),
            description = i18n(R.string.ik_ga_deze_telefoon_direct),
            icon = Icons.Default.Person,
            color = Color(0xFF10B981),
            onClick = { onFlowSelected(WizardSetupFlow.SENIOR) }
        )
    }
}

@Composable
fun ContactPickerDialog(onDismiss: () -> Unit, onContactSelected: (String, String) -> Unit) {
    val context = LocalContext.current
    var contacts by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val list = mutableListOf<Pair<String, String>>()
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            )
            cursor?.use {
                val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (it.moveToNext()) {
                    val name = it.getString(nameIdx)
                    val num = it.getString(numIdx)
                    if (name != null && num != null) list.add(name to num)
                }
            }
            contacts = list.distinctBy { it.second.replace(" ", "") }
            isLoading = false
        }
    }

    val filteredContacts = remember(searchQuery, contacts) {
        if (searchQuery.isBlank()) contacts
        else contacts.filter { it.first.contains(searchQuery, ignoreCase = true) || it.second.contains(searchQuery) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            Modifier.fillMaxWidth().fillMaxHeight(0.9f),
            shape = RoundedCornerShape(40.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(i18n(R.string.kies_een_contact), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                
                Spacer(Modifier.height(20.dp))
                
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(i18n(R.string.zoek_op_naam_of_nummer), fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8)) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFF94A3B8)) },
                    shape = RoundedCornerShape(20.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White.copy(alpha = 0.3f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                        focusedContainerColor = Color.Black.copy(alpha = 0.2f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.2f)
                    )
                )

                Spacer(Modifier.height(20.dp))

                if (isLoading) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFF3B82F6))
                    }
                } else {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredContacts) { contact ->
                            val interactionSource = remember { MutableInteractionSource() }
                            val pressed by interactionSource.collectIsPressedAsState()
                            val scale by animateFloatAsState(
                                targetValue = if (pressed) 0.98f else 1f,
                                animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f)
                            )

                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .scale(scale)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(interactionSource = interactionSource, indication = null) { 
                                        onContactSelected(contact.first, contact.second) 
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(56.dp).background(Color(0xFF3B82F6).copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(contact.first.take(1).uppercase(), fontWeight = FontWeight.Black, fontSize = 24.sp, color = Color(0xFF3B82F6))
                                }
                                Spacer(Modifier.width(16.dp))
                                Column {
                                    Text(contact.first, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
                                    Text(contact.second, fontSize = 16.sp, color = Color(0xFFCBD5E1), fontWeight = FontWeight.Bold)
                                }
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                        }
                    }
                }
                
                Spacer(Modifier.height(16.dp))
                
                val backInteractionSource = remember { MutableInteractionSource() }
                val backPressed by backInteractionSource.collectIsPressedAsState()
                val backScale by animateFloatAsState(
                    targetValue = if (backPressed) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f)
                )

                OutlinedButton(
                    onClick = onDismiss, 
                    interactionSource = backInteractionSource,
                    modifier = Modifier.fillMaxWidth().height(80.dp).scale(backScale),
                    shape = RoundedCornerShape(40.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text(i18n(R.string.annuleren), fontWeight = FontWeight.Black, fontSize = 18.sp)
                }
            }
        }
    }
}
