package com.example.paperdl.ui.queue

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
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.ui.platform.LocalContext

@Composable
fun QueueScreen(engine: DownloadEngine, settings: AppSettings, onClose: () -> Unit) {
    val c = Paper.colors
    val ctx = LocalContext.current
    BackHandler(onBack = onClose)
    val all by engine.items.collectAsState()
    val pending = remember(all) {
        all.filter { it.status == Status.QUEUED || it.status == Status.WAITING || it.status == Status.DOWNLOADING }.sortedBy { it.order }
    }
    fun pick(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(ctx, { _, h, m -> onPicked(h * 60 + m) }, current / 60, current % 60, false).show()
    }

    Column(
        Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onClose)
            Spacer(Modifier.width(12.dp))
            Text("Queue", color = c.ink, fontFamily = Paper.heading, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { engine.pauseAll() }) { Text("Pause all", color = c.accent, fontWeight = FontWeight.Bold) }
            TextButton(onClick = { engine.resumeAll() }) { Text("Resume all", color = c.accent, fontWeight = FontWeight.Bold) }
        }

        PaperCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 4.dp)) {
                SettingRow(Icons.Outlined.Schedule, "Scheduler", "Download only inside this time window") {
                    PaperSwitch(settings.scheduleEnabled.value, "Scheduler") { settings.scheduleEnabled.set(it) }
                }
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimeBox("From", settings.scheduleFrom.value, Modifier.weight(1f)) { pick(settings.scheduleFrom.value) { settings.scheduleFrom.set(it) } }
                    TimeBox("To", settings.scheduleTo.value, Modifier.weight(1f)) { pick(settings.scheduleTo.value) { settings.scheduleTo.set(it) } }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    "MTWTFSS".forEachIndexed { i, ch ->
                        val on = (settings.scheduleDays.value shr i) and 1 == 1
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(if (on) c.accent else c.bg)
                                .clickable { settings.scheduleDays.set(settings.scheduleDays.value xor (1 shl i)) },
                            contentAlignment = Alignment.Center,
                        ) { Text("$ch", color = if (on) c.onAccent else c.muted, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        PaperCard(Modifier.fillMaxWidth()) {
            SettingRow(Icons.Outlined.Bolt, "At the same time") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepButton(Icons.Outlined.Remove, "Less", false) { settings.maxConcurrent.set((settings.maxConcurrent.value - 1).coerceAtLeast(1)) }
                    Text("${settings.maxConcurrent.value}", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp))
                    StepButton(Icons.Outlined.Add, "More", true) { settings.maxConcurrent.set((settings.maxConcurrent.value + 1).coerceAtMost(5)) }
                }
            }
        }

        SectionLabel("UP NEXT · ${pending.size}")
        if (pending.isEmpty()) {
            EmptyHint("Queue is empty", "New downloads waiting to start appear here")
        } else {
            PaperCard(Modifier.fillMaxWidth()) {
                pending.forEachIndexed { i, d ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.name, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                when (d.status) { Status.DOWNLOADING -> "Downloading · ${d.progress}%"; Status.WAITING -> d.error ?: "Waiting"; else -> "Queued" },
                                color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        if (d.status != Status.DOWNLOADING) {
                            IconButton(onClick = { engine.moveToTop(d.id) }) { Icon(Icons.Outlined.VerticalAlignTop, contentDescription = "Move to top", tint = c.muted) }
                        }
                        IconButton(onClick = { engine.pause(d.id) }) { Icon(Icons.Outlined.Pause, contentDescription = "Pause", tint = c.muted) }
                    }
                    if (i < pending.lastIndex) RowDivider()
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun TimeBox(label: String, minutes: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = Paper.colors
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(c.bg).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(label, color = c.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(formatMinutes(minutes), color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, filled: Boolean, onClick: () -> Unit) {
    val c = Paper.colors
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(if (filled) c.accent else c.bg)
            .border(1.dp, if (filled) c.accent else c.border, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = desc, tint = if (filled) c.onAccent else c.ink, modifier = Modifier.size(18.dp)) }
}
