package com.tharindu.dlmanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.update.UpdateState
import com.tharindu.dlmanager.update.Updater

/** Release notes are Markdown; show them as plain text. */
private fun plain(notes: String) = notes.lines().joinToString("\n") {
    it.replace("**", "").replace("`", "").replace(Regex("^(#+|>)\\s*"), "")
}

@Composable
fun UpdateDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val state by Updater.state.collectAsStateWithLifecycle()
    val current = state

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (current) {
                    is UpdateState.Available -> "Update v${current.release.version}"
                    is UpdateState.Downloading -> "Downloading v${current.release.version}"
                    is UpdateState.Ready -> "Ready to install"
                    else -> "Updates"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (current) {
                    is UpdateState.Available -> {
                        Text(formatBytes(current.release.size), color = Muted, fontSize = 13.sp)
                        Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                            Text(plain(current.release.notes), fontSize = 13.sp)
                        }
                    }
                    is UpdateState.Downloading -> {
                        LinearProgressIndicator(
                            progress = { current.received.toFloat() / current.release.size.coerceAtLeast(1) },
                            modifier = Modifier.fillMaxWidth(),
                            trackColor = Track
                        )
                        Text("${formatBytes(current.received)} / ${formatBytes(current.release.size)}")
                    }
                    is UpdateState.Ready -> Text("Your downloads are kept.")
                    is UpdateState.Failed -> Text(current.message, color = Danger)
                    UpdateState.UpToDate -> Text("You have the latest version.")
                    UpdateState.Idle, UpdateState.Checking -> Text("Checking…")
                }
            }
        },
        confirmButton = {
            when (current) {
                is UpdateState.Available ->
                    TextButton(onClick = { Updater.download(context, current.release) }) { Text("Update") }
                is UpdateState.Ready ->
                    TextButton(onClick = { Updater.install(context, current.file) }) { Text("Install") }
                is UpdateState.Failed -> TextButton(onClick = { Updater.check() }) { Text("Retry") }
                else -> {}
            }
        },
        dismissButton = {
            if (current is UpdateState.Downloading) {
                TextButton(onClick = { Updater.cancel() }) { Text("Cancel") }
            }
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
