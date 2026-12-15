package com.tharindu.dlmanager.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tharindu.dlmanager.R

val Ground = Color(0xFF0A0C10)
val CardColor = Color(0xFF15161A)
val SheetColor = Color(0xFF14171D)
val FieldColor = Color(0xFF202329)
val NavColor = Color(0xFF191D24)
val Raised = Color(0xFF282A2E)
val Track = Color(0xFF2A2C31)
val Line = Color(0x14FFFFFF)
val TextMain = Color(0xFFF2F4F7)
val Muted = Color(0xFF9AA4B2)
val Lime = Color(0xFFC6FF4D)
val LimeSoft = Color(0x22C6FF4D)
val Mint = Color(0xFF63E9CF)
val OnLime = Color(0xFF0A0C10)
val Amber = Color(0xFFFFC15E)
val Sky = Color(0xFF7CC4FF)
val Danger = Color(0xFFFF9090)

/** Body text. */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

/** Headings and big numbers. */
val Grotesk = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

private val base = Typography()

private val type = Typography(
    titleLarge = base.titleLarge.copy(fontFamily = Inter),
    titleMedium = base.titleMedium.copy(fontFamily = Inter),
    // No fixed line height: screens set their own font sizes.
    bodyLarge = TextStyle(fontFamily = Inter, fontSize = 14.sp),
    bodyMedium = base.bodyMedium.copy(fontFamily = Inter),
    bodySmall = base.bodySmall.copy(fontFamily = Inter),
    labelLarge = base.labelLarge.copy(fontFamily = Inter),
    labelMedium = base.labelMedium.copy(fontFamily = Inter),
    labelSmall = base.labelSmall.copy(fontFamily = Inter)
)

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
            onSurfaceVariant = Muted,
            surfaceContainer = FieldColor
        ),
        typography = type,
        content = {
            // Surface sets the default text and icon colour; without it screens draw black text.
            Surface(Modifier.fillMaxSize(), color = Ground, contentColor = TextMain, content = content)
        }
    )
}
