package com.tharindu.dlmanager.ui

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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    Box(Modifier.fillMaxSize().background(Ground).ambientGlow(x = 0.85f, y = 20.dp, alpha = 0.10f)) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconChip(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClose)
                Text("Settings", fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = Display)
            }
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Group("Downloads") {
                    Choice("Downloads at once", maxActive, listOf(1, 2, 3, 4, 5), { "$it" }, first = true) {
                        maxActive = it; prefs.maxActive = it
                    }
                    Choice("Default threads", threads, listOf(4, 8, 16, 32), { "$it" }) {
                        threads = it; prefs.threads = it
                    }
                    Choice("Speed limit", limit, listOf(0, 256, 512, 1024, 2048, 5120, 10240), ::speedLabel) {
                        limit = it; prefs.speedLimitKb = it
                        RateLimiter.bytesPerSecond = it * 1024L
                    }
                }
                Group("Schedule") {
                    Choice("Starts", start, (0..23).filter { it != end }, Scheduler::label, first = true) {
                        start = it; prefs.startHour = it
                    }
                    Choice("Ends", end, (0..23).filter { it != start }, Scheduler::label) {
                        end = it; prefs.endHour = it
                    }
                }
                Group("Network") {
                    Toggle("Wi-Fi only", wifiOnly, first = true) { wifiOnly = it; prefs.wifiOnly = it }
                    Toggle("Auto resume after network errors", autoResume) { autoResume = it; prefs.autoResume = it }
                    Toggle("Catch copied links", catchLinks) { catchLinks = it; prefs.catchLinks = it }
                }
                Group("App") {
                    Toggle("Check for updates on start", autoUpdate, first = true) { autoUpdate = it; prefs.autoUpdate = it }
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable {
                                Updater.check()
                                showUpdate = true
                            }
                            .heightIn(min = 52.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Check for updates", Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("v${BuildConfig.VERSION_NAME}", color = Muted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
    if (showUpdate) UpdateDialog { showUpdate = false }
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.padding(start = 6.dp)) { SectionLabel(title) }
        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp)), content = content)
    }
}

@Composable
private fun RowDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
}

@Composable
private fun <T> Choice(
    label: String,
    value: T,
    options: List<T>,
    format: (T) -> String,
    first: Boolean = false,
    onPick: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    if (!first) RowDivider()
    Row(
        Modifier.fillMaxWidth()
            .clickable { open = true }
            .heightIn(min = 52.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Lime.copy(alpha = 0.10f))
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(format(value), color = Lime, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Lime, modifier = Modifier.size(16.dp))
        }
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = CardColor,
            shape = RoundedCornerShape(28.dp),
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
                            RadioButton(
                                selected = option == value, onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = Lime, unselectedColor = Muted)
                            )
                            Text(format(option), Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Cancel", color = Lime) } }
        )
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, first: Boolean = false, onChange: (Boolean) -> Unit) {
    if (!first) RowDivider()
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 52.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Switch(
            checked = checked, onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnLime, checkedTrackColor = Lime,
                uncheckedThumbColor = TextMain, uncheckedTrackColor = GlassStrong,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
