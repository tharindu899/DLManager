package com.example.paperdl.ui.files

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
import androidx.compose.ui.platform.LocalContext

@Composable
fun FilesScreen(engine: DownloadEngine) {
    val c = Paper.colors
    val ctx = LocalContext.current
    val all by engine.items.collectAsState()
    val done = remember(all) { all.filter { it.status == Status.COMPLETED }.sortedByDescending { it.completedAt } }
    var cat by remember { mutableStateOf<Kind?>(null) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<DownloadItem?>(null) }
    val selected = cat
    val shown = if (selected == null) done else done.filter { it.kind == selected }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Text("Files", color = c.ink, fontFamily = Paper.heading, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Kind.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { k ->
                            val list = done.filter { it.kind == k }
                            val sel = selected == k
                            PaperCard(Modifier.weight(1f).clickable { cat = if (sel) null else k }) {
                                Column(Modifier.padding(14.dp)) {
                                    Box(
                                        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                                            .background(if (sel) c.accent else c.accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) { Icon(kindIcon(k), contentDescription = null, tint = if (sel) c.onAccent else c.accent) }
                                    Text(k.label + "s", color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                                    Text(
                                        "${formatBytes(list.sumOf { it.total.coerceAtLeast(0) })} · ${list.size} files",
                                        color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { SectionLabel(if (selected == null) "RECENT" else selected.label.uppercase() + "S") }
        if (shown.isEmpty()) item { EmptyHint("Nothing here yet", "Finished downloads will show up here") }
        else item {
            PaperCard(Modifier.fillMaxWidth()) {
                shown.forEachIndexed { i, d ->
                    Row(
                        Modifier.fillMaxWidth().clickable { FileActions.open(ctx, engine.file(d), d.ext) }.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FileTile(d.ext.uppercase().take(4).ifEmpty { "FILE" }, kindColor(d.kind))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.name, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${formatBytes(d.total)} · ${formatClock(d.completedAt)}", color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                        }
                        Box {
                            IconButton(onClick = { menuFor = d.id }) { Icon(Icons.Outlined.MoreVert, contentDescription = "More", tint = c.muted) }
                            DropdownMenu(expanded = menuFor == d.id, onDismissRequest = { menuFor = null }) {
                                DropdownMenuItem(text = { Text("Open") }, onClick = { menuFor = null; FileActions.open(ctx, engine.file(d), d.ext) })
                                DropdownMenuItem(text = { Text("Share") }, onClick = { menuFor = null; FileActions.share(ctx, engine.file(d), d.ext) })
                                DropdownMenuItem(text = { Text("Delete") }, onClick = { menuFor = null; deleting = d })
                            }
                        }
                    }
                    if (i < shown.lastIndex) RowDivider()
                }
            }
        }
    }

    deleting?.let { d ->
        AlertDialog(
            onDismissRequest = { deleting = null }, containerColor = c.card,
            title = { Text("Delete file?", color = c.ink, fontWeight = FontWeight.Bold) },
            text = { Text("“${d.name}” will be removed from this device.", color = c.muted) },
            confirmButton = { TextButton(onClick = { engine.remove(d.id); deleting = null }) { Text("Delete", color = c.accent, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Keep", color = c.muted) } },
        )
    }
}
