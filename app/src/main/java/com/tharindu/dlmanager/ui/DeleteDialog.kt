package com.tharindu.dlmanager.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.Status
import com.tharindu.dlmanager.download.DownloadService

@Composable
fun DeleteDialog(item: Download, onClose: () -> Unit) {
    val context = LocalContext.current
    var deleteFile by remember(item.id) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = CardColor,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        title = { Text("Delete download?") },
        text = {
            Column {
                Text(item.fileName, color = Muted)
                if (item.status == Status.DONE) {
                    Row(
                        Modifier.fillMaxWidth().clickable { deleteFile = !deleteFile },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(deleteFile, { deleteFile = it })
                        Text("Also delete the file")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                DownloadService.send(context, DownloadService.ACTION_REMOVE, item.id, deleteFile)
                onClose()
            }) { Text("Delete", color = Danger) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
