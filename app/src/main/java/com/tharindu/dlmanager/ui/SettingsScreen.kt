package com.tharindu.dlmanager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.tharindu.dlmanager.update.Updater
import com.tharindu.dlmanager.download.RateLimiter
import com.tharindu.dlmanager.download.Scheduler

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

    Column(Modifier.fillMaxSize().background(Ground).systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Settings", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Choice("Downloads at once", maxActive, listOf(1, 2, 3, 4, 5), { "$it" }) {
                maxActive = it; prefs.maxActive = it
            }
            Choice("Default threads", threads, listOf(4, 8, 16, 32), { "$it" }) {
                threads = it; prefs.threads = it
            }
            Choice("Speed limit", limit, listOf(0, 256, 512, 1024, 2048, 5120, 10240), ::speedLabel) {
                limit = it; prefs.speedLimitKb = it
                RateLimiter.bytesPerSecond = it * 1024L
            }
            Choice("Schedule starts", start, (0..23).filter { it != end }, Scheduler::label) {
                start = it; prefs.startHour = it
            }
            Choice("Schedule ends", end, (0..23).filter { it != start }, Scheduler::label) {
                end = it; prefs.endHour = it
            }
            Toggle("Wi-Fi only", wifiOnly) { wifiOnly = it; prefs.wifiOnly = it }
            Toggle("Auto resume after network errors", autoResume) { autoResume = it; prefs.autoResume = it }
            Toggle("Catch copied links", catchLinks) { catchLinks = it; prefs.catchLinks = it }
            Toggle("Check for updates on start", autoUpdate) { autoUpdate = it; prefs.autoUpdate = it }
            Row(
                Modifier.fillMaxWidth().clip(rowShape).background(CardColor)
                    .clickable {
                        Updater.check()
                        showUpdate = true
                    }
                    .heightIn(min = 60.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Check for updates", Modifier.weight(1f), fontSize = 14.sp)
                Text("v${BuildConfig.VERSION_NAME}", color = Muted, fontSize = 13.sp)
            }
        }
    }
    if (showUpdate) UpdateDialog { showUpdate = false }
}

private val rowShape = RoundedCornerShape(14.dp)

@Composable
private fun <T> Choice(label: String, value: T, options: List<T>, format: (T) -> String, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(rowShape).background(CardColor)
            .clickable { open = true }
            .heightIn(min = 60.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), fontSize = 14.sp)
        Text(format(value), color = Lime, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    options.forEach { option ->
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(selected = option == value, role = Role.RadioButton) {
                                    open = false
                                    onPick(option)
                                }
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = option == value, onClick = null)
                            Text(format(option), Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(rowShape).background(CardColor)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 60.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = null)
    }
}
