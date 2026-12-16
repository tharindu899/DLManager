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
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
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

    Column(Modifier.fillMaxSize().background(C.bg).systemBarsPadding()) {
        AppBar(item.fileName, host(item.url), onBack) {
            when (item.status) {
                Status.ACTIVE -> Tag("● LIVE")
                Status.QUEUED -> Tag("QUEUED", C.sub, C.surf2)
                Status.PAUSED -> Tag("PAUSED", C.warn, C.warnSoft)
                Status.DONE -> Tag("DONE", C.ok, C.okSoft)
                else -> Tag("FAILED", C.bad, C.badSoft)
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (done) Finished(item) else Running(item, speed, history, torrent)
        }

        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (label, icon) = when (item.status) {
                Status.ACTIVE, Status.QUEUED -> Pair("Pause", Icons.Filled.Pause)
                Status.PAUSED -> Pair("Resume", Icons.Filled.PlayArrow)
                Status.FAILED -> Pair("Retry", Icons.Filled.Refresh)
                else -> Pair("Open file", Icons.Filled.NorthEast)
            }
            WideButton(label, Modifier.weight(1f), icon = icon, onClick = onAction)
            IconBtn(Icons.Outlined.ContentCopy, "Copy link", { copyLink(context, item.url) }, size = 46.dp)
            IconBtn(
                Icons.Outlined.Delete, "Delete", onDelete,
                tint = C.bad, color = C.badSoft, border = C.badSoft, size = 46.dp
            )
        }
    }
}

@Composable
private fun Running(item: Download, speed: Long, history: List<Long>, torrent: TorrentStats?) {
    val context = LocalContext.current
    val active = item.status == Status.ACTIVE
    val segments = Segment.decode(item.segments)
    val parts = segmentParts(item)
    val peak = maxOf(item.peak, history.maxOrNull() ?: 0L)

    Column(Modifier.fillMaxWidth().card().padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f)) {
                if (item.total > 0) {
                    Txt("${item.downloaded * 100 / item.total}", Modifier.alignByBaseline(), size = 36, weight = FontWeight.Bold, mono = true)
                    Txt("%", Modifier.alignByBaseline(), size = 15, color = C.sub, mono = true)
                } else {
                    Txt(formatBytes(item.downloaded), size = 24, weight = FontWeight.Bold, mono = true)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Txt(if (active) speedText(speed) else "—", size = 17, weight = FontWeight.Bold, color = C.acc, mono = true)
                val left = if (active && speed > 0 && item.total > 0) {
                    "${formatTime((item.total - item.downloaded) / speed)} left"
                } else when (item.status) {
                    Status.ACTIVE -> "downloading"
                    Status.QUEUED -> "waiting"
                    Status.PAUSED -> "paused"
                    else -> "stopped"
                }
                Txt(left, size = 11, color = C.sub, mono = true, weight = FontWeight.Medium)
            }
        }
        SegBar(listOf(overall(item)), if (item.status == Status.PAUSED) C.warn else C.acc, 8.dp, Modifier.padding(top = 8.dp, bottom = 10.dp))
        val total = if (item.total > 0) formatBytes(item.total) else "?"
        val remaining = if (item.total > 0) formatBytes(item.total - item.downloaded) else "?"
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Downloaded", formatBytes(item.downloaded), Modifier.weight(1f))
            Stat("Total", total, Modifier.weight(1f))
            Stat("Remaining", remaining, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Average", speedText(average(item)), Modifier.weight(1f))
            Stat("Peak", speedText(peak), Modifier.weight(1f))
            Stat("Elapsed", formatTime(item.activeMs / 1000), Modifier.weight(1f))
        }
    }

    if (item.status == Status.FAILED) {
        Notice(Icons.Outlined.ErrorOutline, item.error ?: "Download failed", C.bad, C.badSoft)
    }

    if (active) {
        Column(Modifier.fillMaxWidth().card().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Txt("Last minute", size = 11, weight = FontWeight.ExtraBold)
                Txt("peak ${speedText(history.maxOrNull() ?: 0L)}", size = 11, color = C.sub, mono = true)
            }
            Spark(
                history,
                Modifier.fillMaxWidth().padding(top = 4.dp).height(40.dp)
                    .semantics { contentDescription = "Speed over the last minute" }
            )
        }
    }

    if (item.kind == DownloadType.TORRENT) {
        val live = torrent.takeIf { active }
        Column(Modifier.fillMaxWidth().card().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Txt("Peers", size = 11, weight = FontWeight.ExtraBold)
                Txt(if (live != null) torrentStateLabel(live.state) else "not running", size = 11, color = C.sub, mono = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("Seeds", swarmText(live?.seeds, live?.swarmSeeds), Modifier.weight(1f))
                Stat("Leechers", swarmText(live?.leechers, live?.swarmLeechers), Modifier.weight(1f))
                Stat("Upload", speedText(live?.upload ?: 0L), Modifier.weight(1f))
            }
            Txt(
                "connected (in swarm)", Modifier.padding(top = 4.dp), size = 10, color = C.sub, mono = true
            )
            if (live != null && live.trackers.isNotEmpty()) {
                Txt("Trackers", Modifier.padding(top = 8.dp, bottom = 2.dp), size = 11, weight = FontWeight.ExtraBold)
                live.trackers.take(5).forEach { Txt(host(it), size = 11, color = C.sub, mono = true) }
                if (live.trackers.size > 5) Txt("+${live.trackers.size - 5} more", size = 11, color = C.sub, mono = true)
            }
        }
    }

    if (segments.isNotEmpty()) {
        Column(Modifier.fillMaxWidth().card().padding(horizontal = 12.dp, vertical = 10.dp)) {
            val finished = segments.count { it.length > 0 && it.done >= it.length }
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Txt(if (segments.size == 1) "1 thread" else "${segments.size} threads", size = 11, weight = FontWeight.ExtraBold)
                val others = segments.size - finished
                Txt("$finished done · $others ${if (active) "running" else "left"}", size = 11, color = C.sub, mono = true)
            }
            // Two columns, numbered top to bottom.
            val rows = if (segments.size > 1) (segments.size + 1) / 2 else 1
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                parts.indices.chunked(rows).forEach { column ->
                    Column(Modifier.weight(1f)) {
                        column.forEach { i -> ThreadRow(i + 1, parts[i]) }
                    }
                }
            }
        }
    }

    val torrent = item.kind == DownloadType.TORRENT
    val resume = when {
        torrent -> "Supported"
        segments.isEmpty() -> "Not checked yet"
        item.resumable -> "Supported"
        else -> "Not supported"
    }
    InfoCard(
        listOf(
            "File name" to item.fileName,
            "Source" to host(item.url),
            "Type" to typeName(item.fileName),
            "Added" to formatWhen(item.createdAt),
            "Saved to" to savedTo(context, item),
            "Resume" to resume
        ) + if (torrent) listOf("Files" to item.files.split(',').count { it.isNotBlank() }.toString()) else emptyList(),
        highlight = if (segments.isEmpty() && !torrent) emptyMap() else mapOf("Resume" to if (item.resumable) C.ok else C.warn)
    )
}

@Composable
private fun ThreadRow(number: Int, part: Float) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Txt(String.format(Locale.US, "%02d", number), Modifier.width(18.dp), size = 10, color = C.sub, mono = true)
        SegBar(listOf(part), if (part >= 1f) C.ok else C.acc, 5.dp, Modifier.weight(1f))
        Txt("${(part.coerceIn(0f, 1f) * 100).toInt()}%", Modifier.width(32.dp), size = 10, mono = true, weight = FontWeight.Bold, align = TextAlign.End)
    }
}

@Composable
private fun Finished(item: Download) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().card().padding(start = 12.dp, end = 12.dp, top = 18.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Tile(Icons.Filled.Check, C.ok, C.okSoft, size = 64.dp)
        Txt("Download complete", size = 18, weight = FontWeight.ExtraBold)
        val average = average(item)
        val summary = formatBytes(item.total) + if (average > 0) " · average ${formatBytes(average)}/s" else ""
        Txt(summary, size = 12, color = C.sub, mono = true)
        SegBar(listOf(1f), C.ok, 6.dp, Modifier.padding(top = 6.dp))
    }
    val threads = Segment.decode(item.segments).size
    InfoCard(
        buildList {
            add("File name" to item.fileName)
            add("Type" to typeName(item.fileName))
            add("Size" to String.format(Locale.US, "%,d bytes", item.total))
            add("Source" to host(item.url))
            add("Link" to item.url)
            add("Added" to formatWhen(item.createdAt))
            if (item.finishedAt > 0) add("Finished" to formatWhen(item.finishedAt))
            if (item.activeMs >= 1000) add("Time taken" to formatTime(item.activeMs / 1000))
            add("Saved to" to savedTo(context, item))
            if (threads > 0) add("Threads" to "$threads")
            add("Resume" to if (item.resumable) "Supported" else "Not supported")
        },
        highlight = mapOf("Resume" to if (item.resumable) C.ok else C.warn)
    )
}
