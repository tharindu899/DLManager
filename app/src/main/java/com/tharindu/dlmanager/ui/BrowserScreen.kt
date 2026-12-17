package com.tharindu.dlmanager.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.tharindu.dlmanager.data.Bookmark
import com.tharindu.dlmanager.data.Bookmarks
import com.tharindu.dlmanager.download.Engine
import com.tharindu.dlmanager.download.RequestHeaders
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.webapp.SITE_INFO_SCRIPT
import com.tharindu.dlmanager.webapp.SiteApp
import com.tharindu.dlmanager.webapp.loadSiteApp
import com.tharindu.dlmanager.webapp.pinSiteApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONTokener

const val HOME_PAGE = "https://www.google.com"

/**
 * A normal Chrome browser string. The WebView default says "wv", which makes some sites
 * (sign-in pages, video sites, Cloudflare checks) refuse to work or show a broken page.
 */
private fun browserAgent(context: android.content.Context, desktop: Boolean): String {
    val default = android.webkit.WebSettings.getDefaultUserAgent(context)
    if (desktop) {
        val chrome = Regex("Chrome/[\\d.]+").find(default)?.value ?: "Chrome/120.0.0.0"
        return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) $chrome Safari/537.36"
    }
    return default.replace("; wv", "").replace(Regex("Version/[\\d.]+ "), "")
}

private val MEDIA = setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "mp3", "m4a", "aac", "flac", "ogg", "wav")
/** Hands the name shown in the found list to the New download sheet. */
object NameHint { var name: String? = null }

private val STREAMS = setOf("m3u8", "mpd")

private fun extension(url: String) =
    url.substringBefore('?').substringBefore('#').substringAfterLast('/').substringAfterLast('.', "").lowercase()

private fun toUrl(input: String): String {
    val text = input.trim()
    return when {
        text.startsWith("http://") || text.startsWith("https://") -> text
        '.' in text && ' ' !in text -> "https://$text"
        else -> "https://www.google.com/search?q=" + java.net.URLEncoder.encode(text, "UTF-8")
    }
}

private const val SCAN = "(function(){return Array.from(document.querySelectorAll('video,audio,source'))" +
    ".map(function(e){return e.currentSrc||e.src}).filter(function(s){return s&&s.indexOf('http')===0}).join('\\n')})()"

/** [onDownload] receives the link and the headers the browser would have sent for it. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    onClose: () -> Unit,
    startUrl: String = HOME_PAGE,
    standalone: Boolean = false,
    /** Called with each page the browser is on, so the dock can reopen it later. */
    onPage: (String) -> Unit = {},
    /** Called with false while the bars are folded away, so the dock can follow. */
    onBars: (Boolean) -> Unit = {},
    onDownload: (url: String, headers: String) -> Unit
) {
    val focus = LocalFocusManager.current
    // The browser opens on a start canvas; a page only loads once something is chosen.
    var showStart by rememberSaveable { mutableStateOf(!standalone && startUrl == HOME_PAGE) }
    val fromStart = remember { showStart }
    var pageUrl by rememberSaveable { mutableStateOf(startUrl) }
    var address by remember { mutableStateOf(if (showStart) "" else pageUrl) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val found = remember { mutableStateListOf<String>() }
    var streams by remember { mutableStateOf(false) }
    var showFound by remember { mutableStateOf(false) }
    var panelOpen by rememberSaveable { mutableStateOf(true) }
    val context = LocalContext.current
    val store = remember { Bookmarks(context) }
    var bookmarks by remember { mutableStateOf(store.all()) }
    var showBookmarks by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    val saved = !showStart && bookmarks.any { it.url == pageUrl }
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    // The address bar and toolbar fold away while the page is scrolled down and return on scrolling up.
    var barsShown by remember { mutableStateOf(true) }
    val toggledAt = remember { LongArray(1) }
    val barsOpen = barsShown || showStart || editing
    LaunchedEffect(barsOpen) { onBars(barsOpen) }
    var canBack by remember { mutableStateOf(false) }
    var canForward by remember { mutableStateOf(false) }
    var install by remember { mutableStateOf<SiteApp?>(null) }
    var desktop by rememberSaveable { mutableStateOf(false) }
    // Answer for the page's "choose a file" button.
    var fileCallback by remember { mutableStateOf<android.webkit.ValueCallback<Array<android.net.Uri>>?>(null) }
    val fileChooser = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        fileCallback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data))
        fileCallback = null
    }

    fun go(input: String) {
        val url = toUrl(input)
        showStart = false
        pageUrl = url
        address = url
        onPage(url)
        webView?.loadUrl(url)
    }

    fun prepareInstall() {
        if (showStart) return
        val page = pageUrl
        webView?.evaluateJavascript(SITE_INFO_SCRIPT) { result ->
            val info = runCatching { JSONObject(JSONTokener(result).nextValue() as String) }
                .getOrDefault(JSONObject())
            Toast.makeText(context, "Reading site…", Toast.LENGTH_SHORT).show()
            scope.launch { install = withContext(Dispatchers.IO) { loadSiteApp(page, info) } }
        }
    }

    fun bookmarkPage() {
        if (showStart) return
        val title = webView?.title?.takeIf { it.isNotBlank() } ?: pageUrl
        store.add(Bookmark(pageUrl, title))
        bookmarks = store.all()
    }

    fun add(url: String) {
        val ext = extension(url)
        if (ext in STREAMS) streams = true
        if (ext in MEDIA && url !in found && found.size < 20) found.add(url)
    }

    fun headersFor(url: String) = RequestHeaders.encode(
        buildMap {
            webView?.settings?.userAgentString?.let { put("User-Agent", it) }
            CookieManager.getInstance().getCookie(Engine.unwrap(url))?.let { put("Cookie", it) }
            put("Referer", pageUrl)
        }
    )

    BackHandler {
        val view = webView
        when {
            showStart -> onClose()
            view != null && view.canGoBack() -> view.goBack()
            fromStart -> { showStart = true; address = ""; onPage(HOME_PAGE) }
            else -> onClose()
        }
    }

    // Players often set their source after the page has loaded, so keep looking.
    LaunchedEffect(webView) {
        while (true) {
            delay(2_000)
            webView?.evaluateJavascript(SCAN) { result ->
                (JSONTokener(result).nextValue() as? String)?.split('\n')?.forEach { add(it) }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onBars(true)
            // A video left full screen would keep its black view and hidden bars.
            webView?.webChromeClient?.onHideCustomView()
            webView?.destroy()
        }
    }

    Column(
        Modifier.fillMaxSize().background(C.bg)
            .then(if (standalone) Modifier.navigationBarsPadding() else Modifier)
            .imePadding()
    ) {
        if (standalone) Box(Modifier.fillMaxWidth().statusBarsPadding())
        if (!standalone) {
            // The status bar area stays painted when the bar folds away.
            Box(Modifier.fillMaxWidth().background(C.bg).statusBarsPadding())
            AnimatedVisibility(
                visible = barsOpen,
                enter = expandVertically(tween(240)) + fadeIn(tween(240)),
                exit = shrinkVertically(tween(240)) + fadeOut(tween(160))
            ) {
            Row(
                Modifier.fillMaxWidth().background(C.bg)
                    .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Show a short address until the field is being edited.
                val shown = if (editing) address else shortUrl(address)
                BasicTextField(
                    value = shown,
                    onValueChange = { address = it },
                    modifier = Modifier.weight(1f).onFocusChanged { editing = it.isFocused },
                    singleLine = true,
                    textStyle = TextStyle(color = C.text, fontSize = 14.sp, fontFamily = Sans, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(C.acc),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        focus.clearFocus()
                        go(address)
                    }),
                    decorationBox = { input ->
                        Row(
                            Modifier.height(50.dp).panel(C.surf, C.line, 18.dp).padding(start = 14.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val secure = pageUrl.startsWith("https://")
                            Icon(
                                if (showStart || secure) Icons.Outlined.Language else Icons.Outlined.Info,
                                if (secure) "Secure page" else "Not secure",
                                Modifier.size(20.dp),
                                tint = if (showStart || secure) C.cyan else C.warn
                            )
                            Box(Modifier.weight(1f).padding(start = 12.dp)) {
                                if (shown.isEmpty()) Txt("Search or paste a link", color = C.sub, size = 14, weight = FontWeight.Medium)
                                input()
                            }
                            IconBtn(
                                if (saved) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                if (saved) "Remove bookmark" else "Add bookmark",
                                { if (saved) removing = true else bookmarkPage() },
                                tint = C.warn, color = Color.Transparent, border = Color.Transparent,
                                size = 42.dp, iconSize = 20.dp
                            )
                        }
                    }
                )
                Box {
                    IconBtn(Icons.Filled.MoreVert, "More", { menuOpen = true }, size = 50.dp)
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = C.surf,
                        border = BorderStroke(1.dp, C.line)
                    ) {
                        MenuItem("Reload", Icons.Filled.Refresh) { menuOpen = false; webView?.reload() }
                        MenuItem("Bookmarks", Icons.Outlined.Bookmarks) { menuOpen = false; showBookmarks = true }
                        MenuItem("Copy page link", Icons.Outlined.ContentCopy) { menuOpen = false; copyLink(context, pageUrl) }
                        MenuItem("Add to home screen", Icons.Outlined.AddToHomeScreen) { menuOpen = false; prepareInstall() }
                        MenuItem(
                            if (desktop) "Mobile site" else "Desktop site",
                            Icons.Outlined.DesktopWindows
                        ) {
                            menuOpen = false
                            desktop = !desktop
                            webView?.let {
                                it.settings.userAgentString = browserAgent(context, desktop)
                                it.reload()
                            }
                        }
                    }
                }
            }
            }
        }
        // Keeps its space so the page does not jump when loading ends.
        Box(Modifier.fillMaxWidth().height(3.dp)) {
            if (loadProgress in 1..99) {
                Box(Modifier.fillMaxSize().background(C.track))
                Box(Modifier.fillMaxWidth(loadProgress / 100f).fillMaxHeight().background(C.acc))
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                // The blank web view is drawn black in dark mode: keep it hidden behind the start page.
                modifier = Modifier.fillMaxSize().alpha(if (showStart) 0f else 1f),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        // Many sites refuse a default WebView, or break on its defaults.
                        settings.userAgentString = browserAgent(context, desktop)
                        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.mediaPlaybackRequiresUserGesture = false
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                            val dy = scrollY - oldScrollY
                            val now = android.os.SystemClock.uptimeMillis()
                            if (scrollY <= 8) {
                                if (!barsShown) { barsShown = true; toggledAt[0] = now }
                            } else if (now - toggledAt[0] > 450) {
                                // Resizing the page moves it a little; only real swipes count.
                                if (dy > 14 && barsShown) { barsShown = false; toggledAt[0] = now }
                                else if (dy < -14 && !barsShown) { barsShown = true; toggledAt[0] = now }
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                pageUrl = url
                                address = url
                                onPage(url)
                                barsShown = true
                                toggledAt[0] = android.os.SystemClock.uptimeMillis()
                                found.clear()
                                streams = false
                            }

                            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                                // Single-page sites change the address without loading a new page.
                                if (url != pageUrl) {
                                    found.clear()
                                    streams = false
                                }
                                pageUrl = url
                                address = url
                                onPage(url)
                                canBack = view.canGoBack()
                                canForward = view.canGoForward()
                            }

                            // Web links load here. App links are handled, or ignored when nothing can open them.
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                val uri = request.url
                                when (uri.scheme?.lowercase()) {
                                    "http", "https" -> return false
                                    "magnet" -> onDownload(uri.toString(), "")
                                    "intent" -> runCatching {
                                        android.content.Intent.parseUri(uri.toString(), android.content.Intent.URI_INTENT_SCHEME)
                                            .getStringExtra("browser_fallback_url")
                                    }.getOrNull()?.takeIf { it.startsWith("http") }?.let { view.loadUrl(it) }
                                    "tel", "mailto", "sms" -> runCatching {
                                        context.startActivity(
                                            android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                                return true
                            }

                            // Called off the main thread.
                            override fun shouldInterceptRequest(
                                view: WebView,
                                request: WebResourceRequest
                            ): WebResourceResponse? {
                                val url = request.url.toString()
                                view.post { add(url) }
                                return null
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            private var fullScreen: View? = null

                            override fun onProgressChanged(view: WebView, newProgress: Int) {
                                loadProgress = newProgress
                            }

                            override fun onShowFileChooser(
                                view: WebView,
                                callback: android.webkit.ValueCallback<Array<android.net.Uri>>,
                                params: FileChooserParams
                            ): Boolean {
                                fileCallback?.onReceiveValue(null)
                                fileCallback = callback
                                return try {
                                    fileChooser.launch(params.createIntent())
                                    true
                                } catch (e: Exception) {
                                    fileCallback = null
                                    callback.onReceiveValue(null)
                                    false
                                }
                            }

                            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                                val window = (context as? Activity)?.window ?: return
                                fullScreen = view
                                (window.decorView as ViewGroup).addView(
                                    view, ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                )
                                view.setBackgroundColor(android.graphics.Color.BLACK)
                                WindowCompat.getInsetsController(window, view).apply {
                                    systemBarsBehavior =
                                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                                    hide(WindowInsetsCompat.Type.systemBars())
                                }
                            }

                            override fun onHideCustomView() {
                                val window = (context as? Activity)?.window ?: return
                                fullScreen?.let { (window.decorView as ViewGroup).removeView(it) }
                                fullScreen = null
                                WindowCompat.getInsetsController(window, window.decorView)
                                    .show(WindowInsetsCompat.Type.systemBars())
                            }
                        }
                        // Fired when the server answers with a file instead of a page.
                        setDownloadListener { url, _, _, _, _ ->
                            if (url.startsWith("http")) onDownload(url, headersFor(url))
                        }
                        if (!showStart) loadUrl(pageUrl)
                        webView = this
                    }
                }
            )
            if (showStart) {
                StartPage(bookmarks, onGo = { go(it) }, modifier = Modifier.fillMaxSize())
            }
            // A pinned site has no toolbar, so found files get a floating button.
            if (standalone && (found.isNotEmpty() || streams)) {
                Row(
                    Modifier.align(Alignment.BottomEnd).padding(16.dp).height(48.dp)
                        .panel(C.acc, radius = 16.dp)
                        .clickable { showFound = true }
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Download, "Found files", tint = C.onAcc)
                    Txt("${found.size}", color = C.onAcc, mono = true, weight = FontWeight.Bold)
                }
            }
        }
        if (!standalone) {
            if (found.isNotEmpty() || streams) {
                FoundPanel(
                    found = found,
                    streams = streams,
                    open = panelOpen,
                    onToggle = { panelOpen = !panelOpen },
                    onAll = { showFound = true },
                    pageTitle = webView?.title.orEmpty(),
                    headersFor = ::headersFor,
                    onPick = { url, headers, name ->
                        NameHint.name = name
                        onDownload(url, headers)
                    }
                )
            }
            AnimatedVisibility(
                visible = barsOpen,
                enter = expandVertically(tween(240)) + fadeIn(tween(240)),
                exit = shrinkVertically(tween(240)) + fadeOut(tween(160))
            ) {
            Column {
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.line))
            // The dock below this bar is the app's own; this one belongs to the page.
            Row(Modifier.fillMaxWidth().background(C.bg).padding(horizontal = 8.dp)) {
                ToolBtn(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Back", C.text, Modifier.weight(1f), { webView?.goBack() }, enabled = canBack)
                ToolBtn(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Forward", C.text, Modifier.weight(1f), { webView?.goForward() }, enabled = canForward)
                ToolBtn(Icons.Filled.Refresh, "Reload", C.ok, Modifier.weight(1f), { webView?.reload() })
                ToolBtn(Icons.Outlined.Home, "Home", C.blue, Modifier.weight(1f), { focus.clearFocus(); showStart = true; address = ""; onPage(HOME_PAGE) })
                ToolBtn(
                    if (saved) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    "Bookmark", C.warn, Modifier.weight(1f),
                    { if (saved) removing = true else bookmarkPage() }
                )
            }
            }
            }
        }
    }

    install?.let { app ->
        var name by remember(app) { mutableStateOf(app.name) }
        ConfirmSheet(
            title = "Add to home screen",
            confirm = "Add shortcut",
            icon = Icons.Filled.Add,
            enabled = name.isNotBlank(),
            onDismiss = { install = null },
            onConfirm = {
                if (!pinSiteApp(context, app.copy(name = name.trim()))) {
                    Toast.makeText(context, "This launcher cannot add shortcuts", Toast.LENGTH_SHORT).show()
                }
                install = null
            }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    app.icon.asImageBitmap(), contentDescription = null,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(15.dp))
                )
                Field("Name", name, { name = it }, Icons.Outlined.Home, Modifier.weight(1f).padding(start = 12.dp))
            }
            NoteRow(shortUrl(app.startUrl), "Opens full screen, downloads come here") {
                Icon(Icons.Outlined.Language, null, tint = C.sub)
            }
        }
    }

    if (showBookmarks) {
        BookmarksSheet(
            items = bookmarks,
            onOpen = {
                showBookmarks = false
                webView?.loadUrl(it.url)
            },
            onDelete = {
                store.remove(it.url)
                bookmarks = store.all()
            },
            onDismiss = { showBookmarks = false },
            onAdd = if (saved) null else ({ bookmarkPage() })
        )
    }

    if (removing) {
        val title = bookmarks.firstOrNull { it.url == pageUrl }?.title ?: pageUrl
        ConfirmSheet(
            title = "Remove bookmark?",
            confirm = "Remove",
            cancel = "Keep",
            kind = Kind.DANGER,
            icon = Icons.Outlined.Delete,
            onDismiss = { removing = false },
            onConfirm = {
                store.remove(pageUrl)
                bookmarks = store.all()
                removing = false
            }
        ) {
            NoteRow(title, shortUrl(pageUrl)) { Icon(Icons.Filled.Star, null, tint = C.warn) }
        }
    }

    if (showFound) {
        AppSheet(
            "Found on this page",
            onDismiss = { showFound = false },
            end = { Tag(if (found.size == 1) "1 file" else "${found.size} files") }
        ) {
            if (found.isEmpty()) {
                Txt("Nothing found yet. Play the video or audio, then look again.", color = C.sub, lines = 3)
            }
            found.forEach { url ->
                FoundRow(
                    url = url,
                    pageTitle = webView?.title.orEmpty(),
                    headers = remember(url) { headersFor(url) },
                    onPick = { u, h, name ->
                        showFound = false
                        NameHint.name = name
                        onDownload(u, h)
                    },
                    background = C.surf2
                )
            }
            if (streams) {
                Notice(Icons.Outlined.ErrorOutline, "Streams (HLS/DASH) are not supported yet.", C.warn, C.warnSoft)
            }
        }
    }
}

@Composable
private fun MenuItem(label: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Txt(label, weight = FontWeight.Bold) },
        leadingIcon = { Icon(icon, null, Modifier.size(18.dp), tint = C.text) },
        onClick = onClick
    )
}

private val QUICK_SITES = listOf(
    "Google" to HOME_PAGE,
    "YouTube" to "https://www.youtube.com",
    "DuckDuckGo" to "https://duckduckgo.com"
)

/** The canvas shown before any page is loaded: search box, quick sites and bookmarks. */
@Composable
private fun StartPage(bookmarks: List<Bookmark>, onGo: (String) -> Unit, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    Column(
        modifier.background(C.bg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Tile(Icons.Outlined.Language, C.acc, C.accSoft, size = 52.dp)
        Txt("Browse", size = 22, weight = FontWeight.ExtraBold)
        Txt("Search or paste a link. Files found on a page show up under Files.", color = C.sub, lines = 3)
        Field("Search or link", query, { query = it }, Icons.Outlined.Search)
        WideButton(
            "Go", Modifier.fillMaxWidth(),
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            enabled = query.isNotBlank(),
            onClick = { onGo(query) }
        )
        Caption("Quick sites")
        QUICK_SITES.forEach { (title, url) -> StartLink(title, shortUrl(url)) { onGo(url) } }
        if (bookmarks.isNotEmpty()) {
            Caption("Bookmarks")
            bookmarks.take(12).forEach { StartLink(it.title, shortUrl(it.url)) { onGo(it.url) } }
        }
    }
}

@Composable
private fun StartLink(title: String, note: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().panel(C.surf2, radius = 14.dp).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Tile(Icons.Outlined.Language, C.acc, C.accSoft, size = 38.dp)
        Column(Modifier.weight(1f)) {
            Txt(title, weight = FontWeight.ExtraBold)
            Txt(note, size = 11, color = C.sub, mono = true)
        }
    }
}


/** One file found on the page: icon, name, size and a download button. The name and size come from a quick probe. */
@Composable
private fun FoundRow(
    url: String,
    pageTitle: String,
    headers: String,
    onPick: (url: String, headers: String, name: String) -> Unit,
    background: androidx.compose.ui.graphics.Color,
    compact: Boolean = false
) {
    val urlName = Engine.fileName(null, url)
    val info by produceState(urlName to "…", url) {
        value = withContext(Dispatchers.IO) {
            runCatching { Engine.probe(url, RequestHeaders.decode(headers)) }
                .map {
                    Engine.betterName(it.fileName, pageTitle) to
                        (if (it.total > 0) formatBytes(it.total) else "?")
                }
                .getOrDefault(urlName to "?")
        }
    }
    val name = info.first
    val size = info.second
    val kind = fileKind(name)
    val pick = { onPick(url, headers, name) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(background)
            .clickable(onClick = pick)
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Tile(kind.icon, kind.tint, kind.soft, size = 44.dp)
        Column(Modifier.weight(1f)) {
            Txt(name, size = 14, weight = FontWeight.Bold, lines = if (compact) 1 else 2)
            Txt(if (compact) size else "${kind.label} · $size · ${url.substringAfter("://").substringBefore('/')}", size = 12, color = C.sub, mono = true)
        }
        IconBtn(Icons.Filled.Download, "Download", pick, tint = C.onAcc, color = C.acc, border = C.acc, size = 44.dp)
    }
}

/** Files found on the page, as a rounded panel over the toolbar. Tap the title to fold it. */
@Composable
private fun FoundPanel(
    found: List<String>,
    streams: Boolean,
    open: Boolean,
    onToggle: () -> Unit,
    onAll: () -> Unit,
    pageTitle: String,
    headersFor: (String) -> String,
    onPick: (url: String, headers: String, name: String) -> Unit
) {
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(C.surf).border(1.dp, C.line, shape)
            .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Txt("Found files", Modifier.weight(1f), size = 17, weight = FontWeight.ExtraBold)
            Txt("${found.size}", size = 15, weight = FontWeight.Bold, mono = true)
            Icon(
                if (open) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                if (open) "Fold" else "Unfold", Modifier.size(20.dp), tint = C.sub
            )
        }
        if (open) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                found.take(3).forEach { url ->
                    FoundRow(url, pageTitle, remember(url) { headersFor(url) }, onPick, background = C.surf, compact = true)
                }
            }
            if (found.size > 3) {
                Txt(
                    "Show all ${found.size}",
                    Modifier.fillMaxWidth().clickable(onClick = onAll).padding(top = 8.dp, bottom = 4.dp),
                    size = 12, weight = FontWeight.ExtraBold, color = C.acc, align = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            if (streams) {
                Txt("Streams (HLS/DASH) are not supported yet.", Modifier.padding(top = 6.dp), size = 11, color = C.warn, lines = 2)
            }
        }
    }
}
