package com.tharindu.dlmanager.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.Status
import com.tharindu.dlmanager.download.Segment
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.download.formatTime

@Composable
fun DetailScreen(
    item: Download,
    speed: Long,
    history: List<Long>,
    onBack: () -> Unit,
    onAction: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    val done = item.status == Status.DONE
    val segments = Segment.decode(item.segments)

    Column(Modifier.fillMaxSize().background(Ground).systemBarsPadding()) {
        Row(Modifier.padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(
                item.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontSize = 16.sp, fontWeight = FontWeight.Bold
            )
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Panel {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val percent = when {
                        done -> "100%"
                        item.total > 0 -> "${item.downloaded * 100 / item.total}%"
                        else -> formatBytes(item.downloaded)
                    }
                    Text(percent, Modifier.weight(1f), color = Lime, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                    if (item.status == Status.ACTIVE) {
                        Text("${formatBytes(speed)}/s", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (item.status == Status.ACTIVE) SpeedGraph(history)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val size = if (item.total > 0) formatBytes(item.total) else "?"
                    Text("${formatBytes(item.downloaded)} / $size", color = Muted, fontSize = 13.sp)
                    val state = when (item.status) {
                        Status.ACTIVE ->
                            if (speed > 0 && item.total > 0) "${formatTime((item.total - item.downloaded) / speed)} left" else "Downloading"
                        Status.QUEUED -> "Queued"
                        Status.PAUSED -> "Paused"
                        Status.DONE -> "Done"
                        else -> "Failed"
                    }
                    Text(state, color = if (item.status == Status.PAUSED) Amber else Muted, fontSize = 13.sp)
                }
                if (item.status == Status.FAILED) {
                    Text(item.error ?: "Failed", color = Danger, fontSize = 13.sp)
                }
            }

            if (!done && segments.isNotEmpty()) {
                Panel {
                    Text(
                        if (segments.size == 1) "1 thread" else "${segments.size} threads",
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                    )
                    segments.chunked(8).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { segment ->
                                val part = if (segment.length > 0) segment.done.toFloat() / segment.length else 0f
                                Box(
                                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(6.dp)).background(Track),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(Modifier.fillMaxWidth().fillMaxHeight(part.coerceIn(0f, 1f)).background(Lime))
                                }
                            }
                            // Keep bar widths equal when the last row is short.
                            repeat(8 - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            Panel {
                Info("Source", item.url.substringAfter("://").substringBefore('/'))
                Info("Folder", "Download")
                if (segments.isNotEmpty()) Info("Resume support", if (item.resumable) "Yes" else "No")
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val label = when (item.status) {
                Status.ACTIVE, Status.QUEUED -> "Pause"
                Status.PAUSED -> "Resume"
                Status.FAILED -> "Retry"
                else -> "Open"
            }
            Button(onClick = onAction, modifier = Modifier.weight(1f).height(52.dp)) { Text(label) }
            FilledTonalIconButton(
                onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("Download link", item.url))
                    // Android 13+ shows its own "copied" confirmation.
                    if (Build.VERSION.SDK_INT < 33) {
                        Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.size(52.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Raised, contentColor = TextMain)
            ) { Icon(Icons.Outlined.ContentCopy, "Copy link") }
            FilledTonalIconButton(
                onClick = onDelete,
                modifier = Modifier.size(52.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Raised, contentColor = Danger)
            ) { Icon(Icons.Outlined.Delete, "Delete") }
        }
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardColor).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun Info(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.padding(end = 12.dp), color = Muted, fontSize = 13.sp)
        Text(value, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
    }
}

/** Speed over the last minute, one point per second. */
@Composable
private fun SpeedGraph(history: List<Long>) {
    Canvas(
        Modifier.fillMaxWidth().height(72.dp).semantics { contentDescription = "Speed over the last minute" }
    ) {
        if (history.size < 2) return@Canvas
        val top = history.max().coerceAtLeast(1).toFloat()
        val step = size.width / (SPEED_POINTS - 1)
        val start = size.width - step * (history.size - 1)
        val path = Path()
        history.forEachIndexed { i, value ->
            val x = start + step * i
            val y = size.height - (value / top) * (size.height - 4.dp.toPx()) - 2.dp.toPx()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Lime, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

const val SPEED_POINTS = 60
