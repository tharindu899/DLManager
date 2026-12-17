package com.tharindu.dlmanager.ui

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tharindu.dlmanager.BuildConfig
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.DownloadType
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.download.Engine
import com.tharindu.dlmanager.data.Status
import com.tharindu.dlmanager.download.DownloadService
import com.tharindu.dlmanager.download.Scheduler
import com.tharindu.dlmanager.download.Segment
import com.tharindu.dlmanager.download.Storage
import com.tharindu.dlmanager.download.TorrentStats
import com.tharindu.dlmanager.download.addDownload
import com.tharindu.dlmanager.download.torrentStateLabel
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.download.formatPair
import com.tharindu.dlmanager.download.formatTime
import com.tharindu.dlmanager.download.formatWhen
import com.tharindu.dlmanager.update.UpdateState
import com.tharindu.dlmanager.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.tharindu.dlmanager.download.addTorrent
import com.tharindu.dlmanager.download.isTorrentLink


private enum class Show { ACTIVE, TORRENTS, QUEUED, DONE }

private enum class Sort(val label: String) { NEWEST("Newest"), NAME("Name"), SIZE("Size"), PROGRESS("Progress") }

/** The four pages of the bottom dock. */
enum class Tab { DOWNLOADS, BROWSER, SCHEDULE, SETTINGS }

/** [sharedUrl] is a link received from another app's share menu. */
@Composable
fun HomeScreen(
    sharedUrl: String?,
    onSharedUrlUsed: () -> Unit,
    sharedTorrent: ByteArray? = null,
    onSharedTorrentUsed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { AppDatabase.get(context).downloads() }
    val flow = remember { dao.observe() }
    val items by flow.collectAsStateWithLifecycle(emptyList<Download>())
    val speeds by DownloadService.speeds.collectAsStateWithLifecycle()
    val history by DownloadService.history.collectAsStateWithLifecycle()
    val torrentStats by DownloadService.torrentStats.collectAsStateWithLifecycle()
    val totalHistory by DownloadService.totalHistory.collectAsStateWithLifecycle()
    var show by rememberSaveable { mutableStateOf<Show?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var addUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var addHeaders by rememberSaveable { mutableStateOf("") }
    // The dock keeps the browser one tap away; the page it was on is remembered while other tabs are open.
    var tab by rememberSaveable { mutableStateOf(Tab.DOWNLOADS) }
    var browseUrl by rememberSaveable { mutableStateOf(HOME_PAGE) }
    // The browser hides its bars while the page scrolls down; the dock follows.
    var dockShown by remember { mutableStateOf(true) }
    var askPause by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Download?>(null) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    val prefs = remember { Prefs(context) }
    val focused = LocalWindowInfo.current.isWindowFocused
    val listState = rememberLazyListState()
    var showBatch by rememberSaveable { mutableStateOf(false) }
    var torrentSrc by remember { mutableStateOf<TorrentSource?>(null) }
    val pickTorrent = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
            if (bytes == null || bytes.isEmpty() || bytes.size > 8 * 1024 * 1024) {
                Toast.makeText(context, "Could not read that file", Toast.LENGTH_SHORT).show()
            } else torrentSrc = TorrentSource("", bytes)
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(Sort.NEWEST) }
    val visible = items
        .filter { item ->
            val shown = when (show) {
                null -> true
                Show.ACTIVE -> item.status == Status.ACTIVE
                Show.TORRENTS -> item.kind == DownloadType.TORRENT
                Show.QUEUED -> item.status == Status.QUEUED
                Show.DONE -> item.status == Status.DONE
            }
            shown && item.fileName.contains(query.trim(), ignoreCase = true)
        }
        .let { list ->
            when (sort) {
                Sort.NEWEST -> list
                Sort.NAME -> list.sortedBy { it.fileName.lowercase() }
                Sort.SIZE -> list.sortedByDescending { it.total }
                Sort.PROGRESS -> list.sortedByDescending { overall(it) }
            }
        }

    // Notifications (13+) and, on old Android, writing to the Download folder.
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
    LaunchedEffect(Unit) {
        val wanted = buildList {
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
            if (Build.VERSION.SDK_INT < 29) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (wanted.isNotEmpty()) permissions.launch(wanted.toTypedArray())
    }

    val act = { item: Download ->
        when (item.status) {
            Status.DONE -> item.savedUri?.let { Storage.open(context, it, item.fileName) }
            Status.ACTIVE, Status.QUEUED -> DownloadService.send(context, DownloadService.ACTION_PAUSE, item.id)
            else -> DownloadService.send(context, DownloadService.ACTION_RESUME, item.id)
        }
        Unit
    }

    fun openAdd(url: String) {
        addHeaders = ""
        if (isTorrentLink(url)) torrentSrc = TorrentSource(url, null) else addUrl = url
    }

    LaunchedEffect(sharedUrl) {
        if (sharedUrl != null) {
            openAdd(sharedUrl)
            onSharedUrlUsed()
        }
    }

    LaunchedEffect(sharedTorrent) {
        if (sharedTorrent != null) {
            torrentSrc = TorrentSource("", sharedTorrent)
            onSharedTorrentUsed()
        }
    }

    // Android only lets the focused app read the clipboard.
    LaunchedEffect(focused) {
        if (!focused || !prefs.catchLinks || addUrl != null || tab == Tab.BROWSER) return@LaunchedEffect
        val link = clipboardLink(context)
        if (link != prefs.lastCaughtLink && looksLikeFile(link)) {
            prefs.lastCaughtLink = link
            openAdd(link)
        }
    }

    // Offer a newer release once per launch. Debug builds are a separate app, so skip them.
    val update by Updater.state.collectAsStateWithLifecycle()
    var showUpdate by rememberSaveable { mutableStateOf(false) }
    var updateOffered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!BuildConfig.DEBUG && prefs.autoUpdate && Updater.state.value == UpdateState.Idle) Updater.check()
    }
    LaunchedEffect(update) {
        if (update is UpdateState.Available && !updateOffered && tab != Tab.SETTINGS) {
            updateOffered = true
            showUpdate = true
        }
    }

    val running = items.any { it.status == Status.ACTIVE || it.status == Status.QUEUED }
    val paused = items.any { it.status == Status.PAUSED && !it.scheduled }
    val detail = items.firstOrNull { it.id == detailId }
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    fun select(next: Tab) {
        if (next == tab) {
            if (tab == Tab.DOWNLOADS) scope.launch { listState.animateScrollToItem(0) }
            return
        }
        val leaving = tab
        tab = next
        if (leaving == Tab.SETTINGS || leaving == Tab.SCHEDULE) {
            // Apply new limits to waiting downloads and move the alarms.
            scope.launch {
                Scheduler.apply(context)
                if (items.any { it.status == Status.QUEUED || it.status == Status.ACTIVE }) {
                    DownloadService.send(context, DownloadService.ACTION_SYNC)
                }
            }
        }
    }

    if (detail != null) {
        DetailScreen(
            item = detail,
            speed = speeds[detail.id] ?: 0,
            history = history[detail.id].orEmpty(),
            torrent = torrentStats[detail.id],
            onBack = { detailId = null },
            onAction = { act(detail) },
            onDelete = { deleting = detail }
        )
    } else {
        Column(Modifier.fillMaxSize().background(C.bg)) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    Tab.DOWNLOADS -> Box(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize().statusBarsPadding()) {
                            Header(searching, query, { query = it }) {
                                searching = !searching
                                if (!searching) query = ""
                            }
                            if (items.isEmpty()) {
                                Empty(
                                    Modifier.weight(1f),
                                    onPaste = { openAdd(clipboardLink(context)) },
                                    onBrowse = { select(Tab.BROWSER) }
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    state = listState,
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item(key = "speed") { SpeedCard(speeds.values.sum(), totalHistory) }
                                    item(key = "counts") {
                                        fun count(test: (Download) -> Boolean) = items.count(test).toString()
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CountTile(
                                                Icons.Filled.Download, C.blue, C.blueSoft,
                                                count { it.status == Status.ACTIVE }, "Active", Modifier.weight(1f),
                                                selected = show == Show.ACTIVE
                                            ) { show = if (show == Show.ACTIVE) null else Show.ACTIVE }
                                            CountTile(
                                                MagnetIcon, C.vio, C.vioSoft,
                                                count { it.kind == DownloadType.TORRENT }, "Torrents", Modifier.weight(1f),
                                                selected = show == Show.TORRENTS
                                            ) { show = if (show == Show.TORRENTS) null else Show.TORRENTS }
                                            CountTile(
                                                Icons.Outlined.Schedule, C.orange, C.orangeSoft,
                                                count { it.status == Status.QUEUED }, "Queued", Modifier.weight(1f),
                                                selected = show == Show.QUEUED
                                            ) { show = if (show == Show.QUEUED) null else Show.QUEUED }
                                            CountTile(
                                                Icons.Filled.Check, C.ok, C.okSoft,
                                                count { it.status == Status.DONE }, "Done", Modifier.weight(1f),
                                                selected = show == Show.DONE
                                            ) { show = if (show == Show.DONE) null else Show.DONE }
                                        }
                                    }
                                    item(key = "queue") {
                                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Caption("Queue", Modifier.weight(1f).padding(start = 4.dp))
                                            Box(
                                                Modifier.panel(C.surf, C.line, 10.dp)
                                                    .clickable { sort = Sort.entries[(sort.ordinal + 1) % Sort.entries.size] }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) { Txt("↕ ${sort.label}", size = 11, weight = FontWeight.ExtraBold, color = C.sub) }
                                            Spacer(Modifier.width(6.dp))
                                            IconBtn(
                                                if (running || !paused) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                if (running || !paused) "Pause all" else "Resume all",
                                                { askPause = true },
                                                tint = C.sub, size = 32.dp, iconSize = 16.dp,
                                                enabled = running || paused
                                            )
                                        }
                                    }
                                    if (visible.isEmpty()) {
                                        item(key = "empty") {
                                            Txt(
                                                if (query.isBlank()) "Nothing in this list." else "No match for \"${query.trim()}\".",
                                                Modifier.padding(8.dp), color = C.sub
                                            )
                                        }
                                    }
                                    items(visible, key = { it.id }) { item ->
                                        DownloadRow(
                                            item = item,
                                            speed = speeds[item.id] ?: 0,
                                            torrent = torrentStats[item.id],
                                            onOpen = { detailId = item.id },
                                            onDelete = { deleting = item },
                                            onAction = { act(item) }
                                        )
                                    }
                                }
                            }
                        }
                        if (!imeOpen) {
                            Box(
                                Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp).size(60.dp)
                                    .panel(C.acc, C.acc, 20.dp)
                                    .clickable(role = Role.Button) { openAdd(clipboardLink(context)) },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Filled.Add, "Add download", Modifier.size(28.dp), tint = C.onAcc) }
                        }
                    }
                    Tab.BROWSER -> BrowserScreen(
                        onClose = { select(Tab.DOWNLOADS) },
                        startUrl = browseUrl,
                        onPage = { browseUrl = it },
                        onBars = { dockShown = it }
                    ) { url, headers ->
                        addHeaders = headers
                        addUrl = url
                    }
                    Tab.SCHEDULE -> ScheduleScreen(
                        items = items,
                        speeds = speeds,
                        torrentStats = torrentStats,
                        onOpen = { detailId = it.id },
                        onDelete = { deleting = it },
                        onAction = { act(it) },
                        onClose = { select(Tab.DOWNLOADS) }
                    )
                    Tab.SETTINGS -> SettingsScreen(onClose = { select(Tab.DOWNLOADS) }, embedded = true)
                }
            }
            // The keyboard covers the dock, and the browser needs the room.
            if (!imeOpen) NavBar(tab, ::select, expanded = tab != Tab.BROWSER || dockShown)
        }
    }

    if (askPause) {
        ConfirmSheet(
            title = if (running) "Pause all downloads?" else "Resume all downloads?",
            confirm = if (running) "Pause all" else "Resume all",
            icon = if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            onDismiss = { askPause = false },
            onConfirm = {
                val action = if (running) DownloadService.ACTION_PAUSE_ALL else DownloadService.ACTION_RESUME_ALL
                DownloadService.send(context, action)
                askPause = false
            }
        )
    }

    addUrl?.let { initial ->
        AddSheet(
            initial, addHeaders, onDismiss = { addUrl = null },
            onMany = { addUrl = null; showBatch = true },
            onTorrent = { link -> addUrl = null; torrentSrc = TorrentSource(link, null) },
            onTorrentFile = { addUrl = null; pickTorrent.launch(arrayOf("*/*")) }
        ) { url, name, threads, headers, scheduled ->
            addUrl = null
            scope.launch { addDownload(context, url, name, threads, headers, scheduled) }
        }
    }

    torrentSrc?.let { src ->
        TorrentSheet(src, onDismiss = { torrentSrc = null }) { meta, selected, scheduled ->
            torrentSrc = null
            scope.launch { addTorrent(context, meta, selected, scheduled) }
        }
    }

    if (showBatch) {
        BatchSheet(onDismiss = { showBatch = false }) { links ->
            showBatch = false
            scope.launch {
                links.forEach {
                    addDownload(context, it, Engine.fileName(null, Engine.unwrap(it)), prefs.threads, "", false)
                }
            }
        }
    }

    deleting?.let { item -> DeleteDialog(item) { deleting = null } }
    if (showUpdate) UpdateDialog { showUpdate = false }
}

private fun clipboardLink(context: Context): String {
    val text = context.getSystemService(ClipboardManager::class.java)
        .primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
    return if (text.startsWith("http://") || text.startsWith("https://") || text.startsWith("magnet:", true)) text else ""
}

private val FILE_TYPES = setOf(
    "mp4", "mkv", "webm", "avi", "mov", "mp3", "m4a", "flac", "wav", "zip", "rar", "7z", "gz",
    "apk", "iso", "pdf", "epub", "jpg", "png", "exe", "srt"
)

private fun looksLikeFile(link: String) = isTorrentLink(link) || link.substringBefore('?').substringAfterLast('/').substringAfterLast('.', "").lowercase() in FILE_TYPES


@Composable
private fun Header(searching: Boolean, query: String, onQuery: (String) -> Unit, onSearch: () -> Unit) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    // 0 = title, 1 = search field. The field grows out of the button while the title fades away.
    val progress by animateFloatAsState(
        if (searching) 1f else 0f,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "search"
    )
    LaunchedEffect(searching) {
        if (searching) {
            delay(120)
            runCatching { focus.requestFocus() }
        } else focusManager.clearFocus()
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.weight(1f).height(50.dp), contentAlignment = Alignment.CenterEnd) {
            Txt(
                "DL Manager",
                Modifier.align(Alignment.CenterStart).alpha((1f - progress * 2f).coerceIn(0f, 1f)),
                size = 26, weight = FontWeight.ExtraBold
            )
            if (progress > 0f) {
                Row(
                    Modifier.fillMaxWidth(progress).height(50.dp).alpha(progress)
                        .panel(C.surf, C.line, 18.dp).padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Search, null, Modifier.size(20.dp), tint = C.blue)
                    Box(Modifier.weight(1f).padding(start = 10.dp)) {
                        if (query.isEmpty()) Txt("Search downloads", color = C.sub, size = 14, weight = FontWeight.Medium, lines = 1)
                        BasicTextField(
                            value = query,
                            onValueChange = onQuery,
                            modifier = Modifier.fillMaxWidth().focusRequester(focus),
                            singleLine = true,
                            textStyle = TextStyle(color = C.text, fontSize = 14.sp, fontFamily = Sans, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(C.acc),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconBtn(
                            Icons.Filled.Close, "Clear", { onQuery("") },
                            tint = C.sub, color = Color.Transparent, border = Color.Transparent, size = 38.dp, iconSize = 18.dp
                        )
                    }
                }
            }
        }
        IconBtn(
            if (searching) Icons.Filled.Close else Icons.Outlined.Search,
            if (searching) "Close search" else "Search",
            onSearch,
            tint = C.blue, color = C.blueSoft, border = C.blueSoft
        )
    }
}

@Composable
private fun SpeedCard(total: Long, history: List<Long>) {
    val speed = formatBytes(total)
    val text = if (total > 0) "${speed.substringBefore(' ')} ${speed.substringAfter(' ')}/s" else "0 KB/s"
    Column(Modifier.fillMaxWidth().card(22.dp).padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Caption("Speed")
                Txt(text, Modifier.padding(top = 4.dp), size = 28, weight = FontWeight.Bold, mono = true)
            }
            Box(Modifier.size(48.dp).panel(C.warnSoft, radius = 16.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.FlashOn, null, Modifier.size(24.dp), tint = C.warn)
            }
        }
        Spark(history, Modifier.fillMaxWidth().padding(top = 6.dp).height(60.dp), color = C.warn, fillAlpha = 0.2f)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DownloadRow(
    item: Download,
    speed: Long,
    torrent: TorrentStats? = null,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onAction: () -> Unit
) {
    val context = LocalContext.current
    val kind = fileKind(item.fileName)
    val isTorrent = item.kind == DownloadType.TORRENT
    val color = when (item.status) {
        Status.PAUSED -> C.warn
        Status.FAILED -> C.bad
        Status.DONE -> C.ok
        Status.QUEUED -> C.orange
        else -> if (isTorrent) C.vio else C.blue
    }
    val (tileIcon, tileTint, tileSoft) = when {
        item.status == Status.DONE -> Triple(kind.icon, kind.tint, kind.soft)
        item.status == Status.FAILED -> Triple(Icons.Outlined.ErrorOutline, C.bad, C.badSoft)
        item.status == Status.QUEUED -> Triple(Icons.Outlined.Schedule, C.orange, C.orangeSoft)
        isTorrent -> Triple(MagnetIcon, C.vio, C.vioSoft)
        item.status == Status.PAUSED -> Triple(Icons.Filled.Download, C.warn, C.warnSoft)
        else -> Triple(Icons.Filled.Download, C.blue, C.blueSoft)
    }
    val lead = when {
        item.status == Status.DONE -> formatBytes(item.total)
        item.total > 0 -> "${item.downloaded * 100 / item.total}%"
        else -> formatBytes(item.downloaded)
    }
    val starts = if (item.scheduled) "starts ${Scheduler.label(Prefs(context).startHour)}" else null
    val state: String
    val extra: String
    when (item.status) {
        Status.DONE -> {
            state = "Done"
            extra = if (item.finishedAt > 0) formatWhen(item.finishedAt) else ""
        }
        Status.QUEUED -> {
            state = "Queued"
            extra = "waiting"
        }
        Status.PAUSED -> {
            state = if (item.scheduled) "Scheduled" else "Paused"
            val threads = Segment.decode(item.segments).size
            extra = starts ?: if (threads == 1) "1 thread" else if (threads > 1) "$threads threads" else ""
        }
        Status.FAILED -> {
            state = "Failed"
            extra = item.error ?: ""
        }
        else -> {
            state = when {
                speed > 0 -> "${formatBytes(speed)}/s"
                torrent != null -> torrentStateLabel(torrent.state)
                else -> "Connecting…"
            }
            val left = if (speed > 0 && item.total > 0) "${formatTime((item.total - item.downloaded) / speed)} left" else ""
            extra = if (torrent != null) {
                listOf("S ${torrent.seeds}", "L ${torrent.leechers}", left).filter { it.isNotEmpty() }.joinToString(" · ")
            } else left
        }
    }
    val meta = listOf(lead, state, extra).filter { it.isNotBlank() }.joinToString(" · ")

    Row(
        Modifier
            .fillMaxWidth()
            .card(20.dp)
            .combinedClickable(onClick = onOpen, onLongClick = onDelete, onLongClickLabel = "Delete")
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Tile(tileIcon, tileTint, tileSoft, size = 46.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Txt(item.fileName, size = 14, weight = FontWeight.Bold)
            SegBar(listOf(overall(item)), color, 5.dp)
            Txt(meta, size = 11, color = C.sub, mono = true, weight = FontWeight.Medium)
        }
        val icon = when (item.status) {
            Status.ACTIVE, Status.QUEUED -> Icons.Filled.Pause
            Status.PAUSED -> Icons.Filled.PlayArrow
            Status.FAILED -> Icons.Filled.Refresh
            else -> Icons.Filled.NorthEast
        }
        val label = when (item.status) {
            Status.ACTIVE, Status.QUEUED -> "Pause"
            Status.PAUSED -> "Resume"
            Status.FAILED -> "Retry"
            else -> "Open file"
        }
        IconBtn(icon, label, onAction, tint = C.sub, color = Color.Transparent, border = Color.Transparent, size = 44.dp, iconSize = 20.dp)
    }
}

@Composable
private fun Empty(modifier: Modifier, onPaste: () -> Unit, onBrowse: () -> Unit) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Tile(Icons.Filled.Download, C.blue, C.blueSoft, size = 76.dp)
        Txt("No downloads yet", size = 18, weight = FontWeight.ExtraBold)
        Txt(
            "Copy a link, share it from another app, or find a file in the browser.",
            size = 13, weight = FontWeight.Medium, color = C.sub, lines = 3, align = TextAlign.Center
        )
        WideButton("Paste a link", Modifier.fillMaxWidth().padding(top = 8.dp), icon = Icons.Outlined.Link, onClick = onPaste)
        WideButton("Open browser", Modifier.fillMaxWidth(), Kind.GHOST, Icons.Outlined.Language, onClick = onBrowse)
    }
}

/** The dock: one page each, every icon in its own colour, the open page on a soft pill. */
@Composable
fun NavBar(current: Tab, onSelect: (Tab) -> Unit, expanded: Boolean = true) {
    Column(Modifier.fillMaxWidth().background(C.bg)) {
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240)) + fadeIn(tween(240)),
            exit = shrinkVertically(tween(240)) + fadeOut(tween(160))
        ) {
            Column {
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.line))
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavItem(Icons.Filled.Download, "Downloads", C.blue, C.blueSoft, current == Tab.DOWNLOADS, Modifier.weight(1f)) { onSelect(Tab.DOWNLOADS) }
                    NavItem(Icons.Outlined.Language, "Browser", C.cyan, C.cyanSoft, current == Tab.BROWSER, Modifier.weight(1f)) { onSelect(Tab.BROWSER) }
                    NavItem(Icons.Outlined.Schedule, "Schedule", C.orange, C.orangeSoft, current == Tab.SCHEDULE, Modifier.weight(1f)) { onSelect(Tab.SCHEDULE) }
                    NavItem(Icons.Outlined.Tune, "Settings", C.vio, C.vioSoft, current == Tab.SETTINGS, Modifier.weight(1f)) { onSelect(Tab.SETTINGS) }
                }
            }
        }
        // Keeps the system gesture area clear whether or not the dock is open.
        Box(Modifier.fillMaxWidth().navigationBarsPadding())
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    soft: Color,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier.height(60.dp).clickable(role = Role.Tab, onClick = onClick).semantics { this.selected = selected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.width(64.dp).height(32.dp).clip(RoundedCornerShape(16.dp))
                .background(if (selected) soft else Color.Transparent),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, Modifier.size(22.dp), tint = tint) }
        Txt(label, size = 11, weight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (selected) C.text else C.sub)
    }
}
