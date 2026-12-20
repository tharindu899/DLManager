package com.tharindu.dlmanager.ui

import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.Status
import com.tharindu.dlmanager.download.Segment
import com.tharindu.dlmanager.download.Storage

/** Compact one line text, the default for labels and values. */
@Composable
fun Txt(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 13,
    weight: FontWeight = FontWeight.SemiBold,
    color: Color = C.text,
    mono: Boolean = false,
    lines: Int = 1,
    align: TextAlign? = null
) {
    Text(
        text, modifier,
        color = color, fontSize = size.sp, lineHeight = (size * 1.4f).sp, fontWeight = weight,
        fontFamily = if (mono) Mono else Sans, textAlign = align,
        maxLines = lines, overflow = TextOverflow.Ellipsis
    )
}

/** Small capitals above a group. */
@Composable
fun Caption(text: String, modifier: Modifier = Modifier) =
    Txt(text.uppercase(), modifier, size = 10, weight = FontWeight.ExtraBold, color = C.sub)

fun Modifier.panel(color: Color, border: Color = color, radius: Dp = 16.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(color).border(1.dp, border, shape)
}

/** The standard bordered card of the current theme. */
fun Modifier.card(radius: Dp = 20.dp): Modifier = panel(C.surf, C.line, radius)

@Composable
fun IconBtn(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = C.text,
    color: Color = C.surf,
    border: Color = C.line,
    size: Dp = 44.dp,
    iconSize: Dp = 18.dp,
    enabled: Boolean = true
) {
    Box(
        modifier.size(size).panel(color, border, 14.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, label, Modifier.size(iconSize), tint = if (enabled) tint else C.sub.copy(alpha = 0.4f)) }
}

enum class Kind { PRIMARY, GHOST, DANGER }

@Composable
fun WideButton(
    text: String,
    modifier: Modifier = Modifier,
    kind: Kind = Kind.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val (fill, content, border) = when {
        !enabled -> Triple(C.surf2, C.sub, C.line)
        kind == Kind.PRIMARY -> Triple(C.acc, C.onAcc, C.acc)
        kind == Kind.GHOST -> Triple(Color.Transparent, C.text, C.line)
        else -> Triple(C.badSoft, C.bad, C.badSoft)
    }
    Row(
        modifier.height(50.dp).panel(fill, border, 16.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Icon(icon, null, Modifier.padding(end = 8.dp).size(18.dp), tint = content)
        Txt(text, size = 14, weight = FontWeight.ExtraBold, color = content)
    }
}

/** Visual only: the surrounding row handles the toggle. */
@Composable
fun Toggle(checked: Boolean) {
    Box(Modifier.size(46.dp, 28.dp).clip(CircleShape).background(if (checked) C.ok else C.track)) {
        Box(
            Modifier.offset(x = if (checked) 21.dp else 3.dp, y = 3.dp).size(22.dp)
                .clip(CircleShape).background(if (checked) (if (C.dark) C.bg else Color.White) else C.sub)
        )
    }
}

/** A row of choices where one is filled. */
@Composable
fun <T> Tabs(options: List<T>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier, label: (T) -> String) {
    Row(
        modifier.fillMaxWidth().panel(C.surf2, radius = 14.dp).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEach { option ->
            val on = option == selected
            Box(
                Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(9.dp))
                    .background(if (on) C.acc else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center
            ) { Txt(label(option), size = 12, weight = FontWeight.ExtraBold, color = if (on) C.onAcc else C.sub) }
        }
    }
}

@Composable
fun Tag(text: String, color: Color = C.acc, soft: Color = C.accSoft) {
    Box(Modifier.panel(soft, radius = 6.dp).padding(horizontal = 6.dp, vertical = 2.dp)) {
        Txt(text, size = 11, weight = FontWeight.ExtraBold, color = color)
    }
}

/** One small bar for each thread; [parts] are between 0 and 1. */
@Composable
fun SegBar(parts: List<Float>, color: Color, height: Dp = 4.dp, modifier: Modifier = Modifier, end: Color? = null) {
    val track = C.track
    Canvas(modifier.fillMaxWidth().height(height)) {
        val count = parts.size.coerceAtLeast(1)
        val gap = if (count > 1) 2.dp.toPx() else 0f
        val width = (size.width - gap * (count - 1)) / count
        val corner = CornerRadius(size.height / 2f)
        parts.forEachIndexed { i, part ->
            val left = i * (width + gap)
            drawRoundRect(track, Offset(left, 0f), Size(width, size.height), corner)
            val filled = width * part.coerceIn(0f, 1f)
            if (filled > 0f) {
                // With an end colour the bar fades from one to the other along its full length.
                if (end != null) {
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(color, end), startX = left, endX = left + width),
                        Offset(left, 0f), Size(filled, size.height), corner
                    )
                } else drawRoundRect(color, Offset(left, 0f), Size(filled, size.height), corner)
            }
        }
    }
}

/** Share of the file that is downloaded, 0 to 1. */
fun overall(item: Download): Float = when {
    item.status == Status.DONE -> 1f
    item.total > 0 -> (item.downloaded.toFloat() / item.total).coerceIn(0f, 1f)
    else -> 0f
}

/** The bars for a download: one per thread, or a placeholder before it starts. */
fun segmentParts(item: Download): List<Float> {
    if (item.status == Status.DONE) return List(16) { 1f }
    val segments = Segment.decode(item.segments)
    if (segments.isEmpty()) return List(8) { 0f }
    return segments.map { if (it.length > 0) it.done.toFloat() / it.length else 0f }
}

/** Speed over the last minute, one point per second. */
@Composable
fun Spark(values: List<Long>, modifier: Modifier, color: Color = C.blue, fillAlpha: Float = 0.18f) {
    Canvas(modifier) {
        if (values.size < 2) {
            drawLine(color.copy(alpha = 0.35f), Offset(0f, size.height - 2f), Offset(size.width, size.height - 2f), 2.dp.toPx())
            return@Canvas
        }
        val top = values.maxOf { it }.coerceAtLeast(1L).toFloat() * 1.1f
        val step = size.width / 59f
        val start = size.width - step * (values.size - 1).toFloat()
        val line = Path()
        values.forEachIndexed { i, value ->
            val x = start + step * i.toFloat()
            val y = size.height - (value.toFloat() / top) * (size.height - 4.dp.toPx()) - 2.dp.toPx()
            if (i == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        val area = Path()
        area.addPath(line)
        area.lineTo(size.width, size.height)
        area.lineTo(start, size.height)
        area.close()
        drawPath(area, color.copy(alpha = fillAlpha))
        drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier, color: Color = C.text) {
    Column(modifier) {
        Txt(label, size = 10, weight = FontWeight.Bold, color = C.sub)
        Txt(value, size = 14, weight = FontWeight.Bold, color = color, mono = true)
    }
}

/** Label and value pairs separated by thin lines. */
@Composable
fun InfoCard(rows: List<Pair<String, String>>, highlight: Map<String, Color> = emptyMap()) {
    Column(Modifier.fillMaxWidth().card().padding(horizontal = 12.dp, vertical = 3.dp)) {
        rows.forEachIndexed { i, (label, value) ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(C.line))
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Txt(label, size = 12, color = C.sub)
                Txt(value, Modifier.weight(1f), size = 12, color = highlight[label] ?: C.text, mono = true, align = TextAlign.End)
            }
        }
    }
}

/** A few facts side by side: label, value, value colour. */
@Composable
fun Cells(items: List<Triple<String, String, Color>>) {
    Row(Modifier.fillMaxWidth().panel(C.surf2, radius = 12.dp).padding(horizontal = 4.dp, vertical = 9.dp)) {
        items.forEach { (label, value, color) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Caption(label)
                Txt(value, size = 13, weight = FontWeight.Bold, color = color, mono = true)
            }
        }
    }
}

/** Title and note with something at the end, on a filled row. */
@Composable
fun NoteRow(title: String, note: String, modifier: Modifier = Modifier, end: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.surf2).then(modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Txt(title, size = 13, weight = FontWeight.ExtraBold)
            Txt(note, size = 11, weight = FontWeight.Medium, color = C.sub, lines = 2)
        }
        end()
    }
}

/** Tinted message box. */
@Composable
fun Notice(icon: ImageVector, title: String, color: Color, soft: Color, note: String = "") {
    Row(
        Modifier.fillMaxWidth().panel(soft, radius = 14.dp).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = color)
        Column(Modifier.weight(1f)) {
            Txt(title, size = 13, weight = FontWeight.ExtraBold, color = color, lines = 3)
            if (note.isNotEmpty()) Txt(note, size = 11, lines = 3)
        }
    }
}

/** A filled text field with a small label inside. */
@Composable
fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = TextStyle(color = C.text, fontSize = 12.sp, fontFamily = Mono, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(C.acc),
        decorationBox = { input ->
            Row(
                Modifier.fillMaxWidth().panel(C.surf2, C.line, 12.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, null, Modifier.size(17.dp), tint = C.sub)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Caption(label)
                    input()
                }
                trailing?.invoke()
            }
        }
    )
}

/** Icon, colour and name for a file, by its extension. */
class FileKind(val icon: ImageVector, val tint: Color, val soft: Color, val label: String)

fun fileKind(name: String): FileKind {
    val mime = Storage.mime(name)
    val ext = name.substringAfterLast('.', "").lowercase()
    val archive = ext in setOf("zip", "rar", "7z", "tar", "gz", "xz", "bz2", "iso")
    return when {
        mime.startsWith("video/") -> FileKind(Icons.Outlined.SmartDisplay, C.blue, C.blueSoft, "Video")
        mime.startsWith("audio/") -> FileKind(Icons.Outlined.MusicNote, C.pink, C.pinkSoft, "Audio")
        mime.startsWith("image/") -> FileKind(Icons.Outlined.Image, C.cyan, C.cyanSoft, "Image")
        ext == "apk" -> FileKind(Icons.Outlined.ViewInAr, C.ok, C.okSoft, "Android app")
        ext == "pdf" -> FileKind(Icons.Outlined.Description, C.bad, C.badSoft, "Document")
        mime.startsWith("text/") || ext == "epub" -> FileKind(Icons.Outlined.Description, C.orange, C.orangeSoft, "Document")
        archive -> FileKind(Icons.Outlined.FolderZip, C.orange, C.orangeSoft, "Archive")
        else -> FileKind(Icons.Outlined.ViewInAr, C.vio, C.vioSoft, "File")
    }
}

/** A file on a gradient of its own colour: the extension in white letters, or the icon when there is none. */
@Composable
fun GradTile(icon: ImageVector, tint: Color, size: Dp = 46.dp, label: String? = null) {
    val end = lerp(tint, Color.White, 0.32f)
    // Light colours in the dark themes need dark letters; the deeper light-theme colours take white ones.
    val on = if (C.dark) Color(0xFF14102B) else Color.White
    val radius = if (size >= 60.dp) 20.dp else if (size >= 46.dp) 16.dp else 13.dp
    Box(
        Modifier.size(size).clip(RoundedCornerShape(radius))
            .background(Brush.linearGradient(listOf(tint, end))),
        contentAlignment = Alignment.Center
    ) {
        if (label != null) Txt(label, size = if (size >= 46.dp) 11 else 10, weight = FontWeight.ExtraBold, color = on, lines = 1)
        else Icon(icon, null, Modifier.size(size / 2), tint = on)
    }
}

/** A white card with a soft coloured shadow; the dark themes get a thin line instead. */
fun Modifier.softCard(radius: Dp = 24.dp, border: Color? = null): Modifier {
    val shape = RoundedCornerShape(radius)
    val glow = C.acc.copy(alpha = 0.18f)
    val base = this.shadow(6.dp, shape, ambientColor = glow, spotColor = glow).background(C.surf, shape)
    return when {
        border != null -> base.border(1.dp, border, shape)
        C.dark -> base.border(1.dp, C.line, shape)
        else -> base
    }
}

@Composable
fun Tile(icon: ImageVector, tint: Color, soft: Color, size: Dp = 40.dp) {
    Box(Modifier.size(size).panel(soft, radius = if (size >= 60.dp) 20.dp else 14.dp), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(size / 2), tint = tint)
    }
}

/** Back button, title and a short line under it. */
@Composable
fun AppBar(title: String, note: String, onBack: () -> Unit, end: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconBtn(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Back", onBack, iconSize = 24.dp)
        Column(Modifier.weight(1f)) {
            Txt(title, size = 15, weight = FontWeight.ExtraBold)
            Txt(note, size = 11, weight = FontWeight.Medium, color = C.sub, mono = true)
        }
        end()
    }
}

/** Bottom sheet with a title, a close button and the app's colours. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    title: String,
    onDismiss: () -> Unit,
    end: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        containerColor = C.surf,
        contentColor = C.text,
        scrimColor = C.scrim,
        dragHandle = {
            Box(Modifier.padding(top = 8.dp, bottom = 6.dp).width(36.dp).height(4.dp).clip(CircleShape).background(C.track))
        }
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).imePadding().padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Txt(title, Modifier.weight(1f), size = 17, weight = FontWeight.ExtraBold)
                end()
                IconBtn(Icons.Filled.Close, "Close", onDismiss, tint = C.sub, color = Color.Transparent, border = Color.Transparent)
            }
            content()
        }
    }
}

/** A question with two answers, as a bottom sheet. */
@Composable
fun ConfirmSheet(
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancel: String = "Cancel",
    kind: Kind = Kind.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    AppSheet(title, onDismiss) {
        content()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WideButton(cancel, Modifier.weight(1f), Kind.GHOST, onClick = onDismiss)
            WideButton(confirm, Modifier.weight(2f), kind, icon, enabled, onConfirm)
        }
    }
}


/** A U shaped magnet, the icon of a torrent. */
val MagnetIcon: ImageVector by lazy {
    materialIcon(name = "Magnet") {
        materialPath {
            moveTo(5f, 3f)
            horizontalLineTo(9f)
            verticalLineTo(11f)
            arcTo(3f, 3f, 0f, false, false, 15f, 11f)
            verticalLineTo(3f)
            horizontalLineTo(19f)
            verticalLineTo(11f)
            arcTo(7f, 7f, 0f, false, true, 5f, 11f)
            close()
        }
    }
}

/** Big rounded tile with a small caption, a colour icon at the corner and a value: the Bento cell. */
@Composable
fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    soft: Color,
    modifier: Modifier = Modifier,
    valueSize: Int = 22
) {
    Column(modifier.card(20.dp).padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Caption(label, Modifier.weight(1f))
            Box(Modifier.size(30.dp).panel(soft, radius = 10.dp), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(16.dp), tint = tint)
            }
        }
        Txt(value, Modifier.padding(top = 6.dp), size = valueSize, weight = FontWeight.Bold, mono = true)
    }
}

/** One colour for each of the first eight threads, repeating after that. */
@Composable
fun threadColors(): List<Color> = listOf(C.blue, C.vio, C.ok, C.warn, C.orange, C.bad, C.cyan, C.pink)

/** Threads as small square boxes, one each: the colour rises from the bottom, and a finished one shows a tick. */
@Composable
fun ThreadsCard(parts: List<Float>, modifier: Modifier = Modifier) {
    if (parts.isEmpty()) return
    val colors = threadColors()
    val average = (parts.map { it.coerceIn(0f, 1f) }.average() * 100).toInt()
    Column(
        modifier.fillMaxWidth().card(18.dp).padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics { contentDescription = "${parts.size} threads, average $average percent" },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Caption("Threads", Modifier.weight(1f))
            Txt("${parts.size} active · avg $average%", size = 11, color = C.sub, mono = true)
        }
        parts.indices.chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { i ->
                    val part = parts[i].coerceIn(0f, 1f)
                    val color = colors[i % colors.size]
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp))
                            .background(color.copy(alpha = if (C.dark) 0.18f else 0.12f))
                            .semantics { contentDescription = "Thread ${i + 1}, ${(part * 100).toInt()} percent" },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (part > 0f) {
                            Box(
                                Modifier.fillMaxWidth().fillMaxHeight(part.coerceAtLeast(0.1f))
                                    .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.3f), color)))
                            )
                        }
                        if (part >= 1f) Icon(Icons.Filled.Check, null, Modifier.size(14.dp).align(Alignment.Center), tint = Color.White)
                    }
                }
                // Keep the boxes the same size when the last row is short.
                repeat(8 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/** Centered title with a back button on the left and room for actions on the right. */
@Composable
fun CenterBar(title: String, onBack: () -> Unit, end: @Composable () -> Unit = {}) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        IconBtn(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Back", onBack, Modifier.align(Alignment.CenterStart), iconSize = 24.dp)
        Txt(
            title, Modifier.align(Alignment.Center).padding(horizontal = 60.dp),
            size = 15, weight = FontWeight.ExtraBold, align = TextAlign.Center
        )
        Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(8.dp)) { end() }
    }
}

/** A row with a colour icon tile, a title and something at the end: the Bento settings row. */
@Composable
fun TileRow(
    icon: ImageVector,
    tint: Color,
    soft: Color,
    title: String,
    modifier: Modifier = Modifier,
    note: String = "",
    end: @Composable () -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(40.dp).panel(soft, radius = 14.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = tint)
        }
        Column(Modifier.weight(1f)) {
            Txt(title, size = 15, weight = FontWeight.Bold)
            if (note.isNotEmpty()) Txt(note, size = 11, weight = FontWeight.Medium, color = C.sub, lines = 2)
        }
        end()
    }
}

/** Icon only button of the browser toolbar. */
@Composable
fun ToolBtn(icon: ImageVector, label: String, tint: Color, modifier: Modifier, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        modifier.height(48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, label, Modifier.size(24.dp), tint = if (enabled) tint else C.sub.copy(alpha = 0.35f)) }
}


class SwipeAction(val label: String, val color: Color, val onColor: Color, val onClick: () -> Unit)

/** Content that slides to the right and shows [actions] underneath; a quick fling or half way opens it. */
@Composable
fun SwipeReveal(
    actions: List<SwipeAction>,
    modifier: Modifier = Modifier,
    background: Color = C.surf,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val actionWidth = 84.dp
    val reveal = with(LocalDensity.current) { actionWidth.toPx() * actions.size }
    val offset = remember { Animatable(0f) }
    Box(modifier.fillMaxWidth()) {
        Row(Modifier.matchParentSize()) {
            actions.forEach { action ->
                Box(
                    Modifier.width(actionWidth).fillMaxHeight().background(action.color)
                        .clickable(role = Role.Button) {
                            scope.launch { offset.animateTo(0f, tween(200)) }
                            action.onClick()
                        },
                    contentAlignment = Alignment.Center
                ) { Txt(action.label, size = 12, weight = FontWeight.ExtraBold, color = action.onColor) }
            }
        }
        Box(
            Modifier.offset { IntOffset(offset.value.roundToInt(), 0) }.background(background)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch { offset.snapTo((offset.value + delta).coerceIn(0f, reveal)) }
                    },
                    onDragStopped = { velocity ->
                        scope.launch {
                            offset.animateTo(if (offset.value > reveal / 2 || velocity > 1500f) reveal else 0f, tween(220))
                        }
                    }
                )
        ) { content() }
    }
}
