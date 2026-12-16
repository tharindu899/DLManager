package com.tharindu.dlmanager

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tharindu.dlmanager.ui.DLTheme
import com.tharindu.dlmanager.ui.HomeScreen

class MainActivity : ComponentActivity() {
    private var sharedUrl by mutableStateOf<String?>(null)
    private var sharedTorrent by mutableStateOf<ByteArray?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (savedInstanceState == null) readShare(intent)
        setContent {
            DLTheme {
                HomeScreen(sharedUrl, { sharedUrl = null }, sharedTorrent, { sharedTorrent = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readShare(intent)
    }

    private fun readShare(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val data = intent.data ?: return
            if (data.scheme.equals("magnet", ignoreCase = true)) {
                sharedUrl = data.toString()
            } else {
                // A .torrent file opened from a file manager or browser.
                sharedTorrent = runCatching {
                    contentResolver.openInputStream(data)?.use { it.readBytes() }
                }.getOrNull()?.takeIf { it.isNotEmpty() && it.size <= 8 * 1024 * 1024 }
            }
            return
        }
        if (intent?.action != Intent.ACTION_SEND) return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        sharedUrl = Regex("(https?://|magnet:\\?)\\S+", RegexOption.IGNORE_CASE).find(text)?.value
    }
}
