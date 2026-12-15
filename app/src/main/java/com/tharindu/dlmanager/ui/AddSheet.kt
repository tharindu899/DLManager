package com.tharindu.dlmanager.ui

import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        containerColor = CardColor,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("New download", Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = Display)
                IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, "Close", tint = Muted) }
            }
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Lime.copy(alpha = 0.5f),
                unfocusedBorderColor = Hair,
                focusedContainerColor = Glass,
                unfocusedContainerColor = Glass,
                cursorColor = Lime,
                focusedLabelColor = Lime,
                unfocusedLabelColor = Muted
            )
            OutlinedTextField(
                url, { url = it }, Modifier.fillMaxWidth(),
                label = { Text("Link") }, singleLine = true,
                shape = RoundedCornerShape(18.dp), colors = fieldColors,
                leadingIcon = { Icon(Icons.Outlined.Link, null, tint = Lime) }
            )
            OutlinedTextField(
                name, { name = it; nameEdited = true }, Modifier.fillMaxWidth(),
                label = { Text("File name") }, singleLine = true,
                shape = RoundedCornerShape(18.dp), colors = fieldColors,
                leadingIcon = { Icon(Icons.Outlined.Description, null, tint = Muted) }
            )
            val info = probe
            when {
                info != null -> {
                    val size = if (info.total > 0) formatBytes(info.total) else "Unknown size"
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Lime.copy(alpha = 0.07f))
                            .border(1.dp, Lime.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(Lime.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Outlined.Check, null, tint = Lime, modifier = Modifier.size(20.dp)) }
                        Column(Modifier.padding(start = 14.dp)) {
                            Text(size, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = Display)
                            Text(
                                "${formatBytes(Storage.freeBytes(context))} free" + if (info.resumable) " · resume supported" else "",
                                color = Muted, fontSize = 12.sp
                            )
                        }
                    }
                    if (info.contentType == "text/html") {
                        Text("This link is a web page, not a file.", color = Amber, fontSize = 13.sp)
                    }
                    if (!info.resumable) {
                        Text("Server has no resume support: one thread only.", color = Amber, fontSize = 13.sp)
                    }
                }
                message.isNotEmpty() -> Text(message, color = Muted, fontSize = 13.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Threads", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text("more threads, more speed", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Row(
                Modifier.fillMaxWidth().glass(RoundedCornerShape(18.dp)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(4, 8, 16, 32).forEach { n ->
                    val selected = threads == n
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Lime else Color.Transparent)
                            .clickable { threads = n },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "$n", fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            color = if (selected) OnLime else TextMain.copy(alpha = 0.8f)
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().glass(RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(Amber.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Schedule, null, tint = Amber, modifier = Modifier.size(20.dp)) }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text("Schedule for later", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Runs ${Scheduler.label(prefs.startHour)} to ${Scheduler.label(prefs.endHour)}",
                        color = Muted, fontSize = 12.sp
                    )
                }
                Switch(
                    checked = scheduled,
                    onCheckedChange = { scheduled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnLime, checkedTrackColor = Lime,
                        uncheckedThumbColor = TextMain, uncheckedTrackColor = GlassStrong,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
            PrimaryButton(
                text = if (scheduled) "Schedule" else "Download",
                onClick = { onDownload(link, Engine.sanitize(name), threads, sent, scheduled) },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Outlined.FileDownload,
                enabled = info != null && name.isNotBlank()
            )
        }
    }
}
