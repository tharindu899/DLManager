package com.example.paperdl.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily

enum class ThemeMode(val label: String) { System("System"), Light("Light"), Dark("Dark") }

val LocalPaper = staticCompositionLocalOf { paperColors(AccentColor.Green, false) }

object Paper {
    val colors: PaperColors
        @Composable @ReadOnlyComposable get() = LocalPaper.current

    /** Serif used for big headings (swap for Fraunces later). */
    val heading: FontFamily = FontFamily.Serif
}

@Composable
fun PaperTheme(dark: Boolean, accent: AccentColor, content: @Composable () -> Unit) {
    val p = paperColors(accent, dark)
    val scheme = if (dark) {
        darkColorScheme(primary = p.accent, onPrimary = p.onAccent, background = p.bg,
            surface = p.card, onSurface = p.ink, onBackground = p.ink, outline = p.border)
    } else {
        lightColorScheme(primary = p.accent, onPrimary = p.onAccent, background = p.bg,
            surface = p.card, onSurface = p.ink, onBackground = p.ink, outline = p.border)
    }
    CompositionLocalProvider(LocalPaper provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
