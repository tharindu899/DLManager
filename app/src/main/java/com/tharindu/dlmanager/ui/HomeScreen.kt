package com.tharindu.dlmanager.ui

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tharindu.dlmanager.BuildConfig
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.data.Status
import com.tharindu.dlmanager.download.DownloadService
import com.tharindu.dlmanager.download.Scheduler
import com.tharindu.dlmanager.download.Storage
import com.tharindu.dlmanager.download.addDownload
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.download.formatTime
import com.tharindu.dlmanager.update.UpdateState
import com.tharindu.dlmanager.update.Updater
import kotlinx.coroutines.launch

private enum class Filter(val label: String, val matches: (String) -> Boolean) {
    ALL("All", { true }), ACTIVE("Active", { it != Status.DONE }), DONE("Done", { it == Status.DONE })
}

/** [sharedUrl] is a link received from another app's share menu. */
@Composable
fun HomeScreen(sharedUrl: String?, onSharedUrlUsed: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { AppDatabase.get(context).downloads() }
    val flow = remember { dao.observe() }
    val items by flow.collectAsStateWithLifecycle(emptyList<Download>())
    val speeds by DownloadService.speeds.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var addUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var addHeaders by rememberSaveable { mutableStateOf("") }
    var browsing by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val prefs = remember { Prefs(context) }
    val focused = LocalWindowInfo.current.isWindowFocused
    var deleting by remember { mutableStateOf<Download?>(null) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    val history by DownloadService.history.collectAsStateWithLifecycle()
    val totalHistory by DownloadService.totalHistory.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val visible = items.filter { filter.matches(it.status) }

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

    LaunchedEffect(sharedUrl) {
        if (sharedUrl != null) {
            addHeaders = ""
            addUrl = sharedUrl
            onSharedUrlUsed()
        }
    }

    // Android only lets the focused app read the clipboard.
    LaunchedEffect(focused) {
        if (!focused || !prefs.catchLinks || addUrl != null || browsing) return@LaunchedEffect
        val link = clipboardLink(context)
        if (link != prefs.lastCaughtLink && looksLikeFile(link)) {
            prefs.lastCaughtLink = link
            addHeaders = ""
            addUrl = link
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

    val detail = items.firstOrNull { it.id == detailId }
    if (detail != null) {
        DetailScreen(
            item = detail,
            speed = speeds[detail.id] ?: 0,
            history = history[detail.id].orEmpty(),
            onBack = { detailId = null },
            onAction = { act(detail) },
            onDelete = { deleting = detail }
        )
    } else if (settingsOpen) {
        SettingsScreen(onClose = {
            settingsOpen = false
            // Apply new limits to waiting downloads and move the alarms.
            scope.launch {
                Scheduler.apply(context)
                if (items.any { it.status == Status.QUEUED || it.status == Status.ACTIVE }) {
                    DownloadService.send(context, DownloadService.ACTION_SYNC)
                }
            }
        })
    } else if (browsing) {
        BrowserScreen(onClose = { browsing = false }) { url, headers ->
            addHeaders = headers
            addUrl = url
        }
    } else {
        Box(Modifier.fillMaxSize().screenBackground()) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Lime),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.Download, contentDescription = null, tint = OnLime) }
                    Text(
                        "Downloads", Modifier.weight(1f).padding(start = 10.dp),
                        fontFamily = Grotesk, fontSize = 22.sp, fontWeight = FontWeight.Bold
                    )
                    SquareButton(onClick = { browsing = true }) { Icon(Icons.Outlined.Language, "Browser") }
                }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 124.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "speed") {
                        SpeedCard(speeds.values.sum(), totalHistory, items.count { it.status == Status.ACTIVE })
                    }
                    item(key = "filter") {
                        Segmented(Filter.entries, filter, { filter = it }, Modifier.padding(vertical = 6.dp)) { f, content ->
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(f.label, color = content, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("${items.count { f.matches(it.status) }}", color = content.copy(alpha = 0.6f), fontSize = 13.sp)
                            }
                        }
                    }
                    if (visible.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                "Nothing here yet. Tap + to add a link.",
                                Modifier.padding(horizontal = 8.dp, vertical = 24.dp), color = Muted, fontSize = 13.sp
                            )
                        }
                    }
                    items(visible, key = { it.id }) { item ->
                        DownloadRow(
                            item = item,
                            speed = speeds[item.id] ?: 0,
                            onOpen = { detailId = item.id },
                            onDelete = { deleting = item },
                            onAction = { act(item) }
                        )
                    }
                }
            }

            // The list fades out behind the bottom bar.
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().height(120.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Ground.copy(alpha = 0.95f))))
            )
            Row(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f).height(64.dp).card(32.dp, NavColor).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavItem(Icons.Filled.Download, "Downloads", selected = true) {
                        scope.launch { listState.animateScrollToItem(0) }
                    }
                    NavItem(Icons.Outlined.Language, "Web browser") { browsing = true }
                    NavItem(Icons.Outlined.Tune, "Settings") { settingsOpen = true }
                }
                Box(
                    Modifier.size(64.dp).glow(Lime, 32.dp).clip(CircleShape).background(Lime)
                        .clickable(role = Role.Button) {
                            addHeaders = ""
                            addUrl = clipboardLink(context)
                        },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Add, "Add download", Modifier.size(28.dp), tint = OnLime) }
            }
        }
    }

    addUrl?.let { initial ->
        AddSheet(initial, addHeaders, onDismiss = { addUrl = null }) { url, name, threads, headers, scheduled ->
            addUrl = null
            scope.launch { addDownload(context, url, name, threads, headers, scheduled) }
        }
    }

    deleting?.let { item -> DeleteDialog(item) { deleting = null } }
    if (showUpdate) UpdateDialog { showUpdate = false }
}

private fun clipboardLink(context: Context): String {
    val text = context.getSystemService(ClipboardManager::class.java)
        .primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
    return if (text.startsWith("http://") || text.startsWith("https://")) text else ""
}

private val FILE_TYPES = setOf(
    "mp4", "mkv", "webm", "avi", "mov", "mp3", "m4a", "flac", "wav", "zip", "rar", "7z", "gz",
    "apk", "iso", "pdf", "epub", "jpg", "png", "exe", "srt"
)

private fun looksLikeFile(link: String) =
    link.substringBefore('?').substringAfterLast('/').substringAfterLast('.', "").lowercase() in FILE_TYPES

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(64.dp, 48.dp).clip(RoundedCornerShape(24.dp))
            .background(if (selected) LimeSoft else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, label, tint = if (selected) Lime else Muted) }
}

@Composable
private fun SpeedCard(total: Long, history: List<Long>, active: Int) {
    val speed = formatBytes(total)
    val value = if (total > 0) speed.substringBefore(' ') else "0"
    val unit = if (total > 0) speed.substringAfter(' ') + "/s" else "KB/s"
    val peak = history.maxOrNull() ?: 0
    Column(Modifier.fillMaxWidth().card(28.dp).padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Live speed", Modifier.weight(1f))
            Pill("$active active", if (active > 0) Lime else Muted, dot = true)
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text(value, Modifier.alignByBaseline(), fontFamily = Grotesk, fontSize = 48.sp, fontWeight = FontWeight.Bold)
            Text(unit, Modifier.alignByBaseline().padding(start = 6.dp).weight(1f), color = Muted, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (peak > 0) {
                val text = formatBytes(peak)
                val short = if (text.substringAfter(' ') + "/s" == unit) text.substringBefore(' ') else "$text/s"
                Text("peak $short", Modifier.alignByBaseline(), color = Muted, fontSize = 12.sp)
            }
        }
        AreaChart(history, Modifier.fillMaxWidth().padding(top = 8.dp).height(56.dp), smooth = true)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadRow(
    item: Download,
    speed: Long,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onAction: () -> Unit
) {
    val context = LocalContext.current
    val kind = fileKind(item.fileName)
    val color = when (item.status) {
        Status.PAUSED -> Amber
        Status.FAILED -> Danger
        Status.DONE -> Lime
        else -> kind.tint
    }
    val size = if (item.total > 0) formatBytes(item.total) else "?"
    val amount = if (item.status == Status.DONE) size else "${formatBytes(item.downloaded)} of $size"
    val state = when (item.status) {
        Status.DONE -> "Done"
        Status.QUEUED -> "Queued"
        Status.PAUSED ->
            if (item.scheduled) "Scheduled for ${Scheduler.label(Prefs(context).startHour)}" else "Paused"
        Status.FAILED -> item.error ?: "Failed"
        else -> when {
            speed <= 0 -> "Downloading…"
            item.total > 0 -> "${formatBytes(speed)}/s · ${formatTime((item.total - item.downloaded) / speed)} left"
            else -> "${formatBytes(speed)}/s"
        }
    }
    val progress = when {
        item.status == Status.DONE -> 1f
        item.total > 0 -> item.downloaded.toFloat() / item.total
        else -> 0f
    }
    Row(
        Modifier
            .fillMaxWidth()
            .card(24.dp)
            .combinedClickable(onClick = onOpen, onLongClick = onDelete, onLongClickLabel = "Delete")
            .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Ring(progress, SolidColor(color), size = 48.dp, stroke = 4.dp) {
            Icon(kind.icon, contentDescription = null, Modifier.size(20.dp), tint = color)
        }

        Column(
            Modifier.weight(1f).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(item.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(amount, color = Muted, fontSize = 12.sp)
            Text(
                state, color = if (item.status == Status.QUEUED) Muted else color,
                fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }

        val fill = when (item.status) {
            Status.PAUSED -> Amber
            Status.FAILED -> Danger.copy(alpha = 0.14f)
            else -> Raised
        }
        SquareButton(onClick = onAction, color = fill, border = Color.Transparent) {
            when (item.status) {
                Status.ACTIVE, Status.QUEUED -> Icon(Icons.Filled.Pause, "Pause")
                Status.PAUSED -> Icon(Icons.Filled.PlayArrow, "Resume", tint = OnLime)
                Status.FAILED -> Icon(Icons.Filled.Refresh, "Retry", tint = Danger)
                else -> Icon(Icons.Filled.NorthEast, "Open file", Modifier.size(20.dp))
            }
        }
    }
}
