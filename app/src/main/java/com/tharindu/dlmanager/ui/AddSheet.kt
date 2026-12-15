package com.tharindu.dlmanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.download.Engine
import com.tharindu.dlmanager.download.Probe
import com.tharindu.dlmanager.download.RequestHeaders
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
    val link = url.trim()
    // Browser cookies belong to the original link only.
    val sent = if (link == initialUrl) headers else ""
    val valid = link.startsWith("http://") || link.startsWith("https://")

    LaunchedEffect(link) {
        probe = null
        message = ""
        checking = false
        if (!valid) return@LaunchedEffect
        delay(600)
        checking = true
        val result = withContext(Dispatchers.IO) { runCatching { Engine.probe(link, RequestHeaders.decode(sent)) } }
        checking = false
        result.onSuccess {
            probe = it
            if (!nameEdited) name = it.fileName
        }.onFailure { message = it.message ?: "Could not reach the link" }
    }

    AppSheet(onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { SheetTitle("New download") }
            IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close", tint = Muted) }
        }
        Field("Link", url, { url = it }, Icons.Outlined.Link, iconTint = Lime, border = Lime.copy(alpha = 0.4f))
        Field(
            "File name", name, { name = it; nameEdited = true },
            Icons.AutoMirrored.Outlined.InsertDriveFile, iconTint = Muted, border = Line
        )

        val info = probe
        when {
            info != null -> {
                val size = if (info.total > 0) formatBytes(info.total) else "Unknown size"
                val web = info.contentType == "text/html"
                val free = "${formatBytes(Storage.freeBytes(context))} free"
                val note = when {
                    web -> "This link is a web page, not a file."
                    !info.resumable -> "$free · no resume support, one thread only"
                    else -> "$free · resume supported"
                }
                LinkStatus(if (web || !info.resumable) Amber else Lime, size, note) {
                    Icon(if (web) Icons.Outlined.ErrorOutline else Icons.Filled.Check, null, tint = if (web || !info.resumable) Amber else Lime)
                }
            }
            checking -> LinkStatus(Lime, "Checking link…", "Reading size and resume support") {
                CircularProgressIndicator(Modifier.size(20.dp), color = Lime, strokeWidth = 2.dp)
            }
            message.isNotEmpty() -> LinkStatus(Danger, "Link not working", message) {
                Icon(Icons.Outlined.ErrorOutline, null, tint = Danger)
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Threads", color = Muted, fontSize = 12.sp)
            Text("more threads, more speed", color = Muted, fontSize = 12.sp)
        }
        Segmented(listOf(4, 8, 16, 32), threads, { threads = it }, color = FieldColor) { n, content ->
            Text("$n", color = content, fontFamily = Grotesk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        Row(
            Modifier.fillMaxWidth().card(20.dp, FieldColor)
                .toggleable(value = scheduled, role = Role.Switch, onValueChange = { scheduled = it })
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(Icons.Outlined.Schedule, Amber)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text("Schedule for later", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Runs ${Scheduler.label(prefs.startHour)} to ${Scheduler.label(prefs.endHour)}",
                    color = Muted, fontSize = 12.sp
                )
            }
            LimeSwitch(scheduled)
        }

        LimeButton(
            if (scheduled) "Schedule" else "Download",
            Modifier.fillMaxWidth().padding(top = 8.dp),
            icon = if (scheduled) Icons.Outlined.Schedule else Icons.Filled.Download,
            enabled = info != null && name.isNotBlank(),
            onClick = { onDownload(link, Engine.sanitize(name), threads, sent, scheduled) }
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    icon: ImageVector,
    iconTint: Color,
    border: Color
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(color = TextMain, fontSize = 14.sp),
        cursorBrush = SolidColor(Lime),
        decorationBox = { input ->
            Row(
                Modifier.fillMaxWidth().card(20.dp, FieldColor, border).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, Modifier.size(20.dp), tint = iconTint)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(label, color = Muted, fontSize = 11.sp)
                    input()
                }
            }
        }
    )
}

/** Result of checking the link, tinted by [color]. */
@Composable
private fun LinkStatus(color: Color, title: String, note: String, icon: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().card(20.dp, color.copy(alpha = 0.07f), color.copy(alpha = 0.2f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.size(40.dp).card(14.dp, color.copy(alpha = 0.14f), Color.Transparent),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) { icon() }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(title, fontFamily = Grotesk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(note, color = Muted, fontSize = 12.sp)
        }
    }
}
