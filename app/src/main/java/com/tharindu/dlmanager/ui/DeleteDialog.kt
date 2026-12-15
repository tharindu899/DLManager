package com.tharindu.dlmanager.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.Status
import com.tharindu.dlmanager.download.DownloadService

@Composable
fun DeleteDialog(item: Download, onClose: () -> Unit) {
    val context = LocalContext.current
    var deleteFile by remember(item.id) { mutableStateOf(false) }
    ConfirmSheet(
        title = "Delete download?",
        confirm = "Delete",
        destructive = true,
        onDismiss = onClose,
        onConfirm = {
            DownloadService.send(context, DownloadService.ACTION_REMOVE, item.id, deleteFile)
            onClose()
        }
    ) {
        Text(item.fileName, color = Muted)
        if (item.status == Status.DONE) {
            Row(
                Modifier.fillMaxWidth().card(20.dp, FieldColor)
                    .toggleable(value = deleteFile, role = Role.Switch, onValueChange = { deleteFile = it })
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Also delete the file", Modifier.weight(1f))
                LimeSwitch(deleteFile)
            }
        }
    }
}
