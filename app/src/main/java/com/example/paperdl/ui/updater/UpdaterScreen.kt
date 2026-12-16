package com.example.paperdl.ui.updater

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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.ui.platform.LocalContext
import com.example.paperdl.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File

private sealed interface UState {
    data object Checking : UState
    data object UpToDate : UState
    data class Available(val r: Updater.Release) : UState
    data class Downloading(val r: Updater.Release, val done: Long, val total: Long) : UState
    data class Ready(val r: Updater.Release, val file: File) : UState
    data class Failed(val msg: String) : UState
}

@Composable
fun UpdaterScreen(onClose: () -> Unit) {
    val c = Paper.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onClose)
    var state by remember { mutableStateOf<UState>(UState.Checking) }

    suspend fun check() {
        state = UState.Checking
        state = try {
            val r = Updater.latest()
            if (r != null && Updater.isNewer(r.tag)) UState.Available(r) else UState.UpToDate
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UState.Failed(e.message ?: "Could not check for updates")
        }
    }
    LaunchedEffect(Unit) { check() }

    fun download(r: Updater.Release) {
        state = UState.Downloading(r, 0, r.size)
        scope.launch {
            try {
                val f = Updater.download(ctx, r) { d, t -> state = UState.Downloading(r, d, t) }
                state = UState.Ready(r, f)
                Updater.install(ctx, f)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state = UState.Failed(e.message ?: "Download failed")
            }
        }
    }

    val s = state
    Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onClose)
                Spacer(Modifier.width(12.dp))
                Text("App update", color = c.ink, fontFamily = Paper.heading, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }

            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(84.dp).clip(RoundedCornerShape(26.dp)).background(c.accent), contentAlignment = Alignment.Center) {
                    if (s is UState.Checking) CircularProgressIndicator(color = c.onAccent, modifier = Modifier.size(36.dp))
                    else Icon(Icons.Outlined.Download, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(40.dp))
                }
                Spacer(Modifier.height(14.dp))
                val title = when (s) {
                    is UState.Checking -> "Checking for updates…"
                    is UState.UpToDate -> "You're up to date"
                    is UState.Available -> "Version ${s.r.tag.removePrefix("v")}"
                    is UState.Downloading -> "Version ${s.r.tag.removePrefix("v")}"
                    is UState.Ready -> "Version ${s.r.tag.removePrefix("v")}"
                    is UState.Failed -> "Couldn’t check"
                }
                Text(title, color = c.ink, fontFamily = Paper.heading, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                val sub = when (s) {
                    is UState.UpToDate -> "Version ${BuildConfig.VERSION_NAME} is the latest"
                    is UState.Failed -> s.msg
                    is UState.Available -> "You have ${BuildConfig.VERSION_NAME} · ${formatBytes(s.r.size)}"
                    else -> "You have ${BuildConfig.VERSION_NAME}"
                }
                Text(sub, color = c.muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }

            if (s is UState.Downloading) {
                PaperCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        val frac = if (s.total > 0) s.done.toFloat() / s.total else 0f
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Downloading update", color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("${(frac * 100).toInt()}%", color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(10.dp))
                        PaperProgressBar(frac, c.accent)
                        Text("${formatBytes(s.done)} of ${formatBytes(s.total)}", color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }

            val notes = when (s) {
                is UState.Available -> s.r.notes
                is UState.Downloading -> s.r.notes
                is UState.Ready -> s.r.notes
                else -> ""
            }
            val lines = notes.lines().map { it.trim().removePrefix("- ").removePrefix("* ").removePrefix("## ").trim() }.filter { it.isNotEmpty() }.take(8)
            if (lines.isNotEmpty()) {
                PaperCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("WHAT’S NEW", color = c.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                        lines.forEach { l ->
                            Row {
                                Box(Modifier.padding(top = 7.dp).size(8.dp).clip(CircleShape).background(c.accent))
                                Spacer(Modifier.width(10.dp))
                                Text(l, color = c.ink, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
            if (s is UState.UpToDate && !Updater.repoConfigured) {
                Text("This build has no GitHub repo configured.", color = c.muted, fontSize = 12.sp)
            }
        }

        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when (s) {
                is UState.Available -> PillButton("Update now", { download(s.r) }, Modifier.fillMaxWidth())
                is UState.Ready -> PillButton("Install", { Updater.install(ctx, s.file) }, Modifier.fillMaxWidth())
                is UState.Failed, is UState.UpToDate -> PillButton("Check again", { scope.launch { check() } }, Modifier.fillMaxWidth(), primary = false)
                else -> {}
            }
            TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Later", color = c.muted, fontWeight = FontWeight.SemiBold) }
        }
    }
}
