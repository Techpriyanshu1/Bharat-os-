package com.example.apps.developer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.TerminalThemeOption
import com.example.ui.desktop.OsViewModel
import com.example.ui.theme.JetBrainsMono
import com.jcraft.jsch.ChannelShell
import com.jcraft.jsch.HostKey
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.UserInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID

private data class TerminalLine(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isError: Boolean = false,
    val isPrompt: Boolean = false
)

private class ShellSession(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val isSsh: Boolean = false
) {
    val lines = mutableStateListOf<TerminalLine>()
    val history = mutableStateListOf<String>()
    var workingDir by mutableStateOf("")
    var status by mutableStateOf("Starting...")
    var process: Process? = null
    var writer: OutputStreamWriter? = null
    var sshSession: Session? = null
    var sshChannel: ChannelShell? = null

    fun close() {
        runCatching { writer?.close() }
        runCatching { process?.destroy() }
        runCatching { sshChannel?.disconnect() }
        runCatching { sshSession?.disconnect() }
    }
}

@Composable
fun BharatTerminalApp(
    osViewModel: OsViewModel,
    initialWorkingDir: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by osViewModel.settings.collectAsStateWithLifecycle()
    val termTheme = settings.terminalTheme
    val fontSize = settings.terminalFontSizeSp.sp

    val defaultHome = remember { File(context.filesDir, "BharatHome").apply { mkdirs() }.absolutePath }
    val startDir = initialWorkingDir?.takeIf { File(it).isDirectory } ?: defaultHome

    val sessions = remember { mutableStateListOf(ShellSession(name = "sh #1")) }
    var activeIdx by remember { mutableIntStateOf(0) }
    val activeSession = sessions.getOrElse(activeIdx) { sessions.first() }

    var inputText by remember { mutableStateOf("") }
    var historyCursor by remember { mutableIntStateOf(-1) }
    var showHistoryMenu by remember { mutableStateOf(false) }
    var showThemeMenu by remember { mutableStateOf(false) }
    var showSshDialog by remember { mutableStateOf(false) }

    // SSH host key prompt state
    var pendingHostKeyPrompt by remember { mutableStateOf<Pair<String, CompletableDeferred<Boolean>>?>(null) }

    val listState = rememberLazyListState()

    fun startLocalShell(session: ShellSession, dirPath: String) {
        session.close()
        session.workingDir = dirPath
        session.status = "Running (/system/bin/sh)"
        session.lines.add(
            TerminalLine(
                text = "BHARAT OS Shell Bridge • Real /system/bin/sh (Android app sandbox, non-root)",
                isPrompt = true
            )
        )
        scope.launch(Dispatchers.IO) {
            try {
                val pb = ProcessBuilder("/system/bin/sh")
                pb.directory(File(dirPath))
                pb.environment()["HOME"] = defaultHome
                pb.environment()["TERM"] = "xterm-256color"
                val proc = pb.start()
                session.process = proc
                session.writer = OutputStreamWriter(proc.outputStream)

                // Read stdout
                launch(Dispatchers.IO) {
                    BufferedReader(InputStreamReader(proc.inputStream)).use { br ->
                        while (true) {
                            val line = br.readLine() ?: break
                            withContext(Dispatchers.Main) {
                                if (line.startsWith("__BOS_PWD__:")) {
                                    session.workingDir = line.removePrefix("__BOS_PWD__:").trim()
                                } else {
                                    session.lines.add(TerminalLine(text = line))
                                }
                            }
                        }
                    }
                }
                // Read stderr
                launch(Dispatchers.IO) {
                    BufferedReader(InputStreamReader(proc.errorStream)).use { br ->
                        while (true) {
                            val line = br.readLine() ?: break
                            withContext(Dispatchers.Main) {
                                session.lines.add(TerminalLine(text = line, isError = true))
                            }
                        }
                    }
                }
                val exitCode = proc.waitFor()
                withContext(Dispatchers.Main) {
                    session.status = "Exited ($exitCode)"
                    session.lines.add(TerminalLine(text = "[Process exited with code $exitCode]", isError = exitCode != 0))
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    session.status = "Error"
                    session.lines.add(TerminalLine(text = "Failed to start /system/bin/sh: ${t.message}", isError = true))
                }
            }
        }
    }

    LaunchedEffect(activeSession.id) {
        if (!activeSession.isSsh && activeSession.process == null) {
            startLocalShell(activeSession, startDir)
        }
    }

    LaunchedEffect(activeSession.lines.size) {
        if (activeSession.lines.isNotEmpty()) {
            listState.animateScrollToItem(activeSession.lines.lastIndex)
        }
    }

    DisposableEffect(Unit) {
        onDispose { sessions.forEach { it.close() } }
    }

    fun sendCommand(rawCmd: String) {
        val cmd = rawCmd.trimEnd()
        if (cmd.isEmpty()) return
        activeSession.history.add(0, cmd)
        if (activeSession.history.size > 50) activeSession.history.removeAt(activeSession.history.lastIndex)
        historyCursor = -1
        activeSession.lines.add(TerminalLine(text = "$ $cmd", isPrompt = true))

        scope.launch(Dispatchers.IO) {
            try {
                val w = activeSession.writer ?: throw IllegalStateException("Shell stream closed")
                if (activeSession.isSsh) {
                    w.write(cmd + "\n")
                } else {
                    // Append pwd marker after command so UI tracks working directory accurately
                    w.write("$cmd\necho __BOS_PWD__:\$(pwd)\n")
                }
                w.flush()
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    activeSession.lines.add(TerminalLine(text = "Write error: ${t.message}", isError = true))
                }
            }
        }
        inputText = ""
    }

    val suggestions = remember {
        listOf("ls -la", "pwd", "uname -a", "df -h", "id", "getprop ro.product.model", "cat /proc/cpuinfo | head -n 15", "ps")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(termTheme.background)
    ) {
        // Session Tabs + Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.25f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sessions.forEachIndexed { idx, sess ->
                    val selected = idx == activeIdx
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) termTheme.promptColor.copy(alpha = 0.22f) else Color.Transparent,
                        modifier = Modifier.clickable { activeIdx = idx }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (sess.isSsh) Icons.Rounded.Lan else Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = termTheme.promptColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(sess.name, color = termTheme.foreground, fontSize = 12.sp, fontFamily = JetBrainsMono)
                            if (sessions.size > 1) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close Session",
                                    tint = termTheme.foreground.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clickable {
                                            sess.close()
                                            sessions.removeAt(idx)
                                            if (activeIdx >= sessions.size) activeIdx = sessions.lastIndex
                                        }
                                )
                            }
                        }
                    }
                }
            }

            IconButton(
                onClick = {
                    val s = ShellSession(name = "sh #${sessions.size + 1}")
                    sessions.add(s)
                    activeIdx = sessions.lastIndex
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.Rounded.Add, "New Shell Tab", tint = termTheme.foreground, modifier = Modifier.size(18.dp))
            }

            TextButton(onClick = { showSshDialog = true }) {
                Icon(Icons.Rounded.Lan, null, tint = termTheme.promptColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("SSH", color = termTheme.promptColor, fontSize = 12.sp)
            }

            Box {
                TextButton(onClick = { showThemeMenu = true }) {
                    Text("Theme", color = termTheme.foreground, fontSize = 12.sp)
                }
                DropdownMenu(expanded = showThemeMenu, onDismissRequest = { showThemeMenu = false }) {
                    TerminalThemeOption.entries.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt.label) },
                            onClick = {
                                osViewModel.updateSettings { it.copy(terminalTheme = opt) }
                                showThemeMenu = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Font Size +") },
                        onClick = {
                            osViewModel.updateSettings { it.copy(terminalFontSizeSp = (it.terminalFontSizeSp + 1).coerceAtMost(20)) }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Font Size -") },
                        onClick = {
                            osViewModel.updateSettings { it.copy(terminalFontSizeSp = (it.terminalFontSizeSp - 1).coerceAtLeast(10)) }
                        }
                    )
                }
            }

            IconButton(onClick = { activeSession.lines.clear() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.ClearAll, "Clear Screen", tint = termTheme.foreground, modifier = Modifier.size(17.dp))
            }
            IconButton(
                onClick = {
                    if (!activeSession.isSsh) startLocalShell(activeSession, activeSession.workingDir.ifBlank { startDir })
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.Rounded.Refresh, "Restart Shell", tint = termTheme.foreground, modifier = Modifier.size(17.dp))
            }
        }

        // Status & Working Dir Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "cwd: ${activeSession.workingDir.ifBlank { "~" }}",
                color = termTheme.promptColor,
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                maxLines = 1
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = activeSession.status,
                    color = Color(0xFF34D399),
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp
                )
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy Output",
                    tint = termTheme.foreground.copy(alpha = 0.7f),
                    modifier = Modifier.size(15.dp).clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Terminal Output", activeSession.lines.joinToString("\n") { it.text }))
                    }
                )
                Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = "Paste",
                    tint = termTheme.foreground.copy(alpha = 0.7f),
                    modifier = Modifier.size(15.dp).clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                        if (clip.isNotEmpty()) inputText += clip
                    }
                )
            }
        }

        // Output Buffer
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(activeSession.lines, key = { it.id }) { line ->
                Text(
                    text = line.text,
                    fontFamily = JetBrainsMono,
                    fontSize = fontSize,
                    lineHeight = (fontSize.value * 1.35f).sp,
                    color = when {
                        line.isError -> termTheme.errorColor
                        line.isPrompt -> termTheme.promptColor
                        else -> termTheme.foreground
                    }
                )
            }
        }

        // Quick command suggestions bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            suggestions.forEach { cmd ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = termTheme.foreground.copy(alpha = 0.1f),
                    modifier = Modifier.clickable { inputText = cmd }
                ) {
                    Text(
                        text = cmd,
                        color = termTheme.foreground,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Input Line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.25f))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box {
                IconButton(onClick = { showHistoryMenu = true }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.History, "Command History", tint = termTheme.promptColor, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = showHistoryMenu, onDismissRequest = { showHistoryMenu = false }) {
                    if (activeSession.history.isEmpty()) {
                        DropdownMenuItem(text = { Text("No history yet") }, onClick = { showHistoryMenu = false })
                    } else {
                        activeSession.history.take(15).forEach { hist ->
                            DropdownMenuItem(
                                text = { Text(hist, fontFamily = JetBrainsMono, fontSize = 12.sp) },
                                onClick = {
                                    inputText = hist
                                    showHistoryMenu = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                singleLine = true,
                placeholder = { Text("Enter shell command...", color = termTheme.foreground.copy(alpha = 0.5f)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendCommand(inputText) }),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono, color = termTheme.foreground),
                modifier = Modifier
                    .weight(1f)
                    .testTag("terminal_command_input")
            )

            IconButton(
                onClick = { sendCommand(inputText) },
                modifier = Modifier.testTag("terminal_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Execute", tint = termTheme.promptColor)
            }
        }
    }

    if (showSshDialog) {
        SshConnectDialog(
            onDismiss = { showSshDialog = false },
            onConnect = { host, port, user, password, keyPem ->
                showSshDialog = false
                val sshSess = ShellSession(name = "ssh:$user@$host", isSsh = true).apply {
                    status = "Connecting..."
                    workingDir = "$user@$host"
                }
                sessions.add(sshSess)
                activeIdx = sessions.lastIndex

                scope.launch(Dispatchers.IO) {
                    try {
                        val jsch = JSch()
                        if (!keyPem.isNullOrBlank()) {
                            jsch.addIdentity("bharat_user_key", keyPem.toByteArray(), null, null)
                        }
                        val session = jsch.getSession(user, host, port)
                        if (password.isNotBlank()) session.setPassword(password)
                        session.setConfig("StrictHostKeyChecking", "ask")
                        session.userInfo = object : UserInfo {
                            override fun getPassphrase(): String? = null
                            override fun getPassword(): String? = password.ifBlank { null }
                            override fun promptPassword(message: String?): Boolean = false
                            override fun promptPassphrase(message: String?): Boolean = false
                            override fun promptYesNo(message: String?): Boolean {
                                val deferred = CompletableDeferred<Boolean>()
                                scope.launch(Dispatchers.Main) {
                                    pendingHostKeyPrompt = (message ?: "Verify SSH host key?") to deferred
                                }
                                return kotlinx.coroutines.runBlocking { deferred.await() }
                            }
                            override fun showMessage(message: String?) {
                                scope.launch(Dispatchers.Main) {
                                    sshSess.lines.add(TerminalLine(text = message ?: ""))
                                }
                            }
                        }
                        session.connect(15_000)
                        val channel = session.openChannel("shell") as ChannelShell
                        channel.setPty(false)
                        val input = channel.inputStream
                        val out = OutputStreamWriter(channel.outputStream)
                        channel.connect(10_000)

                        sshSess.sshSession = session
                        sshSess.sshChannel = channel
                        sshSess.writer = out
                        withContext(Dispatchers.Main) {
                            sshSess.status = "SSH Connected"
                            sshSess.lines.add(TerminalLine(text = "Connected to $user@$host:$port", isPrompt = true))
                        }

                        BufferedReader(InputStreamReader(input)).use { br ->
                            while (true) {
                                val line = br.readLine() ?: break
                                withContext(Dispatchers.Main) {
                                    sshSess.lines.add(TerminalLine(text = line))
                                }
                            }
                        }
                        withContext(Dispatchers.Main) {
                            sshSess.status = "SSH Disconnected"
                        }
                    } catch (t: Throwable) {
                        withContext(Dispatchers.Main) {
                            sshSess.status = "SSH Failed"
                            sshSess.lines.add(TerminalLine(text = "SSH Error: ${t.message}", isError = true))
                        }
                    }
                }
            }
        )
    }

    pendingHostKeyPrompt?.let { (message, deferred) ->
        AlertDialog(
            onDismissRequest = {
                deferred.complete(false)
                pendingHostKeyPrompt = null
            },
            title = { Text("Verify SSH Host Key") },
            text = { Text(message) },
            confirmButton = {
                Button(onClick = {
                    deferred.complete(true)
                    pendingHostKeyPrompt = null
                }) { Text("Trust & Connect") }
            },
            dismissButton = {
                TextButton(onClick = {
                    deferred.complete(false)
                    pendingHostKeyPrompt = null
                }) { Text("Reject") }
            }
        )
    }
}

@Composable
private fun SshConnectDialog(
    onDismiss: () -> Unit,
    onConnect: (host: String, port: Int, user: String, password: String, keyPem: String?) -> Unit
) {
    val context = LocalContext.current
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("22") }
    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var keyPem by remember { mutableStateOf<String?>(null) }
    var keyFileName by remember { mutableStateOf<String?>(null) }

    val keyPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { content ->
                keyPem = content
                keyFileName = uri.lastPathSegment ?: "private_key"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("SSH Terminal Connection") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Connect directly to your own Linux computer or server via SSH-2.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Host / IP") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Port") },
                        singleLine = true,
                        modifier = Modifier.width(96.dp)
                    )
                    OutlinedTextField(
                        value = user,
                        onValueChange = { user = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (optional if key used)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                OutlinedButton(
                    onClick = { keyPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Key, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(keyFileName ?: "Load Private Key (.pem / id_rsa)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConnect(host.trim(), port.toIntOrNull() ?: 22, user.trim(), password, keyPem) },
                enabled = host.isNotBlank() && user.isNotBlank()
            ) { Text("Connect") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
