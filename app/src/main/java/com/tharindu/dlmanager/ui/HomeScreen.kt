package com.tharindu.dlmanager.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tharindu.dlmanager.data.DownloadItem
import com.tharindu.dlmanager.data.FileType
import com.tharindu.dlmanager.data.Status
import com.tharindu.dlmanager.data.sampleDownloads

private enum class Filter(val label: String, val status: Status?) {
    ALL("All", null), ACTIVE("Active", Status.ACTIVE), DONE("Done", Status.DONE)
}

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val items = remember { mutableStateListOf<DownloadItem>().apply { addAll(sampleDownloads) } }
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    val soon = { Toast.makeText(context, "Coming in a later part", Toast.LENGTH_SHORT).show() }
    val visible = items.filter { filter.status == null || it.status == filter.status }

    Scaffold(
        containerColor = Ground,
        floatingActionButton = {
            FloatingActionButton(onClick = soon, containerColor = Lime, contentColor = OnLime) {
                Icon(Icons.Filled.Add, contentDescription = "Add download")
            }
        }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Downloads", Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = soon) { Icon(Icons.Outlined.Language, "Browser") }
                IconButton(onClick = soon) { Icon(Icons.Outlined.Tune, "Settings") }
            }
            Row(
                Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Filter.entries.forEach { f ->
                    val count = items.count { f.status == null || it.status == f.status }
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text("${f.label} $count") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Lime,
                            selectedLabelColor = OnLime
                        )
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visible, key = { it.id }) { item ->
                    DownloadRow(item) {
                        if (item.status == Status.DONE) {
                            soon()
                        } else {
                            val i = items.indexOfFirst { it.id == item.id }
                            val next = if (item.status == Status.ACTIVE) Status.PAUSED else Status.ACTIVE
                            items[i] = item.copy(status = next)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(item: DownloadItem, onAction: () -> Unit) {
    val (icon, tint) = when (item.type) {
        FileType.VIDEO -> Icons.Outlined.Movie to Sky
        FileType.AUDIO -> Icons.Outlined.MusicNote to Amber
        FileType.APP -> Icons.Outlined.Android to Lime
        FileType.DOC -> Icons.Outlined.Description to TextMain
        FileType.OTHER -> Icons.Outlined.Inventory2 to Lime
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardColor)
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Raised),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = tint) }

        Column(
            Modifier.weight(1f).padding(start = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (item.status != Status.DONE) {
                LinearProgressIndicator(
                    progress = { item.progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (item.status == Status.PAUSED) Amber else Lime,
                    trackColor = Track
                )
            }
            Text(
                if (item.status == Status.PAUSED) "Paused · ${item.info}" else item.info,
                fontSize = 12.sp,
                color = if (item.status == Status.PAUSED) Amber else Muted
            )
        }

        IconButton(onClick = onAction) {
            when (item.status) {
                Status.ACTIVE -> Icon(Icons.Filled.Pause, "Pause")
                Status.PAUSED -> Icon(Icons.Filled.PlayArrow, "Resume", tint = Amber)
                Status.DONE -> Icon(Icons.AutoMirrored.Filled.OpenInNew, "Open file")
            }
        }
    }
}
