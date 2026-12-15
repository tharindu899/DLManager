package com.tharindu.dlmanager.ui

import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import com.tharindu.dlmanager.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Palette. Names are kept from the old theme so every screen still compiles.
val Ground = Color(0xFF0A0C10)
val CardColor = Color(0xFF14171D)
val Raised = Color(0xFF1D2128)
val Track = Color(0xFF262B33)
val TextMain = Color(0xFFF2F4F7)
val Muted = Color(0xFF9AA4B2)
val Lime = Color(0xFFC6FF4D)
val Mint = Color(0xFF5EEAD4)
val OnLime = Color(0xFF0A0C10)
val Amber = Color(0xFFFFC15E)
val Sky = Color(0xFF7CC4FF)
val Danger = Color(0xFFFF9090)

/** Frosted surface laid over [Ground], and its hairline border. */
val Glass = Color.White.copy(alpha = 0.05f)
val GlassStrong = Color.White.copy(alpha = 0.08f)
val Hair = Color.White.copy(alpha = 0.08f)

/** Space Grotesk, used for titles and big numbers. */
@OptIn(ExperimentalTextApi::class)
val Display = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.space_grotesk, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.space_grotesk, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

val AccentBrush = Brush.linearGradient(listOf(Lime, Mint))

val CardShape = RoundedCornerShape(24.dp)

fun Modifier.glass(shape: Shape = CardShape): Modifier =
    this.clip(shape).background(Glass).border(1.dp, Hair, shape)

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
            surfaceVariant = Raised,
            outline = Hair,
            outlineVariant = Hair
        ),
        content = {
            // Surface sets the default text and icon colour; without it screens draw black text.
            Surface(Modifier.fillMaxSize(), color = Ground, contentColor = TextMain, content = content)
        }
    )
}

/** 44dp square glass button for icons in headers. */
@Composable
fun IconChip(icon: ImageVector, description: String, onClick: () -> Unit, tint: Color = TextMain) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Glass)
            .border(1.dp, Hair, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp)) }
}

/** Lime pill button used for the main action of a screen or sheet. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = (if (enabled) modifier.shadow(
            12.dp, RoundedCornerShape(20.dp),
            ambientColor = Lime.copy(alpha = 0.3f), spotColor = Lime.copy(alpha = 0.3f)
        ) else modifier).height(56.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Lime, contentColor = OnLime,
            disabledContainerColor = Glass, disabledContentColor = Muted
        ),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Quiet glass button for secondary actions. */
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Hair),
        colors = ButtonDefaults.buttonColors(containerColor = Glass, contentColor = TextMain),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.3.sp
    )
}

/** Circular progress. [content] is drawn in the middle. */
@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 4.dp,
    useGradient: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {}
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color.White.copy(alpha = 0.09f),
                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arc, style = Stroke(stroke)
            )
            val sweep = 360f * progress.coerceIn(0f, 1f)
            if (sweep > 0f) {
                if (useGradient) {
                    drawArc(
                        brush = AccentBrush,
                        startAngle = -90f, sweepAngle = sweep, useCenter = false,
                        topLeft = topLeft, size = arc, style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                } else {
                    drawArc(
                        color = color,
                        startAngle = -90f, sweepAngle = sweep, useCenter = false,
                        topLeft = topLeft, size = arc, style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }
        content()
    }
}

/** Filled line chart of [values], scaled to its own maximum. */
@Composable
fun Sparkline(values: List<Long>, modifier: Modifier = Modifier, points: Int = 60) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val top = values.max().coerceAtLeast(1).toFloat()
        val step = size.width / (points - 1)
        val start = size.width - step * (values.size - 1)
        val pad = 3.dp.toPx()
        val line = androidx.compose.ui.graphics.Path()
        values.forEachIndexed { i, v ->
            val x = start + step * i
            val y = size.height - pad - (v / top) * (size.height - pad * 2)
            if (i == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        val fill = androidx.compose.ui.graphics.Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(start, size.height)
            close()
        }
        drawPath(
            fill,
            Brush.verticalGradient(listOf(Lime.copy(alpha = 0.32f), Color.Transparent))
        )
        drawPath(
            line, Lime,
            style = Stroke(
                2.4.dp.toPx(), cap = StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )
    }
}

/** Soft glow behind part of a screen, centred [x] of the width across and [y] down. */
fun Modifier.ambientGlow(
    color: Color = Lime,
    x: Float = 0.75f,
    y: Dp = 150.dp,
    alpha: Float = 0.16f
): Modifier = this.drawBehind {
    drawRect(
        Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = Offset(size.width * x, y.toPx()),
            radius = size.width * 0.8f
        )
    )
}
