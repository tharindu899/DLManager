package com.example.paperdl.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.paperdl.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Checks GitHub Releases of BuildConfig.UPDATE_REPO and installs the newest APK. */
object Updater {
    class Release(val tag: String, val name: String, val notes: String, val apkUrl: String, val size: Long, val sha256: String?)

    val repoConfigured: Boolean get() = BuildConfig.UPDATE_REPO.isNotBlank()

    suspend fun latest(): Release? = withContext(Dispatchers.IO) {
        if (!repoConfigured) throw IOException("Update repo is not configured in this build")
        val c = URL("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/latest").openConnection() as HttpURLConnection
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.connectTimeout = 15_000
        c.readTimeout = 15_000
        try {
            if (c.responseCode == 404) return@withContext null
            if (c.responseCode !in 200..299) throw IOException("GitHub returned HTTP ${c.responseCode}")
            val o = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val assets = o.getJSONArray("assets")
            var apk: JSONObject? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.getString("name").endsWith(".apk")) { apk = a; break }
            }
            if (apk == null) return@withContext null
            val digest = if (apk.isNull("digest")) "" else apk.optString("digest")
            Release(
                tag = o.getString("tag_name"),
                name = o.optString("name"),
                notes = if (o.isNull("body")) "" else o.optString("body"),
                apkUrl = apk.getString("browser_download_url"),
                size = apk.optLong("size"),
                sha256 = digest.removePrefix("sha256:").ifBlank { null },
            )
        } finally {
            c.disconnect()
        }
    }

    fun isNewer(tag: String, current: String = BuildConfig.VERSION_NAME): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val a = parts(tag)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    suspend fun download(ctx: Context, r: Release, onProgress: (Long, Long) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "updates").also { it.mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, "update-${r.tag}.apk")
        var u = r.apkUrl
        var c: HttpURLConnection
        var hops = 0
        while (true) {
            c = URL(u).openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            val code = c.responseCode
            if (code in 300..399 && hops++ < 8) {
                u = URL(URL(u), c.getHeaderField("Location") ?: throw IOException("Bad redirect")).toString()
                c.disconnect()
            } else break
        }
        try {
            if (c.responseCode !in 200..299) throw IOException("Download failed (HTTP ${c.responseCode})")
            val total = if (c.contentLengthLong > 0) c.contentLengthLong else r.size
            val md = MessageDigest.getInstance("SHA-256")
            var done = 0L
            var lastReport = 0L
            c.inputStream.use { input ->
                out.outputStream().use { os ->
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        os.write(buf, 0, n)
                        md.update(buf, 0, n)
                        done += n
                        val now = System.currentTimeMillis()
                        if (now - lastReport > 200) { lastReport = now; onProgress(done, total) }
                    }
                }
            }
            onProgress(done, total)
            val hex = md.digest().joinToString("") { "%02x".format(it) }
            if (r.sha256 != null && !hex.equals(r.sha256, ignoreCase = true)) {
                out.delete()
                throw IOException("Checksum mismatch – the file was not installed")
            }
            out
        } finally {
            c.disconnect()
        }
    }

    /** Returns false if the user first has to allow installs from this app (settings screen is opened). */
    fun install(ctx: Context, apk: File): Boolean {
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return false
        }
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(FileActions.uri(ctx, apk), "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        return true
    }
}
