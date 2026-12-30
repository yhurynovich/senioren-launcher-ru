package com.seniorenlauncher.ui.screens
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import android.Manifest
import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.seniorenlauncher.ui.components.ScreenHeader
import kotlinx.coroutines.launch
import com.seniorenlauncher.ui.components.tapGuard
import java.io.File

data class PhotoItem(val uri: Uri, val id: Long, val folderName: String)

data class FolderItem(val name: String, val firstPhotoUri: Uri, val photoCount: Int)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotosScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var allPhotos by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
    var folders by remember { mutableStateOf<List<FolderItem>>(emptyList()) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var initialPageIndex by remember { mutableStateOf<Int?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    
    val displayedPhotos = remember(allPhotos, selectedFolder) {
        if (selectedFolder == null) emptyList()
        else allPhotos.filter { it.folderName == selectedFolder }
    }

    // --- Deleting a photo -------------------------------------------------------------------------
    // The app may only read photos, so a plain delete() was refused ("Cannot delete photo").
    // Android 11+: the system asks "Allow … to delete this photo?" (createDeleteRequest).
    // Android 10:  the first delete throws RecoverableSecurityException; the system asks, then we delete again.
    // Android 8-9: the WRITE_EXTERNAL_STORAGE permission is asked once, then delete() works.
    var pendingDelete by remember { mutableStateOf<PhotoItem?>(null) }

    fun removeFromList(photo: PhotoItem) {
        allPhotos = allPhotos.filter { it.id != photo.id }
        folders = allPhotos.groupBy { it.folderName }.map { (name, photos) ->
            FolderItem(name, photos.first().uri, photos.size)
        }.sortedBy { it.name }
        Toast.makeText(context, i18n(R.string.foto_verwijderd), Toast.LENGTH_SHORT).show()
        if (allPhotos.none { it.folderName == selectedFolder }) { initialPageIndex = null; selectedFolder = null }
    }

    fun deleteFailed() = Toast.makeText(context, i18n(R.string.kan_foto_niet_verwijderen), Toast.LENGTH_SHORT).show()

    fun deletePlain(photo: PhotoItem) {
        try {
            if (context.contentResolver.delete(photo.uri, null, null) > 0) removeFromList(photo) else deleteFailed()
        } catch (e: Exception) { deleteFailed() }
    }

    val systemDeleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val photo = pendingDelete
        pendingDelete = null
        if (photo == null || result.resultCode != android.app.Activity.RESULT_OK) return@rememberLauncherForActivityResult
        // Android 10: permission granted for this photo, now really delete it. Android 11+: already deleted.
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) deletePlain(photo) else removeFromList(photo)
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val photo = pendingDelete
        pendingDelete = null
        if (granted && photo != null) deletePlain(photo) else deleteFailed()
    }

    fun deletePhoto(photo: PhotoItem) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> try {
                pendingDelete = photo
                val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(photo.uri))
                systemDeleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            } catch (e: Exception) { pendingDelete = null; deleteFailed() }

            Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> try {
                if (context.contentResolver.delete(photo.uri, null, null) > 0) removeFromList(photo) else deleteFailed()
            } catch (e: RecoverableSecurityException) {
                pendingDelete = photo
                systemDeleteLauncher.launch(IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build())
            } catch (e: Exception) { deleteFailed() }

            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED -> {
                pendingDelete = photo
                writePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }

            else -> deletePlain(photo)
        }
    }

    LaunchedEffect(Unit) {
        val fetched = fetchPhotos(context)
        allPhotos = fetched
        folders = fetched.groupBy { it.folderName }.map { (name, photos) ->
            FolderItem(name, photos.first().uri, photos.size)
        }.sortedBy { it.name }
        isLoading = false
    }

    val level = selectedFolder to (initialPageIndex != null)
    Column(Modifier.tapGuard(key = level).fillMaxSize().background(Color(0xFF0F172A)).padding(horizontal = 12.dp, vertical = 8.dp)) {
        val title = when {
            initialPageIndex != null -> i18n(R.string.foto_bekijken)
            selectedFolder != null -> selectedFolder!!
            else -> i18n(R.string.foto_albums)
        }
        
        // One level up: photo -> folder -> albums. The same for the header's Back and the phone's own Back.
        val inner = initialPageIndex != null || selectedFolder != null
        val goBack = {
            when {
                initialPageIndex != null -> initialPageIndex = null
                selectedFolder != null -> selectedFolder = null
                else -> onBack()
            }
        }
        BackHandler(enabled = inner) { goBack() }
        ScreenHeader(title = title, onBack = goBack, inner = inner)

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (allPhotos.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(i18n(R.string.geen_foto_s_gevonden), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        } else if (initialPageIndex != null) {
            PhotoPagerView(
                photos = displayedPhotos,
                initialIndex = initialPageIndex!!,
                onDelete = { photoToDelete -> deletePhoto(photoToDelete) }
            )
        } else if (selectedFolder == null) {
            // Folder Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(folders) { folder ->
                    FolderCard(folder) { selectedFolder = folder.name }
                }
            }
        } else {
            // Photos Grid in Folder
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(displayedPhotos) { index, photo ->
                    Card(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { initialPageIndex = index },
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        AsyncImage(
                            model = photo.uri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FolderCard(folder: FolderItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.9f)
            .clickable { onClick() }
            .shadow(8.dp, RoundedCornerShape(40.dp)),
        shape = RoundedCornerShape(40.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.5f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Column {
            Box(Modifier.weight(1f)) {
                AsyncImage(
                    model = folder.firstPhotoUri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        "${folder.photoCount}",
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Text(
                text = folder.name.uppercase(),
                modifier = Modifier.padding(12.dp),
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoPagerView(
    photos: List<PhotoItem>,
    initialIndex: Int,
    onDelete: (PhotoItem) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { photos.size })
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            AsyncImage(
                model = photos[page].uri,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }

        // Top toolbar
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent)))
                .padding(16.dp)
        ) {
            // Back is in the screen header above.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircleIconButton(Icons.Default.Share, i18n(R.string.delen)) {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/*"
                            putExtra(Intent.EXTRA_STREAM, photos[pagerState.currentPage].uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, i18n(R.string.foto_delen)))
                    }
                    CircleIconButton(Icons.Default.Delete, i18n(R.string.verwijderen), Color.Red) {
                        showDeleteConfirm = true
                    }
                }
            }
        }

        // Navigation helpers
        if (pagerState.currentPage > 0) {
            Box(Modifier.align(Alignment.CenterStart).padding(8.dp)) {
                CircleIconButton(Icons.Default.ChevronLeft, i18n(R.string.vorige), size = 64.dp) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                }
            }
        }

        if (pagerState.currentPage < photos.size - 1) {
            Box(Modifier.align(Alignment.CenterEnd).padding(8.dp)) {
                CircleIconButton(Icons.Default.ChevronRight, i18n(R.string.volgende), size = 64.dp) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            }
        }

        // Page indicator
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .clip(RoundedCornerShape(20.dp)),
            color = Color.Black.copy(alpha = 0.6f)
        ) {
            Text(
                "${pagerState.currentPage + 1} / ${photos.size}",
                color = Color.White,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            modifier = Modifier.tapGuard(),
            title = { Text(i18n(R.string.verwijderen_2), fontSize = 24.sp, fontWeight = FontWeight.Bold) },
            text = { Text(i18n(R.string.wilt_u_deze_foto_uit), fontSize = 18.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(photos[pagerState.currentPage])
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                    modifier = Modifier.height(60.dp)
                ) {
                    Text(i18n(R.string.ja_verwijder), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(i18n(R.string.annuleren), fontSize = 18.sp)
                }
            }
        )
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = Color.Black,
    size: androidx.compose.ui.unit.Dp = 56.dp,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable { onClick() }
            .shadow(2.dp, CircleShape),
        color = Color.White.copy(alpha = 0.9f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription, modifier = Modifier.size(size * 0.6f), tint = tint)
        }
    }
}

fun fetchPhotos(context: Context): List<PhotoItem> {
    val photoList = mutableListOf<PhotoItem>()
    val projection = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.BUCKET_DISPLAY_NAME
    )
    val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

    try {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val bucketColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            
            while (cursor.moveToNext() && photoList.size < 1000) {
                val id = cursor.getLong(idColumn)
                val folderName = cursor.getString(bucketColumn) ?: i18n(R.string.onbekend)
                val contentUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                photoList.add(PhotoItem(contentUri, id, folderName))
            }
        }
    } catch (e: Exception) {}
    return photoList
}
