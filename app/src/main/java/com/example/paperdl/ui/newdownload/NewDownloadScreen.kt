package com.example.paperdl.ui.newdownload

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.example.paperdl.data.*
import com.example.paperdl.ui.components.*
import com.example.paperdl.ui.theme.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType

private val CONNECTIONS = listOf(1, 2, 4, 8, 16)

@Composable
fun NewDownloadScreen(engine: DownloadEngine, settings: AppSettings, initialUrl: String, onClose: () -> Unit) {
    val c = Paper.colors
    BackHandler(onBack = onClose)
    val clipboard = LocalClipboardManager.current

    var url by rememberSaveable { mutableStateOf(initialUrl) }
    var name by rememberSaveable { mutableStateOf(guessFileName(initialUrl)) }
    var nameEdited by rememberSaveable { mutableStateOf(false) }
    var connections by rememberSaveable { mutableIntStateOf(settings.connections.value) }
    var wifiOnly by rememberSaveable { mutableStateOf(settings.wifiOnly.value) }
    var startNow by rememberSaveable { mutableStateOf(false) }

    val valid = url.trim().let { it.startsWith("http://") || it.startsWith("https://") }
    LaunchedEffect(url) { if (!nameEdited) name = guessFileName(url) }
    val ext = name.substringAfterLast('.', "").lowercase()
    val kind = guessKind(ext)

    fun submit(now: Boolean) {
        engine.add(url.trim(), name.ifBlank { guessFileName(url) }, connections, now, wifiOnly)
        onClose()
    }

    Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(Icons.Outlined.Close, "Close", onClose)
                Spacer(Modifier.width(12.dp))
                Text("New download", color = c.ink, fontFamily = Paper.heading, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }

            PaperCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 16.dp, end = 8.dp).height(60.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Link, contentDescription = null, tint = c.accent)
                    Spacer(Modifier.width(10.dp))
                    PaperField(url, { url = it }, "Paste a link", Modifier.weight(1f), KeyboardType.Uri)
                    Button(
                        onClick = { clipboard.getText()?.text?.let { url = it.trim() } },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                        modifier = Modifier.height(44.dp),
                    ) { Text("Paste", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                }
            }

            if (valid) {
                val col = kindColor(kind)
                val host = url.trim().substringAfter("://").substringBefore('/')
                PaperCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(width = 56.dp, height = 68.dp).clip(RoundedCornerShape(12.dp)).background(col.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) { Text(ext.uppercase().take(4).ifEmpty { "FILE" }, color = col, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold) }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(name.ifBlank { "file" }, color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InfoChip(kind.label)
                                if (host.isNotBlank()) InfoChip(host)
                            }
                        }
                    }
                }
            }

            Text("File name", color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            PaperCard(Modifier.fillMaxWidth()) {
                Box(Modifier.padding(horizontal = 16.dp).height(56.dp), contentAlignment = Alignment.CenterStart) {
                    PaperField(name, { name = it; nameEdited = true }, "holiday.mp4", Modifier.fillMaxWidth())
                }
            }

            PaperCard(Modifier.fillMaxWidth()) {
                SettingRow(Icons.Outlined.Folder, "Save to", "Downloads") {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = c.muted)
                }
            }

            PaperCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Bolt, contentDescription = null, tint = c.accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Speed boost", color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("$connections parallel connections", color = c.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.bg).padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CONNECTIONS.forEach { n ->
                            val sel = n == connections
                            Box(
                                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) c.accent else Color.Transparent).clickable { connections = n },
                                contentAlignment = Alignment.Center,
                            ) { Text("$n", color = if (sel) c.onAccent else c.muted, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            PaperCard(Modifier.fillMaxWidth()) {
                SettingRow(Icons.Outlined.Wifi, "Wi-Fi only", "Save your mobile data") { PaperSwitch(wifiOnly, "Wi-Fi only") { wifiOnly = it } }
                RowDivider()
                SettingRow(Icons.Outlined.Bolt, "Start right away", "Skip the queue") { PaperSwitch(startNow, "Start right away") { startNow = it } }
            }
            Spacer(Modifier.height(4.dp))
        }

        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PillButton("Start download", { submit(true) }, Modifier.fillMaxWidth().height(58.dp), enabled = valid)
            TextButton(onClick = { submit(false) }, enabled = valid, modifier = Modifier.fillMaxWidth()) {
                Text("Add to queue", color = c.muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PaperField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, keyboard: KeyboardType = KeyboardType.Text) {
    val c = Paper.colors
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = true,
        textStyle = TextStyle(color = c.ink, fontSize = 15.sp),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = modifier,
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, color = c.muted, fontSize = 15.sp)
                inner()
            }
        },
    )
}
