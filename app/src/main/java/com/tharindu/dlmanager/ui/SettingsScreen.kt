package com.tharindu.dlmanager.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.rememberCoroutineScope
import com.tharindu.dlmanager.data.AppDatabase
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tharindu.dlmanager.BuildConfig
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.download.RateLimiter
import com.tharindu.dlmanager.download.Scheduler
import com.tharindu.dlmanager.download.Storage
import com.tharindu.dlmanager.update.Updater

private fun speedLabel(kb: Int) = when {
    kb == 0 -> "Off"
    kb < 1024 -> "$kb KB/s"
    else -> "${kb / 1024} MB/s"
}

private fun themeLabel(mode: String) = when (mode) {
    "dark" -> "Dark"
    "day" -> "Day"
    else -> "System"
}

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

    // Embedded under the home bottom bar, which already covers the navigation bar inset.
    val insets = if (embedded) Modifier.statusBarsPadding() else Modifier.systemBarsPadding()
    Column(Modifier.fillMaxSize().background(C.bg).then(insets)) {
        AppBar("Settings", "DL Manager v${BuildConfig.VERSION_NAME}", onClose)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Group("Appearance") {
                Tabs(
                    listOf("system", "dark", "day"), AppTheme.mode,
                    { prefs.theme = it; AppTheme.mode = it },
                    Modifier.padding(vertical = 8.dp)
                ) { themeLabel(it) }
            }
            Group("Downloads") {
                Choice("Downloads at once", "Others wait in the queue", maxActive, listOf(1, 2, 3, 4, 5), 3, { "$it" }) {
                    maxActive = it; prefs.maxActive = it
                }
                Separator()
                Choice("Default threads", "Connections per file", threads, listOf(4, 8, 16, 32), 2, { "$it" }) {
                    threads = it; prefs.threads = it
                }
                Separator()
                Choice("Speed limit", "Shared by all downloads", limit, listOf(0, 256, 512, 1024, 2048, 5120, 10240), 2, ::speedLabel) {
                    limit = it; prefs.speedLimitKb = it
                    RateLimiter.bytesPerSecond = it * 1024L
                }
            }
            Group("Storage") {
                SettingRow(
                    "Save to", "Where finished files go",
                    Modifier.clickable { pickFolder = true }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt(folder, size = 12, weight = FontWeight.Bold, color = C.acc, mono = true)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(16.dp), tint = C.acc)
                    }
                }
                Separator()
                Switch("Sort into folders", "Video, Music, Documents… (Download folder only)", autoFolders) {
                    autoFolders = it; prefs.autoFolders = it
                }
                Separator()
                SettingRow(
                    "Clear finished", "Removes them from the list, files stay",
                    Modifier.clickable { clearing = true }
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.acc) }
            }
            Group("Schedule") {
                Choice("Starts", "Scheduled downloads begin", start, (0..23).filter { it != end }, 4, Scheduler::label) {
                    start = it; prefs.startHour = it
                }
                Separator()
                Choice("Ends", "And pause again", end, (0..23).filter { it != start }, 4, Scheduler::label) {
                    end = it; prefs.endHour = it
                }
            }
            Group("Network") {
                Switch("Wi-Fi only", "Wait when on mobile data", wifiOnly) { wifiOnly = it; prefs.wifiOnly = it }
                Separator()
                Switch("Charging only", "Wait until the phone is charging", chargingOnly) { chargingOnly = it; prefs.chargingOnly = it }
                Separator()
                Switch("Auto resume", "Retry after network errors", autoResume) { autoResume = it; prefs.autoResume = it }
                Separator()
                Switch("Catch copied links", "Offer to download on open", catchLinks) { catchLinks = it; prefs.catchLinks = it }
            }
            Group("App") {
                Switch("Update check on start", "Once each launch", autoUpdate) { autoUpdate = it; prefs.autoUpdate = it }
                Separator()
                SettingRow(
                    "Check for updates", "Installed: v${BuildConfig.VERSION_NAME}",
                    Modifier.clickable {
                        Updater.check()
                        showUpdate = true
                    }
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.acc) }
            }
        }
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

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Caption(title, Modifier.padding(start = 4.dp))
        Column(Modifier.fillMaxWidth().card().padding(horizontal = 12.dp), content = content)
    }
}

@Composable
private fun Separator() = Box(Modifier.fillMaxWidth().height(1.dp).background(C.line))

@Composable
private fun SettingRow(title: String, note: String, modifier: Modifier, end: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Txt(title, size = 13, weight = FontWeight.ExtraBold)
            Txt(note, size = 11, weight = FontWeight.Medium, color = C.sub)
        }
        end()
    }
}

/** A setting that opens a sheet of options laid out in [columns]. */
@Composable
private fun <T> Choice(
    title: String,
    note: String,
    value: T,
    options: List<T>,
    columns: Int,
    format: (T) -> String,
    onPick: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    SettingRow(title, note, Modifier.clickable { open = true }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt(format(value), size = 12, weight = FontWeight.Bold, color = C.acc, mono = true)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(16.dp), tint = C.acc)
        }
    }
    if (open) {
        AppSheet(title, onDismiss = { open = false }) {
            Txt(note, size = 12, color = C.sub)
            options.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { option ->
                        val on = option == value
                        Row(
                            Modifier.weight(1f).height(44.dp)
                                .panel(if (on) C.accSoft else C.surf2, if (on) C.acc else C.line, 12.dp)
                                .selectable(selected = on, role = Role.RadioButton) {
                                    open = false
                                    onPick(option)
                                },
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
    }
}

@Composable
private fun Switch(title: String, note: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingRow(title, note, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange)) {
        Toggle(checked)
    }
}
