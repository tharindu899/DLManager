package com.example.paperdl.ui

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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.paperdl.ui.browser.BrowserScreen
import com.example.paperdl.ui.details.DetailsScreen
import com.example.paperdl.ui.files.FilesScreen
import com.example.paperdl.ui.home.HomeScreen
import com.example.paperdl.ui.newdownload.NewDownloadScreen
import com.example.paperdl.ui.queue.QueueScreen
import com.example.paperdl.ui.settings.SettingsScreen
import com.example.paperdl.ui.updater.UpdaterScreen
import com.example.paperdl.ui.welcome.WelcomeScreen

enum class MainTab(val label: String, val icon: ImageVector) {
    Downloads("Downloads", Icons.Outlined.Download),
    Files("Files", Icons.Outlined.Folder),
    Browser("Browser", Icons.Outlined.Public),
    Settings("Settings", Icons.Outlined.Settings),
}

@Composable
fun PaperApp(
    settings: AppSettings,
    engine: DownloadEngine,
    sharedUrl: String?,
    onSharedConsumed: () -> Unit,
    onRequestNotifications: () -> Unit,
) {
    if (!settings.onboarded.value) {
        WelcomeScreen { settings.onboarded.set(true); onRequestNotifications() }
    } else {
        MainFlow(settings, engine, sharedUrl, onSharedConsumed)
    }
}

@Composable
private fun MainFlow(settings: AppSettings, engine: DownloadEngine, sharedUrl: String?, onSharedConsumed: () -> Unit) {
    val c = Paper.colors
    var tab by rememberSaveable { mutableStateOf(MainTab.Downloads) }
    var route by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(sharedUrl) { if (sharedUrl != null) route = "new" }
    BackHandler(enabled = route.isEmpty() && tab != MainTab.Downloads && tab != MainTab.Browser) { tab = MainTab.Downloads }

    when {
        route == "new" -> NewDownloadScreen(engine, settings, sharedUrl ?: "") { route = ""; onSharedConsumed() }
        route == "queue" -> QueueScreen(engine, settings) { route = "" }
        route == "updater" -> UpdaterScreen { route = "" }
        route.startsWith("details:") -> DetailsScreen(engine, route.removePrefix("details:")) { route = "" }
        else -> Scaffold(
            containerColor = c.bg,
            bottomBar = { PaperBottomBar(tab) { tab = it } },
            floatingActionButton = { if (tab == MainTab.Downloads) NewDownloadFab { route = "new" } },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    MainTab.Downloads -> HomeScreen(engine) { route = "details:$it" }
                    MainTab.Files -> FilesScreen(engine)
                    MainTab.Browser -> BrowserScreen(engine, settings)
                    MainTab.Settings -> SettingsScreen(settings, engine, { route = "queue" }, { route = "updater" })
                }
            }
        }
    }
}

@Composable
private fun PaperBottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val c = Paper.colors
    Column {
        HorizontalDivider(color = c.border)
        NavigationBar(containerColor = c.card, tonalElevation = 0.dp) {
            MainTab.entries.forEach { t ->
                NavigationBarItem(
                    selected = t == selected,
                    onClick = { onSelect(t) },
                    icon = { Icon(t.icon, contentDescription = null) },
                    label = { Text(t.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = c.accent, selectedTextColor = c.accent,
                        unselectedIconColor = c.muted, unselectedTextColor = c.muted,
                        indicatorColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}

@Composable
private fun NewDownloadFab(onClick: () -> Unit) {
    val c = Paper.colors
    ExtendedFloatingActionButton(
        onClick = onClick,
        containerColor = c.accent,
        contentColor = c.onAccent,
        shape = RoundedCornerShape(26.dp),
        icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
        text = { Text("New download", fontWeight = FontWeight.Bold) },
    )
}
