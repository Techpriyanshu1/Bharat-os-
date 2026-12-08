package com.example.apps.productivity

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.CalendarEventEntity
import com.example.core.data.NoteEntity
import com.example.core.model.BharatAppId
import com.example.core.model.NotificationCategory
import com.example.core.model.WindowLaunchPayload
import com.example.ui.desktop.OsViewModel
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Locale

@Composable
fun TextEditorApp(
    osViewModel: OsViewModel,
    payload: WindowLaunchPayload?
) {
    val context = LocalContext.current
    var fileName by remember { mutableStateOf(payload?.titleOverride ?: "untitled.txt") }
    var currentFilePath by remember { mutableStateOf(payload?.filePath) }
    var currentUri by remember { mutableStateOf(payload?.contentUri?.let { Uri.parse(it) }) }
    var content by remember { mutableStateOf("") }
    var isDirty by remember { mutableStateOf(false) }
    var showFindReplace by remember { mutableStateOf(false) }
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var fontSizeSp by remember { mutableIntStateOf(14) }
    var statusMsg by remember { mutableStateOf("Ready") }

    LaunchedEffect(payload) {
        withContext(Dispatchers.IO) {
            val loaded = when {
                payload?.filePath != null -> {
                    val f = File(payload.filePath)
                    fileName = f.name
                    if (f.exists()) f.readText() else ""
                }
                payload?.contentUri != null -> {
                    val u = Uri.parse(payload.contentUri)
                    context.contentResolver.openInputStream(u)?.bufferedReader()?.use { it.readText() } ?: ""
                }
                else -> ""
            }
            withContext(Dispatchers.Main) {
                content = loaded
                isDirty = false
            }
        }
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull().orEmpty()
            currentUri = uri
            currentFilePath = null
            fileName = uri.lastPathSegment ?: "document.txt"
            content = text
            isDirty = false
            statusMsg = "Opened via SAF"
            osViewModel.recordRecentFile(uri.toString(), fileName, BharatAppId.TEXT_EDITOR, "txt")
        }
    }

    val saveAsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
            }.onSuccess {
                currentUri = uri
                currentFilePath = null
                fileName = uri.lastPathSegment ?: fileName
                isDirty = false
                statusMsg = "Saved via SAF"
            }.onFailure {
                statusMsg = "Save failed: ${it.message}"
            }
        }
    }

    fun saveCurrent() {
        val path = currentFilePath
        val uri = currentUri
        when {
            path != null -> {
                runCatching { File(path).writeText(content) }.onSuccess {
                    isDirty = false
                    statusMsg = "Saved $fileName"
                }.onFailure { statusMsg = "Error: ${it.message}" }
            }
            uri != null -> {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use { it.write(content) }
                }.onSuccess {
                    isDirty = false
                    statusMsg = "Saved to SAF"
                }.onFailure { statusMsg = "Error: ${it.message}" }
            }
            else -> {
                val docs = File(context.filesDir, "BharatHome/Documents").apply { mkdirs() }
                val target = File(docs, fileName.ifBlank { "note_${System.currentTimeMillis()}.txt" })
                target.writeText(content)
                currentFilePath = target.absolutePath
                isDirty = false
                statusMsg = "Saved to Documents/${target.name}"
                osViewModel.recordRecentFile(target.absolutePath, target.name, BharatAppId.TEXT_EDITOR, target.extension)
            }
        }
    }

    val lines = remember(content) { content.split("\n") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isDirty) "$fileName *" else fileName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            IconButton(onClick = { openLauncher.launch(arrayOf("text/*", "*/*")) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.FolderOpen, "Open", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { saveCurrent() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Save, "Save", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { saveAsLauncher.launch(fileName) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.SaveAs, "Save As", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { showFindReplace = !showFindReplace }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.FindReplace, "Find & Replace", modifier = Modifier.size(18.dp))
            }
            TextButton(onClick = { fontSizeSp = (fontSizeSp - 1).coerceAtLeast(10) }) { Text("A-") }
            TextButton(onClick = { fontSizeSp = (fontSizeSp + 1).coerceAtMost(22) }) { Text("A+") }
        }

        if (showFindReplace) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(value = findText, onValueChange = { findText = it }, label = { Text("Find") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = replaceText, onValueChange = { replaceText = it }, label = { Text("Replace") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = {
                    if (findText.isNotEmpty()) {
                        content = content.replace(findText, replaceText)
                        isDirty = true
                    }
                }) { Text("Replace All") }
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Line numbers gutter
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.End
            ) {
                for (i in 1..lines.size.coerceAtLeast(1)) {
                    Text(
                        text = "$i",
                        fontFamily = JetBrainsMono,
                        fontSize = (fontSizeSp - 1).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = {
                    content = it
                    isDirty = true
                },
                placeholder = { Text("Start typing code or plain text...") },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.4f).sp
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("text_editor_field")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(statusMsg, style = MaterialTheme.typography.labelSmall)
            Text(
                "Lines: ${lines.size} • Words: ${content.trim().split(Regex("\\s+")).count { it.isNotEmpty() }} • Chars: ${content.length}",
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
fun NotesApp(osViewModel: OsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notes by osViewModel.notes.collectAsStateWithLifecycle()

    var selectedNote by remember { mutableStateOf<NoteEntity?>(null) }
    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    var colorTag by remember { mutableStateOf(0xFFFF9933L) }
    var isPinned by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    fun loadNote(note: NoteEntity) {
        selectedNote = note
        titleInput = note.title
        bodyInput = note.content
        colorTag = note.colorTagHex
        isPinned = note.isPinned
    }

    fun newBlankNote() {
        selectedNote = null
        titleInput = ""
        bodyInput = ""
        colorTag = 0xFFFF9933L
        isPinned = false
    }

    val filtered = remember(notes, search) {
        notes.filter {
            search.isBlank() || it.title.contains(search, true) || it.content.contains(search, true)
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Sidebar List
        Column(
            modifier = Modifier
                .width(210.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notes (${notes.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = { newBlankNote() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Add, "New Note")
                }
            }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.id }) { note ->
                    val isSelected = selectedNote?.id == note.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) Color(note.colorTagHex).copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { loadNote(note) }
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(note.colorTagHex))
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    note.title.ifBlank { "Untitled" },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (note.isPinned) {
                                    Icon(Icons.Rounded.PushPin, null, modifier = Modifier.size(12.dp), tint = Color(note.colorTagHex))
                                }
                            }
                            Text(
                                note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Editor Pane
        Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0xFFFF9933L, 0xFF10B981L, 0xFF3B82F6L, 0xFFEC4899L, 0xFF8B5CF6L).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (colorTag == hex) 2.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            .clickable { colorTag = hex }
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { isPinned = !isPinned }) {
                    Icon(Icons.Rounded.PushPin, "Pin Note", tint = if (isPinned) Color(colorTag) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, titleInput)
                        putExtra(Intent.EXTRA_TEXT, "$titleInput\n\n$bodyInput")
                    }
                    context.startActivity(Intent.createChooser(share, "Share Note"))
                }) {
                    Icon(Icons.Rounded.Share, "Share Note")
                }
                if (selectedNote != null) {
                    IconButton(onClick = {
                        val id = selectedNote!!.id
                        scope.launch { osViewModel.repository.deleteNote(id) }
                        newBlankNote()
                    }) {
                        Icon(Icons.Rounded.Delete, "Delete Note", tint = Color(0xFFEF4444))
                    }
                }
            }

            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                label = { Text("Note Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("note_title_input")
            )

            OutlinedTextField(
                value = bodyInput,
                onValueChange = { bodyInput = it },
                label = { Text("Write your note...") },
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("note_body_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            val note = NoteEntity(
                                id = selectedNote?.id ?: 0,
                                title = titleInput.ifBlank { "Untitled Note" },
                                content = bodyInput,
                                colorTagHex = colorTag,
                                isPinned = isPinned,
                                updatedAt = System.currentTimeMillis()
                            )
                            val savedId = osViewModel.repository.upsertNote(note)
                            selectedNote = note.copy(id = if (note.id == 0L) savedId else note.id)
                            osViewModel.addNotification("Note Saved", note.title, BharatAppId.NOTES, NotificationCategory.APP)
                        }
                    },
                    modifier = Modifier.testTag("save_note_button")
                ) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Note")
                }
                OutlinedButton(onClick = {
                    val notesDir = File(context.filesDir, "BharatHome/Notes").apply { mkdirs() }
                    val safeName = titleInput.ifBlank { "note" }.replace(Regex("[^a-zA-Z0-9._-]"), "_") + ".txt"
                    val out = File(notesDir, safeName)
                    out.writeText("$titleInput\n\n$bodyInput")
                    osViewModel.addNotification("Exported Note", "Saved to BharatHome/Notes/$safeName", BharatAppId.NOTES, NotificationCategory.APP)
                }) {
                    Text("Export .txt")
                }
            }
        }
    }
}

@Composable
fun CalendarApp(osViewModel: OsViewModel) {
    val scope = rememberCoroutineScope()
    val events by osViewModel.calendarEvents.collectAsStateWithLifecycle()

    val today = remember { Calendar.getInstance() }
    var currentYear by remember { mutableIntStateOf(today.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableIntStateOf(today.get(Calendar.MONTH)) } // 0-indexed
    var selectedDay by remember { mutableIntStateOf(today.get(Calendar.DAY_OF_MONTH)) }
    var showAddDialog by remember { mutableStateOf(false) }

    val selectedKey = remember(currentYear, currentMonth, selectedDay) {
        String.format(Locale.US, "%04d-%02d-%02d", currentYear, currentMonth + 1, selectedDay)
    }

    val monthCal = remember(currentYear, currentMonth) {
        Calendar.getInstance().apply {
            set(currentYear, currentMonth, 1)
        }
    }
    val monthTitle = remember(currentYear, currentMonth) {
        val monthNames = arrayOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        "${monthNames[currentMonth]} $currentYear"
    }
    val daysInMonth = remember(currentYear, currentMonth) { monthCal.getActualMaximum(Calendar.DAY_OF_MONTH) }
    val firstDayOffset = remember(currentYear, currentMonth) { (monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6) }

    val indianObservances = remember {
        mapOf(
            "01-26" to "Republic Day",
            "08-15" to "Independence Day",
            "10-02" to "Gandhi Jayanti",
            "05-01" to "Labour Day",
            "11-14" to "Children's Day"
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (currentMonth == 0) {
                    currentMonth = 11
                    currentYear--
                } else currentMonth--
            }) { Icon(Icons.Rounded.ChevronLeft, "Prev Month") }

            Text(monthTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            IconButton(onClick = {
                if (currentMonth == 11) {
                    currentMonth = 0
                    currentYear++
                } else currentMonth++
            }) { Icon(Icons.Rounded.ChevronRight, "Next Month") }
        }

        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                Text(
                    d,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Grid rows
        val totalCells = firstDayOffset + daysInMonth
        val rows = (totalCells + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - firstDayOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val key = String.format(Locale.US, "%04d-%02d-%02d", currentYear, currentMonth + 1, dayNum)
                            val hasEvents = events.any { it.dateKey == key } || indianObservances.containsKey(key.substring(5))
                            val isSelected = dayNum == selectedDay
                            val isToday = currentYear == today.get(Calendar.YEAR) &&
                                currentMonth == today.get(Calendar.MONTH) &&
                                dayNum == today.get(Calendar.DAY_OF_MONTH)

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clickable { selectedDay = dayNum }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (hasEvents) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary)
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Events on $selectedKey", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Button(onClick = { showAddDialog = true }) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Event")
            }
        }

        val dayEvents = events.filter { it.dateKey == selectedKey }
        val observance = indianObservances[selectedKey.substring(5)]

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (observance != null) {
                item {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0x26FF9933), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Event, null, tint = Color(0xFFFF9933))
                            Text("National Observance: $observance", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            items(dayEvents, key = { it.id }) { ev ->
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ev.timeLabel} • ${ev.title}", style = MaterialTheme.typography.titleSmall)
                            if (ev.notes.isNotBlank()) Text(ev.notes, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { scope.launch { osViewModel.repository.deleteCalendarEvent(ev.id) } }) {
                            Icon(Icons.Rounded.Delete, "Delete Event", tint = Color(0xFFEF4444))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var evTitle by remember { mutableStateOf("") }
        var evTime by remember { mutableStateOf("10:00 AM") }
        var evNotes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Event ($selectedKey)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = evTitle, onValueChange = { evTitle = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = evTime, onValueChange = { evTime = it }, label = { Text("Time") }, singleLine = true)
                    OutlinedTextField(value = evNotes, onValueChange = { evNotes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (evTitle.isNotBlank()) {
                        scope.launch {
                            osViewModel.repository.upsertCalendarEvent(
                                CalendarEventEntity(dateKey = selectedKey, title = evTitle, timeLabel = evTime, notes = evNotes)
                            )
                        }
                        showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PdfViewerApp(
    osViewModel: OsViewModel,
    payload: WindowLaunchPayload?
) {
    val context = LocalContext.current
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var docName by remember { mutableStateOf(payload?.titleOverride ?: "No PDF selected") }
    var pageCount by remember { mutableIntStateOf(0) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun openPdfFromPath(path: String) {
        runCatching {
            renderer?.close()
            pfd?.close()
            val file = File(path)
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val r = PdfRenderer(descriptor)
            pfd = descriptor
            renderer = r
            docName = file.name
            pageCount = r.pageCount
            pageIndex = 0
            errorMsg = null
        }.onFailure { errorMsg = "Unable to open PDF: ${it.message}" }
    }

    fun openPdfFromUri(uri: Uri) {
        runCatching {
            renderer?.close()
            pfd?.close()
            val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
                ?: throw IllegalStateException("Cannot open descriptor")
            val r = PdfRenderer(descriptor)
            pfd = descriptor
            renderer = r
            docName = uri.lastPathSegment ?: "Document.pdf"
            pageCount = r.pageCount
            pageIndex = 0
            errorMsg = null
            osViewModel.recordRecentFile(uri.toString(), docName, BharatAppId.PDF_VIEWER, "pdf")
        }.onFailure { errorMsg = "Unable to open PDF: ${it.message}" }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) openPdfFromUri(uri)
    }

    LaunchedEffect(payload) {
        payload?.filePath?.let { openPdfFromPath(it) }
        payload?.contentUri?.let { openPdfFromUri(Uri.parse(it)) }
    }

    LaunchedEffect(renderer, pageIndex, zoomScale) {
        val r = renderer ?: return@LaunchedEffect
        if (pageIndex !in 0 until r.pageCount) return@LaunchedEffect
        val bmp = withContext(Dispatchers.Default) {
            r.openPage(pageIndex).use { page ->
                val scale = (2f * zoomScale).coerceIn(1f, 3.5f)
                val w = (page.width * scale).toInt().coerceAtLeast(100)
                val h = (page.height * scale).toInt().coerceAtLeast(100)
                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        }
        renderedBitmap = bmp
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }) {
                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open PDF")
            }
            Text(docName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (pageCount > 0) {
                IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Previous Page")
                }
                Text("${pageIndex + 1} / $pageCount", style = MaterialTheme.typography.labelSmall)
                IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Next Page")
                }
                IconButton(onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(0.75f) }) {
                    Icon(Icons.Rounded.ZoomOut, "Zoom Out")
                }
                IconButton(onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(2.0f) }) {
                    Icon(Icons.Rounded.ZoomIn, "Zoom In")
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
            when {
                errorMsg != null -> Text(errorMsg!!, color = Color(0xFFEF4444))
                renderedBitmap != null -> {
                    val bmp = renderedBitmap!!
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF Page ${pageIndex + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat())
                        )
                    }
                }
                else -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PictureAsPdf, null, tint = Color(0xFFDC2626), modifier = Modifier.size(48.dp))
                        Text("Native Android PdfRenderer Ready", style = MaterialTheme.typography.titleMedium)
                        Text("Tap 'Open PDF' or launch any .pdf from File Explorer.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
