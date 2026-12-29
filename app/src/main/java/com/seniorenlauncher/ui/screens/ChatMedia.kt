package com.seniorenlauncher.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.seniorenlauncher.R
import com.seniorenlauncher.data.model.SmsMessage
import com.seniorenlauncher.data.telegram.TelegramClient
import com.seniorenlauncher.data.telegram.VideoLoad
import com.seniorenlauncher.util.i18n
import java.io.File
import kotlinx.coroutines.flow.Flow

private val MAX_HEIGHT = 380.dp
/** The bubble's corners are very round: with this margin they don't cut off the corners of the picture. */
private val MARGIN = 12.dp

/**
 * The picture or video in a chat bubble, whole and in its own shape. A tap opens it full screen; a video
 * plays there. [onUnreadable]: the file is not a picture after all.
 */
@Composable
fun ChatMedia(message: SmsMessage, onUnreadable: () -> Unit, loadVideo: (Int) -> Flow<VideoLoad> = TelegramClient::videoFile) {
    val video = message.videoFileId
    var open by remember(message.id) { mutableStateOf(false) }
    var broken by remember(message.imagePath) { mutableStateOf(false) }
    // Width divided by height, known once the picture is read.
    var shape by remember(message.imagePath) { mutableStateOf<Float?>(null) }
    val path = message.imagePath?.takeIf { !broken }
    if (path == null && video == null && !message.imageLoading) return

    BoxWithConstraints(Modifier.padding(MARGIN)) {
        val ratio = shape ?: (4f / 3f)
        val width = minOf(maxWidth, MAX_HEIGHT * ratio)
        Box(
            Modifier.width(width).height(width / ratio).clip(RoundedCornerShape(MARGIN))
                .then(if (path != null || video != null) Modifier.clickable { open = true } else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (path != null) {
                coil.compose.AsyncImage(
                    model = File(path), contentDescription = i18n(R.string.tg_photo_caption_none),
                    contentScale = ContentScale.Fit,
                    onSuccess = { r ->
                        val s = r.painter.intrinsicSize
                        if (s.isSpecified && s.width > 0 && s.height > 0) shape = s.width / s.height
                    },
                    onError = { broken = true; if (video == null) onUnreadable() },
                    modifier = Modifier.fillMaxSize()
                )
            } else Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                if (video == null) Icon(Icons.Default.Image, i18n(R.string.tg_photo_caption_none), tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(64.dp))
            }
            if (video != null) PlaySign(80)
        }
    }
    if (open) {
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            if (video != null) VideoScreen(remember(video) { loadVideo(video) }) { open = false }
            else if (path != null) Box(Modifier.fillMaxSize().background(Color.Black).clickable { open = false }, contentAlignment = Alignment.Center) {
                coil.compose.AsyncImage(model = File(path), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun PlaySign(size: Int) = Box(
    Modifier.size(size.dp).background(Color(0xFF2563EB), CircleShape), contentAlignment = Alignment.Center
) { Icon(Icons.Default.PlayArrow, i18n(R.string.tg_play_video), tint = Color.White, modifier = Modifier.size((size * 0.7f).dp)) }

/** Full screen: downloads the video, plays it once with sound; a tap pauses it, at the end a tap plays it again. */
@Composable
private fun VideoScreen(load: Flow<VideoLoad>, onClose: () -> Unit) {
    val state by load.collectAsState(VideoLoad.Loading(0))
    var failed by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val s = state
        when {
            failed || s is VideoLoad.Failed -> Text(
                i18n(R.string.tg_video_failed), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp)
            )
            s is VideoLoad.Loading -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(Modifier.size(80.dp), color = Color.White, strokeWidth = 8.dp)
                Spacer(Modifier.height(24.dp))
                Text(i18n(R.string.tg_video_loading, s.percent), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            s is VideoLoad.Ready -> VideoPlayer(s.path) { failed = true }
        }
        Button(
            onClick = onClose,
            modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp).heightIn(min = 72.dp),
            shape = RoundedCornerShape(36.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B), contentColor = Color.White)
        ) {
            Icon(Icons.Default.Close, null, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(12.dp))
            Text(i18n(R.string.sluiten), fontSize = 24.sp, fontWeight = FontWeight.Black)
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayer(path: String, onError: () -> Unit) {
    val context = LocalContext.current
    var playing by remember { mutableStateOf(true) }
    val player = remember(path) {
        ExoPlayer.Builder(context)
            // Takes the sound over from the radio, and pauses for a call.
            .setAudioAttributes(AudioAttributes.Builder().setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).setUsage(C.USAGE_MEDIA).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(File(path))))
                prepare()
                playWhenReady = true
            }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                playing = p.playWhenReady && p.playbackState != Player.STATE_ENDED
            }
            override fun onPlayerError(error: PlaybackException) {
                android.util.Log.w("ChatMedia", "video: ${error.errorCodeName}")
                onError()
            }
        }
        player.addListener(listener)
        onDispose { player.release() }
    }
    // Home button or screen off: no sound from a video nobody sees.
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, player) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) player.pause() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    Box(
        Modifier.fillMaxSize().clickable {
            when {
                playing -> player.pause()
                player.playbackState == Player.STATE_ENDED -> { player.seekTo(0); player.play() }
                else -> player.play()
            }
        },
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { PlayerView(it).apply { useController = false; this.player = player; keepScreenOn = true } },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize()
        )
        if (!playing) PlaySign(120)
    }
}
