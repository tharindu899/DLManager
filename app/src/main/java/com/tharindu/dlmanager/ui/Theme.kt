package com.tharindu.dlmanager.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.tharindu.dlmanager.R

/** Every colour the screens use; one set for dark and one for day. */
class Palette(
    val dark: Boolean,
    val bg: Color, val surf: Color, val surf2: Color, val line: Color,
    val text: Color, val sub: Color,
    val acc: Color, val onAcc: Color, val accSoft: Color,
    val ok: Color, val okSoft: Color,
    val warn: Color, val warnSoft: Color,
    val bad: Color, val badSoft: Color,
    val vio: Color, val vioSoft: Color,
    val track: Color, val scrim: Color
)

private val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF0C0E14), surf = Color(0xFF141823), surf2 = Color(0xFF1C2130), line = Color(0xFF252B3B),
    text = Color(0xFFEDF0F7), sub = Color(0xFF98A1B5),
    acc = Color(0xFF6E9BFF), onAcc = Color(0xFF08102A), accSoft = Color(0xFF1B2747),
    ok = Color(0xFF4FD6A5), okSoft = Color(0xFF12302A),
    warn = Color(0xFFFFB95C), warnSoft = Color(0xFF33281A),
    bad = Color(0xFFFF8589), badSoft = Color(0xFF361D23),
    vio = Color(0xFFB79BFF), vioSoft = Color(0xFF272142),
    track = Color(0xFF262C3D), scrim = Color(0xA803050A)
)

private val DayPalette = Palette(
    dark = false,
    bg = Color(0xFFF3F5F9), surf = Color(0xFFFFFFFF), surf2 = Color(0xFFEDF0F6), line = Color(0xFFE0E4EE),
    text = Color(0xFF141A2A), sub = Color(0xFF5B647A),
    acc = Color(0xFF2B5CE6), onAcc = Color(0xFFFFFFFF), accSoft = Color(0xFFE5ECFF),
    ok = Color(0xFF0E7A55), okSoft = Color(0xFFDDF3EA),
    warn = Color(0xFF96580A), warnSoft = Color(0xFFFCEED8),
    bad = Color(0xFFC2313B), badSoft = Color(0xFFFCE5E7),
    vio = Color(0xFF6B45C9), vioSoft = Color(0xFFEEE8FC),
    track = Color(0xFFE3E7F0), scrim = Color(0x6B141A2A)
)

/** Theme choice shared by every screen. */
object AppTheme {
    /** "system", "dark" or "day"; saved in Prefs. */
    var mode by mutableStateOf("system")
    var colors by mutableStateOf(DarkPalette)
}

/** The colours in use now. */
val C: Palette get() = AppTheme.colors

/** Text. */
val Sans = FontFamily(
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold)
)

/** Numbers, links and sizes. */
val Mono = FontFamily(
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold)
)

private val base = Typography()

private val type = Typography(
    titleLarge = base.titleLarge.copy(fontFamily = Sans),
    titleMedium = base.titleMedium.copy(fontFamily = Sans),
    // No fixed line height: screens set their own font sizes.
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 14.sp, fontWeight = FontWeight.Medium),
    bodyMedium = base.bodyMedium.copy(fontFamily = Sans),
    bodySmall = base.bodySmall.copy(fontFamily = Sans),
    labelLarge = base.labelLarge.copy(fontFamily = Sans),
    labelMedium = base.labelMedium.copy(fontFamily = Sans),
    labelSmall = base.labelSmall.copy(fontFamily = Sans)
)

@Composable
fun DLTheme(content: @Composable () -> Unit) {
    val dark = when (AppTheme.mode) {
        "dark" -> true
        "day" -> false
        else -> isSystemInDarkTheme()
    }
    val colors = if (dark) DarkPalette else DayPalette
    AppTheme.colors = colors

    // Status and navigation bar icons must contrast with the theme.
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = scheme.copy(
            primary = colors.acc,
            onPrimary = colors.onAcc,
            background = colors.bg,
            onBackground = colors.text,
            surface = colors.surf,
            onSurface = colors.text,
            onSurfaceVariant = colors.sub,
            outline = colors.line
        ),
        typography = type,
        content = {
            // Surface sets the default text and icon colour; without it screens draw black text.
            Surface(Modifier.fillMaxSize(), color = colors.bg, contentColor = colors.text, content = content)
        }
    )
}
