package com.tharindu.dlmanager.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class HistoryEntry(val url: String, val title: String, val time: Long)

/** Pages the browser has visited, newest first. Keeps the last [LIMIT]. */
class History(context: Context) {
    private val store = context.applicationContext.getSharedPreferences("history", Context.MODE_PRIVATE)

    fun all(): List<HistoryEntry> = runCatching {
        val array = JSONArray(store.getString("items", "[]"))
        (0 until array.length()).map {
            val item = array.getJSONObject(it)
            HistoryEntry(item.getString("url"), item.getString("title"), item.getLong("time"))
        }
    }.getOrDefault(emptyList())

    /** A page seen again moves to the top instead of being listed twice. */
    @Synchronized
    fun visit(url: String, title: String) {
        if (!(url.startsWith("http://") || url.startsWith("https://"))) return
        val name = title.trim().ifBlank { url }
        val rest = all().filter { it.url != url }
        save(listOf(HistoryEntry(url, name, System.currentTimeMillis())) + rest)
    }

    /** The title often arrives after the page: fill it in without changing the order. */
    @Synchronized
    fun retitle(url: String, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val items = all()
        if (items.none { it.url == url && it.title != clean }) return
        save(items.map { if (it.url == url) it.copy(title = clean) else it })
    }

    @Synchronized
    fun remove(url: String) = save(all().filter { it.url != url })

    @Synchronized
    fun clear() = save(emptyList())

    private fun save(items: List<HistoryEntry>) {
        val array = JSONArray()
        items.take(LIMIT).forEach {
            array.put(JSONObject().put("url", it.url).put("title", it.title).put("time", it.time))
        }
        store.edit().putString("items", array.toString()).apply()
    }

    private companion object { const val LIMIT = 400 }
}
