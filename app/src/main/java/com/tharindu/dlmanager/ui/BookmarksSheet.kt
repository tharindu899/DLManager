package com.tharindu.dlmanager.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tharindu.dlmanager.data.Bookmark

@Composable
fun BookmarksSheet(
    items: List<Bookmark>,
    onOpen: (Bookmark) -> Unit,
    onDelete: (Bookmark) -> Unit,
    onDismiss: () -> Unit
) {
    var deleting by remember { mutableStateOf<Bookmark?>(null) }

    AppSheet(onDismiss) {
        SheetTitle("Bookmarks")
        if (items.isEmpty()) Text("Tap the star to save a page.", color = Muted, fontSize = 13.sp)
        items.forEach { bookmark ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .card(20.dp, FieldColor)
                    .clickable { onOpen(bookmark) }
                    .heightIn(min = 60.dp)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconTile(Icons.Filled.Star, Amber)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(bookmark.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                    Text(bookmark.url, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Muted, fontSize = 12.sp)
                }
                IconButton(onClick = { deleting = bookmark }) { Icon(Icons.Outlined.Delete, "Delete bookmark", tint = Muted) }
            }
        }
    }

    deleting?.let { bookmark ->
        ConfirmSheet(
            title = "Delete bookmark?",
            confirm = "Delete",
            destructive = true,
            onDismiss = { deleting = null },
            onConfirm = {
                onDelete(bookmark)
                deleting = null
            }
        ) { Text(bookmark.title, color = Muted) }
    }
}
