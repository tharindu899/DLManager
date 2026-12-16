package com.example.paperdl

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.paperdl.data.Notifier
import com.example.paperdl.ui.PaperApp
import com.example.paperdl.ui.theme.PaperTheme
import com.example.paperdl.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    private var shared by mutableStateOf<String?>(null)

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !Notifier.canNotify(this)) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun handle(i: Intent?) {
        if (i?.action == Intent.ACTION_SEND && i.type == "text/plain") {
            val t = i.getStringExtra(Intent.EXTRA_TEXT)
            if (!t.isNullOrBlank()) shared = Regex("https?://\\S+").find(t)?.value ?: t.trim()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = PaperDlApp.settings
        val engine = PaperDlApp.engine
        if (savedInstanceState == null) handle(intent)
        if (settings.onboarded.value) requestNotifications()
        setContent {
            val systemDark = isSystemInDarkTheme()
            val dark = when (settings.themeMode) {
                ThemeMode.System -> systemDark
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            PaperTheme(dark = dark, accent = settings.accent) {
                PaperApp(
                    settings = settings,
                    engine = engine,
                    sharedUrl = shared,
                    onSharedConsumed = { shared = null },
                    onRequestNotifications = { requestNotifications() },
                )
            }
        }
    }
}
