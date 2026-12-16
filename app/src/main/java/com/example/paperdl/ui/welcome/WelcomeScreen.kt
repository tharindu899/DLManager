package com.example.paperdl.ui.welcome

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.example.paperdl.data.*
import com.example.paperdl.ui.components.*
import com.example.paperdl.ui.theme.*

@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    val c = Paper.colors
    Column(
        Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        Box(Modifier.size(96.dp).clip(RoundedCornerShape(30.dp)).background(c.accent), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Download, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(46.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "Download faster,\nkeep it tidy", color = c.ink, fontFamily = Paper.heading, fontSize = 34.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 40.sp,
        )
        Text("Everything you fetch, in one calm place.", color = c.muted, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
        Spacer(Modifier.height(24.dp))
        PaperCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Feature(Icons.Outlined.Bolt, "Speed boost", "Up to 16 connections per file")
                Feature(Icons.Outlined.Public, "Built-in browser", "Spots videos and files for you")
                Feature(Icons.Outlined.Schedule, "Smart schedule", "Download while you sleep")
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.width(22.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.accent))
            Box(Modifier.size(8.dp).clip(CircleShape).background(c.border))
            Box(Modifier.size(8.dp).clip(CircleShape).background(c.border))
        }
        Spacer(Modifier.height(16.dp))
        PillButton("Get started", onStart, Modifier.fillMaxWidth())
        TextButton(onClick = onStart) { Text("Skip", color = c.muted, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun Feature(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String) {
    val c = Paper.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = c.accent)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = c.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
