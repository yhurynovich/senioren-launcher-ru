package com.seniorenlauncher.ui.screens
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.ui.components.FittedWord
import com.seniorenlauncher.ui.components.orTight
import com.seniorenlauncher.ui.components.isTight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import android.Manifest
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seniorenlauncher.data.model.Conversation
import com.seniorenlauncher.data.model.SmsMessage
import com.seniorenlauncher.data.telegram.TelegramClient
import com.seniorenlauncher.data.telegram.TgAuth
import com.seniorenlauncher.data.telegram.TgCallManager
import com.seniorenlauncher.ui.components.ScreenHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import com.seniorenlauncher.ui.components.tapGuard
import java.util.*

@Composable
fun MessagesScreen(
    onBack: () -> Unit,
    messagesVm: MessagesViewModel = viewModel(),
    initialAddress: String? = null
) {
    val isDefaultSms by messagesVm.isDefaultSmsApp.collectAsState()
    val context = LocalContext.current
    var textZoom by remember { mutableFloatStateOf(1f) }

    var hasSmsPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        hasSmsPermissions = results.values.all { it }
        if (hasSmsPermissions) messagesVm.loadConversations()
    }

    LaunchedEffect(Unit) {
        if (!hasSmsPermissions) {
            permissionLauncher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS, Manifest.permission.READ_CONTACTS))
        }
    }

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        messagesVm.checkDefaultSmsApp()
    }

    var activeView by remember { mutableStateOf(MessageView.Overview) }
    var selectedAddress by remember { mutableStateOf<String?>(null) }
    var selectedName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialAddress) {
        if (!initialAddress.isNullOrBlank()) {
            selectedAddress = initialAddress
            activeView = MessageView.Chat
        }
    }

    val backHandler = {
        when (activeView) {
            MessageView.Overview -> onBack()
            MessageView.Chat -> { activeView = MessageView.Overview; selectedAddress = null; messagesVm.clearActiveChat() }
            MessageView.NewMessage, MessageView.TelegramSetup -> activeView = MessageView.Overview
        }
    }

    Scaffold(
        // A chat has Call at the top, where the list has its first conversations.
        modifier = Modifier.tapGuard(key = activeView).fillMaxSize(),
        containerColor = Color(0xFF0F172A)
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp.orTight(12.dp))
        ) {
            val inner = activeView != MessageView.Overview
            // The phone's own Back does the same as the header's: chat -> list of conversations.
            BackHandler(enabled = inner) { backHandler() }
            ScreenHeader(
                title = when (activeView) {
                    MessageView.Overview -> i18n(R.string.berichten)
                    MessageView.Chat -> selectedName ?: selectedAddress ?: "Chat"
                    MessageView.NewMessage -> i18n(R.string.nieuw_2)
                    MessageView.TelegramSetup -> "Telegram"
                },
                onBack = backHandler,
                inner = inner,
                extraWidth = TEXT_ZOOM_WIDTH,
                extra = if (activeView != MessageView.Overview && activeView != MessageView.Chat) null else {{
                    TextZoomControl(
                        onSmaller = { if (textZoom > 0.8f) textZoom -= 0.1f },
                        onLarger = { if (textZoom < 1.8f) textZoom += 0.1f },
                        modifier = Modifier.width(TEXT_ZOOM_WIDTH)
                    )
                }}
            )

            // Telegram private chat (chat id == user id, > 0): big Call and video buttons on their own row
            // under the header (in the header row they squeezed the back button and hid the name).
            val tgUserId = selectedAddress?.let { TelegramClient.chatIdOf(it) }?.takeIf { it > 0 }
            if (activeView == MessageView.Chat && tgUserId != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Button(
                        onClick = { TgCallManager.start(context, tgUserId, selectedName ?: TelegramClient.displayName(tgUserId)) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38A169), contentColor = Color.White),
                        shape = RoundedCornerShape(40.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp.orTight(12.dp)),
                        modifier = Modifier.weight(1f).heightIn(min = 60.dp)
                    ) {
                        Icon(Icons.Default.Call, null, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(8.dp))
                        FittedWord(i18n(R.string.tgc_call), 20f, Color.White, Modifier.weight(1f, fill = false), FontWeight.Black)
                    }
                    Button(
                        onClick = { TgCallManager.start(context, tgUserId, selectedName ?: TelegramClient.displayName(tgUserId), video = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = Color.White),
                        shape = RoundedCornerShape(40.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp.orTight(12.dp)),
                        modifier = Modifier.heightIn(min = 60.dp)
                    ) {
                        Icon(Icons.Default.Videocam, i18n(R.string.tgc_video), modifier = Modifier.size(32.dp))
                    }
                }
            }

            if (!hasSmsPermissions) {
                PermissionRequestView { permissionLauncher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS, Manifest.permission.READ_CONTACTS)) }
            } else {
                if (!isDefaultSms) {
                    DefaultSmsBanner { messagesVm.createDefaultSmsIntent()?.let { roleLauncher.launch(it) } }
                }

                Box(Modifier.weight(1f)) {
                    AnimatedContent(targetState = activeView, label = "ViewTransition") { view ->
                        when (view) {
                            MessageView.Overview -> ConversationOverview(
                                messagesVm = messagesVm,
                                onConversationClick = { conv ->
                                    selectedAddress = conv.address
                                    selectedName = conv.contactName
                                    activeView = MessageView.Chat
                                },
                                onNewMessageClick = { activeView = MessageView.NewMessage },
                                onTelegramSetupClick = { activeView = MessageView.TelegramSetup },
                                zoom = textZoom
                            )
                            MessageView.Chat -> ChatScreen(address = selectedAddress ?: "", messagesVm = messagesVm, zoom = textZoom)
                            MessageView.NewMessage -> NewMessageScreen(
                                onContactSelected = { name, phone ->
                                    selectedAddress = phone
                                    selectedName = name
                                    activeView = MessageView.Chat
                                }
                            )
                            MessageView.TelegramSetup -> TelegramSetupScreen(onDone = { activeView = MessageView.Overview })
                        }
                    }
                }
            }
        }
    }
}

enum class MessageView { Overview, Chat, NewMessage, TelegramSetup }

internal val TEXT_ZOOM_WIDTH = 132.dp

/** A- / A+: makes the text of the conversations smaller or larger. */
@Composable
internal fun TextZoomControl(onSmaller: () -> Unit, onLarger: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0xFF1E293B),
        shape = RoundedCornerShape(40.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onSmaller, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Default.Remove, i18n(R.string.kleiner), tint = Color.White)
            }
            Text("A", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
            IconButton(onClick = onLarger, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Default.Add, i18n(R.string.groter), tint = Color.White)
            }
        }
    }
}

@Composable
fun ConversationOverview(messagesVm: MessagesViewModel, onConversationClick: (Conversation) -> Unit, onNewMessageClick: () -> Unit, onTelegramSetupClick: () -> Unit, zoom: Float) {
    val conversations by messagesVm.conversations.collectAsState()
    val tgAuth by TelegramClient.auth.collectAsState()
    val isLoading by messagesVm.isLoading.collectAsState()

    LaunchedEffect(Unit) { messagesVm.loadConversations() }

    Column(Modifier.fillMaxSize()) {
        val buttons: @Composable () -> Unit = { ConversationButtons(onNewMessageClick, onTelegramSetupClick, connectTelegram = TelegramClient.isConfigured && tgAuth !is TgAuth.Ready) }
        // Little room: they scroll away with the list.
        val tight = isTight()
        if (!tight) buttons()

        if (isLoading && conversations.isEmpty()) {
            if (tight) buttons()
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                if (tight) item { Column { buttons() } }
                items(conversations) { conv ->
                    ConversationItem(conv, onConversationClick, zoom)
                }
            }
        }
    }
}

@Composable
private fun ConversationButtons(onNewMessageClick: () -> Unit, onTelegramSetupClick: () -> Unit, connectTelegram: Boolean) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "scale"
    )
    Surface(
        onClick = onNewMessageClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp.orTight(4.dp))
            .heightIn(min = 80.dp.orTight(60.dp))
            .scale(scale),
        color = Color(0xFF2563EB),
        shape = RoundedCornerShape(40.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
        shadowElevation = 8.dp
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(Icons.Default.Edit, null, tint = Color.White, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            WholeWordsText(i18n(R.string.nieuw_bericht_schrijven), 20f, Color.White, Modifier.weight(1f, fill = false), FontWeight.Black, TextAlign.Center)
        }
    }

    if (connectTelegram) {
        Surface(
            onClick = onTelegramSetupClick,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).heightIn(min = 64.dp.orTight(56.dp)),
            color = Color(0xFF2AABEE),
            shape = RoundedCornerShape(40.dp)
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(Icons.Default.Send, null, tint = Color.White, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                WholeWordsText(i18n(R.string.tg_connect), 18f, Color.White, Modifier.weight(1f, fill = false), FontWeight.Black, TextAlign.Center)
            }
        }
    }
}

@Composable
fun ConversationItem(conv: Conversation, onClick: (Conversation) -> Unit, zoom: Float) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "scale"
    )

    Surface(
        onClick = { onClick(conv) },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(40.dp),
        color = if (conv.isRead) Color(0xFF1E293B) else Color(0xFF334155),
        border = BorderStroke(1.dp, if (conv.isRead) Color.White.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth().scale(scale)
    ) {
        val tight = isTight()
        Row(Modifier.padding(if (tight) 12.dp else 20.dp), verticalAlignment = Alignment.CenterVertically) {
            // Little room: the name matters more than its first letter.
            if (!tight) Box(
                Modifier
                    .size((64 * zoom).dp)
                    .background(Color(0xFF2563EB), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text((conv.contactName ?: conv.address).take(1).uppercase(), fontSize = (28 * zoom).sp, fontWeight = FontWeight.Black, color = Color.White)
            }
            if (!tight) Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        conv.contactName ?: conv.address,
                        fontSize = (22 * zoom).sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = if (tight) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!conv.isRead) {
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(12.dp).background(Color(0xFF10B981), CircleShape))
                    }
                    if (!tight && TelegramClient.isTelegramAddress(conv.address)) {
                        Spacer(Modifier.width(8.dp))
                        TelegramBadge(zoom)
                    }
                }
                if (tight) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ConversationTime(conv, zoom)
                    if (TelegramClient.isTelegramAddress(conv.address)) TelegramBadge(1f)
                }
                Text(conv.snippet, fontSize = (18 * zoom).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White.copy(alpha = 0.6f))
            }
            if (!tight) ConversationTime(conv, zoom)
        }
    }
}

@Composable
private fun ConversationTime(conv: Conversation, zoom: Float) =
    Text(formatTime(conv.date), fontSize = (14 * zoom).sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.6f), maxLines = 1)

@Composable
private fun TelegramBadge(zoom: Float) = Text(
    "Telegram", fontSize = (13 * zoom).sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1,
    modifier = Modifier.background(Color(0xFF2AABEE), RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 2.dp)
)

@Composable
fun ChatScreen(address: String, messagesVm: MessagesViewModel, zoom: Float) {
    val messages by messagesVm.messages.collectAsState()
    var newMessageBody by remember { mutableStateOf("") }
    val scrollState = rememberLazyListState()
    val context = LocalContext.current
    val appSettings by com.seniorenlauncher.LauncherApp.instance.settingsRepository.settingsFlow
        .collectAsState(initial = com.seniorenlauncher.data.model.AppSettings())
    val tgChatId = TelegramClient.chatIdOf(address)
    val canSendPhotos = tgChatId != null && appSettings.telegramPhotos
    var showPhotoChoice by remember { mutableStateOf(false) }
    var cameraFile by remember { mutableStateOf<java.io.File?>(null) }
    val scope = rememberCoroutineScope()

    // Copy a picked image into our cache (TDLib needs a file path), then send it.
    fun sendUri(uri: android.net.Uri) {
        val id = tgChatId ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val out = java.io.File(context.cacheDir, "tg_send_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input -> out.outputStream().use { input.copyTo(it) } }
                TelegramClient.sendPhoto(id, out.absolutePath)
            } catch (e: Exception) { android.util.Log.w("ChatScreen", "send photo", e) }
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { sendUri(it) } }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = cameraFile
        if (ok && f != null && tgChatId != null) TelegramClient.sendPhoto(tgChatId, f.absolutePath)
    }
    if (showPhotoChoice) {
        AlertDialog(
            onDismissRequest = { showPhotoChoice = false },
            containerColor = Color(0xFF1E293B),
            title = { Text(i18n(R.string.tg_send_photo), color = Color.White, fontWeight = FontWeight.Black, fontSize = 24.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button(
                        onClick = {
                            showPhotoChoice = false
                            // cache/camera/: the only cache folder the FileProvider shares besides updates/
                            val f = java.io.File(java.io.File(context.cacheDir, "camera").apply { mkdirs() }, "tg_camera_${System.currentTimeMillis()}.jpg")
                            cameraFile = f
                            cameraLauncher.launch(androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp), shape = RoundedCornerShape(40.dp)
                    ) {
                        Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(32.dp)); Spacer(Modifier.width(12.dp))
                        FittedWord(i18n(R.string.camera), 22f, LocalContentColor.current, Modifier.weight(1f, fill = false), FontWeight.Black)
                    }
                    Button(
                        onClick = {
                            showPhotoChoice = false
                            galleryLauncher.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp), shape = RoundedCornerShape(40.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(32.dp)); Spacer(Modifier.width(12.dp))
                        WholeWordsText(i18n(R.string.foto_albums), 22f, modifier = Modifier.weight(1f, fill = false), weight = FontWeight.Black)
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showPhotoChoice = false }) { Text(i18n(R.string.annuleren), color = Color.White, fontSize = 18.sp) } }
        )
    }

    LaunchedEffect(address) { messagesVm.loadChat(address) }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            state = scrollState,
            reverseLayout = true,
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { msg ->
                MessageBubble(message = msg, zoom = zoom)
            }
        }

        Surface(
            modifier = Modifier.padding(vertical = 16.dp.orTight(6.dp)),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            shape = RoundedCornerShape(40.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Row(Modifier.padding(8.dp.orTight(2.dp)), verticalAlignment = Alignment.CenterVertically) {
                if (canSendPhotos) {
                    IconButton(onClick = { showPhotoChoice = true }, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.AddAPhoto, i18n(R.string.tg_send_photo), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    }
                }
                TextField(
                    value = newMessageBody,
                    onValueChange = { newMessageBody = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { FittedWord(i18n(R.string.typ_een_bericht), 18 * zoom, LocalContentColor.current, weight = FontWeight.Bold) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
                val interactionSourceSend = remember { MutableInteractionSource() }
                val isPressedSend by interactionSourceSend.collectIsPressedAsState()
                val scaleSend by animateFloatAsState(
                    targetValue = if (isPressedSend) 0.88f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "scale"
                )
                Surface(
                    onClick = {
                        if (newMessageBody.isNotBlank()) {
                            messagesVm.sendMessage(address, newMessageBody)
                            newMessageBody = ""
                        }
                    },
                    interactionSource = interactionSourceSend,
                    modifier = Modifier.size(56.dp).scale(scaleSend),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Send, null, tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun MessageBubble(message: SmsMessage, zoom: Float) {
    val isSent = message.isSent
    val bubbleColor = if (isSent) Color(0xFF2563EB) else Color(0xFF1E293B)
    val textColor = Color.White
    val borderColor = if (isSent) Color.White.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f)

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = if (isSent) Alignment.End else Alignment.Start) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = 40.dp, topEnd = 40.dp,
                bottomStart = if (isSent) 40.dp else 8.dp,
                bottomEnd = if (isSent) 8.dp else 40.dp
            ),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column {
                var unreadable by remember(message.imagePath) { mutableStateOf(false) }
                if (!unreadable) ChatMedia(message, onUnreadable = { unreadable = true })
                val text = if (unreadable) (message.body + " " + i18n(R.string.tg_media)).trim() else message.body
                if (text.isNotBlank()) {
                    Text(
                        text = text,
                        modifier = Modifier.padding(18.dp.orTight(12.dp)),
                        fontSize = (20 * zoom).sp,
                        fontWeight = FontWeight.Black,
                        color = textColor,
                        lineHeight = (26 * zoom).sp
                    )
                }
            }
        }
        Text(
            text = formatTime(message.timestamp),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun NewMessageScreen(onContactSelected: (String, String) -> Unit) {
    val tgAuth by TelegramClient.auth.collectAsState()
    var tgChecking by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var frequent by remember { mutableStateOf(emptySet<String>()) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val list = mutableListOf<Pair<String, String>>()
            context.contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, null, null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")?.use { cursor ->
                val nIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val pIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nIdx) ?: i18n(R.string.onbekend)
                    val phone = cursor.getString(pIdx) ?: ""
                    list.add(name to phone)
                }
            }
            val unique = list.distinctBy { it.second.replace(" ", "") }
            // Count sent SMS per number so the most-written contacts float to the top
            val counts = mutableMapOf<String, Int>()
            fun key(n: String) = n.filter { it.isDigit() }.takeLast(9)
            try {
                context.contentResolver.query(android.provider.Telephony.Sms.Sent.CONTENT_URI, arrayOf(android.provider.Telephony.Sms.ADDRESS), null, null, null)?.use { c ->
                    while (c.moveToNext()) {
                        val k = key(c.getString(0) ?: "")
                        if (k.isNotEmpty()) counts[k] = (counts[k] ?: 0) + 1
                    }
                }
            } catch (e: Exception) { }
            frequent = unique.filter { (counts[key(it.second)] ?: 0) > 0 }
                .sortedByDescending { counts[key(it.second)] ?: 0 }
                .take(5).map { it.second }.toSet()
            contacts = unique.sortedWith(compareByDescending<Pair<String, String>> { counts[key(it.second)] ?: 0 }.thenBy { it.first.lowercase() })
        }
    }

    Column(Modifier.fillMaxSize()) {
        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { FittedWord(i18n(R.string.zoek_contact), 16f, LocalContentColor.current, weight = FontWeight.Black) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary) },
            shape = RoundedCornerShape(40.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(contacts.filter { it.first.contains(searchQuery, true) || it.second.contains(searchQuery) }) { contact ->
                val interactionSourceItem = remember { MutableInteractionSource() }
                val isPressedItem by interactionSourceItem.collectIsPressedAsState()
                val scaleItem by animateFloatAsState(
                    targetValue = if (isPressedItem) 0.96f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "scale"
                )
                Surface(
                    onClick = { onContactSelected(contact.first, contact.second) },
                    interactionSource = interactionSourceItem,
                    shape = RoundedCornerShape(40.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                    modifier = Modifier.fillMaxWidth().scale(scaleItem)
                ) {
                    Row(Modifier.padding(16.dp.orTight(10.dp)), verticalAlignment = Alignment.CenterVertically) {
                        if (!isTight()) Box(Modifier.size(56.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                            Text(contact.first.take(1).uppercase(), fontWeight = FontWeight.Black, fontSize = 24.sp)
                        }
                        if (!isTight()) Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            WholeWordsText(contact.first, 20f, weight = FontWeight.Black)
                            FittedWord(contact.second, 16f, MaterialTheme.colorScheme.onSurfaceVariant, weight = FontWeight.Normal)
                        }
                        if (contact.second in frequent) {
                            Icon(Icons.Default.Star, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(32.dp))
                        }
                        if (tgAuth is TgAuth.Ready) {
                            Spacer(Modifier.width(8.dp))
                            FilledIconButton(
                                onClick = {
                                    if (tgChecking) return@FilledIconButton
                                    tgChecking = true
                                    TelegramClient.findChatByPhone(contact.second) { id ->
                                        tgChecking = false
                                        if (id != null) onContactSelected(contact.first, TelegramClient.addressOf(id))
                                        else android.widget.Toast.makeText(context, i18n(R.string.tg_no_account), android.widget.Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.size(56.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFF2AABEE))
                            ) { Icon(Icons.Default.Send, "Telegram", tint = Color.White) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionRequestView(onGrant: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp.orTight(8.dp))) {
            Icon(Icons.Default.Lock, null, modifier = Modifier.size(80.dp.orTight(40.dp)), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(24.dp.orTight(8.dp)))
            WholeWordsText(i18n(R.string.berichten_beveiligd), 24f, weight = FontWeight.Black, textAlign = TextAlign.Center)
            Text(i18n(R.string.geef_toestemming_om_uw_berichten), textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 16.dp), fontWeight = FontWeight.Bold)
            Button(onClick = onGrant, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp.orTight(64.dp)), shape = RoundedCornerShape(40.dp)) {
                WholeWordsText(i18n(R.string.toestemming_geven), 20f, weight = FontWeight.Black, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun DefaultSmsBanner(onSet: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f), 
        shape = RoundedCornerShape(40.dp), 
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp.orTight(4.dp))
    ) {
        // Little room: the whole card is the button.
        if (isTight()) WholeWordsText(
            i18n(R.string.stel_in_als_standaard_sms), 15f, LocalContentColor.current,
            Modifier.fillMaxWidth().clickable(onClick = onSet).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp), FontWeight.Black, TextAlign.Center
        ) else Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            WholeWordsText(i18n(R.string.stel_in_als_standaard_sms), if (isTight()) 15f else 18f, weight = FontWeight.Black, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp.orTight(4.dp)))
            Button(onClick = onSet, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), modifier = Modifier.heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp)) {
                WholeWordsText(i18n(R.string.fix_nu), 16f, weight = FontWeight.Black, textAlign = TextAlign.Center)
            }
        }
    }
}

fun formatTime(timestamp: Long): String = com.seniorenlauncher.util.Clock.format(timestamp)
