package com.example.apps.media

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.apps.system.formatBytes
import com.example.core.model.BharatAppId
import com.example.core.model.WindowLaunchPayload
import com.example.ui.desktop.OsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun ImageViewerApp(
    osViewModel: OsViewModel,
    payload: WindowLaunchPayload?
) {
    val context = LocalContext.current
    var model by remember { mutableStateOf<Any?>(payload?.filePath?.let { File(it) } ?: payload?.contentUri?.let { Uri.parse(it) }) }
    var title by remember { mutableStateOf(payload?.titleOverride ?: "No Image Selected") }
    var scale by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            model = uri
            title = uri.lastPathSegment ?: "Picked Image"
            scale = 1f
            rotation = 0f
            osViewModel.recordRecentFile(uri.toString(), title, BharatAppId.IMAGE_VIEWER, "image")
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pick Photo")
            }
            Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            IconButton(onClick = { rotation = (rotation + 90f) % 360f }) {
                Icon(Icons.Rounded.RotateRight, "Rotate 90°")
            }
            TextButton(onClick = { scale = 1f; rotation = 0f }) { Text("Reset") }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF060913))
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.5f, 5f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            rotationZ = rotation
                        )
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Image, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(48.dp))
                    Text("Pick a photo with Android Photo Picker or open an image from File Explorer.", color = Color(0xFF94A3B8), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Zoom ${(scale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(80.dp))
            Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.5f..4f, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun MediaPlayerApp(
    osViewModel: OsViewModel,
    payload: WindowLaunchPayload?
) {
    val context = LocalContext.current
    var mediaUri by remember { mutableStateOf<Uri?>(payload?.filePath?.let { Uri.fromFile(File(it)) } ?: payload?.contentUri?.let { Uri.parse(it) }) }
    var mediaTitle by remember { mutableStateOf(payload?.titleOverride ?: "No media loaded") }
    var isVideo by remember {
        mutableStateOf(
            (payload?.titleOverride ?: "").lowercase().let {
                it.endsWith(".mp4") || it.endsWith(".mkv") || it.endsWith(".webm")
            }
        )
    }

    var audioPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }

    fun loadAudio(uri: Uri) {
        runCatching {
            audioPlayer?.release()
            val mp = MediaPlayer().apply {
                setDataSource(context, uri)
                prepare()
                start()
            }
            audioPlayer = mp
            durationMs = mp.duration.coerceAtLeast(1)
            isPlaying = true
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            mediaTitle = uri.lastPathSegment ?: "Media File"
            isVideo = mime.startsWith("video/") || mediaTitle.endsWith(".mp4", true)
            mediaUri = uri
            osViewModel.recordRecentFile(uri.toString(), mediaTitle, BharatAppId.MEDIA_PLAYER, mime)
            if (!isVideo) loadAudio(uri)
        }
    }

    LaunchedEffect(payload) {
        val u = mediaUri
        if (u != null && !isVideo) loadAudio(u)
    }

    LaunchedEffect(isPlaying, audioPlayer) {
        while (isPlaying && audioPlayer != null) {
            delay(350L)
            val mp = audioPlayer ?: break
            runCatching {
                positionMs = mp.currentPosition
                if (!mp.isPlaying) isPlaying = false
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                audioPlayer?.stop()
                audioPlayer?.release()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { mediaPicker.launch(arrayOf("audio/*", "video/*")) }) {
                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Audio/Video")
            }
            Text(mediaTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF070B16)),
            contentAlignment = Alignment.Center
        ) {
            val u = mediaUri
            when {
                u != null && isVideo -> {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val ctrl = MediaController(ctx)
                                ctrl.setAnchorView(this)
                                setMediaController(ctrl)
                                setVideoURI(u)
                                start()
                            }
                        }
                    )
                }
                u != null && !isVideo -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Rounded.AudioFile, null, tint = Color(0xFFE11D48), modifier = Modifier.size(56.dp))
                        Text(mediaTitle, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Slider(
                            value = positionMs.toFloat(),
                            onValueChange = { pos ->
                                positionMs = pos.toInt()
                                audioPlayer?.seekTo(positionMs)
                            },
                            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(formatTime(positionMs), color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelSmall)
                            Button(onClick = {
                                audioPlayer?.let { mp ->
                                    if (mp.isPlaying) {
                                        mp.pause()
                                        isPlaying = false
                                    } else {
                                        mp.start()
                                        isPlaying = true
                                    }
                                }
                            }) {
                                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                                Text(if (isPlaying) "Pause" else "Play")
                            }
                            Text(formatTime(durationMs), color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                else -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.VideoFile, null, tint = Color(0xFFE11D48), modifier = Modifier.size(48.dp))
                        Text("Android Native MediaPlayer & VideoView", color = Color.White)
                        Text("Select an audio or video file to play.", color = Color(0xFF94A3B8), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)
}

@Composable
fun DownloadManagerApp(osViewModel: OsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val downloads by osViewModel.downloads.collectAsStateWithLifecycle()
    var urlInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = { Text("https://example.com/file.pdf") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (urlInput.isNotBlank()) {
                        osViewModel.startRealDownload(urlInput)
                        urlInput = ""
                    }
                }
            ) {
                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Download")
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Downloads (${downloads.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            TextButton(onClick = { scope.launch { osViewModel.repository.clearFinishedDownloads() } }) {
                Text("Clear Completed")
            }
        }

        if (downloads.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No downloads yet. Downloads from Bharat Browser appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(downloads, key = { it.id }) { dl ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dl.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${dl.status} • ${formatBytes(dl.downloadedBytes)}" + if (dl.totalBytes > 0) " / ${formatBytes(dl.totalBytes)}" else "", style = MaterialTheme.typography.labelSmall)
                                }
                                if (dl.status == "DOWNLOADING") {
                                    IconButton(onClick = { osViewModel.cancelDownload(dl) }) {
                                        Icon(Icons.Rounded.Close, "Cancel")
                                    }
                                } else {
                                    if (dl.status == "COMPLETED") {
                                        OutlinedButton(onClick = { osViewModel.openFileInAppropriateApp(File(dl.localPath)) }) {
                                            Text("Open")
                                        }
                                        IconButton(onClick = {
                                            val f = File(dl.localPath)
                                            if (f.exists()) {
                                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = dl.mimeType
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(share, "Share Download"))
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Share, "Share")
                                        }
                                    }
                                    IconButton(onClick = {
                                        File(dl.localPath).delete()
                                        scope.launch { osViewModel.repository.deleteDownload(dl.id) }
                                    }) {
                                        Icon(Icons.Rounded.Delete, "Delete", tint = Color(0xFFEF4444))
                                    }
                                }
                            }
                            if (dl.status == "DOWNLOADING" && dl.totalBytes > 0) {
                                LinearProgressIndicator(
                                    progress = { (dl.downloadedBytes.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
