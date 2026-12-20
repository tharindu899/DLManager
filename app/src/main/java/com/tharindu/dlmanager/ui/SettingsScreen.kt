package com.tharindu.dlmanager.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tharindu.dlmanager.BuildConfig
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.download.RateLimiter
import com.tharindu.dlmanager.download.Storage
import com.tharindu.dlmanager.update.Updater
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import java.util.Locale

private fun speedLabel(kb: Int) = when {
    kb == 0 -> "Off"
    kb < 1024 -> "$kb KB/s"
    else -> "${kb / 1024} MB/s"
}

/** "01:00", the way the mockups show the active hours. */
fun hourLabel(hour: Int): String = String.format(Locale.US, "%02d:00", hour)

@Composable
fun SettingsScreen(onClose: () -> Unit, embedded: Boolean = false) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    var maxActive by remember { mutableStateOf(prefs.maxActive) }
    var threads by remember { mutableStateOf(prefs.threads) }
    var limit by remember { mutableStateOf(prefs.speedLimitKb) }
    var start by remember { mutableStateOf(prefs.startHour) }
    var end by remember { mutableStateOf(prefs.endHour) }
    var wifiOnly by remember { mutableStateOf(prefs.wifiOnly) }
    var autoResume by remember { mutableStateOf(prefs.autoResume) }
    var catchLinks by remember { mutableStateOf(prefs.catchLinks) }
    var autoUpdate by remember { mutableStateOf(prefs.autoUpdate) }
    var chargingOnly by remember { mutableStateOf(prefs.chargingOnly) }
    var autoFolders by remember { mutableStateOf(prefs.autoFolders) }
    var clearing by remember { mutableStateOf(false) }
    var hours by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var showUpdate by remember { mutableStateOf(false) }
    BackHandler(onBack = onClose)
    var folder by remember { mutableStateOf(Storage.folderLabel(context)) }
    var pickFolder by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            // Let go of the folder that was used before.
            val old = prefs.saveTree
            if (old.isNotEmpty() && old != uri.toString()) {
                runCatching {
                    context.contentResolver.releasePersistableUriPermission(
                        Uri.parse(old), Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
            }
            prefs.saveTree = uri.toString()
            folder = Storage.folderLabel(context)
        }
    }

    // Embedded under the dock, which already covers the navigation bar inset. The header draws under the status bar itself.
    val insets = if (embedded) Modifier else Modifier.navigationBarsPadding()
    Column(Modifier.fillMaxSize().background(C.bg).then(insets)) {
        HeroHeader("Settings") {
            Txt("SAVING TO", size = 11, weight = FontWeight.ExtraBold, color = C.onHero.copy(alpha = 0.8f))
            Txt(folder, Modifier.padding(top = 2.dp), size = 34, weight = FontWeight.ExtraBold, color = C.onHero)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip("$maxActive at once")
                HeroChip("$threads threads")
                HeroChip(if (limit == 0) "No limit" else speedLabel(limit))
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (embedded) 110.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(Icons.Outlined.Wifi, C.blue, C.blueSoft, if (wifiOnly) "On" else "Off", "Wi-Fi", Modifier.weight(1f), wifiOnly) {
                    wifiOnly = !wifiOnly; prefs.wifiOnly = wifiOnly
                }
                StatTile(Icons.Outlined.BatteryChargingFull, C.ok, C.okSoft, if (chargingOnly) "On" else "Off", "Charging", Modifier.weight(1f), chargingOnly) {
                    chargingOnly = !chargingOnly; prefs.chargingOnly = chargingOnly
                }
                StatTile(Icons.Outlined.Replay, C.vio, C.vioSoft, if (autoResume) "On" else "Off", "Resume", Modifier.weight(1f), autoResume) {
                    autoResume = !autoResume; prefs.autoResume = autoResume
                }
                StatTile(Icons.Outlined.ContentPaste, C.orange, C.orangeSoft, if (catchLinks) "On" else "Off", "Links", Modifier.weight(1f), catchLinks) {
                    catchLinks = !catchLinks; prefs.catchLinks = catchLinks
                }
            }
            Group("Appearance") { ThemePicker(prefs) }
            Group("Downloads") {
                Choice(
                    Icons.Outlined.Download, C.blue, C.blueSoft, "Downloads at once", "Others wait in the queue",
                    maxActive, listOf(1, 2, 3, 4, 5), 3, { "$it" }
                ) { maxActive = it; prefs.maxActive = it }
                Choice(
                    Icons.Outlined.Layers, C.vio, C.vioSoft, "Default threads", "Connections per file",
                    threads, listOf(4, 8, 16, 32), 2, { "$it" }
                ) { threads = it; prefs.threads = it }
                Choice(
                    Icons.Outlined.FlashOn, C.warn, C.warnSoft, "Speed limit", "Shared by all downloads",
                    limit, listOf(0, 256, 512, 1024, 2048, 5120, 10240), 2, ::speedLabel
                ) {
                    limit = it; prefs.speedLimitKb = it
                    RateLimiter.bytesPerSecond = it * 1024L
                }
                TileRow(
                    Icons.Outlined.Schedule, C.orange, C.orangeSoft, "Active hours",
                    Modifier.clickable { hours = true }, note = "When scheduled downloads run"
                ) { Value("${hourLabel(start)} – ${hourLabel(end)}") }
                TileRow(
                    Icons.Outlined.FolderOpen, C.cyan, C.cyanSoft, "Save to",
                    Modifier.clickable { pickFolder = true }, note = "Where finished files go"
                ) { Value(folder) }
                Switch(
                    Icons.Outlined.Category, C.pink, C.pinkSoft, "Sort into folders",
                    "Video, Music, Documents… (Download folder only)", autoFolders
                ) { autoFolders = it; prefs.autoFolders = it }
                TileRow(
                    Icons.Outlined.DeleteSweep, C.bad, C.badSoft, "Clear finished",
                    Modifier.clickable { clearing = true }, note = "Removes them from the list, files stay"
                ) { Arrow() }
            }
            Group("App") {
                Switch(Icons.Outlined.SystemUpdate, C.vio, C.vioSoft, "Update check on start", "Once each launch", autoUpdate) { autoUpdate = it; prefs.autoUpdate = it }
                TileRow(
                    Icons.Outlined.Sync, C.blue, C.blueSoft, "Check for updates",
                    Modifier.clickable {
                        Updater.check()
                        showUpdate = true
                    }
                ) { Value("v${BuildConfig.VERSION_NAME}") }
            }
        }
    }
    if (hours) {
        HoursSheet(
            start, end,
            onStart = { start = it; prefs.startHour = it },
            onEnd = { end = it; prefs.endHour = it },
            onDismiss = { hours = false }
        )
    }
    if (pickFolder) {
        AppSheet("Save to", onDismiss = { pickFolder = false }) {
            Txt("Finished files are copied here. Downloads in progress stay private until they finish.", size = 12, color = C.sub, lines = 3)
            NoteRow(
                "Download folder", "The public Download/ folder",
                Modifier.clickable {
                    prefs.saveTree = ""
                    folder = Storage.folderLabel(context)
                    pickFolder = false
                }
            ) { if (prefs.saveTree.isEmpty()) Icon(Icons.Filled.Check, null, tint = C.acc) }
            NoteRow(
                "Choose folder…", "Pick any folder on this phone or SD card",
                Modifier.clickable {
                    pickFolder = false
                    picker.launch(null)
                }
            ) { if (prefs.saveTree.isNotEmpty()) Icon(Icons.Filled.Check, null, tint = C.acc) }
        }
    }
    if (clearing) {
        ConfirmSheet(
            title = "Clear finished downloads?",
            confirm = "Clear",
            kind = Kind.DANGER,
            onConfirm = {
                clearing = false
                scope.launch { AppDatabase.get(context).downloads().deleteDone() }
            },
            onDismiss = { clearing = false }
        ) {
            Txt("Finished downloads leave this list. The files stay on your phone.", size = 12, color = C.sub, lines = 3)
        }
    }
    if (showUpdate) UpdateDialog { showUpdate = false }
}

/** Dark, Day, Midnight and Candy as small previews; the open one has a coloured frame. */
@Composable
private fun ThemePicker(prefs: Prefs) {
    val options = listOf(
        Triple("dark", "Dark", Color(0xFF0E0E10)),
        Triple("day", "Day", Color(0xFFF5F2EC)),
        Triple("midnight", "Midnight", Color(0xFF060A16)),
        Triple("candy", "Candy", Color(0xFFF4F1FF))
    )
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { (key, label, bg) ->
            val on = C.name == key
            val frame = when (key) {
                "midnight" -> Color(0xFF6B9BFF)
                "candy" -> Color(0xFF5B36F2)
                "day" -> Color(0xFFF2A13A)
                else -> Color(0xFFFFB75A)
            }
            val bar = when (key) {
                "day", "candy" -> Color.White
                "midnight" -> Color(0xFF151E37)
                else -> Color(0xFF1F1F23)
            }
            val first = when (key) { "midnight" -> Color(0xFF6B9BFF); "candy" -> Color(0xFF5B36F2); else -> Color(0xFFFFA64D) }
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                    .selectable(selected = on, role = Role.RadioButton) { prefs.theme = key; AppTheme.mode = key },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().height(74.dp).clip(RoundedCornerShape(18.dp)).background(bg)
                        .border(if (on) 2.dp else 1.dp, if (on) frame else C.line, RoundedCornerShape(18.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(bar))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(first, Color(0xFF8B5CF6), Color(0xFF10B981)).forEach {
                            Box(Modifier.size(11.dp).clip(CircleShape).background(it))
                        }
                    }
                }
                Txt(label, size = 13, weight = if (on) FontWeight.ExtraBold else FontWeight.Medium, color = if (on) C.text else C.sub)
            }
        }
    }
}

/** Start and end of the window in which scheduled downloads run. */
@Composable
fun HoursSheet(start: Int, end: Int, onStart: (Int) -> Unit, onEnd: (Int) -> Unit, onDismiss: () -> Unit) {
    val hours = (end - start + 24) % 24
    AppSheet("Active hours", onDismiss = onDismiss) {
        Txt("Scheduled downloads begin at the start and pause again at the end.", size = 12, color = C.sub, lines = 3)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Caption("Starts") }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Caption("Ends") }
        }
        Box(Modifier.fillMaxWidth().height(WheelItem * 5)) {
            // The band that marks the picked hour.
            Box(Modifier.align(Alignment.Center).fillMaxWidth().height(WheelItem).panel(C.accSoft, C.acc, 14.dp))
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HourWheel(start, blocked = end, onPick = onStart, modifier = Modifier.weight(1f))
                HourWheel(end, blocked = start, onPick = onEnd, modifier = Modifier.weight(1f))
            }
        }
        Row(
            Modifier.fillMaxWidth().panel(C.surf2, C.surf2, 14.dp).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(C.ok))
            val unit = if (hours == 1) "hour" else "hours"
            val note = if (end < start) " · overnight" else ""
            Txt("Runs every day for $hours $unit$note", size = 13, weight = FontWeight.Medium, lines = 2)
        }
    }
}

private val WheelItem = 52.dp

/** A snapping list of the 24 hours. The hour in the middle band is the picked one. */
@Composable
private fun HourWheel(value: Int, blocked: Int, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = value)
    val fling = rememberSnapFlingBehavior(state)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val itemPx = with(LocalDensity.current) { WheelItem.roundToPx() }
    val latestValue by rememberUpdatedState(value)
    val latestBlocked by rememberUpdatedState(blocked)
    val latestPick by rememberUpdatedState(onPick)
    // Two blank rows above and below let the first and last hour reach the middle.
    val selected by remember {
        derivedStateOf {
            val i = state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > itemPx / 2) 1 else 0
            i.coerceIn(0, 23)
        }
    }

    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.filter { !it }.collect {
            val picked = selected
            // Start and end can't be the same hour, so spring back from it.
            if (picked == latestBlocked) state.animateScrollToItem(latestValue)
            else if (picked != latestValue) latestPick(picked)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { selected }.drop(1).collect { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }

    LazyColumn(modifier.fillMaxSize(), state = state, flingBehavior = fling) {
        item { Spacer(Modifier.height(WheelItem)) }
        item { Spacer(Modifier.height(WheelItem)) }
        items(24) { hour ->
            val gap = kotlin.math.abs(hour - selected)
            Box(
                Modifier.fillMaxWidth().height(WheelItem).clickable { scope.launch { state.animateScrollToItem(hour) } },
                contentAlignment = Alignment.Center
            ) {
                Txt(
                    hourLabel(hour), size = if (gap == 0) 26 else 20, weight = FontWeight.Bold, mono = true,
                    color = when (gap) {
                        0 -> C.acc
                        1 -> C.sub
                        else -> C.sub.copy(alpha = 0.45f)
                    },
                    align = TextAlign.Center
                )
            }
        }
        item { Spacer(Modifier.height(WheelItem)) }
        item { Spacer(Modifier.height(WheelItem)) }
    }
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionHeader(title, null, null)
        Column(Modifier.fillMaxWidth().card(22.dp).padding(horizontal = 12.dp, vertical = 4.dp), content = content)
    }
}

@Composable
private fun Value(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Txt(text, size = 13, weight = FontWeight.Medium, color = C.sub, mono = true)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(16.dp), tint = C.sub)
    }
}

@Composable
private fun Arrow() = Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp), tint = C.sub)

/** Rows of equal buttons, one picked. */
@Composable
private fun <T> OptionGrid(options: List<T>, value: T, columns: Int, format: (T) -> String, onPick: (T) -> Unit) {
    options.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { option ->
                val on = option == value
                Row(
                    Modifier.weight(1f).height(46.dp)
                        .panel(if (on) C.accSoft else C.surf2, if (on) C.acc else C.line, 14.dp)
                        .selectable(selected = on, role = Role.RadioButton) { onPick(option) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (on && columns < 4) Icon(Icons.Filled.Check, null, Modifier.padding(end = 6.dp).size(15.dp), tint = C.acc)
                    Txt(format(option), size = 12, weight = FontWeight.Bold, color = if (on) C.acc else C.text, mono = true)
                }
            }
            // Keep widths equal when the last row is short.
            repeat(columns - row.size) { Box(Modifier.weight(1f)) }
        }
    }
}

/** A setting that opens a sheet of options laid out in [columns]. */
@Composable
private fun <T> Choice(
    icon: ImageVector,
    tint: Color,
    soft: Color,
    title: String,
    note: String,
    value: T,
    options: List<T>,
    columns: Int,
    format: (T) -> String,
    onPick: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    TileRow(icon, tint, soft, title, Modifier.clickable { open = true }, note = note) { Value(format(value)) }
    if (open) {
        AppSheet(title, onDismiss = { open = false }) {
            Txt(note, size = 12, color = C.sub)
            OptionGrid(options, value, columns, format) {
                open = false
                onPick(it)
            }
        }
    }
}

@Composable
private fun Switch(
    icon: ImageVector,
    tint: Color,
    soft: Color,
    title: String,
    note: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    TileRow(icon, tint, soft, title, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange), note = note) {
        Toggle(checked)
    }
}
