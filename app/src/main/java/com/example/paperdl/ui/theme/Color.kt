package com.example.paperdl.ui.theme

import androidx.compose.ui.graphics.Color

data class PaperColors(
    val bg: Color,
    val card: Color,
    val border: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val teal: Color,      // second hue (varies with accent)
    val gold: Color,      // third hue
    val goldText: Color,  // readable version of the third hue
    val isDark: Boolean,
)

class Hues(val ac: Long, val on: Long, val s1: Long, val s2: Long, val gt: Long)

enum class AccentColor(val label: String, private val light: Hues, private val dark: Hues) {
    Green("Green",
        Hues(0xFF1F7A4D, 0xFFFFFFFF, 0xFF2F6FB0, 0xFFB98A12, 0xFF7A5A06),
        Hues(0xFF5FD38D, 0xFF0E1A12, 0xFF7FB4F0, 0xFFE9BE4B, 0xFFE9BE4B)),
    Blue("Blue",
        Hues(0xFF1D5FD1, 0xFFFFFFFF, 0xFF2F7A74, 0xFFB98A12, 0xFF7A5A06),
        Hues(0xFF6FA8FF, 0xFF0B1526, 0xFF6FD0C8, 0xFFE9BE4B, 0xFFE9BE4B)),
    Violet("Violet",
        Hues(0xFF6B46D6, 0xFFFFFFFF, 0xFF2F7A74, 0xFFB98A12, 0xFF7A5A06),
        Hues(0xFFB7A0FF, 0xFF17102E, 0xFF6FD0C8, 0xFFE9BE4B, 0xFFE9BE4B)),
    Rose("Rose",
        Hues(0xFFC2255C, 0xFFFFFFFF, 0xFF2F7A74, 0xFFB98A12, 0xFF7A5A06),
        Hues(0xFFFF86AE, 0xFF2B0E1A, 0xFF6FD0C8, 0xFFE9BE4B, 0xFFE9BE4B));

    fun hues(dark: Boolean): Hues = if (dark) this.dark else this.light
}

fun paperColors(accent: AccentColor, dark: Boolean): PaperColors {
    val h = accent.hues(dark)
    return if (dark) {
        PaperColors(
            bg = Color(0xFF17140F), card = Color(0xFF221E18), border = Color(0xFF352F26),
            ink = Color(0xFFF3EDE2), muted = Color(0xFFB3A998),
            accent = Color(h.ac), onAccent = Color(h.on),
            teal = Color(h.s1), gold = Color(h.s2), goldText = Color(h.gt), isDark = true,
        )
    } else {
        PaperColors(
            bg = Color(0xFFF7F3EC), card = Color(0xFFFFFFFF), border = Color(0xFFE6DFD2),
            ink = Color(0xFF1E1A16), muted = Color(0xFF6B6257),
            accent = Color(h.ac), onAccent = Color(h.on),
            teal = Color(h.s1), gold = Color(h.s2), goldText = Color(h.gt), isDark = false,
        )
    }
}
