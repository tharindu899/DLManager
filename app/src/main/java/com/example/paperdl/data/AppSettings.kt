package com.example.paperdl.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.paperdl.ui.theme.AccentColor
import com.example.paperdl.ui.theme.ThemeMode

class BoolPref(private val sp: SharedPreferences, private val key: String, default: Boolean) {
    var value by mutableStateOf(sp.getBoolean(key, default))
        private set

    fun set(v: Boolean) {
        value = v
        sp.edit().putBoolean(key, v).apply()
    }
}

class IntPref(private val sp: SharedPreferences, private val key: String, default: Int) {
    var value by mutableStateOf(sp.getInt(key, default))
        private set

    fun set(v: Int) {
        value = v
        sp.edit().putInt(key, v).apply()
    }
}

/** SharedPreferences-backed settings, observable from Compose and readable from the engine. */
class AppSettings(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var themeMode by mutableStateOf(
        runCatching { ThemeMode.valueOf(sp.getString("theme", "") ?: "") }.getOrDefault(ThemeMode.System)
    )
        private set

    var accent by mutableStateOf(
        runCatching { AccentColor.valueOf(sp.getString("accent", "") ?: "") }.getOrDefault(AccentColor.Green)
    )
        private set

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        sp.edit().putString("theme", mode.name).apply()
    }

    fun updateAccent(a: AccentColor) {
        accent = a
        sp.edit().putString("accent", a.name).apply()
    }

    val onboarded = BoolPref(sp, "onboarded", false)
    val wifiOnly = BoolPref(sp, "wifi", true)
    val notifyDone = BoolPref(sp, "notify", true)
    val scheduleEnabled = BoolPref(sp, "sched", false)
    val connections = IntPref(sp, "conn", 8)
    val maxConcurrent = IntPref(sp, "maxc", 3)
    val speedLimitKb = IntPref(sp, "limit", 0)       // 0 = unlimited
    val scheduleFrom = IntPref(sp, "from", 23 * 60)  // minutes after midnight
    val scheduleTo = IntPref(sp, "to", 6 * 60)
    val scheduleDays = IntPref(sp, "days", 127)      // bit0 = Monday … bit6 = Sunday
}
