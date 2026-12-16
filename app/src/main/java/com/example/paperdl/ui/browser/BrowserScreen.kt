package com.example.paperdl.ui.browser

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.example.paperdl.data.*
import com.example.paperdl.ui.components.*
import com.example.paperdl.ui.theme.*
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.viewinterop.AndroidView

private class Found(val url: String, val name: String, val ua: String = "")

private val MEDIA_EXT = setOf("mp4", "mkv", "webm", "avi", "mov", "mp3", "m4a", "zip", "rar", "7z", "apk", "pdf", "iso")

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(engine: DownloadEngine, appSettings: AppSettings) {
    val c = Paper.colors
    val ctx = LocalContext.current
    var address by rememberSaveable { mutableStateOf("https://www.google.com") }
    var canGoBack by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var panelOpen by remember { mutableStateOf(true) }
    val found = remember { mutableStateListOf<Found>() }

    val web = remember {
        WebView(ctx).apply {
            this.settings.javaScriptEnabled = true
            this.settings.domStorageEnabled = true
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    loading = true
                    if (url != null) address = url
                    found.clear()
                    canGoBack = view?.canGoBack() == true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    loading = false
                    canGoBack = view?.canGoBack() == true
                }

                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                    val u = request?.url?.toString() ?: return null
                    val ext = u.substringBefore('?').substringAfterLast('.', "").lowercase()
                    if (ext in MEDIA_EXT) {
                        view?.post { if (found.none { it.url == u }) found.add(Found(u, URLUtil.guessFileName(u, null, null))) }
                    }
                    return null
                }
            }
            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                post {
                    if (found.none { it.url == url }) found.add(Found(url, URLUtil.guessFileName(url, contentDisposition, mimetype), userAgent ?: ""))
                }
            }
            loadUrl(address)
        }
    }
    DisposableEffect(Unit) { onDispose { web.destroy() } }
    BackHandler(enabled = canGoBack) { web.goBack() }

    fun go() {
        val t = address.trim()
        val url = when {
            t.startsWith("http://") || t.startsWith("https://") -> t
            t.contains('.') && !t.contains(' ') -> "https://$t"
            else -> "https://www.google.com/search?q=" + Uri.encode(t)
        }
        web.loadUrl(url)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PaperCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(Modifier.height(52.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = c.teal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = address, onValueChange = { address = it }, singleLine = true,
                    textStyle = TextStyle(color = c.ink, fontSize = 15.sp),
                    cursorBrush = SolidColor(c.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { go() }),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { web.reload() }) { Icon(Icons.Outlined.Refresh, contentDescription = "Reload", tint = c.muted) }
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = c.accent, trackColor = c.border)

        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(factory = { web }, modifier = Modifier.fillMaxSize())
            if (found.isNotEmpty()) {
                PaperCard(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { panelOpen = !panelOpen }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, tint = c.accent)
                        Spacer(Modifier.width(10.dp))
                        Text("${found.size} downloads found", color = c.ink, fontFamily = Paper.heading, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(if (panelOpen) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess, contentDescription = null, tint = c.muted)
                    }
                    if (panelOpen) {
                        Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            found.toList().forEach { f ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(f.name, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(f.url.substringAfter("://").substringBefore('/'), color = c.muted, fontSize = 12.sp, maxLines = 1)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Button(
                                        onClick = {
                                            engine.add(
                                                f.url, f.name, appSettings.connections.value, false, appSettings.wifiOnly.value,
                                                userAgent = f.ua.ifBlank { web.settings.userAgentString ?: "" },
                                                cookie = CookieManager.getInstance().getCookie(f.url) ?: "",
                                                referer = web.url ?: "",
                                            )
                                            Toast.makeText(ctx, "Added to downloads", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                        modifier = Modifier.height(40.dp),
                                    ) { Text("Download", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
