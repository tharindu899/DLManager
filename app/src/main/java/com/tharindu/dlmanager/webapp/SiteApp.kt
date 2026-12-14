package com.tharindu.dlmanager.webapp

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/** A website that can be pinned to the home screen and opened like an app. */
data class SiteApp(val name: String, val startUrl: String, val icon: Bitmap)

/** Run in the page; returns the manifest link, an icon link and the title. */
const val SITE_INFO_SCRIPT = "(function(){var m=document.querySelector('link[rel=\"manifest\"]');" +
    "var i=document.querySelector('link[rel=\"apple-touch-icon\"]')||document.querySelector('link[rel~=\"icon\"]');" +
    "return JSON.stringify({manifest:m?m.href:'',icon:i?i.href:'',title:document.title})})()"

private fun <T> fetch(url: String, read: (HttpURLConnection) -> T): T? = runCatching {
    val conn = URL(url).openConnection() as HttpURLConnection
    try {
        conn.connectTimeout = 8_000
        conn.readTimeout = 8_000
        if (conn.responseCode == 200) read(conn) else null
    } finally {
        conn.disconnect()
    }
}.getOrNull()

private fun resolve(base: String, path: String) = runCatching { URL(URL(base), path).toString() }.getOrNull()

private fun image(url: String): Bitmap? =
    fetch(url) { conn -> conn.inputStream.use { BitmapFactory.decodeStream(it) } }
        ?.let { Bitmap.createScaledBitmap(it, 192, 192, true) }

/** Used when a site has no icon Android can draw. */
private fun letterIcon(name: String): Bitmap {
    val bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFF171A21.toInt())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFB8F35A.toInt()
        textSize = 104f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    canvas.drawText(name.take(1).uppercase(), 96f, 96f - (paint.ascent() + paint.descent()) / 2, paint)
    return bitmap
}

/** Reads the web app manifest. Does network work: call off the main thread. */
fun loadSiteApp(pageUrl: String, pageInfo: JSONObject): SiteApp {
    val manifestUrl = pageInfo.optString("manifest")
    val manifest = if (manifestUrl.isEmpty()) null else fetch(manifestUrl) { conn ->
        JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
    }

    val name = listOf(
        manifest?.optString("short_name"), manifest?.optString("name"),
        pageInfo.optString("title"), Uri.parse(pageUrl).host
    ).firstOrNull { !it.isNullOrBlank() } ?: "Web app"

    // Only accept a start page on the same site.
    val start = manifest?.optString("start_url")?.takeIf { it.isNotBlank() }
        ?.let { resolve(manifestUrl, it) }
        ?.takeIf { Uri.parse(it).host == Uri.parse(pageUrl).host }
        ?: pageUrl

    // Largest bitmap icon in the manifest first, then the page's own icon.
    val icons = manifest?.optJSONArray("icons")
    val fromManifest = if (icons == null) emptyList() else (0 until icons.length())
        .map { icons.getJSONObject(it) }
        .filter { !it.optString("src").substringBefore('?').endsWith(".svg") }
        .sortedByDescending { it.optString("sizes").substringBefore('x').toIntOrNull() ?: 0 }
        .mapNotNull { resolve(manifestUrl, it.optString("src")) }
    val icon = (fromManifest.take(3) + pageInfo.optString("icon"))
        .filter { it.startsWith("http") }
        .firstNotNullOfOrNull(::image)
        ?: letterIcon(name)

    return SiteApp(name, start, icon)
}

/** Asks the launcher to add the shortcut; false when it does not support that. */
fun pinSiteApp(context: Context, app: SiteApp): Boolean {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
    val intent = Intent(context, WebAppActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        .setData(Uri.parse(app.startUrl))
    val shortcut = ShortcutInfoCompat.Builder(context, app.startUrl)
        .setShortLabel(app.name)
        .setIcon(IconCompat.createWithBitmap(app.icon))
        .setIntent(intent)
        .build()
    return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
}
