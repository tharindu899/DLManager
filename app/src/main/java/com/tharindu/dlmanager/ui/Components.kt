package com.tharindu.dlmanager.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tharindu.dlmanager.download.Storage

/** Near-black with a faint lime glow in the top right corner. */
fun Modifier.screenBackground(): Modifier = background(Ground).drawBehind {
    val centre = Offset(size.width * 0.9f, size.height * 0.08f)
    val radius = size.width * 0.8f
    drawCircle(
        Brush.radialGradient(listOf(Color(0x14C6FF4D), Color.Transparent), center = centre, radius = radius),
        radius = radius,
        center = centre
    )
}

fun Modifier.card(radius: Dp = 24.dp, color: Color = CardColor, border: Color = Line): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(color).border(1.dp, border, shape)
}

/** Soft coloured halo under a button. Draw it before any clip. */
fun Modifier.glow(color: Color, radius: Dp): Modifier = drawBehind {
    for (i in 1..8) {
        val grow = (i * 2).dp.toPx()
        drawRoundRect(
            color = color.copy(alpha = 0.022f),
            topLeft = Offset(-grow, -grow + 6.dp.toPx()),
            size = Size(size.width + grow * 2, size.height + grow * 2),
            cornerRadius = CornerRadius(radius.toPx() + grow)
        )
    }
}

@Composable
fun SquareButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    color: Color = CardColor,
    border: Color = Line,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier.size(size).card(14.dp, color, border).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun LimeButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val content = if (enabled) OnLime else Muted
    Row(
        modifier
            .height(56.dp)
            .then(if (enabled) Modifier.glow(Lime, 20.dp) else Modifier)
            .clip(RoundedCornerShape(20.dp))
            .background(if (enabled) Lime else Raised)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Icon(icon, contentDescription = null, Modifier.padding(end = 10.dp), tint = content)
        Text(text, color = content, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Bordered secondary button; [color] tints the label. */
@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, color: Color = TextMain, onClick: () -> Unit) {
    Box(
        modifier.height(56.dp).card(20.dp, FieldColor).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
}

/** Visual only: the surrounding row handles the toggle. */
@Composable
fun LimeSwitch(checked: Boolean) {
    Box(
        Modifier.size(48.dp, 28.dp).clip(CircleShape).background(if (checked) Lime else Color(0xFF393B40))
    ) {
        Box(
            Modifier
                .offset(x = if (checked) 23.dp else 3.dp, y = 3.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) Ground else TextMain)
        )
    }
}

@Composable
fun <T> Segmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = CardColor,
    label: @Composable (option: T, content: Color) -> Unit
) {
    Row(modifier.fillMaxWidth().card(18.dp, color).padding(4.dp)) {
        options.forEach { option ->
            val on = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) Lime else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center
            ) { label(option, if (on) OnLime else TextMain) }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), modifier,
        color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.6.sp
    )
}

@Composable
fun Pill(text: String, color: Color = Lime, dot: Boolean = false) {
    Row(
        Modifier.clip(CircleShape).background(color.copy(alpha = 0.13f)).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot) Box(Modifier.padding(end = 6.dp).size(6.dp).clip(CircleShape).background(color))
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Speed graph. [values] are the newest samples, [capacity] the number that fill the width. */
@Composable
fun AreaChart(values: List<Long>, modifier: Modifier, smooth: Boolean = false, capacity: Int = 60) {
    Canvas(modifier) {
        if (values.size < 2) {
            drawLine(Lime.copy(alpha = 0.35f), Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), 2.dp.toPx())
            return@Canvas
        }
        val top = values.max().coerceAtLeast(1).toFloat() * 1.12f
        val step = size.width / (maxOf(capacity, values.size) - 1)
        val start = size.width - step * (values.size - 1)
        val points = values.mapIndexed { i, value ->
            Offset(start + step * i, size.height - (value / top) * (size.height - 4.dp.toPx()) - 2.dp.toPx())
        }
        val line = Path()
        line.moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            val from = points[i - 1]
            val to = points[i]
            if (smooth) {
                val middle = (from.x + to.x) / 2
                line.cubicTo(middle, from.y, middle, to.y, to.x, to.y)
            } else {
                line.lineTo(to.x, to.y)
            }
        }
        val area = Path()
        area.addPath(line)
        area.lineTo(points.last().x, size.height)
        area.lineTo(points.first().x, size.height)
        area.close()
        drawPath(area, Brush.verticalGradient(listOf(Lime.copy(alpha = 0.34f), Color.Transparent)))
        drawPath(line, Lime, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Circular progress with [content] in the middle. */
@Composable
fun Ring(
    progress: Float,
    brush: Brush,
    size: Dp,
    stroke: Dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = stroke.toPx()
            val arc = Size(this.size.width - width, this.size.height - width)
            val corner = Offset(width / 2, width / 2)
            drawArc(Track, 0f, 360f, false, corner, arc, style = Stroke(width))
            if (progress > 0f) {
                drawArc(brush, -90f, 360f * progress.coerceAtMost(1f), false, corner, arc, style = Stroke(width, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

/** Icon, colour and name for a file, by its extension. */
data class FileKind(val icon: ImageVector, val tint: Color, val label: String)

fun fileKind(name: String): FileKind {
    val mime = Storage.mime(name)
    val ext = name.substringAfterLast('.', "").lowercase()
    return when {
        mime.startsWith("video/") -> FileKind(Icons.Outlined.SmartDisplay, Sky, "Video")
        mime.startsWith("audio/") -> FileKind(Icons.Outlined.MusicNote, Amber, "Audio")
        mime.startsWith("image/") -> FileKind(Icons.Outlined.Image, Mint, "Image")
        ext == "apk" -> FileKind(Icons.Outlined.ViewInAr, Lime, "App")
        mime.startsWith("text/") || ext == "pdf" || ext == "epub" -> FileKind(Icons.Outlined.Description, TextMain, "Document")
        else -> FileKind(Icons.Outlined.ViewInAr, Lime, "File")
    }
}

/** Bottom sheet with the app's handle and colours. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = SheetColor,
        contentColor = TextMain,
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 16.dp).width(40.dp).height(5.dp).clip(CircleShape).background(Color(0xFF3E4146)))
        }
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun SheetTitle(text: String) {
    Text(text, fontFamily = Grotesk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
}

/** Yes/no question as a bottom sheet. */
@Composable
fun ConfirmSheet(
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    AppSheet(onDismiss) {
        SheetTitle(title)
        content()
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cancel", Modifier.weight(1f), onClick = onDismiss)
            if (destructive) {
                GhostButton(confirm, Modifier.weight(1.6f), color = Danger, onClick = onConfirm)
            } else {
                LimeButton(confirm, Modifier.weight(1.6f), enabled = enabled, onClick = onConfirm)
            }
        }
    }
}

/** Small tinted square holding an icon. */
@Composable
fun IconTile(icon: ImageVector, tint: Color, size: Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = tint) }
}

@Composable
fun ThinDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Line))
}
