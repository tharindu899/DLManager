package com.tharindu.dlmanager.ui

import androidx.compose.ui.graphics.Brush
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

/** Every colour the screens use: Dark, Day, Midnight and Candy share this shape. */
class Palette(
    val name: String, val dark: Boolean,
    val bg: Color, val surf: Color, val surf2: Color, val line: Color,
    val text: Color, val sub: Color,
    /** Main accent: buttons, add button, highlights. Amber in Dark and Day, blue in Midnight. */
    val acc: Color, val onAcc: Color, val accSoft: Color,
    val blue: Color, val blueSoft: Color,
    val ok: Color, val okSoft: Color,
    val warn: Color, val warnSoft: Color,
    val orange: Color, val orangeSoft: Color,
    val bad: Color, val badSoft: Color,
    val vio: Color, val vioSoft: Color,
    val cyan: Color, val cyanSoft: Color,
    val pink: Color, val pinkSoft: Color,
    val track: Color, val scrim: Color,
    /** The three colours of the gradient behind the Downloads header, and the text drawn on it. */
    val heroA: Color, val heroB: Color, val heroC: Color, val onHero: Color
)

/** Charcoal and amber. */
private val DarkPalette = Palette(
    name = "dark", dark = true,
    bg = Color(0xFF0E0E10), surf = Color(0xFF17171A), surf2 = Color(0xFF1F1F23), line = Color(0xFF26262B),
    text = Color(0xFFF3F3F6), sub = Color(0xFF9A9AA5),
    acc = Color(0xFFFFB75A), onAcc = Color(0xFF2B1A00), accSoft = Color(0xFF3A2C18),
    blue = Color(0xFF6E9BFF), blueSoft = Color(0xFF1D2640),
    ok = Color(0xFF4FD6A5), okSoft = Color(0xFF15312A),
    warn = Color(0xFFFFB75A), warnSoft = Color(0xFF3A2C18),
    orange = Color(0xFFFF9A62), orangeSoft = Color(0xFF3A271D),
    bad = Color(0xFFFF8589), badSoft = Color(0xFF3A1F25),
    vio = Color(0xFFB79BFF), vioSoft = Color(0xFF2A2345),
    cyan = Color(0xFF4FD0E8), cyanSoft = Color(0xFF15303A),
    pink = Color(0xFFFF86C8), pinkSoft = Color(0xFF3A1F32),
    track = Color(0xFF2A2A30), scrim = Color(0xA8000000),
    heroA = Color(0xFF2B2140), heroB = Color(0xFF4A2A52), heroC = Color(0xFF5A3128), onHero = Color(0xFFF3F3F6)
)

/** Warm paper, white tiles, deeper icon colours. */
private val DayPalette = Palette(
    name = "day", dark = false,
    bg = Color(0xFFF5F2EC), surf = Color(0xFFFFFFFF), surf2 = Color(0xFFF0ECE4), line = Color(0xFFE6E1D8),
    text = Color(0xFF1B1A17), sub = Color(0xFF6F6A60),
    acc = Color(0xFFF2A13A), onAcc = Color(0xFF2A1700), accSoft = Color(0xFFFBEBD2),
    blue = Color(0xFF2B5CE6), blueSoft = Color(0xFFE0E8FD),
    ok = Color(0xFF0E7A55), okSoft = Color(0xFFD9F0E6),
    warn = Color(0xFF96580A), warnSoft = Color(0xFFF2E6D3),
    orange = Color(0xFFB4450E), orangeSoft = Color(0xFFF9E4DA),
    bad = Color(0xFFC2313B), badSoft = Color(0xFFFBE3E5),
    vio = Color(0xFF6B45C9), vioSoft = Color(0xFFEAE3FA),
    cyan = Color(0xFF0B7A94), cyanSoft = Color(0xFFD8EEF2),
    pink = Color(0xFFB5307E), pinkSoft = Color(0xFFF7E0EC),
    track = Color(0xFFE8E3DA), scrim = Color(0x6B1B1A17),
    heroA = Color(0xFFD9822B), heroB = Color(0xFFE0654A), heroC = Color(0xFFC9407F), onHero = Color(0xFFFFFFFF)
)

/** Deep navy with the app's own blue as the main accent. */
private val MidnightPalette = Palette(
    name = "midnight", dark = true,
    bg = Color(0xFF060A16), surf = Color(0xFF0F1629), surf2 = Color(0xFF151E37), line = Color(0xFF1D2745),
    text = Color(0xFFEEF2FF), sub = Color(0xFF8E9AB8),
    acc = Color(0xFF6B9BFF), onAcc = Color(0xFF081230), accSoft = Color(0xFF1B2850),
    blue = Color(0xFF6B9BFF), blueSoft = Color(0xFF1B2850),
    ok = Color(0xFF4FD6A5), okSoft = Color(0xFF0F2E2E),
    warn = Color(0xFFFFB75A), warnSoft = Color(0xFF2E2718),
    orange = Color(0xFFFF9A62), orangeSoft = Color(0xFF302520),
    bad = Color(0xFFFF8589), badSoft = Color(0xFF32192A),
    vio = Color(0xFFB79BFF), vioSoft = Color(0xFF251F47),
    cyan = Color(0xFF4FD0E8), cyanSoft = Color(0xFF0F2D3C),
    pink = Color(0xFFFF86C8), pinkSoft = Color(0xFF35193A),
    track = Color(0xFF1A2340), scrim = Color(0xB0020409),
    heroA = Color(0xFF1B3A8A), heroB = Color(0xFF2B2F8F), heroC = Color(0xFF14234F), onHero = Color(0xFFEEF2FF)
)

/** Light and colourful: violet to coral gradient header, white cards on a lavender page. */
private val CandyPalette = Palette(
    name = "candy", dark = false,
    bg = Color(0xFFF4F1FF), surf = Color(0xFFFFFFFF), surf2 = Color(0xFFF0ECFF), line = Color(0xFFEAE5FF),
    text = Color(0xFF1D1740), sub = Color(0xFF5D5885),
    acc = Color(0xFF5B36F2), onAcc = Color(0xFFFFFFFF), accSoft = Color(0xFFE6DEFD),
    blue = Color(0xFF3D6BFF), blueSoft = Color(0xFFE4EDFF),
    ok = Color(0xFF0E9F5A), okSoft = Color(0xFFDFF6EA),
    warn = Color(0xFFC25E00), warnSoft = Color(0xFFFFEFD6),
    orange = Color(0xFFD8620B), orangeSoft = Color(0xFFFFEBD9),
    bad = Color(0xFFD92D4D), badSoft = Color(0xFFFFE4EA),
    vio = Color(0xFF7A3DEB), vioSoft = Color(0xFFEEE5FF),
    cyan = Color(0xFF0A8FB5), cyanSoft = Color(0xFFDDF4FA),
    pink = Color(0xFFE63E92), pinkSoft = Color(0xFFFFE4F1),
    track = Color(0xFFECE8FF), scrim = Color(0x6B1D1740),
    heroA = Color(0xFF5B36F2), heroB = Color(0xFFB13CF0), heroC = Color(0xFFFF6A5C), onHero = Color(0xFFFFFFFF)
)

/** Theme choice shared by every screen. */
object AppTheme {
    /** "dark", "day", "midnight" or "candy"; an older "system" choice follows the phone. Saved in Prefs. */
    var mode by mutableStateOf("dark")
    var colors by mutableStateOf(DarkPalette)
}

/** The colours in use now. */
val C: Palette get() = AppTheme.colors

/** The gradient behind the Downloads header. */
val Palette.heroBrush: Brush get() = Brush.linearGradient(listOf(heroA, heroB, heroC))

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
    val system = isSystemInDarkTheme()
    val colors = when (AppTheme.mode) {
        "dark" -> DarkPalette
        "day" -> DayPalette
        "midnight" -> MidnightPalette
        "candy" -> CandyPalette
        else -> if (system) DarkPalette else DayPalette
    }
    val dark = colors.dark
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
