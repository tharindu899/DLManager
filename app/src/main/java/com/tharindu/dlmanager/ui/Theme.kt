package com.tharindu.dlmanager.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

val Ground = Color(0xFF0F1115)
val CardColor = Color(0xFF171A21)
val Raised = Color(0xFF232936)
val Track = Color(0xFF2A303C)
val TextMain = Color(0xFFE8EAED)
val Muted = Color(0xFF9AA3AF)
val Lime = Color(0xFFB8F35A)
val OnLime = Color(0xFF10140A)
val Amber = Color(0xFFFFB454)
val Sky = Color(0xFF6AB7FF)
val Danger = Color(0xFFFF8A8A)

@Composable
fun DLTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Lime,
            onPrimary = OnLime,
            background = Ground,
            onBackground = TextMain,
            surface = CardColor,
            onSurface = TextMain,
            onSurfaceVariant = Muted
        ),
        content = {
            // Surface sets the default text and icon colour; without it screens draw black text.
            Surface(Modifier.fillMaxSize(), color = Ground, contentColor = TextMain, content = content)
        }
    )
}
