package com.tharindu.dlmanager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tharindu.dlmanager.BuildConfig
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.update.Release
import com.tharindu.dlmanager.update.UpdateState
import com.tharindu.dlmanager.update.Updater

private data class NoteLine(val text: String, val bullet: Boolean)

/** Release notes are Markdown: keep headings and bullets, drop the install instructions. */
private fun noteLines(notes: String): List<NoteLine> =
    notes.lines()
        .map { it.trim() }
        .takeWhile { !(it.startsWith("#") && it.contains("install", ignoreCase = true)) }
        .filter { it.isNotEmpty() && !it.startsWith(">") }
        // The sheet already says "What's new".
        .filterNot { it.startsWith("#") && it.contains("what's new", ignoreCase = true) }
        .map {
            val bullet = it.startsWith("- ") || it.startsWith("* ")
            val text = if (bullet) it.drop(2) else it.trimStart('#', ' ')
            NoteLine(text.replace("**", "").replace("`", ""), bullet)
        }

/** The in-app updater, shown as a bottom sheet. */
@Composable
fun UpdateDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val state by Updater.state.collectAsStateWithLifecycle()
    val current = state
    val release: Release? = when (current) {
        is UpdateState.Available -> current.release
        is UpdateState.Downloading -> current.release
        is UpdateState.Ready -> current.release
        else -> null
    }

    AppSheet(onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Filled.Publish, if (current is UpdateState.Failed) Danger else Lime, size = 56.dp)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                SheetTitle(
                    when (current) {
                        is UpdateState.Available -> "Update available"
                        is UpdateState.Downloading -> "Downloading"
                        is UpdateState.Ready -> "Ready to install"
                        is UpdateState.Failed -> "Update failed"
                        UpdateState.UpToDate -> "You're up to date"
                        else -> "Checking…"
                    }
                )
                Text(
                    buildAnnotatedString {
                        append("v${BuildConfig.VERSION_NAME}")
                        if (release != null) {
                            append(" → ")
                            withStyle(SpanStyle(color = Lime, fontWeight = FontWeight.Bold)) { append("v${release.version}") }
                            append(" · ${formatBytes(release.size)}")
                        }
                    },
                    color = Muted, fontSize = 13.sp
                )
            }
        }

        when (current) {
            is UpdateState.Available -> {
                val lines = noteLines(current.release.notes)
                if (lines.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().card(24.dp, FieldColor).padding(16.dp)) {
                        SectionLabel("What's new", Modifier.padding(bottom = 4.dp))
                        Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                            lines.forEach { line ->
                                if (line.bullet) {
                                    Row(Modifier.padding(top = 10.dp)) {
                                        Box(Modifier.padding(top = 6.dp).size(7.dp).clip(CircleShape).background(Lime))
                                        Text(line.text, Modifier.padding(start = 12.dp), fontSize = 14.sp)
                                    }
                                } else {
                                    Text(line.text, Modifier.padding(top = 12.dp), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
            is UpdateState.Downloading -> {
                Column(Modifier.fillMaxWidth().card(24.dp, FieldColor).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinearProgressIndicator(
                        progress = { current.received.toFloat() / current.release.size.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth(),
                        color = Lime,
                        trackColor = Track
                    )
                    Text("${formatBytes(current.received)} of ${formatBytes(current.release.size)}", color = Muted, fontSize = 13.sp)
                }
            }
            is UpdateState.Ready -> Text("Your downloads and settings are kept.", color = Muted)
            is UpdateState.Failed -> Text(current.message, color = Danger)
            UpdateState.UpToDate -> Text("You have the latest version.", color = Muted)
            UpdateState.Idle, UpdateState.Checking -> LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(), color = Lime, trackColor = Track
            )
        }

        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            when (current) {
                is UpdateState.Available -> {
                    GhostButton("Later", Modifier.weight(1f), onClick = onDismiss)
                    LimeButton("Update", Modifier.weight(2.1f)) { Updater.download(context, current.release) }
                }
                is UpdateState.Downloading -> {
                    GhostButton("Cancel", Modifier.weight(1f), color = Danger) { Updater.cancel(); onDismiss() }
                    GhostButton("Hide", Modifier.weight(2.1f), onClick = onDismiss)
                }
                is UpdateState.Ready -> {
                    GhostButton("Later", Modifier.weight(1f), onClick = onDismiss)
                    LimeButton("Install", Modifier.weight(2.1f)) { Updater.install(context, current.file) }
                }
                is UpdateState.Failed -> {
                    GhostButton("Close", Modifier.weight(1f), onClick = onDismiss)
                    LimeButton("Retry", Modifier.weight(2.1f)) { Updater.check() }
                }
                else -> GhostButton("Close", Modifier.weight(1f), onClick = onDismiss)
            }
        }
    }
}
