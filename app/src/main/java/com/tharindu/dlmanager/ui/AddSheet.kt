package com.tharindu.dlmanager.ui

import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.download.Engine
import com.tharindu.dlmanager.download.Probe
import com.tharindu.dlmanager.download.RequestHeaders
import com.tharindu.dlmanager.download.isTorrentLink
import com.tharindu.dlmanager.download.Scheduler
import com.tharindu.dlmanager.download.Storage
import com.tharindu.dlmanager.download.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun AddSheet(
    initialUrl: String,
    headers: String,
    onDismiss: () -> Unit,
    onMany: (() -> Unit)? = null,
    onTorrent: ((String) -> Unit)? = null,
    onTorrentFile: (() -> Unit)? = null,
    onDownload: (url: String, fileName: String, threads: Int, headers: String, scheduled: Boolean) -> Unit
) {
    val context = LocalContext.current
    var url by rememberSaveable { mutableStateOf(initialUrl) }
    var name by rememberSaveable { mutableStateOf("") }
    var nameEdited by rememberSaveable { mutableStateOf(false) }
    val prefs = remember { Prefs(context) }
    var threads by rememberSaveable { mutableIntStateOf(prefs.threads) }
    var scheduled by rememberSaveable { mutableStateOf(false) }
    var probe by remember { mutableStateOf<Probe?>(null) }
    var checking by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var duplicate by remember { mutableStateOf(false) }
    val link = url.trim()
    // Browser cookies belong to the original link only.
    val sent = if (link == initialUrl) headers else ""
    val torrent = isTorrentLink(link)
    val valid = link.startsWith("http://") || link.startsWith("https://")

    LaunchedEffect(link) {
        probe = null
        message = ""
        duplicate = (valid || torrent) && AppDatabase.get(context).downloads().countUrl(link) > 0
        checking = false
        if (!valid || torrent) return@LaunchedEffect
        delay(600)
        checking = true
        val result = withContext(Dispatchers.IO) { runCatching { Engine.probe(link, RequestHeaders.decode(sent)) } }
        checking = false
        result.onSuccess {
            probe = it
            if (!nameEdited) {
                val hint = NameHint.name
                name = if (hint != null && Engine.betterName(it.fileName, "xxx") != it.fileName) hint else it.fileName
            }
        }.onFailure { message = it.message ?: "Could not reach the link" }
    }

    AppSheet("New download", onDismiss) {
        Field("Link", url, { url = it }, Icons.Outlined.Link) {
            IconBtn(
                Icons.Outlined.ContentPaste, "Paste",
                onClick = {
                    val clip = context.getSystemService(ClipboardManager::class.java)
                        ?.primaryClip?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                    if (!clip.isNullOrEmpty()) url = clip
                },
                size = 34.dp, iconSize = 16.dp
            )
        }
        if (duplicate) {
            Notice(Icons.Outlined.ErrorOutline, "This link is already in your downloads.", C.warn, C.warnSoft)
        }
        val info = probe
        if (torrent) {
            Notice(
                Icons.Outlined.Link, "Torrent link", C.acc, C.accSoft,
                "Next you can choose which files to download."
            )
        } else {
            Field("File name", name, { name = it; nameEdited = true }, Icons.Outlined.Description)

            when {
                info != null -> {
                    val kind = fileKind(name.ifBlank { info.fileName })
                    Cells(
                        listOf(
                            Triple("Size", if (info.total > 0) formatBytes(info.total) else "?", C.text),
                            Triple("Type", kind.label.substringAfterLast(' '), kind.tint),
                            Triple("Resume", if (info.resumable) "Yes" else "No", if (info.resumable) C.ok else C.warn),
                            Triple("Free", formatBytes(Storage.freeBytes(context)), C.text)
                        )
                    )
                    if (info.contentType == "text/html") {
                        Notice(Icons.Outlined.ErrorOutline, "This link is a web page, not a file.", C.warn, C.warnSoft)
                    }
                }
                checking -> Notice(Icons.Outlined.HourglassEmpty, "Checking link…", C.acc, C.accSoft)
                message.isNotEmpty() -> Notice(Icons.Outlined.ErrorOutline, message, C.bad, C.badSoft)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Caption("Threads")
                Tabs(listOf(4, 8, 16, 32), threads, { threads = it }) { "$it" }
            }

            NoteRow(
                "Schedule for later",
                "Runs ${Scheduler.label(prefs.startHour)} to ${Scheduler.label(prefs.endHour)}",
                Modifier.toggleable(value = scheduled, role = Role.Switch, onValueChange = { scheduled = it })
            ) { Toggle(scheduled) }

        }

        onMany?.let {
            WideButton("Add many links", Modifier.fillMaxWidth(), Kind.GHOST, onClick = it)
        }
        onTorrentFile?.let {
            WideButton("Open a .torrent file", Modifier.fillMaxWidth(), Kind.GHOST, Icons.Outlined.FileOpen, onClick = it)
        }
        Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WideButton("Cancel", Modifier.weight(1f), Kind.GHOST, onClick = onDismiss)
            if (torrent) {
                WideButton(
                    "Choose files", Modifier.weight(2f), icon = Icons.Filled.Download,
                    enabled = onTorrent != null, onClick = { onTorrent?.invoke(link) }
                )
            } else WideButton(
                if (scheduled) "Schedule" else "Download",
                Modifier.weight(2f),
                icon = if (scheduled) Icons.Outlined.Schedule else Icons.Filled.Download,
                enabled = info != null && name.isNotBlank(),
                onClick = { onDownload(link, Engine.sanitize(name), threads, sent, scheduled) }
            )
        }
    }
}
