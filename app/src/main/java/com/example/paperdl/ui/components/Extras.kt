package com.example.paperdl.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.paperdl.data.Kind
import com.example.paperdl.ui.theme.Paper

@Composable
fun CircleIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val c = Paper.colors
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(c.card)
            .border(1.dp, c.border, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = description, tint = c.ink) }
}

@Composable
fun IconTile(icon: ImageVector) {
    val c = Paper.colors
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) }
}

@Composable
fun InfoChip(text: String) {
    val c = Paper.colors
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(c.border).padding(horizontal = 10.dp, vertical = 5.dp)) {
        Text(text, color = c.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text, color = Paper.colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}

@Composable
fun EmptyHint(title: String, sub: String) {
    val c = Paper.colors
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(sub, color = c.muted, fontSize = 13.sp)
    }
}

@Composable
fun PillButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, primary: Boolean = true, icon: ImageVector? = null,
) {
    val c = Paper.colors
    Button(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(28.dp),
        colors = if (primary) ButtonDefaults.buttonColors(
            containerColor = c.accent, contentColor = c.onAccent,
            disabledContainerColor = c.border, disabledContentColor = c.muted,
        ) else ButtonDefaults.buttonColors(
            containerColor = c.card, contentColor = c.ink,
            disabledContainerColor = c.card, disabledContentColor = c.muted,
        ),
        border = if (primary) null else BorderStroke(1.dp, c.border),
        modifier = modifier.height(56.dp),
    ) {
        if (icon != null) { Icon(icon, contentDescription = null); Spacer(Modifier.width(8.dp)) }
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PaperSwitch(checked: Boolean, label: String, onChecked: (Boolean) -> Unit) {
    val c = Paper.colors
    Switch(
        checked = checked, onCheckedChange = onChecked,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.onAccent, checkedTrackColor = c.accent, checkedBorderColor = c.accent,
            uncheckedThumbColor = c.muted, uncheckedTrackColor = c.border, uncheckedBorderColor = c.muted,
        ),
    )
}

@Composable
fun SettingRow(
    icon: ImageVector, title: String, sub: String? = null, onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val c = Paper.colors
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (sub != null) Text(sub, color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
        }
        trailing()
    }
}

@Composable
fun ValueChevron(value: String) {
    val c = Paper.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(value, color = c.muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = c.muted)
    }
}

@Composable
fun RowDivider() {
    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(Paper.colors.border))
}

@Composable
fun <T> ChoiceDialog(
    title: String, options: List<Pair<String, T>>, selected: T,
    onSelect: (T) -> Unit, onDismiss: () -> Unit,
) {
    val c = Paper.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text(title, color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEach { (label, v) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(v); onDismiss() }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = v == selected, onClick = { onSelect(v); onDismiss() },
                            colors = RadioButtonDefaults.colors(selectedColor = c.accent, unselectedColor = c.muted),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, color = c.ink, fontSize = 15.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = c.accent) } },
    )
}

fun kindIcon(k: Kind): ImageVector = when (k) {
    Kind.VIDEO -> Icons.Outlined.VideoFile
    Kind.DOC -> Icons.Outlined.Description
    Kind.ARCHIVE -> Icons.Outlined.FolderZip
    Kind.APP -> Icons.Outlined.Android
}
