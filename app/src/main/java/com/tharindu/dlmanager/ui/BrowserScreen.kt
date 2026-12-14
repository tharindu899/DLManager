package com.tharindu.dlmanager.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import androidx.activity.compose.BackHandler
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
fun BrowserScreen(onClose: () -> Unit, onDownload: (url: String, headers: String) -> Unit) {
    val focus = LocalFocusManager.current
    var pageUrl by rememberSaveable { mutableStateOf("https://www.google.com") }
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
        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close browser") }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                trailingIcon = {
                    IconButton(onClick = {
                        if (saved) {
                            removing = true
                        } else {
                            val title = webView?.title?.takeIf { it.isNotBlank() } ?: pageUrl
                            store.add(Bookmark(pageUrl, title))
                            bookmarks = store.all()
                        }
                    }) {
                        if (saved) Icon(Icons.Filled.Star, "Remove bookmark", tint = Lime)
                        else Icon(Icons.Outlined.StarOutline, "Add bookmark")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    focus.clearFocus()
                    webView?.loadUrl(toUrl(address))
                })
            )
            IconButton(onClick = { webView?.reload() }) { Icon(Icons.Filled.Refresh, "Reload") }
            IconButton(onClick = { showBookmarks = true }) { Icon(Icons.Outlined.Bookmarks, "Bookmarks") }
        }
        if (loadProgress in 1..99) {
            LinearProgressIndicator(progress = { loadProgress / 100f }, modifier = Modifier.fillMaxWidth(), trackColor = Track)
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
                            override fun onProgressChanged(view: WebView, newProgress: Int) {
                                loadProgress = newProgress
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
                    icon = { Icon(Icons.Filled.Download, "Found files") },
                    text = { Text("${found.size}") }
                )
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
        ModalBottomSheet(onDismissRequest = { showFound = false }, containerColor = CardColor) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("${found.size} files found", fontSize = 18.sp, fontWeight = FontWeight.Bold)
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(Raised)
                            .clickable {
                                showFound = false
                                onDownload(url, headers)
                            }
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            Engine.fileName(null, url), Modifier.weight(1f).padding(end = 12.dp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp
                        )
                        Text(size, color = Muted, fontSize = 13.sp)
                    }
                }
                if (streams) {
                    Text("This page also uses a stream (HLS/DASH), which is not supported yet.", color = Amber, fontSize = 13.sp)
                }
            }
        }
    }
}
