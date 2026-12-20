package com.tharindu.dlmanager.ui

import com.tharindu.dlmanager.download.GoogleDrive
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.BorderStroke
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import android.app.Activity
import android.net.Uri
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import java.util.Calendar
import kotlin.math.roundToInt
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
import androidx.compose.foundation.layout.ColumnScope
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


private enum class Show { ACTIVE, TORRENTS, QUEUED, DONE, VIDEO, AUDIO, DOCS, APPS }

private enum class Sort(val label: String) { NEWEST("Queue order"), NAME("Name"), SIZE("Size"), PROGRESS("Progress") }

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
    var doneOpen by rememberSaveable { mutableStateOf(true) }
    var doneAll by rememberSaveable { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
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
    var moreOpen by remember { mutableStateOf(false) }
    val visible = items
        .filter { item ->
            val shown = when (show) {
                null -> true
                Show.ACTIVE -> item.status == Status.ACTIVE
                Show.TORRENTS -> item.kind == DownloadType.TORRENT
                Show.QUEUED -> item.status == Status.QUEUED
                Show.DONE -> item.status == Status.DONE
                Show.VIDEO -> fileKind(item.fileName).label == "Video"
                Show.AUDIO -> fileKind(item.fileName).label == "Audio"
                Show.DOCS -> fileKind(item.fileName).label == "Document"
                Show.APPS -> fileKind(item.fileName).label == "Android app"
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

    val failed = visible.filter { it.status == Status.FAILED }
    val inProgress = visible.filter { it.status != Status.DONE && it.status != Status.FAILED }
    val finished = visible.filter { it.status == Status.DONE }.let { list ->
        if (sort == Sort.NEWEST) list.sortedByDescending { if (it.finishedAt > 0) it.finishedAt else it.createdAt } else list
    }
    // Dragging only makes sense in the real queue order, with nothing filtered away.
    val canReorder = sort == Sort.NEWEST && query.isBlank() && show == null && inProgress.size > 1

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

    // The Downloads header is a gradient: its status bar icons must be light even in a light theme.
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val onGradient = tab == Tab.DOWNLOADS || tab == Tab.SCHEDULE || tab == Tab.SETTINGS || detail != null
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !C.dark && !onGradient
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
                        Column(Modifier.fillMaxSize()) {
                            Column(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                                    .background(C.heroBrush)
                                    .statusBarsPadding()
                            ) {
                                Header(
                                    searching, query, { query = it },
                                    onSearch = {
                                        searching = !searching
                                        if (!searching) query = ""
                                    },
                                    trailing = {
                                        Box {
                                            IconBtn(
                                                Icons.Filled.MoreVert, "More", { moreOpen = true },
                                                tint = C.onHero, color = C.onHero.copy(alpha = 0.22f), border = Color.Transparent,
                                                size = 40.dp, iconSize = 20.dp
                                            )
                                            DropdownMenu(
                                                expanded = moreOpen,
                                                onDismissRequest = { moreOpen = false },
                                                shape = RoundedCornerShape(16.dp),
                                                containerColor = C.surf,
                                                border = BorderStroke(1.dp, C.line)
                                            ) {
                                                MenuItem("Sort: ${sort.label}", Icons.Outlined.SwapVert) {
                                                    sort = Sort.entries[(sort.ordinal + 1) % Sort.entries.size]
                                                }
                                                MenuItem((if (show == null) "• " else "") + "All downloads", Icons.Filled.Download) { show = null; moreOpen = false }
                                                MenuItem((if (show == Show.ACTIVE) "• " else "") + "Active", Icons.Filled.PlayArrow) { show = Show.ACTIVE; moreOpen = false }
                                                MenuItem((if (show == Show.TORRENTS) "• " else "") + "Torrents", MagnetIcon) { show = Show.TORRENTS; moreOpen = false }
                                                MenuItem((if (show == Show.QUEUED) "• " else "") + "Queued", Icons.Outlined.Schedule) { show = Show.QUEUED; moreOpen = false }
                                                MenuItem((if (show == Show.DONE) "• " else "") + "Done", Icons.Filled.Check) { show = Show.DONE; moreOpen = false }
                                            }
                                        }
                                    }
                                )
                                if (items.isNotEmpty()) {
                                    val open = items.filter { it.status == Status.ACTIVE || it.status == Status.QUEUED }
                                    HeroSpeed(
                                        total = speeds.values.sum(),
                                        history = totalHistory,
                                        active = items.count { it.status == Status.ACTIVE },
                                        left = open.filter { it.total > 0 }.sumOf { (it.total - it.downloaded).coerceAtLeast(0L) }
                                    )
                                } else Spacer(Modifier.height(14.dp))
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
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item(key = "counts") {
                                        fun count(label: String) = items.count { fileKind(it.fileName).label == label }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CategoryTile(
                                                Icons.Filled.PlayArrow, C.blue, C.blueSoft, count("Video"), "Videos",
                                                Modifier.weight(1f), show == Show.VIDEO
                                            ) { show = if (show == Show.VIDEO) null else Show.VIDEO }
                                            CategoryTile(
                                                Icons.Outlined.MusicNote, C.pink, C.pinkSoft, count("Audio"), "Music",
                                                Modifier.weight(1f), show == Show.AUDIO
                                            ) { show = if (show == Show.AUDIO) null else Show.AUDIO }
                                            CategoryTile(
                                                Icons.Outlined.Description, C.orange, C.orangeSoft, count("Document"), "Docs",
                                                Modifier.weight(1f), show == Show.DOCS
                                            ) { show = if (show == Show.DOCS) null else Show.DOCS }
                                            CategoryTile(
                                                Icons.Outlined.Apps, C.ok, C.okSoft, count("Android app"), "Apps",
                                                Modifier.weight(1f), show == Show.APPS
                                            ) { show = if (show == Show.APPS) null else Show.APPS }
                                        }
                                    }
                                    if (failed.isNotEmpty()) {
                                        item(key = "caption_failed") {
                                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Caption("Needs attention", Modifier.padding(start = 4.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Tag("${failed.size}", C.bad, C.badSoft)
                                                Spacer(Modifier.weight(1f))
                                                Txt(
                                                    "Retry all",
                                                    Modifier.clickable {
                                                        failed.forEach { DownloadService.send(context, DownloadService.ACTION_RESUME, it.id) }
                                                    }.padding(horizontal = 6.dp, vertical = 6.dp),
                                                    size = 12, weight = FontWeight.ExtraBold, color = C.acc
                                                )
                                            }
                                        }
                                        item(key = "group_failed") {
                                            DownloadGroup(
                                                failed, speeds, torrentStats,
                                                onOpen = { detailId = it.id }, onDelete = { deleting = it }, onAction = { act(it) },
                                                border = C.bad
                                            )
                                        }
                                    }
                                    item(key = "queue") {
                                        SectionHeader(
                                            "Downloading", inProgress.size,
                                            action = if (running || paused) (if (running || !paused) "Pause all" else "Resume all") else null,
                                            onAction = { askPause = true }
                                        )
                                    }
                                    if (visible.isEmpty()) {
                                        item(key = "empty") {
                                            Txt(
                                                if (query.isBlank()) "Nothing in this list." else "No match for \"${query.trim()}\".",
                                                Modifier.padding(8.dp), color = C.sub
                                            )
                                        }
                                    }
                                    if (inProgress.isNotEmpty()) {
                                        item(key = "group_active") {
                                            DownloadGroup(
                                                inProgress, speeds, torrentStats,
                                                onOpen = { detailId = it.id }, onDelete = { deleting = it }, onAction = { act(it) },
                                                onReorder = if (canReorder) { ids ->
                                                    scope.launch { ids.forEachIndexed { i, id -> dao.setOrder(id, i + 1) } }
                                                } else null
                                            )
                                        }
                                    }
                                    if (finished.isNotEmpty()) {
                                        item(key = "caption_done") {
                                            SectionHeader(
                                                "Completed", finished.size, action = "Clear",
                                                onToggle = { doneOpen = !doneOpen }, onAction = { clearing = true }
                                            )
                                        }
                                        item(key = "group_done") {
                                            AnimatedVisibility(
                                                visible = doneOpen,
                                                enter = expandVertically(tween(240)) + fadeIn(tween(240)),
                                                exit = shrinkVertically(tween(240)) + fadeOut(tween(160))
                                            ) {
                                                DoneGroup(
                                                    finished, doneAll, { doneAll = it }, speeds, torrentStats,
                                                    onOpen = { detailId = it.id }, onDelete = { deleting = it }, onAction = { act(it) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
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
            if (!imeOpen) {
                NavBar(
                    tab, ::select, expanded = tab != Tab.BROWSER || dockShown,
                    onAdd = { openAdd(clipboardLink(context)) }
                )
            }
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

    if (clearing) {
        ConfirmSheet(
            title = "Clear finished downloads?",
            confirm = "Clear",
            kind = Kind.DANGER,
            onConfirm = {
                clearing = false
                scope.launch { dao.deleteDone() }
            },
            onDismiss = { clearing = false }
        ) {
            Txt("Finished downloads leave this list. The files stay on your phone.", size = 12, color = C.sub, lines = 3)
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
private fun Header(
    searching: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    onSearch: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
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
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.weight(1f).height(50.dp), contentAlignment = Alignment.CenterEnd) {
            Txt(
                "Downloads",
                Modifier.align(Alignment.CenterStart).alpha((1f - progress * 2f).coerceIn(0f, 1f)),
                size = 26, weight = FontWeight.ExtraBold, color = C.onHero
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
            tint = C.onHero, color = C.onHero.copy(alpha = 0.22f), border = Color.Transparent,
            size = 40.dp, iconSize = 20.dp
        )
        trailing()
    }
}

/** Under the title: live speed in big type with the graph beside it, then three small facts. */
@Composable
private fun HeroSpeed(total: Long, history: List<Long>, active: Int, left: Long) {
    val speed = formatBytes(total)
    val value = if (total > 0) speed.substringBefore(' ') else "0"
    val unit = if (total > 0) speed.substringAfter(' ') + "/s" else "KB/s"
    val eta = if (total > 0 && left > 0) "~" + formatTime(left / total) else "No ETA"
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Txt("LIVE SPEED", size = 11, weight = FontWeight.ExtraBold, color = C.onHero.copy(alpha = 0.8f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Txt(value, size = 50, weight = FontWeight.ExtraBold, color = C.onHero)
                    Txt(
                        unit, Modifier.padding(start = 6.dp, bottom = 9.dp),
                        size = 15, weight = FontWeight.Bold, color = C.onHero.copy(alpha = 0.9f)
                    )
                }
            }
            Spark(history, Modifier.width(130.dp).height(54.dp), color = C.onHero, fillAlpha = 0.2f)
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroChip("$active active")
            HeroChip("${formatBytes(left)} left")
            HeroChip(eta)
        }
    }
}

@Composable
internal fun HeroChip(text: String) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp)).background(C.onHero.copy(alpha = 0.2f))
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) { Txt(text, size = 12, weight = FontWeight.Bold, color = C.onHero) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DownloadRow(
    item: Download,
    speed: Long,
    torrent: TorrentStats? = null,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onAction: () -> Unit,
    /** Inside a [DownloadGroup]: no card of its own. */
    grouped: Boolean = false,
    /** Drag handle or similar, drawn before the icon. */
    leading: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val kind = fileKind(item.fileName)
    // Finished photos and videos show a small preview instead of the icon.
    val thumb by produceState<ImageBitmap?>(null, item.savedUri, item.status) {
        val uri = item.savedUri
        if (item.status == Status.DONE && uri != null && Build.VERSION.SDK_INT >= 29 && (kind.label == "Video" || kind.label == "Image")) {
            value = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.loadThumbnail(Uri.parse(uri), Size(160, 160), null).asImageBitmap() }.getOrNull()
            }
        }
    }
    val isTorrent = item.kind == DownloadType.TORRENT
    val color = when (item.status) {
        Status.PAUSED -> C.warn
        Status.FAILED -> C.bad
        Status.DONE -> C.ok
        Status.QUEUED -> C.orange
        else -> if (isTorrent) C.vio else C.blue
    }
    val tileColor = when {
        item.status == Status.FAILED -> C.bad
        isTorrent -> C.vio
        else -> kind.tint
    }
    val tileLabel = if (isTorrent) "TOR" else item.fileName.substringAfterLast('.', "").uppercase().take(4).ifBlank { null }
    val drive = GoogleDrive.isDrive(Engine.unwrap(item.url))
    val done = item.status == Status.DONE
    val pct = if (item.status != Status.DONE && item.total > 0) (item.downloaded * 100 / item.total).toInt() else null
    val lead = when {
        item.status == Status.DONE -> formatBytes(item.total)
        item.total > 0 -> "${formatBytes(item.downloaded)} of ${formatBytes(item.total)}"
        else -> formatBytes(item.downloaded)
    }
    val starts = if (item.scheduled) "starts ${Scheduler.label(Prefs(context).startHour)}" else null
    val state: String
    val extra: String
    var eta = ""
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
            eta = if (speed > 0 && item.total > 0) formatTime((item.total - item.downloaded) / speed) else ""
            extra = if (torrent != null) "S ${torrent.seeds} · L ${torrent.leechers}" else ""
        }
    }
    val meta = listOf(lead, state, extra).filter { it.isNotBlank() }.joinToString(" · ")

    val tileSize = if (done) 40.dp else 48.dp
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (grouped) Modifier else Modifier.softCard(20.dp))
            .combinedClickable(onClick = onOpen, onLongClick = onDelete, onLongClickLabel = "Delete")
            .padding(
                start = if (leading != null) 6.dp else 14.dp,
                top = if (done) 7.dp else 10.dp, bottom = if (done) 7.dp else 10.dp, end = 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leading?.invoke()
        val bitmap = thumb
        Box {
            if (bitmap != null) {
                Image(bitmap, null, Modifier.size(tileSize).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
            } else GradTile(kind.icon, tileColor, size = tileSize, label = tileLabel)
            if (done) {
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(x = 5.dp, y = 5.dp).size(17.dp)
                        .clip(CircleShape).background(C.ok).border(2.dp, C.surf, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Check, null, Modifier.size(9.dp), tint = Color.White) }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Txt(item.fileName, Modifier.weight(1f, fill = false), size = 15, weight = FontWeight.Bold)
                if (drive && !done) {
                    Box(Modifier.clip(RoundedCornerShape(7.dp)).background(C.orangeSoft).padding(horizontal = 7.dp, vertical = 1.dp)) {
                        Txt("Drive", size = 10, weight = FontWeight.ExtraBold, color = C.orange)
                    }
                }
            }
            if (done) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Txt(
                        hostOf(item) + " · " + formatBytes(item.total), Modifier.weight(1f, fill = false),
                        size = 12, color = C.sub, mono = true, weight = FontWeight.Medium
                    )
                    if (extra.isNotEmpty()) Txt("· $extra", size = 12, color = C.ok, mono = true, weight = FontWeight.Bold)
                }
            } else {
                Txt(meta, size = 12, color = C.sub, mono = true, weight = FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegBar(listOf(overall(item)), color, 8.dp, Modifier.weight(1f), end = lerp(color, Color.White, 0.3f))
                    if (pct != null) Txt("$pct%", size = 12, weight = FontWeight.ExtraBold, color = color, mono = true)
                    if (eta.isNotEmpty()) Txt(eta, size = 12, weight = FontWeight.Bold, color = C.sub, mono = true)
                }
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
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(C.surf2)
                .clickable(role = Role.Button, onClickLabel = label, onClick = onAction),
            contentAlignment = Alignment.Center
        ) { Icon(icon, label, Modifier.size(if (done) 16.dp else 18.dp), tint = if (done) tileColor else color) }
    }
}

/** Where a download came from, in two words at most. */
private fun hostOf(item: Download): String {
    if (item.kind == DownloadType.TORRENT) return "Torrent"
    val link = Engine.unwrap(item.url)
    if (GoogleDrive.isDrive(link)) return "Google Drive"
    return runCatching { Uri.parse(link).host.orEmpty().removePrefix("www.") }.getOrDefault("").ifBlank { "Link" }
}

/** A heading with a count bubble; "Pause all" or "Clear" on the right. */
@Composable
internal fun SectionHeader(
    title: String,
    count: Int?,
    action: String?,
    onToggle: (() -> Unit)? = null,
    onAction: () -> Unit = {}
) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 2.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.then(if (onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier).padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Txt(title, size = 16, weight = FontWeight.ExtraBold)
            if (count != null) {
                Box(Modifier.clip(RoundedCornerShape(9.dp)).background(C.accSoft).padding(horizontal = 8.dp, vertical = 2.dp)) {
                    Txt("$count", size = 11, weight = FontWeight.ExtraBold, color = C.acc)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (action != null) {
            Txt(
                action, Modifier.clickable(onClick = onAction).padding(horizontal = 6.dp, vertical = 6.dp),
                size = 13, weight = FontWeight.ExtraBold, color = C.acc
            )
        }
    }
}

/** One of the four file-type tiles under the header: icon, count, name. Tap to show only that type. */
@Composable
internal fun StatTile(
    icon: ImageVector,
    tint: Color,
    soft: Color,
    value: String,
    label: String,
    modifier: Modifier,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.height(66.dp).clip(shape).background(soft)
            .then(if (selected) Modifier.border(2.dp, tint, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
    ) {
        Icon(icon, null, Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 9.dp).size(20.dp), tint = tint)
        Txt(value, Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 9.dp), size = 13, weight = FontWeight.ExtraBold)
        Txt(label, Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 9.dp), size = 12, weight = FontWeight.ExtraBold)
    }
}

@Composable
private fun CategoryTile(
    icon: ImageVector, tint: Color, soft: Color, count: Int, label: String,
    modifier: Modifier, selected: Boolean, onClick: () -> Unit
) = StatTile(icon, tint, soft, "$count", label, modifier, selected, onClick)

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

/** The dock: a floating pill. Four pages, with the add button sitting in the exact middle of the pill. */
@Composable
fun NavBar(current: Tab, onSelect: (Tab) -> Unit, expanded: Boolean = true, onAdd: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(32.dp)
    val glow = C.acc.copy(alpha = 0.30f)
    Column(Modifier.fillMaxWidth().background(C.bg)) {
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240)) + fadeIn(tween(240)),
            exit = shrinkVertically(tween(240)) + fadeOut(tween(160))
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp)
                    .height(66.dp)
                    .shadow(10.dp, shape, clip = false, ambientColor = glow, spotColor = glow)
                    .background(C.surf, shape)
                    .then(if (C.dark) Modifier.border(1.dp, C.line, shape) else Modifier)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavItem(Icons.Filled.Download, "Files", current == Tab.DOWNLOADS, Modifier.weight(1f)) { onSelect(Tab.DOWNLOADS) }
                NavItem(Icons.Outlined.Language, "Browser", current == Tab.BROWSER, Modifier.weight(1f)) { onSelect(Tab.BROWSER) }
                if (onAdd != null) {
                    // Same width on both sides of it, so it is always dead centre.
                    Box(Modifier.width(76.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        val glowAdd = C.acc.copy(alpha = 0.45f)
                        val addSource = remember { MutableInteractionSource() }
                        val addPressed by addSource.collectIsPressedAsState()
                        val addScale by animateFloatAsState(
                            if (addPressed) 0.88f else 1f,
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "addScale"
                        )
                        val addTurn by animateFloatAsState(
                            if (addPressed) 90f else 0f,
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "addTurn"
                        )
                        Box(
                            Modifier.size(52.dp)
                                .graphicsLayer { scaleX = addScale; scaleY = addScale }
                                .shadow(8.dp, RoundedCornerShape(19.dp), ambientColor = glowAdd, spotColor = glowAdd)
                                .clip(RoundedCornerShape(19.dp))
                                .background(Brush.linearGradient(listOf(C.acc, C.pink)))
                                .clickable(
                                    interactionSource = addSource, indication = null,
                                    role = Role.Button, onClickLabel = "Add download", onClick = onAdd
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Add, "Add download",
                                Modifier.size(28.dp).graphicsLayer { rotationZ = addTurn }, tint = C.onAcc
                            )
                        }
                    }
                }
                NavItem(Icons.Outlined.Schedule, "Schedule", current == Tab.SCHEDULE, Modifier.weight(1f)) { onSelect(Tab.SCHEDULE) }
                NavItem(Icons.Outlined.Tune, "Settings", current == Tab.SETTINGS, Modifier.weight(1f)) { onSelect(Tab.SETTINGS) }
            }
        }
        // Keeps the system gesture area clear whether or not the dock is open.
        Box(Modifier.fillMaxWidth().navigationBarsPadding())
    }
}

/** One dock page. Choosing it makes the capsule spring open behind the icon, and the icon pops up with a small bounce. */
@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val tint by animateColorAsState(if (selected) C.acc else C.sub, tween(220), label = "navTint")
    val bounce = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
    val capsuleWidth by animateDpAsState(
        if (selected) 54.dp else 18.dp,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow), label = "navCapsule"
    )
    val capsuleAlpha by animateFloatAsState(if (selected) 1f else 0f, tween(200), label = "navCapsuleAlpha")
    val lift by animateFloatAsState(if (selected) -1.5f else 0f, bounce, label = "navLift")
    val scale by animateFloatAsState(if (pressed) 0.82f else if (selected) 1.12f else 1f, bounce, label = "navScale")
    val labelScale by animateFloatAsState(if (selected) 1.04f else 1f, bounce, label = "navLabel")
    Column(
        modifier.fillMaxHeight()
            .clickable(interactionSource = source, indication = null, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.width(58.dp).height(30.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.width(capsuleWidth).height(30.dp).clip(RoundedCornerShape(15.dp))
                    .background(C.accSoft.copy(alpha = capsuleAlpha))
            )
            Icon(
                icon, null,
                Modifier.size(22.dp).graphicsLayer { scaleX = scale; scaleY = scale; translationY = lift.dp.toPx() },
                tint = tint
            )
        }
        Txt(
            label, Modifier.padding(top = 3.dp).graphicsLayer { scaleX = labelScale; scaleY = labelScale },
            size = 10, weight = if (selected) FontWeight.ExtraBold else FontWeight.Bold, color = tint
        )
    }
}

/** Several downloads in one rounded box, separated by thin lines. Rows swipe open; the grip drags them. */
@Composable
private fun DownloadGroup(
    list: List<Download>,
    speeds: Map<Long, Long>,
    torrentStats: Map<Long, TorrentStats>,
    onOpen: (Download) -> Unit,
    onDelete: (Download) -> Unit,
    onAction: (Download) -> Unit,
    border: Color = C.line,
    header: (@Composable () -> Unit)? = null,
    onReorder: ((List<Long>) -> Unit)? = null
) {
    var dragId by remember { mutableStateOf<Long?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var rowH by remember { mutableFloatStateOf(0f) }
    val dragIndex = list.indexOfFirst { it.id == dragId }
    val target = if (dragIndex >= 0 && rowH > 0f) (dragIndex + (dragY / rowH).roundToInt()).coerceIn(0, list.lastIndex) else -1
    val commit by rememberUpdatedState {
        if (dragIndex >= 0 && target >= 0 && target != dragIndex) {
            val moved = list.toMutableList()
            moved.add(target, moved.removeAt(dragIndex))
            onReorder?.invoke(moved.map { it.id })
        }
        dragId = null
        dragY = 0f
    }

    Column(Modifier.fillMaxWidth().softCard(24.dp, if (border != C.line) border else null)) {
        header?.invoke()
        list.forEachIndexed { index, item ->
            key(item.id) {
                val dragging = index == dragIndex
                val shift = when {
                    dragIndex < 0 -> 0f
                    dragging -> dragY
                    dragIndex < target && index in (dragIndex + 1)..target -> -rowH
                    dragIndex > target && index in target until dragIndex -> rowH
                    else -> 0f
                }
                val settled by animateFloatAsState(shift, tween(160), label = "shift")
                val label = when (item.status) {
                    Status.ACTIVE, Status.QUEUED -> "Pause"
                    Status.PAUSED -> "Resume"
                    Status.FAILED -> "Retry"
                    else -> "Open"
                }
                Box(
                    Modifier.fillMaxWidth().zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer { translationY = if (dragging) shift else settled }
                        .onSizeChanged { rowH = it.height.toFloat() }
                ) {
                    SwipeReveal(
                        actions = listOf(
                            SwipeAction(label, C.acc, C.onAcc) { onAction(item) },
                            SwipeAction("Delete", C.bad, Color.White) { onDelete(item) }
                        ),
                        background = if (dragging) C.surf2 else C.surf
                    ) {
                        DownloadRow(
                            item = item,
                            speed = speeds[item.id] ?: 0,
                            torrent = torrentStats[item.id],
                            onOpen = { onOpen(item) },
                            onDelete = { onDelete(item) },
                            onAction = { onAction(item) },
                            grouped = true,
                            leading = if (onReorder != null) {
                                {
                                    Box(
                                        Modifier.size(width = 26.dp, height = 46.dp).pointerInput(item.id) {
                                            detectDragGestures(
                                                onDragStart = { dragId = item.id; dragY = 0f },
                                                onDragEnd = { commit() },
                                                onDragCancel = { dragId = null; dragY = 0f },
                                                onDrag = { change, amount -> change.consume(); dragY += amount.y }
                                            )
                                        },
                                        contentAlignment = Alignment.Center
                                    ) { Icon(Icons.Outlined.DragHandle, "Drag to reorder", Modifier.size(20.dp), tint = C.sub.copy(alpha = 0.7f)) }
                                }
                            } else null
                        )
                    }
                    if (index > 0 && !dragging) {
                        Box(Modifier.align(Alignment.TopStart).fillMaxWidth().height(1.dp).background(C.line))
                    }
                }
            }
        }
    }
}

/** Finished downloads in one card; three shown until "Show all". */
@Composable
private fun DoneGroup(
    list: List<Download>,
    all: Boolean,
    onAll: (Boolean) -> Unit,
    speeds: Map<Long, Long>,
    torrentStats: Map<Long, TorrentStats>,
    onOpen: (Download) -> Unit,
    onDelete: (Download) -> Unit,
    onAction: (Download) -> Unit
) {
    val shown = if (all) list else list.take(3)
    Column(Modifier.fillMaxWidth().softCard(24.dp)) {
        shown.forEachIndexed { index, item ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(C.line))
            SwipeReveal(listOf(SwipeAction("Delete", C.bad, Color.White) { onDelete(item) })) {
                DownloadRow(
                    item = item,
                    speed = speeds[item.id] ?: 0,
                    torrent = torrentStats[item.id],
                    onOpen = { onOpen(item) },
                    onDelete = { onDelete(item) },
                    onAction = { onAction(item) },
                    grouped = true
                )
            }
        }
        if (list.size > 3) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.line))
            Txt(
                if (all) "Show less" else "Show all ${list.size}",
                Modifier.fillMaxWidth().clickable { onAll(!all) }.padding(vertical = 12.dp),
                size = 12, weight = FontWeight.ExtraBold, color = C.acc, align = TextAlign.Center
            )
        }
    }
}

/** The gradient top of a dock page: its title, then whatever [content] adds beneath it. */
@Composable
internal fun HeroHeader(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(C.heroBrush)
            .statusBarsPadding()
    ) {
        Box(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 8.dp).height(50.dp),
            contentAlignment = Alignment.CenterStart
        ) { Txt(title, size = 26, weight = FontWeight.ExtraBold, color = C.onHero) }
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp), content = content)
    }
}
