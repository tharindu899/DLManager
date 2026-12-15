package com.tharindu.dlmanager.ui

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    val progress = when {
        done -> 1f
        item.total > 0 -> (item.downloaded.toFloat() / item.total).coerceIn(0f, 1f)
        else -> 0f
    }
    val accent = when (item.status) {
        Status.PAUSED -> Amber
        Status.FAILED -> Danger
        Status.QUEUED -> Muted
        else -> Lime
    }
    val host = item.url.substringAfter("://").substringBefore('/')
    val size = if (item.total > 0) formatBytes(item.total) else "?"

    Box(Modifier.fillMaxSize().background(Ground).ambientGlow(x = 0.15f, y = 200.dp, alpha = 0.13f)) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconChip(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
                Column(Modifier.weight(1f)) {
                    Text(
                        item.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                    )
                    Text(host, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val chip = when (item.status) {
                    Status.ACTIVE -> "Live"
                    Status.QUEUED -> "Queued"
                    Status.PAUSED -> "Paused"
                    Status.DONE -> "Done"
                    else -> "Failed"
                }
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                    Spacer(Modifier.width(6.dp))
                    Text(chip, color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Progress ring and the three numbers that matter.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.03f))))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(28.dp))
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ProgressRing(progress, accent, Modifier.size(150.dp), strokeWidth = 12.dp, useGradient = item.status == Status.ACTIVE || done) {
                        if (item.total > 0 || done) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text("${(progress * 100).toInt()}", fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp, fontFamily = Display)
                                Text("%", color = Muted, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
                            }
                        } else {
                            Text(formatBytes(item.downloaded), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Stat(
                            "Speed",
                            if (item.status == Status.ACTIVE) "${formatBytes(speed)}/s" else "-",
                            if (item.status == Status.ACTIVE) Lime else TextMain
                        )
                        Stat(
                            "Time left",
                            if (item.status == Status.ACTIVE && speed > 0 && item.total > 0)
                                formatTime((item.total - item.downloaded) / speed) else "-"
                        )
                        Stat("Downloaded", formatBytes(item.downloaded), small = true, suffix = " / $size")
                    }
                }

                if (item.status == Status.FAILED) {
                    Text(item.error ?: "Failed", color = Danger, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp))
                }

                if (item.status == Status.ACTIVE) {
                    Column(Modifier.fillMaxWidth().glass().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Last minute", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            val peak = history.maxOrNull() ?: 0L
                            if (peak > 0) Text("peak ${formatBytes(peak)}/s", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                        Sparkline(
                            history,
                            Modifier.fillMaxWidth().height(62.dp).padding(top = 6.dp)
                                .semantics { contentDescription = "Speed over the last minute" },
                            points = SPEED_POINTS
                        )
                    }
                }

                if (!done && segments.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().glass().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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
                                        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(9.dp)).background(GlassStrong),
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

                Column(Modifier.fillMaxWidth().glass().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Info("File name", item.fileName, first = true)
                    Info("Source", host)
                    Info("Folder", "Download")
                    if (segments.isNotEmpty()) Info("Resume support", if (item.resumable) "Yes" else "No", valueColor = if (item.resumable) Lime else Amber)
                }
                Spacer(Modifier.height(4.dp))
            }

            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val label = when (item.status) {
                    Status.ACTIVE, Status.QUEUED -> "Pause"
                    Status.PAUSED -> "Resume"
                    Status.FAILED -> "Retry"
                    else -> "Open"
                }
                val icon = when (item.status) {
                    Status.ACTIVE, Status.QUEUED -> Icons.Filled.Pause
                    Status.PAUSED -> Icons.Filled.PlayArrow
                    Status.FAILED -> Icons.Filled.Refresh
                    else -> Icons.AutoMirrored.Filled.OpenInNew
                }
                PrimaryButton(label, onAction, Modifier.weight(1f), icon = icon)
                SquareAction(Icons.Outlined.ContentCopy, "Copy link", TextMain, Glass, Hair) {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("Download link", item.url))
                    // Android 13+ shows its own "copied" confirmation.
                    if (Build.VERSION.SDK_INT < 33) {
                        Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                    }
                }
                SquareAction(Icons.Outlined.Delete, "Delete", Danger, Danger.copy(alpha = 0.10f), Danger.copy(alpha = 0.22f), onDelete)
            }
        }
    }
}

@Composable
private fun SquareAction(
    icon: ImageVector,
    description: String,
    tint: Color,
    background: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun Stat(label: String, value: String, valueColor: Color = TextMain, small: Boolean = false, suffix: String = "") {
    Column {
        SectionLabel(label)
        Text(
            buildAnnotatedString {
                append(value)
                if (suffix.isNotEmpty()) {
                    withStyle(SpanStyle(color = Muted, fontWeight = FontWeight.Medium)) { append(suffix) }
                }
            },
            color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis,
            fontSize = if (small) 17.sp else 22.sp, fontWeight = FontWeight.Bold, fontFamily = Display
        )
    }
}

@Composable
private fun Info(label: String, value: String, first: Boolean = false, valueColor: Color = TextMain) {
    Column {
        if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
        Row(
            Modifier.fillMaxWidth().height(36.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, Modifier.padding(end = 16.dp), color = Muted, fontSize = 13.sp)
            Text(value, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, color = valueColor)
        }
    }
}

const val SPEED_POINTS = 60
