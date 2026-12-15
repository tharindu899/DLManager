package com.tharindu.dlmanager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tharindu.dlmanager.BuildConfig
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.download.RateLimiter
import com.tharindu.dlmanager.download.Scheduler
import com.tharindu.dlmanager.update.Updater

private fun speedLabel(kb: Int) = when {
    kb == 0 -> "Off"
    kb < 1024 -> "$kb KB/s"
    else -> "${kb / 1024} MB/s"
}

@Composable
fun SettingsScreen(onClose: () -> Unit) {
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
    var showUpdate by remember { mutableStateOf(false) }
    BackHandler(onBack = onClose)

    Column(Modifier.fillMaxSize().screenBackground().systemBarsPadding()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            SquareButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Back") }
            Text("Settings", Modifier.padding(start = 12.dp), fontFamily = Grotesk, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Group("Downloads") {
                Choice("Downloads at once", maxActive, listOf(1, 2, 3, 4, 5), { "$it" }) {
                    maxActive = it; prefs.maxActive = it
                }
                ThinDivider()
                Choice("Default threads", threads, listOf(4, 8, 16, 32), { "$it" }) {
                    threads = it; prefs.threads = it
                }
                ThinDivider()
                Choice("Speed limit", limit, listOf(0, 256, 512, 1024, 2048, 5120, 10240), ::speedLabel) {
                    limit = it; prefs.speedLimitKb = it
                    RateLimiter.bytesPerSecond = it * 1024L
                }
            }
            Group("Schedule") {
                Choice("Starts", start, (0..23).filter { it != end }, Scheduler::label) {
                    start = it; prefs.startHour = it
                }
                ThinDivider()
                Choice("Ends", end, (0..23).filter { it != start }, Scheduler::label) {
                    end = it; prefs.endHour = it
                }
            }
            Group("Network") {
                Toggle("Wi-Fi only", wifiOnly) { wifiOnly = it; prefs.wifiOnly = it }
                ThinDivider()
                Toggle("Auto resume after errors", autoResume) { autoResume = it; prefs.autoResume = it }
                ThinDivider()
                Toggle("Catch copied links", catchLinks) { catchLinks = it; prefs.catchLinks = it }
            }
            Group("App") {
                Toggle("Check for updates on start", autoUpdate) { autoUpdate = it; prefs.autoUpdate = it }
                ThinDivider()
                SettingRow(
                    "Check for updates",
                    Modifier.clickable {
                        Updater.check()
                        showUpdate = true
                    }
                ) { Text("v${BuildConfig.VERSION_NAME}", color = Muted, fontSize = 13.sp) }
            }
        }
    }
    if (showUpdate) UpdateDialog { showUpdate = false }
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    SectionLabel(title, Modifier.padding(start = 6.dp, top = 8.dp))
    Column(Modifier.fillMaxWidth().card(), content = content)
}

@Composable
private fun SettingRow(label: String, modifier: Modifier, end: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), fontSize = 14.sp)
        end()
    }
}

@Composable
private fun <T> Choice(label: String, value: T, options: List<T>, format: (T) -> String, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SettingRow(label, Modifier.clickable { open = true }) {
        Row(
            Modifier.clip(CircleShape).background(LimeSoft).padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(format(value), color = Lime, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.padding(start = 2.dp).size(18.dp), tint = Lime)
        }
    }
    if (open) {
        AppSheet(onDismiss = { open = false }) {
            SheetTitle(label)
            Column(Modifier.fillMaxWidth().card(20.dp, FieldColor)) {
                options.forEach { option ->
                    val on = option == value
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(selected = on, role = Role.RadioButton) {
                                open = false
                                onPick(option)
                            }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(format(option), Modifier.weight(1f), color = if (on) Lime else TextMain)
                        if (on) Icon(Icons.Filled.Check, null, tint = Lime)
                    }
                }
            }
        }
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingRow(label, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange)) {
        LimeSwitch(checked)
    }
}
