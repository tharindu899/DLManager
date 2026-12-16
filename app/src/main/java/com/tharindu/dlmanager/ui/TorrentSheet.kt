package com.tharindu.dlmanager.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.download.Scheduler
import com.tharindu.dlmanager.download.Storage
import com.tharindu.dlmanager.download.TorrentEngine
import com.tharindu.dlmanager.download.TorrentMeta
import com.tharindu.dlmanager.download.formatBytes
import kotlinx.coroutines.CancellationException

/** A magnet or .torrent link, or the bytes of a .torrent file the person opened. */
class TorrentSource(val link: String, val bytes: ByteArray?)

/** Shows what is inside a torrent and lets the person tick the files to download. */
@Composable
fun TorrentSheet(
    source: TorrentSource,
    onDismiss: () -> Unit,
    onDownload: (meta: TorrentMeta, selected: List<Int>, scheduled: Boolean) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    var meta by remember { mutableStateOf<TorrentMeta?>(null) }
    var error by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var scheduled by rememberSaveable { mutableStateOf(false) }
    var duplicate by remember { mutableStateOf(false) }

    LaunchedEffect(source) {
        meta = null
        error = ""
        duplicate = source.bytes == null &&
            AppDatabase.get(context).downloads().countUrl(source.link.trim()) > 0
        try {
            val loaded = TorrentEngine.load(context, source.link, source.bytes)
            meta = loaded
            selected = loaded.files.map { it.index }.toSet()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Could not read the torrent"
        }
    }

    val info = meta
    val chosenSize = info?.files?.filter { it.index in selected }?.sumOf { it.size } ?: 0L
    val free = Storage.freeBytes(context)

    AppSheet(
        "Torrent",
        onDismiss,
        end = { if (info != null) Tag(if (info.files.size == 1) "1 file" else "${info.files.size} files") }
    ) {
        if (duplicate) {
            Notice(Icons.Outlined.ErrorOutline, "This link is already in your downloads.", C.warn, C.warnSoft)
        }
        when {
            info != null -> {
                Txt(info.name, size = 14, weight = FontWeight.ExtraBold, lines = 2)
                Cells(
                    listOf(
                        Triple("Selected", formatBytes(chosenSize), C.acc),
                        Triple("Files", "${selected.size}/${info.files.size}", C.text),
                        Triple("Free", formatBytes(free), C.text)
                    )
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Txt(
                        "Select all", Modifier.clickable { selected = info.files.map { it.index }.toSet() },
                        size = 12, weight = FontWeight.ExtraBold, color = C.acc
                    )
                    Txt(
                        "Select none", Modifier.clickable { selected = emptySet() },
                        size = 12, weight = FontWeight.ExtraBold, color = C.acc
                    )
                }
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 300.dp).panel(C.surf2, C.line, 12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    info.files.forEach { file ->
                        val on = file.index in selected
                        val kind = fileKind(file.path)
                        Row(
                            Modifier.fillMaxWidth()
                                .toggleable(
                                    value = on, role = Role.Checkbox,
                                    onValueChange = {
                                        selected = if (it) selected + file.index else selected - file.index
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                Modifier.size(20.dp).panel(if (on) C.acc else C.surf, if (on) C.acc else C.track, 6.dp),
                                contentAlignment = Alignment.Center
                            ) { if (on) Icon(Icons.Filled.Check, null, Modifier.size(14.dp), tint = C.onAcc) }
                            Icon(kind.icon, null, Modifier.size(16.dp), tint = kind.tint)
                            Column(Modifier.weight(1f)) {
                                Txt(file.path.substringAfterLast('/'), size = 12, weight = FontWeight.Bold)
                                val folder = file.path.substringBeforeLast('/', "")
                                if (folder.isNotEmpty()) Txt(folder, size = 10, color = C.sub, mono = true)
                            }
                            Txt(formatBytes(file.size), size = 11, color = C.sub, mono = true)
                        }
                    }
                }
                // Files are kept in the app until finished, then copied to Download.
                if (chosenSize * 2 > free) {
                    Notice(
                        Icons.Outlined.ErrorOutline, "Low on space", C.warn, C.warnSoft,
                        "Needs about ${formatBytes(chosenSize * 2)} free while downloading."
                    )
                }
            }
            error.isNotEmpty() -> Notice(Icons.Outlined.ErrorOutline, error, C.bad, C.badSoft)
            else -> Notice(
                Icons.Outlined.HourglassEmpty, "Getting the file list…", C.acc, C.accSoft,
                "Magnet links can take up to a minute."
            )
        }

        NoteRow(
            "Schedule for later",
            "Runs ${Scheduler.label(prefs.startHour)} to ${Scheduler.label(prefs.endHour)}",
            Modifier.toggleable(value = scheduled, role = Role.Switch, onValueChange = { scheduled = it })
        ) { Toggle(scheduled) }

        Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WideButton("Cancel", Modifier.weight(1f), Kind.GHOST, onClick = onDismiss)
            WideButton(
                if (scheduled) "Schedule" else "Download",
                Modifier.weight(2f),
                icon = if (scheduled) Icons.Outlined.Schedule else Icons.Filled.Download,
                enabled = info != null && selected.isNotEmpty(),
                onClick = { info?.let { onDownload(it, selected.sorted(), scheduled) } }
            )
        }
    }
}
