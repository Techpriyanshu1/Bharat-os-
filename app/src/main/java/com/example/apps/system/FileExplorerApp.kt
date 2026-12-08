package com.example.apps.system

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.BharatAppId
import com.example.core.model.WindowLaunchPayload
import com.example.ui.desktop.OsViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class FileSortMode(val label: String) {
    NAME("Name"),
    SIZE("Size"),
    DATE("Modified"),
    EXT("Extension")
}

private data class ClipboardFileOp(
    val sourceFile: File,
    val isMove: Boolean
)

private data class SafEntry(
    val uri: Uri,
    val docId: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val mimeType: String
)

@Composable
fun FileExplorerApp(osViewModel: OsViewModel) {
    val context = LocalContext.current
    val homeRoot = remember { File(context.filesDir, "BharatHome").apply { mkdirs() } }
    val downloadsRoot = remember { File(homeRoot, "Downloads").apply { mkdirs() } }

    var currentDir by remember { mutableStateOf(homeRoot) }
    var safTreeUri by remember { mutableStateOf<Uri?>(null) }
    val safStack = remember { mutableStateListOf<String>() }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(FileSortMode.NAME) }
    var showSortMenu by remember { mutableStateOf(false) }

    var clipboardOp by remember { mutableStateOf<ClipboardFileOp?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var deleteTarget by remember { mutableStateOf<File?>(null) }
    var detailsTarget by remember { mutableStateOf<File?>(null) }

    val safFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            safTreeUri = uri
            safStack.clear()
            DocumentsContract.getTreeDocumentId(uri)?.let { safStack.add(it) }
        }
    }

    val safFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val name = uri.lastPathSegment ?: "document"
            val targetApp = when {
                mime.startsWith("image/") -> BharatAppId.IMAGE_VIEWER
                mime.startsWith("audio/") || mime.startsWith("video/") -> BharatAppId.MEDIA_PLAYER
                mime == "application/pdf" || name.endsWith(".pdf", true) -> BharatAppId.PDF_VIEWER
                name.endsWith(".exe", true) -> BharatAppId.EXE_COMPATIBILITY
                else -> BharatAppId.TEXT_EDITOR
            }
            osViewModel.recordRecentFile(uri.toString(), name, targetApp, mime)
            osViewModel.openApp(
                targetApp,
                WindowLaunchPayload(contentUri = uri.toString(), titleOverride = name),
                forceNewInstance = true
            )
        }
    }

    val localFiles = remember(currentDir, refreshTrigger, searchQuery, sortMode) {
        val raw = currentDir.listFiles()?.toList().orEmpty().filter {
            searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
        }
        val sorted = when (sortMode) {
            FileSortMode.NAME -> raw.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
            FileSortMode.SIZE -> raw.sortedWith(compareBy<File> { !it.isDirectory }.thenByDescending { it.length() })
            FileSortMode.DATE -> raw.sortedWith(compareBy<File> { !it.isDirectory }.thenByDescending { it.lastModified() })
            FileSortMode.EXT -> raw.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.extension.lowercase() })
        }
        sorted
    }

    val safEntries = remember(safTreeUri, safStack.size, refreshTrigger, searchQuery) {
        val tree = safTreeUri ?: return@remember emptyList()
        val parentDocId = safStack.lastOrNull() ?: return@remember emptyList()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentDocId)
        val result = mutableListOf<SafEntry>()
        runCatching {
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idCol)
                    val name = cursor.getString(nameCol) ?: "Unnamed"
                    val mime = cursor.getString(mimeCol) ?: "application/octet-stream"
                    val size = cursor.getLong(sizeCol)
                    if (searchQuery.isBlank() || name.contains(searchQuery, true)) {
                        result.add(
                            SafEntry(
                                uri = DocumentsContract.buildDocumentUriUsingTree(tree, docId),
                                docId = docId,
                                name = name,
                                isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                                sizeBytes = size,
                                mimeType = mime
                            )
                        )
                    }
                }
            }
        }
        result.sortedWith(compareBy<SafEntry> { !it.isDirectory }.thenBy { it.name.lowercase() })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick Sidebar Locations + SAF Mount
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LocationChip("Bharat Home", Icons.Rounded.Home, safTreeUri == null && currentDir == homeRoot) {
                safTreeUri = null
                currentDir = homeRoot
            }
            LocationChip("Downloads", Icons.Rounded.Download, safTreeUri == null && currentDir == downloadsRoot) {
                safTreeUri = null
                currentDir = downloadsRoot
            }
            LocationChip("Documents", Icons.Rounded.Description, safTreeUri == null && currentDir.name == "Documents") {
                safTreeUri = null
                currentDir = File(homeRoot, "Documents").apply { mkdirs() }
            }
            LocationChip("Mount External Folder (SAF)", Icons.Rounded.FolderOpen, safTreeUri != null) {
                safFolderLauncher.launch(null)
            }
            LocationChip("Open Device File", Icons.Rounded.Search, false) {
                safFileLauncher.launch(arrayOf("*/*"))
            }
        }

        // Toolbar: Up, Breadcrumb, Search, Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = {
                    if (safTreeUri != null) {
                        if (safStack.size > 1) safStack.removeAt(safStack.lastIndex) else safTreeUri = null
                    } else {
                        val parent = currentDir.parentFile
                        if (parent != null && currentDir.absolutePath != homeRoot.absolutePath) {
                            currentDir = parent
                        }
                    }
                },
                enabled = safTreeUri != null || currentDir.absolutePath != homeRoot.absolutePath,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Up", modifier = Modifier.size(18.dp))
            }

            Text(
                text = if (safTreeUri != null) "External SAF / ${safStack.lastOrNull().orEmpty()}"
                else "~/${currentDir.relativeToOrSelf(homeRoot).path.ifBlank { "" }}",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (safTreeUri == null) {
                IconButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.CreateNewFolder, "New Folder", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { showNewFileDialog = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.NoteAdd, "New File", modifier = Modifier.size(18.dp))
                }
                clipboardOp?.let { clip ->
                    IconButton(
                        onClick = {
                            val dest = File(currentDir, clip.sourceFile.name)
                            if (clip.sourceFile.exists() && clip.sourceFile.absolutePath != dest.absolutePath) {
                                if (clip.isMove) {
                                    clip.sourceFile.renameTo(dest)
                                } else {
                                    clip.sourceFile.copyRecursively(dest, overwrite = true)
                                }
                                clipboardOp = null
                                refreshTrigger++
                            }
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, "Paste ${clip.sourceFile.name}", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Box {
                IconButton(onClick = { showSortMenu = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Sort, "Sort", modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    FileSortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text("Sort by ${mode.label}") },
                            onClick = {
                                sortMode = mode
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search current folder...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("file_explorer_search")
        )

        HorizontalDivider()

        if (safTreeUri != null) {
            if (safEntries.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No accessible items in this SAF folder", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(safEntries, key = { it.docId }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (entry.isDirectory) {
                                        safStack.add(entry.docId)
                                    } else {
                                        val targetApp = when {
                                            entry.mimeType.startsWith("image/") -> BharatAppId.IMAGE_VIEWER
                                            entry.mimeType.startsWith("audio/") || entry.mimeType.startsWith("video/") -> BharatAppId.MEDIA_PLAYER
                                            entry.mimeType == "application/pdf" || entry.name.endsWith(".pdf", true) -> BharatAppId.PDF_VIEWER
                                            entry.name.endsWith(".exe", true) -> BharatAppId.EXE_COMPATIBILITY
                                            else -> BharatAppId.TEXT_EDITOR
                                        }
                                        osViewModel.recordRecentFile(entry.uri.toString(), entry.name, targetApp, entry.mimeType)
                                        osViewModel.openApp(
                                            targetApp,
                                            WindowLaunchPayload(contentUri = entry.uri.toString(), titleOverride = entry.name),
                                            forceNewInstance = true
                                        )
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (entry.isDirectory) Icons.Rounded.Folder else iconForExtension(entry.name.substringAfterLast('.', "")),
                                contentDescription = null,
                                tint = if (entry.isDirectory) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (entry.isDirectory) "SAF Folder" else "${formatBytes(entry.sizeBytes)} • ${entry.mimeType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp)
                    }
                }
            }
        } else {
            if (localFiles.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Folder is empty", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(localFiles, key = { it.absolutePath }) { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (file.isDirectory) {
                                        currentDir = file
                                    } else {
                                        osViewModel.openFileInAppropriateApp(file)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (file.isDirectory) Icons.Rounded.Folder else iconForExtension(file.extension),
                                contentDescription = null,
                                tint = if (file.isDirectory) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (file.isDirectory) "${file.listFiles()?.size ?: 0} items"
                                    else "${formatBytes(file.length())} • .${file.extension.ifBlank { "file" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { clipboardOp = ClipboardFileOp(file, false) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ContentCopy, "Copy", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { clipboardOp = ClipboardFileOp(file, true) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ContentCut, "Move", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { renameTarget = file }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, "Rename", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { detailsTarget = file }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Info, "Details", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { deleteTarget = file }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Delete, "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp)
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        SingleInputDialog(
            title = "Create Folder",
            label = "Folder name",
            initial = "NewFolder",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name ->
                File(currentDir, name.trim()).mkdirs()
                refreshTrigger++
                showNewFolderDialog = false
            }
        )
    }

    if (showNewFileDialog) {
        SingleInputDialog(
            title = "Create File",
            label = "File name (e.g. notes.txt)",
            initial = "untitled.txt",
            onDismiss = { showNewFileDialog = false },
            onConfirm = { name ->
                File(currentDir, name.trim()).createNewFile()
                refreshTrigger++
                showNewFileDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        SingleInputDialog(
            title = "Rename",
            label = "New name",
            initial = target.name,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                target.renameTo(File(target.parentFile, newName.trim()))
                refreshTrigger++
                renameTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("This permanently deletes '${target.name}' from Bharat OS internal storage.") },
            confirmButton = {
                Button(onClick = {
                    target.deleteRecursively()
                    refreshTrigger++
                    deleteTarget = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }

    detailsTarget?.let { target ->
        val dateStr = remember(target) {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(target.lastModified()))
        }
        AlertDialog(
            onDismissRequest = { detailsTarget = null },
            title = { Text(target.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Path: ${target.absolutePath}", style = MaterialTheme.typography.labelSmall)
                    Text("Type: ${if (target.isDirectory) "Directory" else "File (.${target.extension})"}")
                    Text("Size: ${formatBytes(target.length())}")
                    Text("Modified: $dateStr")
                    Text("Readable: ${target.canRead()} • Writable: ${target.canWrite()}")
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsTarget = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun LocationChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, null, modifier = Modifier.size(15.dp), tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SingleInputDialog(
    title: String,
    label: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text(label) }, singleLine = true)
        },
        confirmButton = {
            Button(onClick = { if (value.isNotBlank()) onConfirm(value) }) { Text("Confirm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun iconForExtension(ext: String) = when (ext.lowercase()) {
    "png", "jpg", "jpeg", "webp", "gif" -> Icons.Rounded.Image
    "mp3", "wav", "ogg", "m4a" -> Icons.Rounded.AudioFile
    "mp4", "mkv", "webm" -> Icons.Rounded.VideoFile
    "pdf" -> Icons.Rounded.PictureAsPdf
    "exe", "msi", "dll" -> Icons.Rounded.Memory
    else -> Icons.Rounded.Description
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.2f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}
