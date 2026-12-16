package com.example.paperdl.ui.home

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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(engine: DownloadEngine, onOpen: (String) -> Unit) {
    val c = Paper.colors
    val all by engine.items.collectAsState()
    val date = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)) }
    val free = remember(all.size) { engine.freeBytes() }
    val sorted = remember(all) {
        all.sortedWith(
            compareBy<DownloadItem>(
                { it.status == Status.COMPLETED },
                { -(if (it.status == Status.COMPLETED) it.completedAt else it.createdAt) },
            )
        )
    }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
    ) {
        item { Header(date) }
        item { Spacer(Modifier.height(18.dp)); StorageCard(all, free) }
        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom,
            ) {
                Text("Downloads", color = c.ink, fontFamily = Paper.heading, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${sorted.size} items", color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
        if (sorted.isEmpty()) item { EmptyHint("No downloads yet", "Tap “New download” or share a link to this app") }
        itemsIndexed(sorted, key = { _, d -> d.id }) { i, d ->
            DownloadRow(d, engine, onOpen)
            if (i < sorted.lastIndex) HorizontalDivider(color = c.border)
        }
    }
}

@Composable
private fun Header(date: String) {
    val c = Paper.colors
    Column {
        Text(date, color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(
            "Downloads", color = c.ink, fontFamily = Paper.heading,
            fontSize = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorageCard(all: List<DownloadItem>, free: Long) {
    val c = Paper.colors
    val done = all.filter { it.status == Status.COMPLETED }
    val byKind = Kind.entries.associateWith { k -> done.filter { it.kind == k }.sumOf { it.total.coerceAtLeast(0) } }
    val total = byKind.values.sum()
    fun barColor(k: Kind) = when (k) { Kind.VIDEO -> c.accent; Kind.DOC -> c.gold; Kind.ARCHIVE -> c.teal; Kind.APP -> c.muted }
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text("Storage", color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "${formatBytes(total)} · ${formatBytes(free)} free",
                    color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(c.border)) {
                if (total > 0) Row(Modifier.fillMaxSize()) {
                    byKind.forEach { (k, v) -> if (v > 0) Box(Modifier.weight(v.toFloat()).fillMaxHeight().background(barColor(k))) }
                }
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (total == 0L) Text("No finished downloads yet", color = c.muted, fontSize = 12.sp)
                byKind.forEach { (k, v) ->
                    if (v > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(barColor(k)))
                        Spacer(Modifier.width(6.dp))
                        Text("${k.label} ${formatBytes(v)}", color = c.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(d: DownloadItem, engine: DownloadEngine, onOpen: (String) -> Unit) {
    val c = Paper.colors
    val col = if (d.status == Status.FAILED) c.muted else kindColor(d.kind)
    val running = d.status == Status.DOWNLOADING || d.status == Status.QUEUED || d.status == Status.WAITING
    Row(Modifier.fillMaxWidth().clickable { onOpen(d.id) }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        FileTile(d.ext.uppercase().take(4).ifEmpty { "FILE" }, kindColor(d.kind))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(d.name, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(metaOf(d), color = c.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
            if (d.status != Status.COMPLETED) {
                Spacer(Modifier.height(8.dp))
                PaperProgressBar(d.progress / 100f, col)
            }
        }
        Spacer(Modifier.width(10.dp))
        if (d.status == Status.COMPLETED) {
            Icon(Icons.Outlined.Check, contentDescription = "Done", tint = c.teal)
        } else {
            Text("${d.progress}%", color = col, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(36.dp).clip(CircleShape).border(1.dp, c.border, CircleShape)
                    .clickable { if (running) engine.pause(d.id) else engine.resume(d.id) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = if (running) "Pause" else "Resume",
                    tint = c.ink, modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
