package com.tharindu.dlmanager.webapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.tharindu.dlmanager.download.addDownload
import com.tharindu.dlmanager.ui.AddSheet
import com.tharindu.dlmanager.ui.BrowserScreen
import com.tharindu.dlmanager.ui.DLTheme
import kotlinx.coroutines.launch

/** A pinned website: full screen, no address bar, downloads still go to DL Manager. */
class WebAppActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val start = intent?.dataString
        if (start == null || !(start.startsWith("https://") || start.startsWith("http://"))) {
            finish()
            return
        }
        setContent {
            DLTheme {
                val scope = rememberCoroutineScope()
                var addUrl by rememberSaveable { mutableStateOf<String?>(null) }
                var addHeaders by rememberSaveable { mutableStateOf("") }

                BrowserScreen(startUrl = start, standalone = true, onClose = { finish() }) { url, headers ->
                    addHeaders = headers
                    addUrl = url
                }
                addUrl?.let { url ->
                    AddSheet(url, addHeaders, onDismiss = { addUrl = null }) { link, name, threads, sent, scheduled ->
                        addUrl = null
                        scope.launch { addDownload(applicationContext, link, name, threads, sent, scheduled) }
                    }
                }
            }
        }
    }
}
