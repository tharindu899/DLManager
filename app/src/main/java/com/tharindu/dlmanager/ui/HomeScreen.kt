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
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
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
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tharindu.dlmanager.BuildConfig
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Bookmarks
import com.tharindu.dlmanager.data.Download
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

private enum class Filter(val label: String, val matches: (String) -> Boolean) {
    ALL("All", { true }), ACTIVE("Active", { it != Status.DONE }), DONE("Done", { it == Status.DONE })
}

private enum class Sort(val label: String) { NEWEST("Newest"), NAME("Name"), SIZE("Size"), PROGRESS("Progress") }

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
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var addUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var addHeaders by rememberSaveable { mutableStateOf("") }
    // The page the browser was opened on; null while it is closed.
    var browseUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var showBookmarks by rememberSaveable { mutableStateOf(false) }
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
        .filter { filter.matches(it.status) && it.fileName.contains(query.trim(), ignoreCase = true) }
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
        if (!focused || !prefs.catchLinks || addUrl != null || browseUrl != null) return@LaunchedEffect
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
        if (update is UpdateState.Available && !updateOffered && !settingsOpen) {
            updateOffered = true
            showUpdate = true
        }
    }

    val running = items.any { it.status == Status.ACTIVE || it.status == Status.QUEUED }
    val paused = items.any { it.status == Status.PAUSED && !it.scheduled }
    val detail = items.firstOrNull { it.id == detailId }
    val page = browseUrl

    fun closeSettings() {
        settingsOpen = false
        // Apply new limits to waiting downloads and move the alarms.
        scope.launch {
            Scheduler.apply(context)
            if (items.any { it.status == Status.QUEUED || it.status == Status.ACTIVE }) {
                DownloadService.send(context, DownloadService.ACTION_SYNC)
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
    } else if (settingsOpen) {
        // The bottom bar stays visible so the other tabs are one tap away.
        Column(Modifier.fillMaxSize().background(C.bg)) {
            Box(Modifier.weight(1f)) { SettingsScreen(onClose = { closeSettings() }, embedded = true) }
            NavBar(
                settingsOpen = true,
                onDownloads = { closeSettings() },
                onBrowser = { closeSettings(); browseUrl = HOME_PAGE },
                onAdd = { openAdd(clipboardLink(context)) },
                onBookmarks = { showBookmarks = true },
                onSettings = {}
            )
        }
    } else if (page != null) {
        BrowserScreen(onClose = { browseUrl = null }, startUrl = page) { url, headers ->
            addHeaders = headers
            addUrl = url
        }
    } else {
        Column(Modifier.fillMaxSize().background(C.bg).statusBarsPadding()) {
            Header(
                running = running,
                paused = paused,
                focused = focused,
                onTheme = {
                    val next = if (C.dark) "day" else "dark"
                    prefs.theme = next
                    AppTheme.mode = next
                },
                onPauseAll = { askPause = true }
            )
            if (items.isEmpty()) {
                Empty(
                    Modifier.weight(1f),
                    onPaste = { openAdd(clipboardLink(context)) },
                    onBrowse = { browseUrl = HOME_PAGE }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    state = listState,
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    item(key = "speed") {
                        SpeedCard(speeds.values.sum(), totalHistory, items, prefs.todayBytes())
                    }
                    item(key = "filter") {
                        Tabs(Filter.entries, filter, { filter = it }) { f ->
                            "${f.label} ${items.count { f.matches(it.status) }}"
                        }
                    }
                    item(key = "search") {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Field("Search", query, { query = it }, Icons.Outlined.Search, Modifier.weight(1f))
                            Box(
                                Modifier.panel(C.surf2, C.line, 12.dp)
                                    .clickable { sort = Sort.entries[(sort.ordinal + 1) % Sort.entries.size] }
                                    .padding(horizontal = 12.dp, vertical = 14.dp)
                            ) {
                                Txt("↕ ${sort.label}", size = 12, weight = FontWeight.ExtraBold, color = C.acc)
                            }
                        }
                    }
                    if (visible.isEmpty()) {
                        item(key = "empty") {
                            Txt(if (query.isBlank()) "Nothing in this list." else "No match for \"${query.trim()}\".", Modifier.padding(8.dp), color = C.sub)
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
            NavBar(
                onDownloads = { scope.launch { listState.animateScrollToItem(0) } },
                onBrowser = { browseUrl = HOME_PAGE },
                onAdd = { openAdd(clipboardLink(context)) },
                onBookmarks = { showBookmarks = true },
                onSettings = { settingsOpen = true }
            )
        }
    }

    if (showBookmarks) {
        val store = remember { Bookmarks(context) }
        var bookmarks by remember { mutableStateOf(store.all()) }
        BookmarksSheet(
            items = bookmarks,
            onOpen = {
                showBookmarks = false
                if (settingsOpen) closeSettings()
                browseUrl = it.url
            },
            onDelete = {
                store.remove(it.url)
                bookmarks = store.all()
            },
            onDismiss = { showBookmarks = false }
        )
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

private fun networkName(context: Context): String {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    val capabilities = manager.activeNetwork?.let { manager.getNetworkCapabilities(it) } ?: return "Offline"
    return when {
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
        else -> "Online"
    }
}

@Composable
private fun Header(running: Boolean, paused: Boolean, focused: Boolean, onTheme: () -> Unit, onPauseAll: () -> Unit) {
    val context = LocalContext.current
    // Read again when the app comes back to the front.
    val note = remember(focused, running) {
        "${formatBytes(Storage.freeBytes(context))} free · ${networkName(context)}"
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Txt("Downloads", size = 21, weight = FontWeight.ExtraBold)
            Txt(note, size = 11, color = C.sub, mono = true, weight = FontWeight.Medium)
        }
        IconBtn(
            if (C.dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            if (C.dark) "Day theme" else "Dark theme",
            onTheme
        )
        IconBtn(
            if (running || !paused) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            if (running || !paused) "Pause all" else "Resume all",
            onPauseAll,
            enabled = running || paused
        )
    }
}

@Composable
private fun SpeedCard(total: Long, history: List<Long>, items: List<Download>, today: Long) {
    val speed = formatBytes(total)
    val value = if (total > 0) speed.substringBefore(' ') else "0"
    val unit = if (total > 0) speed.substringAfter(' ') + "/s" else "KB/s"
    fun count(status: String) = items.count { it.status == status }.toString()
    Column(Modifier.fillMaxWidth().card().padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Caption("Download speed")
                Row {
                    Txt(value, Modifier.alignByBaseline(), size = 28, weight = FontWeight.Bold, mono = true)
                    Txt(unit, Modifier.alignByBaseline().padding(start = 5.dp), size = 13, color = C.sub, mono = true)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat("Active", count(Status.ACTIVE), color = C.acc)
                Stat("Queued", count(Status.QUEUED))
                Stat("Done", count(Status.DONE), color = C.ok)
                Stat("Failed", count(Status.FAILED), color = C.bad)
            }
        }
        Spark(history, Modifier.fillMaxWidth().padding(top = 4.dp).height(34.dp))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Txt("peak ${formatBytes(history.maxOrNull() ?: 0L)}/s", size = 10, color = C.sub, mono = true)
            Txt("today ${formatBytes(today)}", size = 10, color = C.sub, mono = true)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadRow(
    item: Download,
    speed: Long,
    torrent: TorrentStats? = null,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onAction: () -> Unit
) {
    val context = LocalContext.current
    val kind = fileKind(item.fileName)
    val color = when (item.status) {
        Status.PAUSED -> C.warn
        Status.FAILED -> C.bad
        Status.DONE -> C.ok
        Status.QUEUED -> C.sub
        else -> C.acc
    }
    val size = if (item.status == Status.DONE) formatBytes(item.total) else formatPair(item.downloaded, item.total)
    val percent = when {
        item.status == Status.DONE -> "100%"
        item.total > 0 -> "${item.downloaded * 100 / item.total}%"
        else -> ""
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

    Row(
        Modifier
            .fillMaxWidth()
            .card(14.dp)
            .combinedClickable(onClick = onOpen, onLongClick = onDelete, onLongClickLabel = "Delete")
            .padding(start = 10.dp, top = 9.dp, bottom = 9.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Tile(kind.icon, kind.tint, kind.soft)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Txt(item.fileName, size = 13, weight = FontWeight.ExtraBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Txt(size, size = 11, color = C.sub, mono = true, weight = FontWeight.Medium)
                Txt(percent, size = 11, mono = true, weight = FontWeight.Bold)
            }
            SegBar(listOf(overall(item)), if (item.status == Status.QUEUED) C.acc else color, 4.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Txt(state, size = 11, color = color, mono = true, weight = FontWeight.Bold)
                Txt(extra, Modifier.weight(1f), size = 11, color = C.sub, mono = true, weight = FontWeight.Medium, align = TextAlign.End)
            }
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
        IconBtn(icon, label, onAction, color = C.surf2)
    }
}

@Composable
private fun Empty(modifier: Modifier, onPaste: () -> Unit, onBrowse: () -> Unit) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Tile(Icons.Filled.Download, C.acc, C.accSoft, size = 76.dp)
        Txt("No downloads yet", size = 18, weight = FontWeight.ExtraBold)
        Txt(
            "Copy a link, share it from another app, or find a file in the browser.",
            size = 13, weight = FontWeight.Medium, color = C.sub, lines = 3, align = TextAlign.Center
        )
        WideButton("Paste a link", Modifier.fillMaxWidth().padding(top = 8.dp), icon = Icons.Outlined.Link, onClick = onPaste)
        WideButton("Open browser", Modifier.fillMaxWidth(), Kind.GHOST, Icons.Outlined.Language, onClick = onBrowse)
    }
}

@Composable
private fun NavBar(
    settingsOpen: Boolean = false,
    onDownloads: () -> Unit,
    onBrowser: () -> Unit,
    onAdd: () -> Unit,
    onBookmarks: () -> Unit,
    onSettings: () -> Unit
) {
    Column(Modifier.fillMaxWidth().background(C.surf)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.line))
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(Icons.Filled.Download, "Downloads", Modifier.weight(1f), if (settingsOpen) C.sub else C.acc, onDownloads)
            NavItem(Icons.Outlined.Language, "Browser", Modifier.weight(1f), C.sub, onBrowser)
            Box(
                Modifier.size(52.dp).panel(C.acc, C.acc, 16.dp).clickable(role = Role.Button, onClick = onAdd),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Add, "Add download", Modifier.size(26.dp), tint = C.onAcc) }
            NavItem(Icons.Outlined.BookmarkBorder, "Bookmarks", Modifier.weight(1f), C.sub, onBookmarks)
            NavItem(Icons.Outlined.Tune, "Settings", Modifier.weight(1f), if (settingsOpen) C.acc else C.sub, onSettings)
        }
    }
}

/** Icon over a small label, used by both bottom bars. */
@Composable
fun NavItem(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    color: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    badge: String = ""
) {
    val tint = if (enabled) color else C.sub.copy(alpha = 0.4f)
    Box(modifier.height(52.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick)) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, Modifier.size(20.dp), tint = tint)
            Txt(label, size = 10, weight = FontWeight.ExtraBold, color = tint)
        }
        if (badge.isNotEmpty()) {
            Box(Modifier.align(Alignment.TopEnd).padding(end = 10.dp).panel(C.acc, radius = 8.dp).padding(horizontal = 5.dp)) {
                Txt(badge, size = 10, weight = FontWeight.Bold, color = C.onAcc, mono = true)
            }
        }
    }
}
