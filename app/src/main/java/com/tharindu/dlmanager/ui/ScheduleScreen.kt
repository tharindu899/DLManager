package com.tharindu.dlmanager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.data.Status
import com.tharindu.dlmanager.download.Scheduler
import com.tharindu.dlmanager.download.TorrentStats

/** The window in which scheduled downloads run, and the downloads waiting for it. */
@Composable
fun ScheduleScreen(
    items: List<Download>,
    speeds: Map<Long, Long>,
    torrentStats: Map<Long, TorrentStats>,
    onOpen: (Download) -> Unit,
    onDelete: (Download) -> Unit,
    onAction: (Download) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    var start by remember { mutableStateOf(prefs.startHour) }
    var end by remember { mutableStateOf(prefs.endHour) }
    var hours by remember { mutableStateOf(false) }
    // Tapping a tile shows only that kind of download; tapping it again shows all.
    var only by remember { mutableStateOf<String?>(null) }
    BackHandler(onBack = onClose)
    val waiting = items.filter { it.scheduled && it.status != Status.DONE }
    val shown = waiting.filter { only == null || it.status == only }
    // Read after the hours changed, so the tag follows the new window.
    val openNow = start >= 0 && end >= 0 && Scheduler.inWindow(prefs)
    val perDay = (end - start + 24) % 24

    Column(Modifier.fillMaxSize().background(C.bg)) {
        HeroHeader("Schedule") {
            Column(Modifier.fillMaxWidth().clickable { hours = true }) {
                Txt("ACTIVE HOURS", size = 11, weight = FontWeight.ExtraBold, color = C.onHero.copy(alpha = 0.8f))
                Txt(
                    "${hourLabel(start)} – ${hourLabel(end)}", Modifier.padding(top = 2.dp),
                    size = 32, weight = FontWeight.Bold, color = C.onHero, mono = true
                )
                HourBar(start, end, Modifier.fillMaxWidth().padding(top = 12.dp).height(34.dp))
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip(if (openNow) "● Open now" else "Waiting")
                HeroChip("$perDay h a day")
                HeroChip("${waiting.size} waiting")
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "tiles") {
                fun count(vararg s: String) = waiting.count { it.status in s }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(
                        Icons.Outlined.Schedule, C.orange, C.orangeSoft, "${count(Status.QUEUED, Status.PAUSED)}", "Waiting",
                        Modifier.weight(1f), only == Status.QUEUED
                    ) { only = if (only == Status.QUEUED) null else Status.QUEUED }
                    StatTile(
                        Icons.Filled.PlayArrow, C.blue, C.blueSoft, "${count(Status.ACTIVE)}", "Running",
                        Modifier.weight(1f), only == Status.ACTIVE
                    ) { only = if (only == Status.ACTIVE) null else Status.ACTIVE }
                    StatTile(
                        Icons.Outlined.ErrorOutline, C.bad, C.badSoft, "${count(Status.FAILED)}", "Failed",
                        Modifier.weight(1f), only == Status.FAILED
                    ) { only = if (only == Status.FAILED) null else Status.FAILED }
                }
            }
            item(key = "caption") {
                SectionHeader("Scheduled", shown.size, action = "Change hours", onAction = { hours = true })
            }
            if (waiting.isEmpty()) {
                item(key = "none") {
                    Notice(
                        Icons.Outlined.Schedule, "Nothing scheduled", C.orange, C.orangeSoft,
                        note = "Turn on Schedule for later when adding a link. It waits for the active hours."
                    )
                }
            }
            items(shown, key = { it.id }) { item ->
                DownloadRow(
                    item = item,
                    speed = speeds[item.id] ?: 0,
                    torrent = torrentStats[item.id],
                    onOpen = { onOpen(item) },
                    onDelete = { onDelete(item) },
                    onAction = { onAction(item) }
                )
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
}

/** The 24 hours of a day as small bars; the ones inside the active window stand tall. */
@Composable
private fun HourBar(start: Int, end: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        for (hour in 0..23) {
            val on = if (start < end) hour in start until end else hour >= start || hour < end
            Box(
                Modifier.weight(1f).fillMaxHeight(if (on) 1f else 0.35f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (on) C.onHero else C.onHero.copy(alpha = 0.25f))
            )
        }
    }
}
