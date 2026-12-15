package com.tharindu.dlmanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pick out the links in pasted text: one per line, or separated by spaces. */
fun parseLinks(text: String): List<String> =
    text.split(Regex("\\s+")).map { it.trim() }
        .filter { it.startsWith("http://") || it.startsWith("https://") }
        .distinct()

/** Adds many links at once. [onAdd] receives the links. */
@Composable
fun BatchSheet(onDismiss: () -> Unit, onAdd: (List<String>) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val links = remember(text) { parseLinks(text) }
    AppSheet("Add many links", onDismiss, end = { Tag(if (links.size == 1) "1 link" else "${links.size} links") }) {
        Txt("Paste one link per line. Each file uses your default threads.", size = 12, color = C.sub, lines = 2)
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = C.text, fontSize = 12.sp, fontFamily = Mono, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(C.acc),
            decorationBox = { input ->
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxWidth().heightIn(min = 140.dp).panel(C.surf2, C.line, 12.dp).padding(12.dp)
                ) {
                    if (text.isEmpty()) Txt("https://…", color = C.sub, mono = true)
                    input()
                }
            }
        )
        Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WideButton("Cancel", Modifier.weight(1f), Kind.GHOST, onClick = onDismiss)
            WideButton(
                if (links.isEmpty()) "Add" else "Add ${links.size}",
                Modifier.weight(2f),
                icon = Icons.Filled.Download,
                enabled = links.isNotEmpty(),
                onClick = { onAdd(links) }
            )
        }
    }
}
