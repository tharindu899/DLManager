package com.tharindu.dlmanager.data

import android.content.Context
import java.time.LocalDate

class Prefs(context: Context) {
    private val store = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** "dark", "day", "midnight" or "candy" ("system" from older versions follows the phone). */
    var theme: String
        get() = store.getString("theme", "candy") ?: "candy"
        set(value) = store.edit().putString("theme", value).apply()

    /** Bytes downloaded since midnight. */
    fun todayBytes(): Long =
        if (store.getString("todayDate", "") == LocalDate.now().toString()) store.getLong("todayBytes", 0) else 0

    fun addTodayBytes(bytes: Long) {
        if (bytes <= 0) return
        synchronized(Prefs::class.java) {
            val total = todayBytes() + bytes
            store.edit().putString("todayDate", LocalDate.now().toString()).putLong("todayBytes", total).apply()
        }
    }

    /** Tree URI of the folder picked in Settings; empty means the public Download folder. */
    var saveTree: String
        get() = store.getString("saveTree", "") ?: ""
        set(value) = store.edit().putString("saveTree", value).apply()

    /** Download only while the phone is charging. */
    var chargingOnly: Boolean
        get() = store.getBoolean("chargingOnly", false)
        set(value) = store.edit().putBoolean("chargingOnly", value).apply()

    /** Sort finished files into Video, Music, Documents… folders inside Download. */
    var autoFolders: Boolean
        get() = store.getBoolean("autoFolders", false)
        set(value) = store.edit().putBoolean("autoFolders", value).apply()

    var maxActive: Int
        get() = store.getInt("maxActive", 3)
        set(value) = store.edit().putInt("maxActive", value).apply()
    var threads: Int
        get() = store.getInt("threads", 16)
        set(value) = store.edit().putInt("threads", value).apply()
    /** KB per second for all downloads together, 0 = no limit. */
    var speedLimitKb: Int
        get() = store.getInt("speedLimitKb", 0)
        set(value) = store.edit().putInt("speedLimitKb", value).apply()
    var wifiOnly: Boolean
        get() = store.getBoolean("wifiOnly", false)
        set(value) = store.edit().putBoolean("wifiOnly", value).apply()
    var autoResume: Boolean
        get() = store.getBoolean("autoResume", true)
        set(value) = store.edit().putBoolean("autoResume", value).apply()
    var catchLinks: Boolean
        get() = store.getBoolean("catchLinks", false)
        set(value) = store.edit().putBoolean("catchLinks", value).apply()
    var autoUpdate: Boolean
        get() = store.getBoolean("autoUpdate", true)
        set(value) = store.edit().putBoolean("autoUpdate", value).apply()
    var lastCaughtLink: String
        get() = store.getString("lastCaughtLink", "").orEmpty()
        set(value) = store.edit().putString("lastCaughtLink", value).apply()
    var startHour: Int
        get() = store.getInt("startHour", 0)
        set(value) = store.edit().putInt("startHour", value).apply()
    var endHour: Int
        get() = store.getInt("endHour", 6)
        set(value) = store.edit().putInt("endHour", value).apply()
}
