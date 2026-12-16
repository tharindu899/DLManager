package com.example.paperdl.ui.details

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
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext

@Composable
fun DetailsScreen(engine: DownloadEngine, id: String, onClose: () -> Unit) {
    val all by engine.items.collectAsState()
    val item = all.firstOrNull { it.id == id }
    BackHandler(onBack = onClose)
    if (item == null) LaunchedEffect(Unit) { onClose() } else DetailsBody(item, engine, onClose)
}

private fun statusLabel(d: DownloadItem) = when (d.status) {
    Status.DOWNLOADING -> "Downloading"
    Status.QUEUED -> "Queued"
    Status.WAITING -> d.error ?: "Waiting"
    Status.PAUSED -> "Paused"
    Status.COMPLETED -> "Completed"
    Status.FAILED -> "Failed"
}

private const val CELLS = 40

/** 0 = pending, 1 = partly downloaded, 2 = done */
private fun chunkStates(d: DownloadItem): List<Int> {
    if (d.status == Status.COMPLETED) return List(CELLS) { 2 }
    if (d.total <= 0 || d.segs.isEmpty()) return List(CELLS) { 0 }
    return List(CELLS) { i ->
        val lo = d.total * i / CELLS
        val hi = d.total * (i + 1) / CELLS
        var covered = 0L
        d.segs.forEach { s ->
            val a = maxOf(lo, s.start)
            val b = minOf(hi, s.pos)
            if (b > a) covered += b - a
        }
        val frac = if (hi > lo) covered.toDouble() / (hi - lo) else 0.0
        if (frac >= 0.999) 2 else if (frac > 0) 1 else 0
    }
}

@Composable
private fun DetailsBody(d: DownloadItem, engine: DownloadEngine, onClose: () -> Unit) {
    val c = Paper.colors
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    val frac = d.progress / 100f
    val eta = if (d.speed > 0 && d.total > 0) (d.total - d.downloaded) / d.speed else -1L
    val done = d.status == Status.COMPLETED

    Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onClose)
                Text(
                    statusLabel(d), color = c.muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(44.dp))
            }

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ProgressRing(frac, c.accent, c.border, Modifier.size(184.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${d.progress}", color = c.ink, fontFamily = Paper.heading, fontSize = 56.sp, fontWeight = FontWeight.Bold)
                            Text("%", color = c.muted, fontFamily = Paper.heading, fontSize = 24.sp, modifier = Modifier.padding(bottom = 10.dp))
                        }
                        Text(
                            if (done) "Finished" else if (eta >= 0) "${formatEta(eta)} left" else statusLabel(d),
                            color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    d.name, color = c.ink, fontFamily = Paper.heading, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoChip(d.kind.label)
                    if (d.total > 0) InfoChip(formatBytes(d.total))
                    InfoChip(d.host)
                }
            }

            if (d.status == Status.FAILED) {
                PaperCard(Modifier.fillMaxWidth()) {
                    Text(d.error ?: "Download failed", color = c.ink, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
                }
            }

            if (!done) {
                PaperCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Speed", color = c.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(if (d.speed > 0) formatSpeed(d.speed) else "—", color = c.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "Peak " + formatSpeed(d.speedHistory.maxOrNull() ?: 0L),
                                color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        Sparkline(d.speedHistory, c.accent, Modifier.width(150.dp).height(44.dp))
                    }
                }
            }

            PaperCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(vertical = 14.dp, horizontal = 8.dp)) {
                    if (done) {
                        Stat("Size", formatBytes(d.total), Modifier.weight(1f))
                        Stat("Type", d.ext.uppercase().ifEmpty { "FILE" }, Modifier.weight(1f))
                        Stat("Finished", formatClock(d.completedAt), Modifier.weight(1f))
                    } else {
                        Stat("Done", formatBytes(d.downloaded), Modifier.weight(1f))
                        Stat("Left", if (d.total > 0) formatBytes(d.total - d.downloaded) else "—", Modifier.weight(1f))
                        Stat("Links", (if (d.resumable) d.segs.size.coerceAtLeast(1) else 1).toString(), Modifier.weight(1f))
                    }
                }
            }

            if (!done) {
                val cells = chunkStates(d)
                PaperCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Chunks", color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${cells.count { it == 2 }} of $CELLS", color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(10.dp))
                        for (row in 0 until 2) {
                            Row(Modifier.fillMaxWidth().padding(bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                for (i in row * 20 until row * 20 + 20) {
                                    val col = when (cells[i]) { 2 -> c.accent; 1 -> c.gold; else -> c.border }
                                    Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(col))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            when (d.status) {
                Status.COMPLETED -> {
                    PillButton("Open", { FileActions.open(ctx, engine.file(d), d.ext) }, Modifier.weight(1f), icon = Icons.Outlined.OpenInNew)
                    PillButton("Delete", { confirm = true }, Modifier.weight(1f), primary = false, icon = Icons.Outlined.Delete)
                }
                Status.PAUSED, Status.FAILED -> {
                    PillButton(if (d.status == Status.FAILED) "Retry" else "Resume", { engine.resume(d.id) }, Modifier.weight(1f), icon = Icons.Outlined.PlayArrow)
                    PillButton("Cancel", { confirm = true }, Modifier.weight(1f), primary = false)
                }
                else -> {
                    PillButton("Pause", { engine.pause(d.id) }, Modifier.weight(1f), icon = Icons.Outlined.Pause)
                    PillButton("Cancel", { confirm = true }, Modifier.weight(1f), primary = false)
                }
            }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = c.card,
            title = { Text(if (done) "Delete file?" else "Cancel download?", color = c.ink, fontWeight = FontWeight.Bold) },
            text = { Text(if (done) "The file will be removed from this device." else "The partly downloaded file will be deleted.", color = c.muted) },
            confirmButton = {
                TextButton(onClick = { confirm = false; engine.remove(d.id); onClose() }) {
                    Text(if (done) "Delete" else "Cancel download", color = c.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Keep", color = c.muted) } },
        )
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    val c = Paper.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = c.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(value, color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 3.dp), maxLines = 1)
    }
}

@Composable
private fun ProgressRing(fraction: Float, accent: Color, track: Color, modifier: Modifier, content: @Composable () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
            if (fraction > 0f) {
                drawArc(accent, -90f, 360f * fraction, false, topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

@Composable
private fun Sparkline(values: List<Long>, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val max = maxOf(values.max(), 1L).toFloat()
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - (v / max) * size.height * 0.9f - 2f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
