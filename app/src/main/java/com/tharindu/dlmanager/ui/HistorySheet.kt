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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Search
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
import com.tharindu.dlmanager.data.HistoryEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun dayOf(time: Long): Long = Calendar.getInstance().run {
    timeInMillis = time
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    timeInMillis
}

private fun dayLabel(day: Long, today: Long): String = when (day) {
    today -> "Today"
    dayOf(today - 1) -> "Yesterday"
    else -> SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(day))
}

/** Every page visited, grouped by day, with search. Tap opens it in the current tab. */
@Composable
fun HistorySheet(
    items: List<HistoryEntry>,
    onOpen: (HistoryEntry) -> Unit,
    onDelete: (HistoryEntry) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var clearing by remember { mutableStateOf(false) }
    val shown = remember(items, query) {
        val q = query.trim()
        if (q.isEmpty()) items
        else items.filter { it.title.contains(q, ignoreCase = true) || it.url.contains(q, ignoreCase = true) }
    }
    val today = remember { dayOf(System.currentTimeMillis()) }
    val clock = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    AppSheet(
        "History", onDismiss,
        end = {
            if (items.isNotEmpty()) {
                IconBtn(
                    Icons.Outlined.DeleteSweep, "Clear history", { clearing = true },
                    tint = C.sub, color = Color.Transparent, border = Color.Transparent
                )
            }
        }
    ) {
        if (items.isEmpty()) {
            Txt("Pages you open in the browser will show up here.", color = C.sub, lines = 2)
        } else {
            Field("Search history", query, { query = it }, Icons.Outlined.Search) {
                if (query.isNotEmpty()) {
                    IconBtn(
                        Icons.Outlined.Close, "Clear search", { query = "" },
                        tint = C.sub, color = Color.Transparent, border = Color.Transparent,
                        size = 34.dp, iconSize = 16.dp
                    )
                }
            }
            if (shown.isEmpty()) Txt("Nothing matches.", color = C.sub)
        }
        shown.groupBy { dayOf(it.time) }.forEach { (day, entries) ->
            Caption(dayLabel(day, today), Modifier.padding(top = 4.dp))
            entries.forEach { entry ->
                Row(
                    Modifier.fillMaxWidth().panel(C.surf2, radius = 14.dp)
                        .clickable { onOpen(entry) }
                        .padding(start = 9.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(Modifier.size(34.dp).panel(C.accSoft, radius = 10.dp), contentAlignment = Alignment.Center) {
                        Txt(entry.title.take(1).uppercase(), size = 14, weight = FontWeight.ExtraBold, color = C.acc)
                    }
                    Column(Modifier.weight(1f)) {
                        Txt(entry.title, weight = FontWeight.ExtraBold)
                        Txt(
                            shortUrl(entry.url) + " · " + clock.format(Date(entry.time)),
                            size = 11, color = C.sub, mono = true
                        )
                    }
                    IconBtn(
                        Icons.Outlined.Delete, "Remove from history", { onDelete(entry) },
                        tint = C.sub, color = Color.Transparent, border = Color.Transparent
                    )
                }
            }
        }
    }

    if (clearing) {
        ConfirmSheet(
            title = "Clear all history?",
            confirm = "Clear",
            kind = Kind.DANGER,
            icon = Icons.Outlined.DeleteSweep,
            onDismiss = { clearing = false },
            onConfirm = { onClear(); clearing = false }
        ) { NoteRow("${items.size} pages", "Bookmarks and open tabs stay.") }
    }
}
