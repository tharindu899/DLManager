package com.tharindu.dlmanager.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
    val active = item.status == Status.ACTIVE
    val segments = Segment.decode(item.segments)
    val host = item.url.substringAfter("://").substringBefore('/')

    Column(Modifier.fillMaxSize().screenBackground().systemBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SquareButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Back") }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(item.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(host, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Muted, fontSize = 12.sp)
            }
            when (item.status) {
                Status.ACTIVE -> Pill("Live", Lime, dot = true)
                Status.QUEUED -> Pill("Queued", Muted)
                Status.PAUSED -> Pill("Paused", Amber)
                Status.DONE -> Pill("Done", Lime)
                else -> Pill("Failed", Danger)
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.fillMaxWidth().card(28.dp).padding(20.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val progress = when {
                        done -> 1f
                        item.total > 0 -> item.downloaded.toFloat() / item.total
                        else -> 0f
                    }
                    Ring(progress, Brush.verticalGradient(listOf(Mint, Lime)), size = 140.dp, stroke = 12.dp) {
                        if (done || item.total > 0) {
                            val percent = if (done) 100 else item.downloaded * 100 / item.total
                            Row {
                                Text("$percent", Modifier.alignByBaseline(), fontFamily = Grotesk, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                                Text("%", Modifier.alignByBaseline(), color = Muted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Text(formatBytes(item.downloaded), fontFamily = Grotesk, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Stat("Speed") {
                            Text(
                                if (active) "${formatBytes(speed)}/s" else "—",
                                color = Lime, fontFamily = Grotesk, fontSize = 21.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        Stat("Time left") {
                            val left = if (active && speed > 0 && item.total > 0) {
                                formatTime((item.total - item.downloaded) / speed)
                            } else "—"
                            Text(left, fontFamily = Grotesk, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        }
                        Stat("Downloaded") {
                            val total = if (item.total > 0) formatBytes(item.total) else "?"
                            val got = formatBytes(item.downloaded)
                            // Say the unit once when both values share it.
                            val short = if (got.substringAfter(' ') == total.substringAfter(' ')) got.substringBefore(' ') else got
                            Text(
                                buildAnnotatedString {
                                    append(short)
                                    withStyle(SpanStyle(color = Muted, fontWeight = FontWeight.Medium)) { append(" / $total") }
                                },
                                fontFamily = Grotesk, fontSize = 16.sp, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (item.status == Status.FAILED) {
                    Text(item.error ?: "Failed", Modifier.padding(top = 12.dp), color = Danger, fontSize = 13.sp)
                }
            }

            if (active) {
                Column(Modifier.fillMaxWidth().card().padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Last minute", color = Muted, fontSize = 12.sp)
                        Text("peak ${formatBytes(history.maxOrNull() ?: 0)}/s", color = Muted, fontSize = 12.sp)
                    }
                    AreaChart(
                        history,
                        Modifier.fillMaxWidth().padding(top = 10.dp).height(64.dp)
                            .semantics { contentDescription = "Speed over the last minute" }
                    )
                }
            }

            if (!done && segments.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().card().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (segments.size == 1) "1 thread" else "${segments.size} threads",
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                        )
                        Text("segments", color = Muted, fontSize = 12.sp)
                    }
                    segments.chunked(8).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { segment ->
                                val part = if (segment.length > 0) segment.done.toFloat() / segment.length else 0f
                                Box(
                                    Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(10.dp)).background(Track),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth().fillMaxHeight(part.coerceIn(0f, 1f))
                                            .background(Brush.verticalGradient(listOf(Lime, Mint)))
                                    )
                                }
                            }
                            // Keep bar widths equal when the last row is short.
                            repeat(8 - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            Column(Modifier.fillMaxWidth().card().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Info("File name", item.fileName)
                ThinDivider()
                Info("Source", host)
                ThinDivider()
                Info("Folder", "Download")
                if (segments.isNotEmpty()) {
                    ThinDivider()
                    Info("Resume support", if (item.resumable) "Yes" else "No", if (item.resumable) Lime else Amber)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (label, icon) = when (item.status) {
                Status.ACTIVE, Status.QUEUED -> "Pause" to Icons.Filled.Pause
                Status.PAUSED -> "Resume" to Icons.Filled.PlayArrow
                Status.FAILED -> "Retry" to Icons.Filled.Refresh
                else -> "Open" to Icons.Filled.NorthEast
            }
            LimeButton(label, Modifier.weight(1f), icon = icon, onClick = onAction)
            SquareButton(
                size = 56.dp,
                onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("Download link", item.url))
                    // Android 13+ shows its own "copied" confirmation.
                    if (Build.VERSION.SDK_INT < 33) {
                        Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                    }
                }
            ) { Icon(Icons.Outlined.ContentCopy, "Copy link") }
            SquareButton(
                onClick = onDelete, size = 56.dp,
                color = Danger.copy(alpha = 0.1f), border = Danger.copy(alpha = 0.22f)
            ) { Icon(Icons.Outlined.Delete, "Delete", tint = Danger) }
        }
    }
}

@Composable
private fun Stat(label: String, value: @Composable () -> Unit) {
    Column {
        SectionLabel(label)
        value()
    }
}

@Composable
private fun Info(label: String, value: String, color: Color = TextMain) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.padding(end = 16.dp), color = Muted, fontSize = 13.sp)
        Text(value, maxLines = 1, overflow = TextOverflow.Ellipsis, color = color, fontSize = 13.sp)
    }
}
