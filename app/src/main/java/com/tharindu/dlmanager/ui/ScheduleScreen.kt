package com.tharindu.dlmanager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    BackHandler(onBack = onClose)
    val waiting = items.filter { it.scheduled && it.status != Status.DONE }
    // Read after the hours changed, so the tag follows the new window.
    val openNow = start >= 0 && end >= 0 && Scheduler.inWindow(prefs)

    Column(Modifier.fillMaxSize().background(C.bg).statusBarsPadding()) {
        Txt("Schedule", Modifier.padding(start = 20.dp, top = 16.dp, bottom = 10.dp), size = 30, weight = FontWeight.ExtraBold)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "hours") {
                Column(
                    Modifier.fillMaxWidth().card(22.dp).clickable { hours = true }
                        .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Caption("Active hours")
                            Txt(
                                "${hourLabel(start)} – ${hourLabel(end)}", Modifier.padding(top = 4.dp),
                                size = 26, weight = FontWeight.Bold, mono = true
                            )
                        }
                        Box(Modifier.size(48.dp).panel(C.orangeSoft, radius = 16.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Schedule, null, Modifier.size(24.dp), tint = C.orange)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (openNow) Tag("● OPEN NOW", C.ok, C.okSoft) else Tag("WAITING", C.orange, C.orangeSoft)
                        Txt("Tap to change", size = 11, color = C.sub, weight = FontWeight.Medium)
                    }
                }
            }
            item(key = "caption") {
                Caption("Scheduled downloads", Modifier.padding(start = 4.dp, top = 6.dp))
            }
            if (waiting.isEmpty()) {
                item(key = "none") {
                    Notice(
                        Icons.Outlined.Schedule, "Nothing scheduled", C.orange, C.orangeSoft,
                        note = "Turn on Schedule for later when adding a link. It waits for the active hours."
                    )
                }
            }
            items(waiting, key = { it.id }) { item ->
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
