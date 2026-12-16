package com.example.paperdl.ui.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.example.paperdl.data.*
import com.example.paperdl.ui.components.*
import com.example.paperdl.ui.theme.*
import androidx.compose.ui.semantics.Role
import com.example.paperdl.BuildConfig

@Composable
fun SettingsScreen(settings: AppSettings, engine: DownloadEngine, onOpenQueue: () -> Unit, onOpenUpdater: () -> Unit) {
    val c = Paper.colors
    var dialog by remember { mutableStateOf("") }
    val limitLabel = when (val kb = settings.speedLimitKb.value) {
        0 -> "Unlimited"
        else -> if (kb >= 1024) "${kb / 1024} MB/s" else "$kb KB/s"
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Settings", color = c.ink, fontFamily = Paper.heading, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)

        SectionLabel("DOWNLOADS")
        PaperCard(Modifier.fillMaxWidth()) {
            SettingRow(Icons.Outlined.Folder, "Default folder", engine.dir.path.substringAfter("Android/", engine.dir.path))
            RowDivider()
            SettingRow(Icons.Outlined.Bolt, "Connections per file", onClick = { dialog = "conn" }) { ValueChevron("${settings.connections.value}") }
            RowDivider()
            SettingRow(Icons.Outlined.Download, "At the same time", onClick = { dialog = "max" }) { ValueChevron("${settings.maxConcurrent.value}") }
            RowDivider()
            SettingRow(Icons.Outlined.Speed, "Speed limit", onClick = { dialog = "limit" }) { ValueChevron(limitLabel) }
            RowDivider()
            SettingRow(Icons.Outlined.Wifi, "Wi-Fi only", "Default for new downloads") {
                PaperSwitch(settings.wifiOnly.value, "Wi-Fi only") { settings.wifiOnly.set(it) }
            }
        }

        SectionLabel("APPEARANCE")
        PaperCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Theme", color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.bg).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ThemeMode.entries.forEach { m ->
                        val sel = m == settings.themeMode
                        Box(
                            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (sel) c.accent else Color.Transparent)
                                .clickable(role = Role.RadioButton) { settings.updateThemeMode(m) },
                            contentAlignment = Alignment.Center,
                        ) { Text(m.label, color = if (sel) c.onAccent else c.muted, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                Text("Accent color", color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AccentColor.entries.forEach { a -> AccentDot(a, a == settings.accent, c.isDark) { settings.updateAccent(a) } }
                }
            }
        }

        SectionLabel("GENERAL")
        PaperCard(Modifier.fillMaxWidth()) {
            SettingRow(Icons.Outlined.Notifications, "Notifications", "When a download finishes") {
                PaperSwitch(settings.notifyDone.value, "Notifications") { settings.notifyDone.set(it) }
            }
            RowDivider()
            SettingRow(Icons.Outlined.Schedule, "Queue & schedule", "Night mode, simultaneous downloads", onClick = onOpenQueue) { ValueChevron("") }
        }

        SectionLabel("APP")
        PaperCard(Modifier.fillMaxWidth()) {
            SettingRow(Icons.Outlined.SystemUpdate, "App update", "Version ${BuildConfig.VERSION_NAME}", onClick = onOpenUpdater) { ValueChevron("") }
            RowDivider()
            SettingRow(Icons.Outlined.Info, "About", "Paper Downloader ${BuildConfig.VERSION_NAME}")
        }
        Spacer(Modifier.height(8.dp))
    }

    when (dialog) {
        "conn" -> ChoiceDialog("Connections per file", listOf(1, 2, 4, 8, 16).map { "$it" to it }, settings.connections.value, { settings.connections.set(it) }) { dialog = "" }
        "max" -> ChoiceDialog("Downloads at the same time", (1..5).map { "$it" to it }, settings.maxConcurrent.value, { settings.maxConcurrent.set(it) }) { dialog = "" }
        "limit" -> ChoiceDialog(
            "Speed limit",
            listOf("Unlimited" to 0, "512 KB/s" to 512, "1 MB/s" to 1024, "2 MB/s" to 2048, "5 MB/s" to 5120),
            settings.speedLimitKb.value, { settings.speedLimitKb.set(it) },
        ) { dialog = "" }
    }
}

@Composable
private fun AccentDot(accent: AccentColor, selected: Boolean, dark: Boolean, onClick: () -> Unit) {
    val c = Paper.colors
    val h = accent.hues(dark)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(role = Role.RadioButton, onClick = onClick).padding(4.dp),
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(Color(h.ac))
                .border(if (selected) 3.dp else 0.dp, if (selected) c.ink else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = Color(h.on)) }
        Text(
            accent.label, color = if (selected) c.ink else c.muted, fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.padding(top = 6.dp),
        )
    }
}
