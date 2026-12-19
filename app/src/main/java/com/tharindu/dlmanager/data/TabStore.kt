package com.tharindu.dlmanager.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** A browser tab as it is kept between launches. An empty [url] is a tab on the start page. */
data class SavedTab(val id: Long, val url: String, val title: String)

class TabStore(context: Context) {
    private val store = context.applicationContext.getSharedPreferences("browser_tabs", Context.MODE_PRIVATE)

    fun tabs(): List<SavedTab> = runCatching {
        val array = JSONArray(store.getString("tabs", "[]"))
        (0 until array.length()).map {
            val item = array.getJSONObject(it)
            SavedTab(item.getLong("id"), item.getString("url"), item.getString("title"))
        }
    }.getOrDefault(emptyList())

    fun active(): Long = store.getLong("active", -1L)

    fun save(tabs: List<SavedTab>, active: Long) {
        val array = JSONArray()
        tabs.forEach { array.put(JSONObject().put("id", it.id).put("url", it.url).put("title", it.title)) }
        store.edit().putString("tabs", array.toString()).putLong("active", active).apply()
    }
}
