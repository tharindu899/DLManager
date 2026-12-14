package com.tharindu.dlmanager.ui

import androidx.compose.foundation.layout.Arrangement
import com.tharindu.dlmanager.download.Scheduler
import com.tharindu.dlmanager.data.Prefs
import androidx.compose.ui.Alignment
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tharindu.dlmanager.download.Engine
import com.tharindu.dlmanager.download.Probe
import com.tharindu.dlmanager.download.RequestHeaders
import com.tharindu.dlmanager.download.Storage
import com.tharindu.dlmanager.download.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSheet(
    initialUrl: String,
    headers: String,
    onDismiss: () -> Unit,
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
    var message by remember { mutableStateOf("") }
    val link = url.trim()
    // Browser cookies belong to the original link only.
    val sent = if (link == initialUrl) headers else ""
    val valid = link.startsWith("http://") || link.startsWith("https://")

    LaunchedEffect(link) {
        probe = null
        message = ""
        if (!valid) return@LaunchedEffect
        delay(600)
        message = "Checking link…"
        val result = withContext(Dispatchers.IO) { runCatching { Engine.probe(link, RequestHeaders.decode(sent)) } }
        result.onSuccess {
            probe = it
            if (!nameEdited) name = it.fileName
            message = ""
        }.onFailure { message = it.message ?: "Could not reach the link" }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CardColor
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("New download", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), label = { Text("Link") }, singleLine = true)
            OutlinedTextField(
                name, { name = it; nameEdited = true }, Modifier.fillMaxWidth(),
                label = { Text("File name") }, singleLine = true
            )
            val info = probe
            when {
                info != null -> {
                    val size = if (info.total > 0) formatBytes(info.total) else "Unknown size"
                    Text("$size · ${formatBytes(Storage.freeBytes(context))} free", color = Muted, fontSize = 13.sp)
                    if (info.contentType == "text/html") {
                        Text("This link is a web page, not a file.", color = Amber, fontSize = 13.sp)
                    }
                    if (!info.resumable) {
                        Text("Server has no resume support: one thread only.", color = Amber, fontSize = 13.sp)
                    }
                }
                message.isNotEmpty() -> Text(message, color = Muted, fontSize = 13.sp)
            }
            Text("Threads", color = Muted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4, 8, 16, 32).forEach { n ->
                    FilterChip(
                        selected = threads == n,
                        onClick = { threads = n },
                        label = { Text("$n") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Lime, selectedLabelColor = OnLime
                        )
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconToggleButton(
                    checked = scheduled,
                    onCheckedChange = { scheduled = it },
                    modifier = Modifier.size(52.dp)
                ) { Icon(Icons.Outlined.Schedule, "Schedule") }
                Button(
                    onClick = { onDownload(link, Engine.sanitize(name), threads, sent, scheduled) },
                    enabled = info != null && name.isNotBlank(),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text(if (scheduled) "Schedule" else "Download") }
            }
            if (scheduled) {
                Text(
                    "Runs from ${Scheduler.label(prefs.startHour)} to ${Scheduler.label(prefs.endHour)}",
                    color = Muted, fontSize = 13.sp
                )
            }
        }
    }
}
