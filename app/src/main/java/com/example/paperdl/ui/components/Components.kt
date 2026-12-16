package com.example.paperdl.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.paperdl.data.Kind
import com.example.paperdl.ui.theme.Paper

@Composable
fun PaperCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = Paper.colors
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.clip(shape).background(c.card).border(1.dp, c.border, shape),
        content = content,
    )
}

@Composable
fun kindColor(kind: Kind): Color {
    val c = Paper.colors
    return when (kind) {
        Kind.VIDEO -> c.accent
        Kind.ARCHIVE -> c.teal
        Kind.DOC -> c.goldText
        Kind.APP -> c.teal
    }
}

@Composable
fun FileTile(ext: String, color: Color) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(ext, color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun PaperProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    val c = Paper.colors
    Box(modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.border)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).background(color))
    }
}
