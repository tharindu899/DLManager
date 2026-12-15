package com.tharindu.dlmanager.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.tharindu.dlmanager.BuildConfig
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tharindu.dlmanager.download.formatBytes
import com.tharindu.dlmanager.update.UpdateState
import com.tharindu.dlmanager.update.Updater

/** Release notes are Markdown; show them as plain text. */
private fun plain(notes: String) = notes.lines().joinToString("\n") {
    it.replace("**", "").replace("`", "").replace(Regex("^(#+|>)\\s*"), "")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val state by Updater.state.collectAsStateWithLifecycle()
    val current = state
    val ready = current is UpdateState.Ready
    val release = when (current) {
        is UpdateState.Available -> current.release
        is UpdateState.Downloading -> current.release
        is UpdateState.Ready -> current.release
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CardColor,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(20.dp)).background(Lime.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (ready) Icons.Outlined.Check else Icons.Outlined.ArrowUpward,
                        contentDescription = null, tint = Lime, modifier = Modifier.size(28.dp)
                    )
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text(
                        when (current) {
                            is UpdateState.Available -> "Update available"
                            is UpdateState.Downloading -> "Downloading"
                            is UpdateState.Ready -> "Ready to install"
                            else -> "Updates"
                        },
                        fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = Display
                    )
                    if (release != null) {
                        Text(
                            buildAnnotatedString {
                                append("v${BuildConfig.VERSION_NAME} \u2192 ")
                                withStyle(SpanStyle(color = Lime, fontWeight = FontWeight.SemiBold)) {
                                    append("v${release.version}")
                                }
                                append(" \u00B7 ${formatBytes(release.size)}")
                            },
                            color = Muted, fontSize = 13.sp
                        )
                    }
                }
            }

            when (current) {
                is UpdateState.Available -> {
                    val lines = plain(current.release.notes).lines()
                        .map { it.trim().removePrefix("-").removePrefix("*").trim() }
                        .filter { it.isNotEmpty() }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .glass()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionLabel("What's new")
                        lines.forEach { line ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(Modifier.padding(top = 7.dp).size(8.dp).clip(CircleShape).background(Lime))
                                Text(line, Modifier.padding(start = 12.dp), fontSize = 14.sp, lineHeight = 20.sp, color = TextMain.copy(alpha = 0.92f))
                            }
                        }
                    }
                }
                is UpdateState.Downloading -> {
                    val fraction = (current.received.toFloat() / current.release.size.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Column(
                        Modifier.fillMaxWidth().glass().padding(horizontal = 16.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "${(fraction * 100).toInt()}",
                                    fontSize = 48.sp, fontWeight = FontWeight.Bold,
                                    letterSpacing = (-1.5).sp, fontFamily = Display
                                )
                                Text(
                                    "%", color = Muted, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(start = 2.dp, bottom = 9.dp)
                                )
                            }
                            Text(
                                "${formatBytes(current.received)} / ${formatBytes(current.release.size)}",
                                color = Muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 9.dp)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                            color = Lime,
                            trackColor = Track
                        )
                    }
                }
                is UpdateState.Ready -> Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(Lime.copy(alpha = 0.07f))
                        .border(1.dp, Lime.copy(alpha = 0.18f), CardShape)
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Download finished", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Tap Install to finish. Your downloads and settings are kept.", color = Muted, fontSize = 14.sp)
                }
                is UpdateState.Failed -> Text(current.message, color = Danger, fontSize = 14.sp)
                UpdateState.UpToDate -> Text("You have the latest version.", color = Muted)
                UpdateState.Idle, UpdateState.Checking -> Text("Checking\u2026", color = Muted)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when (current) {
                    is UpdateState.Available -> {
                        GhostButton("Later", onDismiss)
                        PrimaryButton("Update", { Updater.download(context, current.release) }, Modifier.weight(1f))
                    }
                    is UpdateState.Downloading -> {
                        GhostButton("Cancel", { Updater.cancel() })
                        PrimaryButton("Close", onDismiss, Modifier.weight(1f))
                    }
                    is UpdateState.Ready -> {
                        GhostButton("Close", onDismiss)
                        PrimaryButton("Install", { Updater.install(context, current.file) }, Modifier.weight(1f))
                    }
                    is UpdateState.Failed -> {
                        GhostButton("Close", onDismiss)
                        PrimaryButton("Retry", { Updater.check() }, Modifier.weight(1f))
                    }
                    else -> GhostButton("Close", onDismiss, Modifier.weight(1f))
                }
            }
        }
    }
}
