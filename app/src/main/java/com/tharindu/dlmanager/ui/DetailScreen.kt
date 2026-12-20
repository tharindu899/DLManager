package com.tharindu.dlmanager.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.DownloadType
import com.tharindu.dlmanager.data.Status
import com.tharindu.dlmanager.download.Segment
import com.tharindu.dlmanager.download.Storage
import com.tharindu.dlmanager.download.TorrentStats
import com.tharindu.dlmanager.download.torrentStateLabel
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.download.formatTime
import com.tharindu.dlmanager.download.formatWhen
import java.util.Locale
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Check
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** Copies [text]; Android 13+ shows its own confirmation. */
fun copyLink(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java)
        .setPrimaryClip(ClipData.newPlainText("Link", text))
    if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
}

private fun savedTo(context: Context, item: Download): String =
    if (item.status == Status.DONE && item.savedUri?.contains("/media/") == true) "Download/" else Storage.folderLabel(context)

private fun host(url: String) =
    if (url.startsWith("magnet:", ignoreCase = true)) "Torrent" else url.substringAfter("://").substringBefore('/')

private fun typeName(name: String): String {
    val ext = name.substringAfterLast('.', "").uppercase()
    return fileKind(name).label + if (ext.isEmpty()) "" else " · $ext"
}

private fun average(item: Download) =
    if (item.activeMs >= 500) item.downloaded * 1000 / item.activeMs else 0L

/** "12 (340)": connected, and in the whole swarm when a tracker reported it. */
private fun swarmText(connected: Int?, total: Int?): String = when {
    connected == null -> "—"
    total != null && total >= 0 -> "$connected ($total)"
    else -> "$connected"
}

private fun speedText(bytes: Long) = if (bytes > 0) "${formatBytes(bytes)}/s" else "—"

@Composable
fun DetailScreen(
    item: Download,
    speed: Long,
    history: List<Long>,
    torrent: TorrentStats? = null,
    onBack: () -> Unit,
    onAction: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    val done = item.status == Status.DONE

    Column(Modifier.fillMaxSize().background(C.bg)) {
        Hero(item, speed, history, onBack, onCopy = { copyLink(context, item.url) }, onDelete = onDelete)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (done) Finished(item) else Running(item, history, torrent)
        }

        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (label, icon) = when (item.status) {
                Status.ACTIVE, Status.QUEUED -> Pair("Pause", Icons.Filled.Pause)
                Status.PAUSED -> Pair("Resume", Icons.Filled.PlayArrow)
                Status.FAILED -> Pair("Retry", Icons.Filled.Refresh)
                else -> Pair("Open file", Icons.Filled.NorthEast)
            }
            WideButton(label, Modifier.weight(1f), icon = icon, onClick = onAction)
            WideButton(if (done) "Delete" else "Cancel", Modifier.weight(1f), Kind.GHOST, onClick = onDelete)
        }
    }
}

/** Round glass button on the gradient, the same as the buttons in the Downloads header. */
@Composable
private fun HeroBtn(icon: ImageVector, label: String, modifier: Modifier = Modifier, iconSize: androidx.compose.ui.unit.Dp = 20.dp, onClick: () -> Unit) {
    IconBtn(
        icon, label, onClick, modifier,
        tint = C.onHero, color = C.onHero.copy(alpha = 0.22f), border = Color.Transparent,
        size = 40.dp, iconSize = iconSize
    )
}

@Composable
private fun HeroPill(text: String) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp)).background(C.onHero.copy(alpha = 0.2f))
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) { Txt(text, size = 12, weight = FontWeight.Bold, color = C.onHero, mono = true) }
}

/** Gradient header like the Downloads page: bar, file, big number with the graph, progress and three chips. */
@Composable
private fun Hero(
    item: Download,
    speed: Long,
    history: List<Long>,
    onBack: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val on = C.onHero
    val done = item.status == Status.DONE
    val active = item.status == Status.ACTIVE
    val isTorrent = item.kind == DownloadType.TORRENT
    val kind = fileKind(item.fileName)

    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(C.heroBrush)
            .statusBarsPadding()
    ) {
        Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)) {
            HeroBtn(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Back", Modifier.align(Alignment.CenterStart), 24.dp, onBack)
            Txt("Details", Modifier.align(Alignment.Center), size = 17, weight = FontWeight.ExtraBold, color = on)
            Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroBtn(Icons.Outlined.ContentCopy, "Copy link", onClick = onCopy)
                HeroBtn(Icons.Outlined.Delete, "Delete", onClick = onDelete)
            }
        }

        // The file.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(on.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                val label = if (isTorrent) "TOR" else item.fileName.substringAfterLast('.', "").uppercase().take(4)
                if (label.isBlank()) Icon(Icons.Filled.Download, null, Modifier.size(22.dp), tint = on)
                else Txt(label, size = 11, weight = FontWeight.ExtraBold, color = on)
            }
            Column(Modifier.weight(1f)) {
                Txt(item.fileName, size = 15, weight = FontWeight.ExtraBold, color = on, lines = 2)
                Txt("${kind.label} · ${host(item.url)}", size = 11, color = on.copy(alpha = 0.8f), mono = true, weight = FontWeight.Medium)
            }
            HeroPill(
                when (item.status) {
                    Status.ACTIVE -> "● LIVE"
                    Status.QUEUED -> "QUEUED"
                    Status.PAUSED -> "PAUSED"
                    Status.FAILED -> "FAILED"
                    else -> "DONE"
                }
            )
        }

        // Big number and graph.
        val shown = if (done) formatBytes(item.total) else if (active && speed > 0) formatBytes(speed) else ""
        val value = if (shown.isEmpty()) "0" else shown.substringBefore(' ')
        val unit = when {
            shown.isEmpty() -> "KB/s"
            done -> shown.substringAfter(' ')
            else -> shown.substringAfter(' ') + "/s"
        }
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Txt(if (done) "DOWNLOADED" else "LIVE SPEED", size = 11, weight = FontWeight.ExtraBold, color = on.copy(alpha = 0.8f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Txt(value, size = 40, weight = FontWeight.ExtraBold, color = on)
                    Txt(
                        unit, Modifier.padding(start = 6.dp, bottom = 7.dp),
                        size = 14, weight = FontWeight.Bold, color = on.copy(alpha = 0.9f)
                    )
                }
            }
            if (!done) {
                Spark(
                    history, Modifier.width(120.dp).height(46.dp).semantics { contentDescription = "Speed over the last minute" },
                    color = on, fillAlpha = 0.2f
                )
            }
        }

        // Progress and chips.
        val fraction = overall(item).coerceIn(0f, 1f)
        Box(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp).height(8.dp)
                .clip(CircleShape).background(on.copy(alpha = 0.25f))
        ) {
            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(on))
        }
        val left = if (active && speed > 0 && item.total > 0) formatTime((item.total - item.downloaded).coerceAtLeast(0L) / speed) else null
        Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (done) {
                HeroPill("100%")
                val avg = average(item)
                if (avg > 0) HeroPill("avg ${formatBytes(avg)}/s")
                if (item.activeMs >= 1000) HeroPill(formatTime(item.activeMs / 1000))
            } else {
                val total = if (item.total > 0) formatBytes(item.total) else "?"
                HeroPill("${formatBytes(item.downloaded)} / $total")
                if (item.total > 0) HeroPill("${item.downloaded * 100 / item.total}%")
                HeroPill(if (left != null) "$left left" else "— left")
            }
        }
    }
}

/** One fact in the strip under the header: small colour icon, value, caption. */
@Composable
private fun MiniStat(label: String, value: String, icon: ImageVector, tint: Color, soft: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(10.dp)).background(soft), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(16.dp), tint = tint)
        }
        Txt(value, size = 14, weight = FontWeight.Bold, mono = true, align = TextAlign.Center)
        Caption(label)
    }
}

@Composable
private fun StatStrip(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().card(20.dp).padding(horizontal = 6.dp, vertical = 12.dp), content = content)
}

@Composable
private fun Running(item: Download, history: List<Long>, torrent: TorrentStats?) {
    val context = LocalContext.current
    val active = item.status == Status.ACTIVE
    val isTorrent = item.kind == DownloadType.TORRENT
    val segments = Segment.decode(item.segments)
    val parts = segmentParts(item)
    val peak = maxOf(item.peak, history.maxOrNull() ?: 0L)

    if (item.status == Status.FAILED) {
        Notice(Icons.Outlined.ErrorOutline, item.error ?: "Download failed", C.bad, C.badSoft)
    }

    StatStrip {
        if (isTorrent) {
            val live = torrent.takeIf { active }
            val peers = if (live != null) (live.seeds + live.leechers).toString() else "—"
            MiniStat("Peers", peers, Icons.Outlined.People, C.cyan, C.cyanSoft, Modifier.weight(1f))
        } else {
            MiniStat("Peak", speedText(peak), Icons.Outlined.FlashOn, C.warn, C.warnSoft, Modifier.weight(1f))
        }
        val avg = average(item)
        MiniStat("Average", speedText(avg), Icons.Outlined.Speed, C.blue, C.blueSoft, Modifier.weight(1f))
        MiniStat(
            "Elapsed", if (item.activeMs >= 1000) formatTime(item.activeMs / 1000) else "—",
            Icons.Outlined.Timer, C.vio, C.vioSoft, Modifier.weight(1f)
        )
    }

    if (segments.isNotEmpty()) ThreadsCard(parts)

    if (isTorrent) {
        val live = torrent.takeIf { active }
        Column(Modifier.fillMaxWidth().card(20.dp).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Caption("Swarm")
                Txt(if (live != null) torrentStateLabel(live.state) else "not running", size = 11, color = C.sub, mono = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("Seeds", swarmText(live?.seeds, live?.swarmSeeds), Modifier.weight(1f))
                Stat("Leechers", swarmText(live?.leechers, live?.swarmLeechers), Modifier.weight(1f))
                Stat("Upload", speedText(live?.upload ?: 0L), Modifier.weight(1f))
            }
            Txt("connected (in swarm)", Modifier.padding(top = 4.dp), size = 10, color = C.sub, mono = true)
            if (live != null && live.trackers.isNotEmpty()) {
                Txt("Trackers", Modifier.padding(top = 8.dp, bottom = 2.dp), size = 11, weight = FontWeight.ExtraBold)
                live.trackers.take(5).forEach { Txt(host(it), size = 11, color = C.sub, mono = true) }
                if (live.trackers.size > 5) Txt("+${live.trackers.size - 5} more", size = 11, color = C.sub, mono = true)
            }
        }
    }

    val resume = when {
        isTorrent -> "Supported"
        segments.isEmpty() -> "Not checked yet"
        item.resumable -> "Supported"
        else -> "Not supported"
    }
    InfoCard(
        listOf(
            "Source" to host(item.url),
            "Type" to typeName(item.fileName),
            "Added" to formatWhen(item.createdAt),
            "Saved to" to savedTo(context, item),
            "Resume" to resume
        ) + if (isTorrent) listOf("Files" to item.files.split(',').count { it.isNotBlank() }.toString()) else emptyList(),
        highlight = if (segments.isEmpty() && !isTorrent) emptyMap() else mapOf("Resume" to if (item.resumable) C.ok else C.warn)
    )
}

@Composable
private fun Finished(item: Download) {
    val context = LocalContext.current
    val threads = Segment.decode(item.segments).size
    val avg = average(item)

    StatStrip {
        MiniStat("Average", speedText(avg), Icons.Outlined.Speed, C.blue, C.blueSoft, Modifier.weight(1f))
        MiniStat(
            "Time", if (item.activeMs >= 1000) formatTime(item.activeMs / 1000) else "—",
            Icons.Outlined.Timer, C.vio, C.vioSoft, Modifier.weight(1f)
        )
        MiniStat(
            "Threads", if (threads > 0) "$threads" else "—",
            Icons.Outlined.Layers, C.ok, C.okSoft, Modifier.weight(1f)
        )
    }
    InfoCard(
        buildList {
            add("Type" to typeName(item.fileName))
            add("Size" to String.format(Locale.US, "%,d bytes", item.total))
            add("Source" to host(item.url))
            add("Link" to item.url)
            add("Added" to formatWhen(item.createdAt))
            if (item.finishedAt > 0) add("Finished" to formatWhen(item.finishedAt))
            add("Saved to" to savedTo(context, item))
            add("Resume" to if (item.resumable) "Supported" else "Not supported")
        },
        highlight = mapOf("Resume" to if (item.resumable) C.ok else C.warn)
    )
}
