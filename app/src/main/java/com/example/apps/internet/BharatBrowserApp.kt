package com.example.apps.internet

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.http.SslError
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.BharatAppId
import com.example.core.model.NotificationCategory
import com.example.core.model.SearchEngineOption
import com.example.ui.desktop.OsViewModel
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.UUID

private data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "https://duckduckgo.com",
    val isPrivate: Boolean = false,
    val isDesktopMode: Boolean = false,
    val progress: Int = 100,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val sslErrorBanner: String? = null
)

private enum class BrowserDrawerPanel {
    NONE,
    BOOKMARKS,
    HISTORY,
    SETTINGS
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BharatBrowserApp(
    osViewModel: OsViewModel,
    initialUrl: String?,
    onToggleWindowFullscreen: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by osViewModel.settings.collectAsStateWithLifecycle()
    val bookmarks by osViewModel.bookmarks.collectAsStateWithLifecycle()
    val history by osViewModel.history.collectAsStateWithLifecycle()

    val homeUrl = remember(settings.searchEngine) {
        when (settings.searchEngine) {
            SearchEngineOption.GOOGLE -> "https://www.google.com"
            SearchEngineOption.DUCKDUCKGO -> "https://duckduckgo.com"
            SearchEngineOption.BING -> "https://www.bing.com"
            SearchEngineOption.WIKIPEDIA -> "https://en.wikipedia.org"
        }
    }

    val tabs = remember {
        mutableStateListOf(
            BrowserTab(
                title = "Home",
                url = initialUrl?.takeIf { it.isNotBlank() } ?: homeUrl
            )
        )
    }
    var activeTabIndex by remember { mutableIntStateOf(0) }
    val activeTab = tabs.getOrElse(activeTabIndex) { tabs.first() }

    val webViews = remember { mutableStateMapOf<String, WebView>() }
    var addressInput by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }
    var drawerPanel by remember { mutableStateOf(BrowserDrawerPanel.NONE) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var jsEnabled by remember { mutableStateOf(true) }
    var showClearConfirm by remember { mutableStateOf(false) }

    fun normalizeAndLoad(raw: String, tabIdx: Int = activeTabIndex) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val targetUrl = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                settings.searchEngine.searchUrlTemplate.format(encoded)
            }
        }
        val tab = tabs.getOrNull(tabIdx) ?: return
        tabs[tabIdx] = tab.copy(url = targetUrl, sslErrorBanner = null)
        webViews[tab.id]?.loadUrl(targetUrl)
    }

    DisposableEffect(Unit) {
        onDispose {
            webViews.values.forEach { wv ->
                wv.stopLoading()
                wv.destroy()
            }
            webViews.clear()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == activeTabIndex
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        modifier = Modifier
                            .width(156.dp)
                            .height(32.dp)
                            .clickable { activeTabIndex = idx }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (tab.isPrivate) {
                                Icon(Icons.Rounded.VisibilityOff, "Private", modifier = Modifier.size(13.dp), tint = Color(0xFFA855F7))
                            }
                            Text(
                                text = tab.title.ifBlank { tab.url },
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (tabs.size > 1) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close Tab",
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable {
                                            webViews.remove(tab.id)?.destroy()
                                            tabs.removeAt(idx)
                                            if (activeTabIndex >= tabs.size) activeTabIndex = tabs.lastIndex
                                        }
                                )
                            }
                        }
                    }
                }
            }
            IconButton(
                onClick = {
                    tabs.add(BrowserTab(title = "New Tab", url = homeUrl))
                    activeTabIndex = tabs.lastIndex
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.Add, "New Tab", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    tabs.add(BrowserTab(title = "Private Tab", url = "https://duckduckgo.com", isPrivate = true))
                    activeTabIndex = tabs.lastIndex
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.VisibilityOff, "New Private Tab", modifier = Modifier.size(17.dp))
            }
        }

        // Address & Action Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = { webViews[activeTab.id]?.goBack() },
                enabled = activeTab.canGoBack,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = { webViews[activeTab.id]?.goForward() },
                enabled = activeTab.canGoForward,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Forward", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    val wv = webViews[activeTab.id]
                    if (activeTab.isLoading) wv?.stopLoading() else wv?.reload()
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    contentDescription = "Refresh",
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = { normalizeAndLoad(homeUrl) },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.Home, "Home", modifier = Modifier.size(18.dp))
            }

            OutlinedTextField(
                value = addressInput,
                onValueChange = { addressInput = it },
                singleLine = true,
                placeholder = { Text("Search or enter URL") },
                leadingIcon = {
                    Icon(
                        imageVector = if (activeTab.url.startsWith("https://")) Icons.Rounded.Lock else Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (activeTab.url.startsWith("https://")) Color(0xFF10B981) else Color(0xFFF59E0B),
                        modifier = Modifier.size(16.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { normalizeAndLoad(addressInput) }),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("browser_url_input")
            )

            val isBookmarked = bookmarks.any { it.url == activeTab.url }
            IconButton(
                onClick = {
                    scope.launch {
                        if (isBookmarked) {
                            osViewModel.repository.removeBookmarkByUrl(activeTab.url)
                        } else {
                            osViewModel.repository.addBookmark(activeTab.title, activeTab.url)
                            osViewModel.addNotification("Bookmark Added", activeTab.title, BharatAppId.BROWSER, NotificationCategory.APP)
                        }
                    }
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Bookmark Page",
                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = {
                    val idx = activeTabIndex
                    val nextDesktop = !activeTab.isDesktopMode
                    tabs[idx] = activeTab.copy(isDesktopMode = nextDesktop)
                    webViews[activeTab.id]?.let { wv ->
                        wv.settings.userAgentString = if (nextDesktop) {
                            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                        } else null
                        wv.settings.useWideViewPort = nextDesktop
                        wv.settings.loadWithOverviewMode = nextDesktop
                        wv.reload()
                    }
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (activeTab.isDesktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.PhoneAndroid,
                    contentDescription = "Toggle Desktop/Mobile Site",
                    tint = if (activeTab.isDesktopMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(onClick = { showFindBar = !showFindBar }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.FindInPage, "Find in page", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, activeTab.title)
                        putExtra(Intent.EXTRA_TEXT, activeTab.url)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Webpage"))
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.Share, "Share Webpage", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    drawerPanel = if (drawerPanel == BrowserDrawerPanel.BOOKMARKS) BrowserDrawerPanel.NONE else BrowserDrawerPanel.BOOKMARKS
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.Bookmark, "Bookmarks", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    drawerPanel = if (drawerPanel == BrowserDrawerPanel.HISTORY) BrowserDrawerPanel.NONE else BrowserDrawerPanel.HISTORY
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.History, "History", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    drawerPanel = if (drawerPanel == BrowserDrawerPanel.SETTINGS) BrowserDrawerPanel.NONE else BrowserDrawerPanel.SETTINGS
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.Settings, "Browser Settings", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onToggleWindowFullscreen, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Fullscreen, "Fullscreen", modifier = Modifier.size(18.dp))
            }
        }

        if (activeTab.isLoading && activeTab.progress < 100) {
            LinearProgressIndicator(
                progress = { activeTab.progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp)
            )
        }

        if (showFindBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = findQuery,
                    onValueChange = {
                        findQuery = it
                        webViews[activeTab.id]?.findAllAsync(it)
                    },
                    placeholder = { Text("Find in page...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { webViews[activeTab.id]?.findNext(false) }) { Text("Prev") }
                TextButton(onClick = { webViews[activeTab.id]?.findNext(true) }) { Text("Next") }
                IconButton(onClick = {
                    showFindBar = false
                    webViews[activeTab.id]?.clearMatches()
                }) {
                    Icon(Icons.Rounded.Close, "Close Find")
                }
            }
        }

        activeTab.sslErrorBanner?.let { errMsg ->
            Surface(
                color = Color(0x33EF4444),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(errMsg, style = MaterialTheme.typography.labelMedium, color = Color(0xFFFCA5A5))
                    IconButton(onClick = {
                        val idx = tabs.indexOfFirst { it.id == activeTab.id }
                        if (idx >= 0) tabs[idx] = tabs[idx].copy(sslErrorBanner = null)
                    }) {
                        Icon(Icons.Rounded.Close, "Dismiss", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Main Split: WebView + Optional Side Panel
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                androidx.compose.runtime.key(activeTab.id) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            webViews.getOrPut(activeTab.id) {
                                WebView(ctx).apply {
                                    getSettings().apply {
                                        javaScriptEnabled = jsEnabled
                                        domStorageEnabled = !activeTab.isPrivate
                                        databaseEnabled = !activeTab.isPrivate
                                        allowFileAccess = false
                                        allowContentAccess = false
                                        setSupportZoom(true)
                                        builtInZoomControls = true
                                        displayZoomControls = false
                                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    }
                                    CookieManager.getInstance().setAcceptCookie(!activeTab.isPrivate)

                                    setDownloadListener { downloadUrl, _, contentDisposition, mimeType, _ ->
                                        val suggested = android.webkit.URLUtil.guessFileName(downloadUrl, contentDisposition, mimeType)
                                        osViewModel.startRealDownload(downloadUrl, suggested, mimeType)
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                            val scheme = request?.url?.scheme?.lowercase() ?: return false
                                            return scheme != "http" && scheme != "https"
                                        }

                                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                            val idx = tabs.indexOfFirst { it.id == activeTab.id }
                                            if (idx >= 0 && url != null) {
                                                tabs[idx] = tabs[idx].copy(
                                                    url = url,
                                                    isLoading = true,
                                                    canGoBack = view?.canGoBack() ?: false,
                                                    canGoForward = view?.canGoForward() ?: false
                                                )
                                            }
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            val idx = tabs.indexOfFirst { it.id == activeTab.id }
                                            if (idx >= 0 && url != null) {
                                                val pageTitle = view?.title?.takeIf { it.isNotBlank() } ?: url
                                                tabs[idx] = tabs[idx].copy(
                                                    url = url,
                                                    title = pageTitle,
                                                    isLoading = false,
                                                    progress = 100,
                                                    canGoBack = view?.canGoBack() ?: false,
                                                    canGoForward = view?.canGoForward() ?: false
                                                )
                                                if (!tabs[idx].isPrivate) {
                                                    scope.launch { osViewModel.repository.recordHistory(pageTitle, url) }
                                                }
                                            }
                                        }

                                        override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                                            // Never bypass SSL certificate errors
                                            handler?.cancel()
                                            val idx = tabs.indexOfFirst { it.id == activeTab.id }
                                            if (idx >= 0) {
                                                tabs[idx] = tabs[idx].copy(
                                                    isLoading = false,
                                                    sslErrorBanner = "Blocked insecure SSL certificate (${error?.primaryError ?: "SSL Error"})"
                                                )
                                            }
                                        }
                                    }

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            val idx = tabs.indexOfFirst { it.id == activeTab.id }
                                            if (idx >= 0) {
                                                tabs[idx] = tabs[idx].copy(progress = newProgress)
                                            }
                                        }

                                        override fun onReceivedTitle(view: WebView?, title: String?) {
                                            val idx = tabs.indexOfFirst { it.id == activeTab.id }
                                            if (idx >= 0 && !title.isNullOrBlank()) {
                                                tabs[idx] = tabs[idx].copy(title = title)
                                            }
                                        }
                                    }

                                    loadUrl(activeTab.url)
                                }
                            }
                        },
                        update = { wv ->
                            wv.settings.javaScriptEnabled = jsEnabled
                        }
                    )
                }
            }

            if (drawerPanel != BrowserDrawerPanel.NONE) {
                Surface(
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxSize(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    tonalElevation = 4.dp
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (drawerPanel) {
                                    BrowserDrawerPanel.BOOKMARKS -> "Bookmarks"
                                    BrowserDrawerPanel.HISTORY -> "Browsing History"
                                    BrowserDrawerPanel.SETTINGS -> "Browser Settings"
                                    BrowserDrawerPanel.NONE -> ""
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { drawerPanel = BrowserDrawerPanel.NONE }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, "Close Panel", modifier = Modifier.size(16.dp))
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                        when (drawerPanel) {
                            BrowserDrawerPanel.BOOKMARKS -> {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(bookmarks, key = { it.id }) { bm ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    normalizeAndLoad(bm.url)
                                                    drawerPanel = BrowserDrawerPanel.NONE
                                                }
                                                .padding(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(bm.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(bm.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            IconButton(onClick = { scope.launch { osViewModel.repository.removeBookmark(bm.id) } }, modifier = Modifier.size(26.dp)) {
                                                Icon(Icons.Rounded.Close, "Delete", modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            BrowserDrawerPanel.HISTORY -> {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { showClearConfirm = true }) {
                                        Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Clear")
                                    }
                                }
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(history, key = { it.id }) { item ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    normalizeAndLoad(item.url)
                                                    drawerPanel = BrowserDrawerPanel.NONE
                                                }
                                                .padding(6.dp)
                                        ) {
                                            Text(item.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(item.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            BrowserDrawerPanel.SETTINGS -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Search Engine", style = MaterialTheme.typography.labelMedium)
                                    SearchEngineOption.entries.forEach { engine ->
                                        FilterChip(
                                            selected = settings.searchEngine == engine,
                                            onClick = { osViewModel.updateSettings { it.copy(searchEngine = engine) } },
                                            label = { Text(engine.label) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("JavaScript", style = MaterialTheme.typography.labelMedium)
                                        Switch(checked = jsEnabled, onCheckedChange = { jsEnabled = it })
                                    }
                                    Button(
                                        onClick = { osViewModel.openApp(BharatAppId.DOWNLOAD_MANAGER) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open Downloads")
                                    }
                                    TextButton(
                                        onClick = { showClearConfirm = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Clear Cache, Cookies & History", color = Color(0xFFEF4444))
                                    }
                                }
                            }
                            BrowserDrawerPanel.NONE -> Unit
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Browsing Data?") },
            text = { Text("This clears Bharat Browser history, WebView cache, and cookies.") },
            confirmButton = {
                Button(onClick = {
                    webViews.values.forEach { it.clearCache(true) }
                    CookieManager.getInstance().removeAllCookies(null)
                    scope.launch { osViewModel.repository.clearHistory() }
                    showClearConfirm = false
                }) { Text("Clear Data") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
