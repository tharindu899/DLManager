package com.tharindu.dlmanager.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tharindu.dlmanager.data.Bookmark

/** "https://www.example.com/x/" shown as "example.com/x". */
fun shortUrl(url: String) = url.substringAfter("://").removePrefix("www.").removeSuffix("/")

/** [onAdd] saves the current page; it is null outside the browser or when already saved. */
@Composable
fun BookmarksSheet(
    items: List<Bookmark>,
    onOpen: (Bookmark) -> Unit,
    onDelete: (Bookmark) -> Unit,
    onDismiss: () -> Unit,
    onAdd: (() -> Unit)? = null
) {
    var deleting by remember { mutableStateOf<Bookmark?>(null) }

    AppSheet("Bookmarks", onDismiss, end = { Tag("${items.size} saved") }) {
        if (items.isEmpty()) Txt("Tap the star in the browser to save a page.", color = C.sub, lines = 2)
        items.forEach { bookmark ->
            Row(
                Modifier.fillMaxWidth().panel(C.surf2, radius = 14.dp)
                    .clickable { onOpen(bookmark) }
                    .padding(start = 9.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.size(34.dp).panel(C.accSoft, radius = 10.dp), contentAlignment = Alignment.Center) {
                    Txt(bookmark.title.take(1).uppercase(), size = 14, weight = FontWeight.ExtraBold, color = C.acc)
                }
                Column(Modifier.weight(1f)) {
                    Txt(bookmark.title, weight = FontWeight.ExtraBold)
                    Txt(shortUrl(bookmark.url), size = 11, color = C.sub, mono = true)
                }
                IconBtn(
                    Icons.Outlined.Delete, "Delete bookmark", { deleting = bookmark },
                    tint = C.sub, color = Color.Transparent, border = Color.Transparent
                )
            }
        }
        if (onAdd != null) {
            WideButton("Add this page", Modifier.fillMaxWidth(), Kind.GHOST, Icons.Filled.Add, onClick = onAdd)
        }
    }

    deleting?.let { bookmark ->
        ConfirmSheet(
            title = "Delete bookmark?",
            confirm = "Delete",
            kind = Kind.DANGER,
            icon = Icons.Outlined.Delete,
            onDismiss = { deleting = null },
            onConfirm = {
                onDelete(bookmark)
                deleting = null
            }
        ) { NoteRow(bookmark.title, shortUrl(bookmark.url)) }
    }
}
