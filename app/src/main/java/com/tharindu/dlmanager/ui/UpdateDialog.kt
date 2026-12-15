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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tharindu.dlmanager.BuildConfig
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.download.formatPair
import com.tharindu.dlmanager.download.formatTime
import com.tharindu.dlmanager.update.Release
import com.tharindu.dlmanager.update.UpdateState
import com.tharindu.dlmanager.update.Updater

private class NoteLine(val text: String, val bullet: Boolean)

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
    val title = when (current) {
        is UpdateState.Available -> "Update available"
        is UpdateState.Downloading -> "Downloading update"
        is UpdateState.Ready -> "Ready to install"
        is UpdateState.Failed -> "Update failed"
        UpdateState.UpToDate -> "You're up to date"
        else -> "Checking for updates"
    }

    AppSheet(title, onDismiss) {
        when (current) {
            is UpdateState.Available -> {
                Versions(current.release)
                val lines = noteLines(current.release.notes)
                if (lines.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().panel(C.surf2, radius = 14.dp).padding(12.dp)) {
                        Caption("What's new", Modifier.padding(bottom = 4.dp))
                        Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                            lines.forEach { line ->
                                if (line.bullet) {
                                    Row(Modifier.padding(top = 5.dp)) {
                                        Box(Modifier.padding(top = 6.dp).size(6.dp).clip(CircleShape).background(C.acc))
                                        Txt(line.text, Modifier.padding(start = 8.dp), size = 12, lines = 6)
                                    }
                                } else {
                                    Txt(line.text, Modifier.padding(top = 8.dp), size = 12, weight = FontWeight.ExtraBold, color = C.sub, lines = 4)
                                }
                            }
                        }
                    }
                }
                Buttons {
                    WideButton("Later", Modifier.weight(1f), Kind.GHOST, onClick = onDismiss)
                    WideButton("Update now", Modifier.weight(2f), icon = Icons.Filled.Publish) {
                        Updater.download(context, current.release)
                    }
                }
            }

            is UpdateState.Downloading -> {
                Versions(current.release)
                val size = current.release.size.coerceAtLeast(1)
                Column(
                    Modifier.fillMaxWidth().panel(C.surf2, radius = 14.dp).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Txt(formatPair(current.received, current.release.size), size = 12, mono = true, weight = FontWeight.Bold)
                        Txt("${current.received * 100 / size}%", size = 12, color = C.acc, mono = true, weight = FontWeight.Bold)
                    }
                    SegBar(listOf(current.received.toFloat() / size), C.acc, 8.dp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Txt(if (current.speed > 0) "${formatBytes(current.speed)}/s" else "", size = 11, color = C.sub, mono = true)
                        val left = if (current.speed > 0) {
                            "${formatTime((current.release.size - current.received) / current.speed)} left"
                        } else ""
                        Txt(left, size = 11, color = C.sub, mono = true)
                    }
                }
                Buttons {
                    WideButton("Cancel", Modifier.weight(1f), Kind.DANGER) { Updater.cancel(); onDismiss() }
                    WideButton("Hide", Modifier.weight(2f), Kind.GHOST, onClick = onDismiss)
                }
            }

            is UpdateState.Ready -> {
                Notice(
                    Icons.Filled.Check, "v${current.release.version} downloaded", C.ok, C.okSoft,
                    "Your downloads and settings are kept."
                )
                Buttons {
                    WideButton("Later", Modifier.weight(1f), Kind.GHOST, onClick = onDismiss)
                    WideButton("Install", Modifier.weight(2f), icon = Icons.Filled.Publish) {
                        Updater.install(context, current.file)
                    }
                }
            }

            is UpdateState.Failed -> {
                Notice(Icons.Outlined.ErrorOutline, current.message, C.bad, C.badSoft, "Check your connection and try again.")
                Buttons {
                    WideButton("Close", Modifier.weight(1f), Kind.GHOST, onClick = onDismiss)
                    WideButton("Retry", Modifier.weight(2f), icon = Icons.Filled.Refresh) { Updater.check() }
                }
            }

            UpdateState.UpToDate -> {
                Notice(Icons.Filled.Check, "v${BuildConfig.VERSION_NAME} is the latest version.", C.ok, C.okSoft)
                Buttons { WideButton("Close", Modifier.weight(1f), Kind.GHOST, onClick = onDismiss) }
            }

            else -> {
                Notice(Icons.Outlined.HourglassEmpty, "Checking…", C.acc, C.accSoft)
                Buttons { WideButton("Close", Modifier.weight(1f), Kind.GHOST, onClick = onDismiss) }
            }
        }
    }
}

@Composable
private fun Versions(release: Release) {
    Cells(
        listOf(
            Triple("Installed", "v${BuildConfig.VERSION_NAME}", C.text),
            Triple("New", "v${release.version}", C.acc),
            Triple("Size", formatBytes(release.size), C.text)
        )
    )
}

@Composable
private fun Buttons(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}
