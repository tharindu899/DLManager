package com.tharindu.dlmanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.Status
import com.tharindu.dlmanager.download.DownloadService
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.download.formatPair

@Composable
fun DeleteDialog(item: Download, onClose: () -> Unit) {
    val context = LocalContext.current
    var deleteFile by remember(item.id) { mutableStateOf(false) }
    val done = item.status == Status.DONE
    val kind = fileKind(item.fileName)
    ConfirmSheet(
        title = "Delete download?",
        confirm = "Delete",
        kind = Kind.DANGER,
        icon = Icons.Outlined.Delete,
        onDismiss = onClose,
        onConfirm = {
            DownloadService.send(context, DownloadService.ACTION_REMOVE, item.id, deleteFile)
            onClose()
        }
    ) {
        Row(
            Modifier.fillMaxWidth().panel(C.surf2, radius = 14.dp).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Tile(kind.icon, kind.tint, kind.soft)
            Column(Modifier.weight(1f)) {
                Txt(item.fileName, weight = FontWeight.ExtraBold)
                val note = if (done) "${formatBytes(item.total)} · Done · Download/" else formatPair(item.downloaded, item.total)
                Txt(note, size = 11, color = C.sub, mono = true)
            }
        }
        if (done) {
            NoteRow(
                "Also delete the file", "Frees ${formatBytes(item.total)}",
                Modifier.toggleable(value = deleteFile, role = Role.Switch, onValueChange = { deleteFile = it })
            ) { Toggle(deleteFile) }
        }
    }
}
