package com.tharindu.dlmanager.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.OutlinedTextFieldDefaults
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import androidx.activity.compose.BackHandler
import org.json.JSONObject
import kotlinx.coroutines.launch
import com.tharindu.dlmanager.webapp.pinSiteApp
import com.tharindu.dlmanager.webapp.loadSiteApp
import com.tharindu.dlmanager.webapp.SiteApp
import com.tharindu.dlmanager.webapp.SITE_INFO_SCRIPT
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import android.widget.Toast
import android.view.ViewGroup
import android.view.View
import android.app.Activity
import com.tharindu.dlmanager.data.Bookmarks
import com.tharindu.dlmanager.data.Bookmark
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.filled.Star
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.tharindu.dlmanager.download.Engine
import com.tharindu.dlmanager.download.RequestHeaders
import com.tharindu.dlmanager.download.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONTokener

private val MEDIA = setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "mp3", "m4a", "aac", "flac", "ogg", "wav")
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
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    onClose: () -> Unit,
    startUrl: String = "https://www.google.com",
    standalone: Boolean = false,
    onDownload: (url: String, headers: String) -> Unit
) {
    val focus = LocalFocusManager.current
    var pageUrl by rememberSaveable { mutableStateOf(startUrl) }
    var address by remember { mutableStateOf(pageUrl) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val found = remember { mutableStateListOf<String>() }
    var streams by remember { mutableStateOf(false) }
    var showFound by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val store = remember { Bookmarks(context) }
    var bookmarks by remember { mutableStateOf(store.all()) }
    var showBookmarks by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    val saved = bookmarks.any { it.url == pageUrl }
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    var install by remember { mutableStateOf<SiteApp?>(null) }

    fun prepareInstall() {
        val page = pageUrl
        webView?.evaluateJavascript(SITE_INFO_SCRIPT) { result ->
            val info = runCatching { JSONObject(JSONTokener(result).nextValue() as String) }
                .getOrDefault(JSONObject())
            Toast.makeText(context, "Reading site…", Toast.LENGTH_SHORT).show()
            scope.launch { install = withContext(Dispatchers.IO) { loadSiteApp(page, info) } }
        }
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

    BackHandler { webView?.takeIf { it.canGoBack() }?.goBack() ?: onClose() }

    // Players often set their source after the page has loaded, so keep looking.
    LaunchedEffect(webView) {
        while (true) {
            delay(2_000)
            webView?.evaluateJavascript(SCAN) { result ->
                (JSONTokener(result).nextValue() as? String)?.split('\n')?.forEach { add(it) }
            }
        }
    }

    DisposableEffect(Unit) { onDispose { webView?.destroy() } }

    Column(Modifier.fillMaxSize().background(Ground).systemBarsPadding().imePadding()) {
        if (!standalone) {
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconChip(Icons.Filled.Close, "Close browser", onClose)
                BasicTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(color = TextMain, fontSize = 14.sp),
                    cursorBrush = SolidColor(Lime),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        focus.clearFocus()
                        webView?.loadUrl(toUrl(address))
                    }),
                    decorationBox = { inner ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(22.dp))
                                .padding(start = 14.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.Lock, null,
                                tint = if (pageUrl.startsWith("https")) Lime else Muted,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(Modifier.weight(1f).padding(horizontal = 8.dp)) { inner() }
                            IconButton(onClick = {
                                if (saved) {
                                    removing = true
                                } else {
                                    val title = webView?.title?.takeIf { it.isNotBlank() } ?: pageUrl
                                    store.add(Bookmark(pageUrl, title))
                                    bookmarks = store.all()
                                }
                            }) {
                                if (saved) Icon(Icons.Filled.Star, "Remove bookmark", tint = Amber)
                                else Icon(Icons.Outlined.StarOutline, "Add bookmark", tint = Muted)
                            }
                        }
                    }
                )
                Box {
                    IconChip(Icons.Filled.MoreVert, "More", { menuOpen = true })
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = Raised) {
                        DropdownMenuItem(
                            text = { Text("Reload") },
                            leadingIcon = { Icon(Icons.Filled.Refresh, null) },
                            onClick = { menuOpen = false; webView?.reload() }
                        )
                        DropdownMenuItem(
                            text = { Text("Bookmarks") },
                            leadingIcon = { Icon(Icons.Outlined.Bookmarks, null) },
                            onClick = { menuOpen = false; showBookmarks = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to home screen") },
                            leadingIcon = { Icon(Icons.Outlined.AddToHomeScreen, null) },
                            onClick = { menuOpen = false; prepareInstall() }
                        )
                    }
                }
            }
        }
        if (loadProgress in 1..99) {
            LinearProgressIndicator(progress = { loadProgress / 100f }, modifier = Modifier.fillMaxWidth().height(3.dp), color = Lime, trackColor = Track)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                pageUrl = url
                                address = url
                                found.clear()
                                streams = false
                            }

                            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                                pageUrl = url
                                address = url
                            }

                            // Block app links such as intent:// which a WebView cannot open.
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                                request.url.scheme !in listOf("http", "https")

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
                        loadUrl(pageUrl)
                        webView = this
                    }
                }
            )
            if (found.isNotEmpty() || streams) {
                ExtendedFloatingActionButton(
                    onClick = { showFound = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    containerColor = Lime,
                    contentColor = OnLime,
                    shape = RoundedCornerShape(20.dp),
                    icon = { Icon(Icons.Filled.Download, "Found files") },
                    text = { Text("${found.size}") }
                )
            }
        }
    }

    install?.let { app ->
        var name by remember(app) { mutableStateOf(app.name) }
        AlertDialog(
            onDismissRequest = { install = null },
            title = { Text("Add to home screen?") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        app.icon.asImageBitmap(), contentDescription = null,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                    )
                    OutlinedTextField(
                        name, { name = it }, Modifier.padding(start = 12.dp),
                        label = { Text("Name") }, singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        if (!pinSiteApp(context, app.copy(name = name.trim()))) {
                            Toast.makeText(context, "This launcher cannot add shortcuts", Toast.LENGTH_SHORT).show()
                        }
                        install = null
                    }
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { install = null }) { Text("Cancel") } }
        )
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
            onDismiss = { showBookmarks = false }
        )
    }

    if (removing) {
        AlertDialog(
            onDismissRequest = { removing = false },
            title = { Text("Remove bookmark?") },
            confirmButton = {
                TextButton(onClick = {
                    store.remove(pageUrl)
                    bookmarks = store.all()
                    removing = false
                }) { Text("Remove", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { removing = false }) { Text("Cancel") } }
        )
    }

    if (showFound) {
        ModalBottomSheet(
            onDismissRequest = { showFound = false },
            containerColor = CardColor,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Found on this page", Modifier.weight(1f),
                        fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = Display
                    )
                    Text(
                        "${found.size} files", color = Lime, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Lime.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                found.forEach { url ->
                    val headers = remember(url) { headersFor(url) }
                    val size by produceState("…", url) {
                        value = withContext(Dispatchers.IO) {
                            runCatching { Engine.probe(url, RequestHeaders.decode(headers)) }
                                .map { if (it.total > 0) formatBytes(it.total) else "?" }
                                .getOrDefault("?")
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .glass(RoundedCornerShape(22.dp))
                            .clickable {
                                showFound = false
                                onDownload(url, headers)
                            }
                            .heightIn(min = 68.dp)
                            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val audio = extension(url) in setOf("mp3", "m4a", "aac", "flac", "ogg", "wav")
                        val tint = if (audio) Amber else Sky
                        Box(
                            Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(tint.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (audio) Icons.Outlined.MusicNote else Icons.Outlined.Movie, null,
                                tint = tint, modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp, end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                Engine.fileName(null, url),
                                maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                (if (audio) "Audio" else "Video") + " · " + size,
                                color = Muted, fontSize = 12.sp
                            )
                        }
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(Lime),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Outlined.FileDownload, "Download", tint = OnLime, modifier = Modifier.size(20.dp)) }
                    }
                }
                if (streams) {
                    Text("This page also uses a stream (HLS/DASH), which is not supported yet.", color = Amber, fontSize = 13.sp)
                }
            }
        }
    }
}
