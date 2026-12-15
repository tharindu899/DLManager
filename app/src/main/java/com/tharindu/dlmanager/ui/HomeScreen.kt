package com.tharindu.dlmanager.ui

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.tharindu.dlmanager.download.Scheduler
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.BuildConfig
import com.tharindu.dlmanager.update.UpdateState
import com.tharindu.dlmanager.update.Updater
import androidx.compose.ui.platform.LocalWindowInfo
import android.content.Context
import android.Manifest
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.download.DownloadService
import com.tharindu.dlmanager.download.addDownload
import com.tharindu.dlmanager.download.Storage
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.download.formatTime
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tharindu.dlmanager.data.Status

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
        val totalSpeed = speeds.values.sum()
        val trend = remember(history) { totalHistory(history) }
        val activeCount = items.count { it.status == Status.ACTIVE }
        Box(Modifier.fillMaxSize().ambientGlow(x = 0.75f, y = 150.dp)) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Lime),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Outlined.FileDownload, null, tint = OnLime, modifier = Modifier.size(20.dp)) }
                    Text("Downloads", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = Display)
                    IconChip(Icons.Outlined.Language, "Browser", { browsing = true })
                }
                Spacer(Modifier.height(16.dp))
                HeroCard(
                    speed = totalSpeed,
                    active = activeCount,
                    trend = trend,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .glass(RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Filter.entries.forEach { f ->
                        val selected = filter == f
                        Box(
                            Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) Lime else Color.Transparent)
                                .clickable { filter = f },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${f.label} ${items.count { f.matches(it.status) }}",
                                color = if (selected) OnLime else TextMain.copy(alpha = 0.8f),
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (visible.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Nothing here yet", color = Muted, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    Brush.verticalGradient(0.82f to Color.Black, 1f to Color.Transparent),
                                    blendMode = BlendMode.DstIn
                                )
                            },
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
            }

            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .fillMaxWidth()
                    .height(64.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .shadow(12.dp, RoundedCornerShape(32.dp))
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xFF1C2028))
                        .border(1.dp, Hair, RoundedCornerShape(32.dp))
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavItem(Icons.Outlined.FileDownload, "Downloads", selected = true) {}
                    NavItem(Icons.Outlined.Language, "Browser", selected = false) { browsing = true }
                    NavItem(Icons.Outlined.Tune, "Settings", selected = false) { settingsOpen = true }
                }
                Box(
                    Modifier
                        .size(64.dp)
                        .shadow(14.dp, CircleShape, ambientColor = Lime.copy(alpha = 0.35f), spotColor = Lime.copy(alpha = 0.35f))
                        .clip(CircleShape)
                        .background(Lime)
                        .clickable {
                            addHeaders = ""
                            addUrl = clipboardLink(context)
                        },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Add, contentDescription = "Add download", tint = OnLime, modifier = Modifier.size(28.dp)) }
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

/** Total speed over time, summing every running download second by second. */
private fun totalHistory(history: Map<Long, List<Long>>): List<Long> {
    val lists = history.values.filter { it.isNotEmpty() }
    if (lists.isEmpty()) return emptyList()
    val length = lists.maxOf { it.size }
    return List(length) { i ->
        lists.sumOf { list ->
            val index = i - (length - list.size)
            if (index >= 0) list[index] else 0L
        }
    }
}

@Composable
private fun HeroCard(speed: Long, active: Int, trend: List<Long>, modifier: Modifier = Modifier) {
    val text = formatBytes(speed)
    val number = text.substringBeforeLast(' ')
    val unit = text.substringAfterLast(' ', "B")
    val peak = trend.maxOrNull() ?: 0L
    Column(
        modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.03f))))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(28.dp))
            .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SectionLabel("Live speed") }
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Lime.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Lime))
                Spacer(Modifier.width(6.dp))
                Text("$active active", color = Lime, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text(number, fontSize = 44.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp, fontFamily = Display)
            Text(
                "$unit/s", color = Muted, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
            )
            Spacer(Modifier.weight(1f))
            if (peak > 0) {
                Text(
                    "peak ${formatBytes(peak)}/s", color = Muted, fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
        Sparkline(trend, Modifier.fillMaxWidth().weight(1f))
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .width(64.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) Lime.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) Lime else Muted, modifier = Modifier.size(22.dp))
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
    val mime = Storage.mime(item.fileName)
    val ext = item.fileName.substringAfterLast('.', "").lowercase()
    val (icon, kindTint) = when {
        mime.startsWith("video/") -> Icons.Outlined.Movie to Sky
        mime.startsWith("audio/") -> Icons.Outlined.MusicNote to Amber
        ext == "apk" -> Icons.Outlined.Android to Lime
        mime.startsWith("text/") || ext == "pdf" -> Icons.Outlined.Description to TextMain
        else -> Icons.Outlined.Inventory2 to Lime
    }
    val size = if (item.total > 0) formatBytes(item.total) else "?"
    val amount = if (item.status == Status.DONE) formatBytes(item.total) else "${formatBytes(item.downloaded)} of $size"
    val state = when (item.status) {
        Status.DONE -> "Done"
        Status.QUEUED -> "Queued"
        Status.PAUSED ->
            if (item.scheduled) "Scheduled ${Scheduler.label(Prefs(LocalContext.current).startHour)}"
            else "Paused"
        Status.FAILED -> item.error ?: "Failed"
        else ->
            if (speed > 0) buildString {
                append("${formatBytes(speed)}/s")
                if (item.total > 0) append(" · ${formatTime((item.total - item.downloaded) / speed)} left")
            } else "Starting…"
    }
    val accent = when (item.status) {
        Status.PAUSED -> Amber
        Status.FAILED -> Danger
        Status.QUEUED -> Muted
        else -> kindTint
    }
    val progress = when {
        item.status == Status.DONE -> 1f
        item.total > 0 -> (item.downloaded.toFloat() / item.total).coerceIn(0f, 1f)
        else -> 0f
    }
    val buttonBg = when (item.status) {
        Status.PAUSED -> Amber
        Status.FAILED -> Danger
        else -> GlassStrong
    }
    val buttonFg = if (item.status == Status.PAUSED || item.status == Status.FAILED) OnLime else TextMain

    Row(
        Modifier
            .fillMaxWidth()
            .height(88.dp)
            .glass()
            .combinedClickable(onClick = onOpen, onLongClick = onDelete, onLongClickLabel = "Delete")
            .padding(start = 14.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProgressRing(progress, accent, Modifier.size(52.dp), strokeWidth = 4.dp) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(
            Modifier.weight(1f).padding(start = 14.dp, end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(item.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(amount, fontSize = 12.sp, color = Muted, maxLines = 1)
            Text(state, fontSize = 12.sp, color = accent, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val (actionIcon, actionLabel) = when (item.status) {
            Status.ACTIVE, Status.QUEUED -> Icons.Filled.Pause to "Pause"
            Status.PAUSED -> Icons.Filled.PlayArrow to "Resume"
            Status.FAILED -> Icons.Filled.Refresh to "Retry"
            else -> Icons.AutoMirrored.Filled.OpenInNew to "Open file"
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(buttonBg)
                .clickable(onClick = onAction),
            contentAlignment = Alignment.Center
        ) { Icon(actionIcon, actionLabel, tint = buttonFg, modifier = Modifier.size(20.dp)) }
    }
}
