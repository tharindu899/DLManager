package com.tharindu.dlmanager.ui

import android.widget.Toast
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
        Scaffold(
            containerColor = Ground,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        addHeaders = ""
                        addUrl = clipboardLink(context)
                    },
                    containerColor = Lime, contentColor = OnLime
                ) { Icon(Icons.Filled.Add, contentDescription = "Add download") }
            }
        ) { inner ->
            Column(Modifier.fillMaxSize().padding(inner)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Downloads", Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    if (speeds.isNotEmpty()) {
                        Text("↓ ${formatBytes(speeds.values.sum())}/s", color = Lime, fontSize = 13.sp)
                    }
                    IconButton(onClick = { browsing = true }) { Icon(Icons.Outlined.Language, "Browser") }
                    IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Outlined.Tune, "Settings") }
                }
                Row(
                    Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Filter.entries.forEach { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text("${f.label} ${items.count { f.matches(it.status) }}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Lime, selectedLabelColor = OnLime
                            )
                        )
                    }
                }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
    }

    addUrl?.let { initial ->
        AddSheet(initial, addHeaders, onDismiss = { addUrl = null }) { url, name, threads, headers, scheduled ->
            addUrl = null
            scope.launch {
                val now = !scheduled || Scheduler.inWindow(prefs)
                dao.insert(
                    Download(
                        url = url, fileName = name, threads = threads, headers = headers,
                        scheduled = scheduled, status = if (now) Status.QUEUED else Status.PAUSED
                    )
                )
                if (now) DownloadService.send(context, DownloadService.ACTION_SYNC)
                Scheduler.apply(context)
                if (browsing) Toast.makeText(context, "Added to downloads", Toast.LENGTH_SHORT).show()
            }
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
    val (icon, tint) = when {
        mime.startsWith("video/") -> Icons.Outlined.Movie to Sky
        mime.startsWith("audio/") -> Icons.Outlined.MusicNote to Amber
        ext == "apk" -> Icons.Outlined.Android to Lime
        mime.startsWith("text/") || ext == "pdf" -> Icons.Outlined.Description to TextMain
        else -> Icons.Outlined.Inventory2 to Lime
    }
    val size = if (item.total > 0) formatBytes(item.total) else "?"
    val amount = "${formatBytes(item.downloaded)} / $size"
    val info = when (item.status) {
        Status.DONE -> "${formatBytes(item.total)} · Done"
        Status.QUEUED -> "Queued · $amount"
        Status.PAUSED ->
            if (item.scheduled) "Scheduled ${Scheduler.label(Prefs(LocalContext.current).startHour)} · $amount"
            else "Paused · $amount"
        Status.FAILED -> item.error ?: "Failed"
        else -> buildString {
            append(amount)
            if (speed > 0) {
                append(" · ${formatBytes(speed)}/s")
                if (item.total > 0) append(" · ${formatTime((item.total - item.downloaded) / speed)}")
            }
        }
    }
    val infoColor = when (item.status) {
        Status.PAUSED -> Amber
        Status.FAILED -> Danger
        else -> Muted
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardColor)
            .combinedClickable(onClick = onOpen, onLongClick = onDelete, onLongClickLabel = "Delete")
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Raised),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = tint) }

        Column(
            Modifier.weight(1f).padding(start = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(item.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (item.status != Status.DONE && item.total > 0) {
                LinearProgressIndicator(
                    progress = { (item.downloaded.toFloat() / item.total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (item.status == Status.PAUSED) Amber else Lime,
                    trackColor = Track
                )
            }
            Text(info, fontSize = 12.sp, color = infoColor, maxLines = 2)
        }

        IconButton(onClick = onAction) {
            when (item.status) {
                Status.ACTIVE, Status.QUEUED -> Icon(Icons.Filled.Pause, "Pause")
                Status.PAUSED -> Icon(Icons.Filled.PlayArrow, "Resume", tint = Amber)
                Status.FAILED -> Icon(Icons.Filled.Refresh, "Retry", tint = Danger)
                else -> Icon(Icons.AutoMirrored.Filled.OpenInNew, "Open file")
            }
        }
    }
}
