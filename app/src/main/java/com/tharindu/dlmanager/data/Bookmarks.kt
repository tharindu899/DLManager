package com.tharindu.dlmanager.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Bookmark(val url: String, val title: String)

/** Browser bookmarks, newest first. */
class Bookmarks(context: Context) {
    private val store = context.applicationContext.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)

    fun all(): List<Bookmark> = runCatching {
        val array = JSONArray(store.getString("items", "[]"))
        (0 until array.length()).map {
            val item = array.getJSONObject(it)
            Bookmark(item.getString("url"), item.getString("title"))
        }
    }.getOrDefault(emptyList())

    fun add(bookmark: Bookmark) = save(listOf(bookmark) + all().filter { it.url != bookmark.url })

    fun remove(url: String) = save(all().filter { it.url != url })

    private fun save(items: List<Bookmark>) {
        val array = JSONArray()
        items.forEach { array.put(JSONObject().put("url", it.url).put("title", it.title)) }
        store.edit().putString("items", array.toString()).apply()
    }
}
