/*
 *  NextTerm - Enjoy Browser (Multi-Tab WebView)
 *  Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import id.thre.ui.NextBackgroundBox
import id.thre.ui.NextCard
import id.thre.ui.ThreAccentBlue
import id.thre.ui.ThreAccentMint
import id.thre.ui.ThreAccentOrange
import id.thre.ui.rememberNextBorder
import id.thre.ui.rememberNextVisualConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import java.util.UUID

private const val DEFAULT_HOME_URL = "file:///android_asset/linex_Project.html"
private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

private const val PREFS_SETTINGS = "BrowserSettings"
private const val PREFS_BOOKMARKS = "BrowserBookmarks"
private const val PREFS_HISTORY = "BrowserHistory"

private const val KEY_SEARCH_ENGINE = "search_engine"
private const val KEY_DESKTOP_MODE = "desktop_mode"
private const val KEY_ADBLOCK_ENABLED = "adblock_enabled"
private const val KEY_BOOKMARK_JSON = "bookmark_list_json"
private const val KEY_BOOKMARK_LEGACY = "bookmark_list"
private const val KEY_HISTORY_JSON = "history_list_json"
private const val KEY_HISTORY_LEGACY = "history_list"

private const val MAX_HISTORY_ITEMS = 50

private val BLOCKED_DOMAINS = listOf(
    "googlesyndication.com",
    "doubleclick.net",
    "googleadservices.com",
    "adnxs.com",
    "googletagmanager.com"
)

private val SEARCH_ENGINES = listOf(
    "Google",
    "Bing",
    "DuckDuckGo",
    "YouTube",
    "F-Droid",
    "APKMirror"
)

private data class BrowserSavedItem(
    val title: String,
    val url: String,
    val timestamp: Long = System.currentTimeMillis()
)

private class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val webView: WebView,
    val isIncognito: Boolean = false
) {
    var title by mutableStateOf("New Tab")
    var url by mutableStateOf(DEFAULT_HOME_URL)
    var progress by mutableIntStateOf(100)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrowserScreen(
    initialUrl: String = DEFAULT_HOME_URL,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findBrowserHostActivity() }
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val cardBorder = rememberNextBorder()
    val visualConfig = rememberNextVisualConfig()

    val settingsPrefs = remember(context) {
        context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
    }

    var currentSearchEngine by remember {
        mutableStateOf(settingsPrefs.getString(KEY_SEARCH_ENGINE, "Google") ?: "Google")
    }
    var isDesktopMode by remember {
        mutableStateOf(settingsPrefs.getBoolean(KEY_DESKTOP_MODE, false))
    }
    var isAdBlockEnabled by remember {
        mutableStateOf(settingsPrefs.getBoolean(KEY_ADBLOCK_ENABLED, true))
    }

    val tabs = remember { mutableStateListOf<BrowserTab>() }
    var currentTabIndex by remember { mutableIntStateOf(0) }

    var addressInput by remember { mutableStateOf("") }
    var isAddressFocused by remember { mutableStateOf(false) }

    // Popup & Dialog states
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showTabManager by remember { mutableStateOf(false) }
    var showSearchEngineDialog by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var longPressLinkUrl by remember { mutableStateOf<String?>(null) }

    // Find in Page states
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findActiveIndex by remember { mutableIntStateOf(0) }
    var findTotalMatches by remember { mutableIntStateOf(0) }

    // Fullscreen video states
    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val activeTab: BrowserTab? = tabs.getOrNull(currentTabIndex)

    fun syncAddressFromTab(tab: BrowserTab?) {
        if (tab == null || isAddressFocused) return
        addressInput = if (tab.url == DEFAULT_HOME_URL || tab.url.isBlank()) "" else tab.url
    }

    fun exitFullscreen() {
        val currentView = fullscreenView ?: return
        fullscreenView = null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        activity?.let { act ->
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
            controller.show(WindowInsetsCompat.Type.systemBars())
            act.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        (currentView.parent as? ViewGroup)?.removeView(currentView)
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun applyWebSettings(webView: WebView, desktopMode: Boolean, incognito: Boolean) {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = !incognito
            allowFileAccess = true
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = false
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            if (desktopMode) {
                userAgentString = DESKTOP_USER_AGENT
                useWideViewPort = true
                loadWithOverviewMode = true
            } else {
                userAgentString = null
                useWideViewPort = false
                loadWithOverviewMode = false
            }
            if (incognito) {
                cacheMode = WebSettings.LOAD_NO_CACHE
            } else {
                cacheMode = WebSettings.LOAD_DEFAULT
            }
        }
    }

    fun createBrowserTab(targetUrl: String, incognito: Boolean = false): BrowserTab {
        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(AndroidColor.TRANSPARENT)
        }

        val tab = BrowserTab(webView = webView, isIncognito = incognito)
        applyWebSettings(webView, isDesktopMode, incognito)

        webView.setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
            if (tabs.getOrNull(currentTabIndex) === tab) {
                findActiveIndex = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0
                findTotalMatches = numberOfMatches
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                if (isAdBlockEnabled) {
                    val lowerUrl = request.url.toString().lowercase()
                    if (BLOCKED_DOMAINS.any { lowerUrl.contains(it) }) {
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            ByteArrayInputStream(ByteArray(0))
                        )
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val uri = request.url
                val scheme = uri.scheme?.lowercase() ?: return false
                return if (scheme == "http" || scheme == "https" || scheme == "file" || scheme == "about") {
                    false
                } else {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }.onFailure {
                        Toast.makeText(context, "Cannot open link: $scheme", Toast.LENGTH_SHORT).show()
                    }
                    true
                }
            }

            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                tab.url = url
                tab.title = view.title?.takeIf { it.isNotBlank() } ?: url
                tab.canGoBack = view.canGoBack()
                tab.canGoForward = view.canGoForward()

                if (!tab.isIncognito) {
                    saveHistoryEntry(context, tab.title, url)
                }

                if (tabs.getOrNull(currentTabIndex) === tab) {
                    syncAddressFromTab(tab)
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                tab.progress = newProgress
                tab.canGoBack = view.canGoBack()
                tab.canGoForward = view.canGoForward()
                view.title?.takeIf { it.isNotBlank() }?.let { tab.title = it }
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                super.onReceivedTitle(view, title)
                if (!title.isNullOrBlank()) {
                    tab.title = title
                }
            }

            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                if (fullscreenView != null) {
                    callback.onCustomViewHidden()
                    return
                }
                fullscreenView = view
                fullscreenCallback = callback
                activity?.let { act ->
                    act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                    act.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
            }

            override fun onHideCustomView() {
                exitFullscreen()
            }
        }

        webView.setOnLongClickListener { view ->
            val result = (view as? WebView)?.hitTestResult ?: return@setOnLongClickListener false
            val targetUrl = when (result.type) {
                WebView.HitTestResult.SRC_ANCHOR_TYPE,
                WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE,
                WebView.HitTestResult.ANCHOR_TYPE -> result.extra
                else -> null
            }
            if (!targetUrl.isNullOrBlank()) {
                longPressLinkUrl = targetUrl
                true
            } else {
                false
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            try {
                val request = DownloadManager.Request(url.toUri()).apply {
                    setMimeType(mimetype)
                    val cookies = CookieManager.getInstance().getCookie(url)
                    if (!cookies.isNullOrBlank()) addRequestHeader("cookie", cookies)
                    addRequestHeader("User-Agent", userAgent)
                    val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                    setDescription("Downloading file...")
                    setTitle(fileName)
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        @Suppress("DEPRECATION")
                        allowScanningByMediaScanner()
                    }
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                }
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                dm?.enqueue(request)
                val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                Toast.makeText(context, "Downloading: $fileName", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Download failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        webView.loadUrl(targetUrl)
        return tab
    }

    fun addNewTab(url: String = DEFAULT_HOME_URL, incognito: Boolean = false) {
        val newTab = createBrowserTab(url, incognito)
        tabs.add(newTab)
        currentTabIndex = tabs.lastIndex
        isAddressFocused = false
        syncAddressFromTab(newTab)
    }

    fun switchTab(index: Int) {
        if (index !in tabs.indices) return
        currentTabIndex = index
        showFindBar = false
        findQuery = ""
        tabs[index].webView.clearMatches()
        isAddressFocused = false
        syncAddressFromTab(tabs[index])
    }

    fun closeTab(index: Int) {
        if (index !in tabs.indices) return
        if (tabs.size <= 1) {
            val soleTab = tabs[0]
            soleTab.webView.loadUrl(DEFAULT_HOME_URL)
            soleTab.url = DEFAULT_HOME_URL
            soleTab.title = "Home"
            addressInput = ""
            return
        }
        val removed = tabs.removeAt(index)
        removed.webView.stopLoading()
        removed.webView.destroy()
        currentTabIndex = currentTabIndex.coerceAtMost(tabs.lastIndex).coerceAtLeast(0)
        syncAddressFromTab(tabs.getOrNull(currentTabIndex))
    }

    fun closeAllTabs() {
        tabs.forEach { tab ->
            tab.webView.stopLoading()
            tab.webView.clearHistory()
            tab.webView.destroy()
        }
        tabs.clear()
        addNewTab(DEFAULT_HOME_URL)
        Toast.makeText(context, "All tabs closed", Toast.LENGTH_SHORT).show()
    }

    fun performSearch(rawInput: String) {
        val tab = activeTab ?: return
        val input = rawInput.trim()
        if (input.isEmpty()) return

        val targetUrl = when {
            input.startsWith("http://", ignoreCase = true) ||
                input.startsWith("https://", ignoreCase = true) ||
                input.startsWith("file://", ignoreCase = true) -> input
            !input.contains(" ") && (input.contains(".") || input.startsWith("localhost")) -> {
                "https://$input"
            }
            else -> buildSearchUrl(input, currentSearchEngine)
        }
        tab.webView.loadUrl(targetUrl)
        focusManager.clearFocus()
    }

    fun toggleDesktopMode() {
        val next = !isDesktopMode
        isDesktopMode = next
        settingsPrefs.edit { putBoolean(KEY_DESKTOP_MODE, next) }
        tabs.forEach { tab ->
            applyWebSettings(tab.webView, next, tab.isIncognito)
        }
        activeTab?.webView?.reload()
        Toast.makeText(
            context,
            if (next) "Desktop Mode Enabled" else "Mobile Mode Enabled",
            Toast.LENGTH_SHORT
        ).show()
    }

    // Buat tab pertama sekali saat screen dibuka
    LaunchedEffect(Unit) {
        if (tabs.isEmpty()) {
            addNewTab(initialUrl)
        }
    }

    // Bersihkan semua WebView saat meninggalkan BrowserScreen
    DisposableEffect(Unit) {
        onDispose {
            exitFullscreen()
            tabs.forEach { tab ->
                tab.webView.stopLoading()
                tab.webView.destroy()
            }
            tabs.clear()
        }
    }

    // Prioritas tombol Back: Find in Page -> Fullscreen -> WebView Back -> Kembali ke menu
    BackHandler {
        when {
            showFindBar -> {
                showFindBar = false
                findQuery = ""
                activeTab?.webView?.clearMatches()
            }
            fullscreenView != null -> {
                exitFullscreen()
            }
            activeTab?.webView?.canGoBack() == true -> {
                activeTab.webView.goBack()
            }
            else -> {
                onBack()
            }
        }
    }

    val pillColor = if (activeTab?.isIncognito == true) {
        Color(0xFF1F1B2E).copy(alpha = if (visualConfig.hasCustomBg) visualConfig.surfaceOpacity.coerceAtLeast(0.88f) else 1f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (visualConfig.hasCustomBg) visualConfig.surfaceOpacity else 1f)
    }
    val pillContentColor = when {
        activeTab?.isIncognito == true -> Color(0xFFEDE9FE)
        visualConfig.hasCustomBg -> Color.White
        else -> contentColorFor(MaterialTheme.colorScheme.surfaceContainer)
    }
    val menuContainerColor = if (visualConfig.hasCustomBg) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = visualConfig.surfaceOpacity.coerceIn(0.76f, 0.96f)
        )
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val effectiveBorder = cardBorder ?: BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    )

    NextBackgroundBox {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Progress Bar tipis di bagian atas WebView
                if (activeTab != null && activeTab.progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { activeTab.progress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = if (activeTab.isIncognito) ThreAccentOrange else MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent
                    )
                }

                // WebView Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (activeTab != null) {
                        AndroidView(
                            factory = { ctx ->
                                FrameLayout(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                            },
                            update = { container ->
                                val currentView = activeTab.webView
                                if (container.childCount != 1 || container.getChildAt(0) !== currentView) {
                                    container.removeAllViews()
                                    (currentView.parent as? ViewGroup)?.removeView(currentView)
                                    container.addView(
                                        currentView,
                                        FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Find in Page Bar (muncul saat dipilih dari menu)
                AnimatedVisibility(visible = showFindBar) {
                    Surface(
                        color = pillColor,
                        contentColor = pillContentColor,
                        border = effectiveBorder,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FindInPage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            BasicTextField(
                                value = findQuery,
                                onValueChange = { q ->
                                    findQuery = q
                                    if (q.isEmpty()) {
                                        activeTab?.webView?.clearMatches()
                                        findActiveIndex = 0
                                        findTotalMatches = 0
                                    } else {
                                        activeTab?.webView?.findAllAsync(q)
                                    }
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = pillContentColor),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (findQuery.isEmpty()) {
                                        Text(
                                            text = "Find in page...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = pillContentColor.copy(alpha = 0.55f)
                                        )
                                    }
                                    inner()
                                }
                            )
                            if (findQuery.isNotEmpty()) {
                                Text(
                                    text = "$findActiveIndex/$findTotalMatches",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pillContentColor.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = { activeTab?.webView?.findNext(false) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { activeTab?.webView?.findNext(true) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    showFindBar = false
                                    findQuery = ""
                                    activeTab?.webView?.clearMatches()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Find", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Bottom Search & Navigation Bar (tetap di bawah dengan gaya EnjoyTheme)
                Surface(
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Search Pill
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = pillColor,
                            contentColor = pillContentColor,
                            border = effectiveBorder,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp)
                            ) {
                                val currentUrl = activeTab?.url.orEmpty()
                                val statusIcon = when {
                                    activeTab?.isIncognito == true -> Icons.Filled.VisibilityOff
                                    currentUrl.startsWith("https://") -> Icons.Filled.Lock
                                    currentUrl == DEFAULT_HOME_URL -> Icons.Filled.Home
                                    currentUrl.startsWith("http://") -> Icons.Filled.Public
                                    else -> Icons.Filled.Search
                                }
                                val statusTint = when {
                                    activeTab?.isIncognito == true -> ThreAccentOrange
                                    currentUrl.startsWith("https://") -> ThreAccentMint
                                    currentUrl.startsWith("http://") -> ThreAccentOrange
                                    else -> pillContentColor.copy(alpha = 0.72f)
                                }

                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = statusTint,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(8.dp))

                                BasicTextField(
                                    value = addressInput,
                                    onValueChange = { addressInput = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = pillContentColor
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { performSearch(addressInput) }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { focusState ->
                                            isAddressFocused = focusState.isFocused
                                            if (!focusState.isFocused) {
                                                syncAddressFromTab(activeTab)
                                            }
                                        },
                                    decorationBox = { innerTextField ->
                                        if (addressInput.isEmpty()) {
                                            Text(
                                                text = if (activeTab?.isIncognito == true) {
                                                    "Private search ($currentSearchEngine)"
                                                } else {
                                                    "what do you think?!"
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = pillContentColor.copy(alpha = 0.55f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                )

                                // Clear Button (long-press: pilih Search Engine)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .combinedClickable(
                                            onClick = { addressInput = "" },
                                            onLongClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                showSearchEngineDialog = true
                                            }
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear (Long press: Search Engine)",
                                        tint = pillContentColor.copy(alpha = if (addressInput.isNotEmpty() || isAddressFocused) 0.9f else 0.45f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Tombol Tab Count (tap: Tab Manager, long-press: Bookmark halaman aktif)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = pillColor,
                            contentColor = pillContentColor,
                            border = effectiveBorder,
                            modifier = Modifier
                                .size(44.dp)
                                .combinedClickable(
                                    onClick = { showTabManager = true },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val tab = activeTab ?: return@combinedClickable
                                        if (tab.url != DEFAULT_HOME_URL && tab.url.isNotBlank()) {
                                            val added = saveBookmarkEntry(context, tab.url, tab.title.ifBlank { tab.url })
                                            Toast.makeText(
                                                context,
                                                if (added) "Bookmarked: ${tab.title}" else "URL already bookmarked",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            Toast.makeText(context, "Cannot bookmark homepage", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (activeTab?.isIncognito == true) ThreAccentOrange else pillContentColor
                                    ),
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = tabs.size.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (activeTab?.isIncognito == true) ThreAccentOrange else pillContentColor
                                        )
                                    }
                                }
                            }
                        }

                        // Tombol Forward (tap: Forward, long-press: History)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = pillColor,
                            contentColor = pillContentColor,
                            border = effectiveBorder,
                            modifier = Modifier
                                .size(44.dp)
                                .combinedClickable(
                                    onClick = {
                                        if (activeTab?.webView?.canGoForward() == true) {
                                            activeTab.webView.goForward()
                                        }
                                    },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showHistoryDialog = true
                                    }
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Forward (Long press: History)",
                                    tint = if (activeTab?.canGoForward == true) pillContentColor else pillContentColor.copy(alpha = 0.35f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Tombol Menu (⋮)
                        Box {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = pillColor,
                                contentColor = pillContentColor,
                                border = effectiveBorder,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clickable { showOverflowMenu = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "Menu",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                                shape = RoundedCornerShape(16.dp),
                                border = effectiveBorder,
                                containerColor = menuContainerColor
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Refresh") },
                                    leadingIcon = { Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        activeTab?.webView?.reload()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Back") },
                                    enabled = activeTab?.canGoBack == true,
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        activeTab?.webView?.goBack()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Open Home") },
                                    leadingIcon = { Icon(Icons.Filled.Home, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        activeTab?.webView?.loadUrl(DEFAULT_HOME_URL)
                                    }
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                DropdownMenuItem(
                                    text = { Text("New Tab") },
                                    leadingIcon = { Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        addNewTab(DEFAULT_HOME_URL, incognito = false)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("New Private Tab") },
                                    leadingIcon = { Icon(Icons.Filled.VisibilityOff, null, modifier = Modifier.size(18.dp), tint = ThreAccentOrange) },
                                    onClick = {
                                        showOverflowMenu = false
                                        addNewTab(DEFAULT_HOME_URL, incognito = true)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Find in Page") },
                                    leadingIcon = { Icon(Icons.Filled.FindInPage, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showFindBar = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share URL") },
                                    leadingIcon = { Icon(Icons.Filled.Share, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        val url = activeTab?.url
                                        if (!url.isNullOrBlank() && url != DEFAULT_HOME_URL) {
                                            shareText(context, url, activeTab.title)
                                        } else {
                                            Toast.makeText(context, "Nothing to share", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Search Engine ($currentSearchEngine)") },
                                    leadingIcon = { Icon(Icons.Filled.Search, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showSearchEngineDialog = true
                                    }
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                DropdownMenuItem(
                                    text = { Text("Add Bookmark") },
                                    leadingIcon = { Icon(Icons.Filled.BookmarkAdd, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        val tab = activeTab
                                        if (tab != null && tab.url != DEFAULT_HOME_URL && tab.url.isNotBlank()) {
                                            val added = saveBookmarkEntry(context, tab.url, tab.title.ifBlank { tab.url })
                                            Toast.makeText(
                                                context,
                                                if (added) "Bookmark saved" else "URL already bookmarked",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            Toast.makeText(context, "Cannot bookmark homepage", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("View Bookmarks") },
                                    leadingIcon = { Icon(Icons.Filled.Bookmarks, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showBookmarkDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("View History") },
                                    leadingIcon = { Icon(Icons.Filled.History, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showHistoryDialog = true
                                    }
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                DropdownMenuItem(
                                    text = { Text(if (isDesktopMode) "Switch to Mobile" else "Desktop Site") },
                                    leadingIcon = {
                                        Icon(
                                            if (isDesktopMode) Icons.Filled.Smartphone else Icons.Filled.DesktopWindows,
                                            null,
                                            modifier = Modifier.size(18.dp),
                                            tint = if (isDesktopMode) ThreAccentBlue else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        toggleDesktopMode()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAdBlockEnabled) "AdBlock: ON" else "AdBlock: OFF") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.Block,
                                            null,
                                            modifier = Modifier.size(18.dp),
                                            tint = if (isAdBlockEnabled) ThreAccentMint else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        val next = !isAdBlockEnabled
                                        isAdBlockEnabled = next
                                        settingsPrefs.edit { putBoolean(KEY_ADBLOCK_ENABLED, next) }
                                        activeTab?.webView?.reload()
                                        Toast.makeText(
                                            context,
                                            if (next) "AdBlock enabled" else "AdBlock disabled",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Clear Browsing Data") },
                                    leadingIcon = { Icon(Icons.Filled.DeleteOutline, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showClearDataDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Close Browser") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.Close,
                                            null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onBack()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Overlay Fullscreen Video (YouTube / HTML5)
            fullscreenView?.let { fsView ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                (fsView.parent as? ViewGroup)?.removeView(fsView)
                                addView(
                                    fsView,
                                    FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    // --- DIALOGS ---

    if (showTabManager) {
        AlertDialog(
            onDismissRequest = { showTabManager = false },
            title = { Text("Tab Manager (${tabs.size})", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(tabs, key = { _, tab -> tab.id }) { index, tab ->
                        val isSelected = index == currentTabIndex
                        NextCard(
                            cornerRadius = 14.dp,
                            border = if (isSelected) {
                                BorderStroke(1.5.dp, if (tab.isIncognito) ThreAccentOrange else MaterialTheme.colorScheme.primary)
                            } else {
                                cardBorder
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    switchTab(index)
                                    showTabManager = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (tab.isIncognito) Icons.Filled.VisibilityOff else Icons.Filled.Language,
                                    contentDescription = null,
                                    tint = if (tab.isIncognito) ThreAccentOrange else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tab.title.ifBlank { "New Tab" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (tab.url == DEFAULT_HOME_URL) "Home" else tab.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { closeTab(index) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close Tab", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        addNewTab(DEFAULT_HOME_URL, incognito = false)
                        showTabManager = false
                    }
                ) {
                    Text("New Tab")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            addNewTab(DEFAULT_HOME_URL, incognito = true)
                            showTabManager = false
                        }
                    ) {
                        Text("Private", color = ThreAccentOrange)
                    }
                    TextButton(
                        onClick = {
                            closeAllTabs()
                            showTabManager = false
                        }
                    ) {
                        Text("Close All", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )
    }

    if (showSearchEngineDialog) {
        AlertDialog(
            onDismissRequest = { showSearchEngineDialog = false },
            title = { Text("Search Engine", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SEARCH_ENGINES.forEach { engine ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    currentSearchEngine = engine
                                    settingsPrefs.edit { putString(KEY_SEARCH_ENGINE, engine) }
                                    showSearchEngineDialog = false
                                    Toast.makeText(context, "Search engine: $engine", Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            RadioButton(
                                selected = currentSearchEngine == engine,
                                onClick = null
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(engine, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSearchEngineDialog = false }) { Text("Close") }
            }
        )
    }

    if (showBookmarkDialog) {
        SavedItemsDialog(
            title = "Bookmarks",
            emptyMessage = "No bookmarks saved yet.",
            items = loadBookmarks(context),
            onDismiss = { showBookmarkDialog = false },
            onOpen = { item ->
                activeTab?.webView?.loadUrl(item.url)
                showBookmarkDialog = false
            },
            onOpenNewTab = { item ->
                addNewTab(item.url, incognito = activeTab?.isIncognito == true)
                showBookmarkDialog = false
            },
            onCopy = { item -> copyToClipboard(context, item.url) },
            onDelete = { item -> deleteBookmarkEntry(context, item.url) },
            onClearAll = {
                clearBookmarks(context)
                Toast.makeText(context, "All bookmarks cleared", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showHistoryDialog) {
        SavedItemsDialog(
            title = "History",
            emptyMessage = "No browsing history yet.",
            items = loadHistory(context),
            onDismiss = { showHistoryDialog = false },
            onOpen = { item ->
                activeTab?.webView?.loadUrl(item.url)
                showHistoryDialog = false
            },
            onOpenNewTab = { item ->
                addNewTab(item.url, incognito = activeTab?.isIncognito == true)
                showHistoryDialog = false
            },
            onCopy = { item -> copyToClipboard(context, item.url) },
            onDelete = { item -> deleteHistoryEntry(context, item.url) },
            onClearAll = {
                clearHistory(context)
                Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text("Clear Browsing Data", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This will clear WebView cache, cookies, and browsing history. Saved bookmarks will be kept.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        activeTab?.webView?.clearCache(true)
                        CookieManager.getInstance().removeAllCookies(null)
                        CookieManager.getInstance().flush()
                        clearHistory(context)
                        showClearDataDialog = false
                        Toast.makeText(context, "Cache, cookies & history cleared", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) { Text("Cancel") }
            }
        )
    }

    longPressLinkUrl?.let { targetUrl ->
        AlertDialog(
            onDismissRequest = { longPressLinkUrl = null },
            title = { Text("Link Options", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = targetUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    HorizontalDivider()
                    LinkOptionRow(Icons.Filled.OpenInNew, "Open in New Tab") {
                        addNewTab(targetUrl, incognito = false)
                        longPressLinkUrl = null
                    }
                    LinkOptionRow(Icons.Filled.VisibilityOff, "Open in Private Tab") {
                        addNewTab(targetUrl, incognito = true)
                        longPressLinkUrl = null
                    }
                    LinkOptionRow(Icons.Filled.ContentCopy, "Copy Link") {
                        copyToClipboard(context, targetUrl)
                        longPressLinkUrl = null
                    }
                    LinkOptionRow(Icons.Filled.Share, "Share Link") {
                        shareText(context, targetUrl, targetUrl)
                        longPressLinkUrl = null
                    }
                    LinkOptionRow(Icons.Filled.BookmarkAdd, "Add to Bookmarks") {
                        val added = saveBookmarkEntry(context, targetUrl, targetUrl)
                        Toast.makeText(
                            context,
                            if (added) "Link bookmarked" else "Already bookmarked",
                            Toast.LENGTH_SHORT
                        ).show()
                        longPressLinkUrl = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressLinkUrl = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun LinkOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SavedItemsDialog(
    title: String,
    emptyMessage: String,
    items: List<BrowserSavedItem>,
    onDismiss: () -> Unit,
    onOpen: (BrowserSavedItem) -> Unit,
    onOpenNewTab: (BrowserSavedItem) -> Unit,
    onCopy: (BrowserSavedItem) -> Unit,
    onDelete: (BrowserSavedItem) -> Unit,
    onClearAll: () -> Unit
) {
    var listState by remember(items) { mutableStateOf(items) }
    var filterQuery by remember { mutableStateOf("") }

    val filtered = remember(listState, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) listState
        else listState.filter { it.title.lowercase().contains(q) || it.url.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$title (${listState.size})", fontWeight = FontWeight.Bold) },
        text = {
            if (listState.isEmpty()) {
                Text(emptyMessage, style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (listState.size > 5) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            singleLine = true,
                            placeholder = { Text("Search $title...") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(filtered, key = { idx, item -> "${item.url}_$idx" }) { _, item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpen(item) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.url,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onOpenNewTab(item) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Filled.OpenInNew, contentDescription = "New Tab", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onCopy(item) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            onDelete(item)
                                            listState = listState.filterNot { it.url == item.url }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        dismissButton = {
            if (listState.isNotEmpty()) {
                TextButton(
                    onClick = {
                        onClearAll()
                        listState = emptyList()
                    }
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}

private fun buildSearchUrl(text: String, engine: String): String {
    val encoded = runCatching { URLEncoder.encode(text.trim(), "UTF-8") }
        .getOrDefault(text.trim().replace(" ", "+"))
    return when (engine) {
        "Bing" -> "https://bing.com/search?q=$encoded"
        "DuckDuckGo" -> "https://duckduckgo.com/?q=$encoded"
        "YouTube" -> "https://www.youtube.com/results?search_query=$encoded"
        "F-Droid" -> "https://search.f-droid.org/?q=$encoded"
        "APKMirror" -> "https://www.apkmirror.com/?post_type=app_release&searchtype=apk&bundles[]=apkm_bundles&bundles[]=apk_files&s=$encoded"
        else -> "https://google.com/search?q=$encoded"
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("url", text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}

private fun shareText(context: Context, url: String, title: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, url)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Link"))
}

private tailrec fun Context.findBrowserHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findBrowserHostActivity()
    else -> null
}

// --- JSON Storage + Migrasi Otomatis dari format lama ("," dan "|") ---

private fun loadJsonList(
    context: Context,
    prefsName: String,
    jsonKey: String,
    legacyKey: String
): MutableList<BrowserSavedItem> {
    val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    val rawJson = prefs.getString(jsonKey, null)
    val result = mutableListOf<BrowserSavedItem>()

    if (rawJson != null) {
        runCatching {
            val arr = JSONArray(rawJson)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url")
                if (url.isNotBlank()) {
                    result.add(
                        BrowserSavedItem(
                            title = obj.optString("title").ifBlank { url },
                            url = url,
                            timestamp = obj.optLong("ts", System.currentTimeMillis())
                        )
                    )
                }
            }
        }
        return result
    }

    // Migrasi sekali jalan dari format lama jika ada
    val legacy = prefs.getString(legacyKey, "").orEmpty()
    if (legacy.isNotBlank()) {
        legacy.split(",").forEach { entry ->
            val parts = entry.split("|", limit = 2)
            if (parts.size == 2 && parts[1].isNotBlank()) {
                result.add(BrowserSavedItem(title = parts[0].ifBlank { parts[1] }, url = parts[1]))
            }
        }
        saveJsonList(context, prefsName, jsonKey, result)
        prefs.edit { remove(legacyKey) }
    }
    return result
}

private fun saveJsonList(
    context: Context,
    prefsName: String,
    jsonKey: String,
    items: List<BrowserSavedItem>
) {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("title", item.title)
                put("url", item.url)
                put("ts", item.timestamp)
            }
        )
    }
    context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit {
        putString(jsonKey, arr.toString())
    }
}

private fun loadBookmarks(context: Context): List<BrowserSavedItem> =
    loadJsonList(context, PREFS_BOOKMARKS, KEY_BOOKMARK_JSON, KEY_BOOKMARK_LEGACY)

private fun saveBookmarkEntry(context: Context, url: String, title: String): Boolean {
    val list = loadJsonList(context, PREFS_BOOKMARKS, KEY_BOOKMARK_JSON, KEY_BOOKMARK_LEGACY)
    if (list.any { it.url == url }) return false
    list.add(0, BrowserSavedItem(title = title.ifBlank { url }, url = url))
    saveJsonList(context, PREFS_BOOKMARKS, KEY_BOOKMARK_JSON, list)
    return true
}

private fun deleteBookmarkEntry(context: Context, url: String) {
    val list = loadJsonList(context, PREFS_BOOKMARKS, KEY_BOOKMARK_JSON, KEY_BOOKMARK_LEGACY)
    list.removeAll { it.url == url }
    saveJsonList(context, PREFS_BOOKMARKS, KEY_BOOKMARK_JSON, list)
}

private fun clearBookmarks(context: Context) {
    context.getSharedPreferences(PREFS_BOOKMARKS, Context.MODE_PRIVATE).edit {
        remove(KEY_BOOKMARK_JSON)
        remove(KEY_BOOKMARK_LEGACY)
    }
}

private fun loadHistory(context: Context): List<BrowserSavedItem> =
    loadJsonList(context, PREFS_HISTORY, KEY_HISTORY_JSON, KEY_HISTORY_LEGACY)

private fun saveHistoryEntry(context: Context, title: String, url: String) {
    if (url.isBlank() || url.startsWith("file:///android_asset/")) return
    val list = loadJsonList(context, PREFS_HISTORY, KEY_HISTORY_JSON, KEY_HISTORY_LEGACY)
    list.removeAll { it.url == url }
    list.add(0, BrowserSavedItem(title = title.ifBlank { url }, url = url))
    val trimmed = if (list.size > MAX_HISTORY_ITEMS) list.take(MAX_HISTORY_ITEMS) else list
    saveJsonList(context, PREFS_HISTORY, KEY_HISTORY_JSON, trimmed)
}

private fun deleteHistoryEntry(context: Context, url: String) {
    val list = loadJsonList(context, PREFS_HISTORY, KEY_HISTORY_JSON, KEY_HISTORY_LEGACY)
    list.removeAll { it.url == url }
    saveJsonList(context, PREFS_HISTORY, KEY_HISTORY_JSON, list)
}

private fun clearHistory(context: Context) {
    context.getSharedPreferences(PREFS_HISTORY, Context.MODE_PRIVATE).edit {
        remove(KEY_HISTORY_JSON)
        remove(KEY_HISTORY_LEGACY)
    }
}