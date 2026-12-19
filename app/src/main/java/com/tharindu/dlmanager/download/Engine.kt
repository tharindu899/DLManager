package com.tharindu.dlmanager.download

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A byte range of the file. end is inclusive, -1 when the size is unknown. */
class Segment(val start: Long, val end: Long, done: Long = 0) {
    @Volatile var done: Long = done
    val length: Long get() = if (end < 0) -1 else end - start + 1

    companion object {
        fun encode(list: List<Segment>) = list.joinToString(";") { "${it.start},${it.end},${it.done}" }
        fun decode(text: String): List<Segment> = text.split(";").filter { it.isNotBlank() }.map {
            val (s, e, d) = it.split(",").map(String::toLong)
            Segment(s, e, d)
        }
        fun split(total: Long, parts: Int): List<Segment> {
            if (total <= 0) return listOf(Segment(0, -1))
            // Small files do not benefit from many connections.
            val n = parts.toLong().coerceIn(1, maxOf(1, total / (256 * 1024))).toInt()
            val size = total / n
            return List(n) { i -> Segment(i * size, if (i == n - 1) total - 1 else (i + 1) * size - 1) }
        }
    }
}

data class Probe(
    val total: Long,
    val resumable: Boolean,
    val fileName: String,
    val contentType: String?,
    val etag: String?
)

/** Extra request headers (cookies, referer) stored as "Name: value" lines. */
object RequestHeaders {
    fun encode(headers: Map<String, String>) =
        headers.entries.joinToString("\n") { "${it.key}: ${it.value.replace("\r", "").replace("\n", "")}" }

    fun decode(text: String): Map<String, String> = text.lines().filter { ": " in it }
        .associate { it.substringBefore(": ") to it.substringAfter(": ") }
}

/** One speed limit shared by every connection of every download. */
object RateLimiter {
    @Volatile var bytesPerSecond = 0L
    private var freeAt = 0L

    /** Largest read that keeps the limit smooth. */
    fun chunk(max: Int): Int {
        val rate = bytesPerSecond
        return if (rate <= 0) max else (rate / 20).coerceIn(1_024L, max.toLong()).toInt()
    }

    suspend fun take(bytes: Int) {
        val rate = bytesPerSecond
        if (rate <= 0) return
        val wait = synchronized(this) {
            val now = System.nanoTime()
            freeAt = maxOf(freeAt, now) + bytes * 1_000_000_000L / rate
            freeAt - now
        }
        delay(wait / 1_000_000)
    }
}

/** Errors that will not be fixed by retrying. */
class FatalDownloadException(message: String) : IOException(message)

object Engine {
    private const val AGENT = "Mozilla/5.0 (Linux; Android) DLManager"
    private const val RETRIES = 3

    /**
     * Gives the browser's cookies for a link. Only used for downloads that started in the browser,
     * and only for hosts of the same site: Google Drive moves a download between google.com and
     * googleusercontent.com, and the file is only served with the signed-in cookies.
     */
    @Volatile var cookieSource: ((String) -> String?)? = null

    private fun family(host: String): String {
        val h = host.lowercase()
        if (h.endsWith("google.com") || h.endsWith("googleusercontent.com") || h.endsWith("googleapis.com")) return "google"
        return h.split('.').takeLast(2).joinToString(".")
    }

    private fun open(
        url: String,
        headers: Map<String, String>,
        range: String?,
        ifRange: String? = null
    ): HttpURLConnection {
        var current = url
        val origin = URL(url)
        repeat(8) {
            val conn = URL(current).openConnection() as? HttpURLConnection
                ?: throw FatalDownloadException("Only http and https links work")
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("User-Agent", AGENT)
            conn.setRequestProperty("Accept-Encoding", "identity")
            val target = URL(current)
            // Never hand cookies to another host, or from https down to http.
            val trusted = target.host == origin.host && (origin.protocol != "https" || target.protocol == "https")
            headers.forEach { (name, value) ->
                if (trusted || !name.equals("Cookie", ignoreCase = true)) conn.setRequestProperty(name, value)
            }
            // A redirect to another host of the same site needs that host's cookies, not the first one's.
            val fromBrowser = headers.keys.any { it.equals("Cookie", ignoreCase = true) }
            if (fromBrowser && !trusted && target.protocol == "https" && family(target.host) == family(origin.host)) {
                cookieSource?.invoke(current)?.takeIf { it.isNotBlank() }?.let { conn.setRequestProperty("Cookie", it) }
            }
            if (range != null) conn.setRequestProperty("Range", range)
            if (ifRange != null) conn.setRequestProperty("If-Range", ifRange)
            val code = conn.responseCode
            if (code !in listOf(301, 302, 303, 307, 308)) return conn
            val location = conn.getHeaderField("Location")
                ?: throw FatalDownloadException("Redirect without a target")
            conn.disconnect()
            current = URL(URL(current), location).toString()
        }
        throw FatalDownloadException("Too many redirects")
    }

    private fun decode(s: String) =
        runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)

    private fun query(url: String, key: String): String? = url.substringBefore('#')
        .substringAfter('?', "").split('&')
        .firstOrNull { it.startsWith("$key=") }?.substringAfter('=')?.let(::decode)

    /**
     * Some web apps hand out "/__dl/name?u=<real link>&n=<name>" links that only their service
     * worker understands: the server itself answers 404. Returns the real link.
     */
    fun unwrap(url: String): String {
        if ("/__dl/" !in url.substringBefore('?')) return url
        return query(url, "u")?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: url
    }

    /** The file name carried by a wrapped link. */
    private fun wrappedName(url: String): String? =
        if (unwrap(url) == url) null else query(url, "n")?.takeIf { it.isNotBlank() }?.let(::sanitize)

    /** A wrapped link is fetched by the web app, so send the Origin its worker would send. */
    private fun withOrigin(url: String, headers: Map<String, String>): Map<String, String> {
        if (unwrap(url) == url) return headers
        val page = URL(url)
        val origin = "${page.protocol}://${page.authority}"
        return headers + mapOf("Origin" to origin, "Referer" to "$origin/")
    }

    private val resolved = java.util.concurrent.ConcurrentHashMap<String, Pair<String, Long>>()

    /**
     * The link to really fetch. Drive links are turned into direct ones, and when Drive answers with
     * its "can't scan for viruses" page the link behind its Download anyway button is used.
     */
    private fun resolve(link: String, headers: Map<String, String>): String {
        val url = unwrap(link)
        if (!GoogleDrive.isDrive(url)) return url
        if (GoogleDrive.isFolder(url)) throw FatalDownloadException("A Drive folder cannot be downloaded. Open a file inside it.")
        var current = GoogleDrive.directFor(url) ?: return url
        resolved[current]?.let { (done, at) -> if (System.currentTimeMillis() - at < 5 * 60_000) return done }
        val start = current
        repeat(3) {
            val conn = open(current, headers, null)
            try {
                val type = conn.contentType?.substringBefore(';')?.trim()?.lowercase()
                if (conn.responseCode == 200 && type == "text/html") {
                    val html = conn.inputStream.bufferedReader().use { r ->
                        val buf = CharArray(8192)
                        val out = StringBuilder()
                        while (out.length < 400_000) {
                            val n = r.read(buf)
                            if (n < 0) break
                            out.append(buf, 0, n)
                        }
                        out.toString()
                    }
                    current = GoogleDrive.confirmLink(html)
                        ?: throw FatalDownloadException(GoogleDrive.reason(html))
                } else {
                    resolved[start] = current to System.currentTimeMillis()
                    return current
                }
            } finally {
                conn.disconnect()
            }
        }
        throw FatalDownloadException("Google Drive kept asking for confirmation")
    }

    fun probe(link: String, pageHeaders: Map<String, String> = emptyMap()): Probe {
        val headers = withOrigin(link, pageHeaders)
        val url = resolve(link, headers)
        var conn = open(url, headers, "bytes=0-0")
        if (conn.responseCode == 416) {
            conn.disconnect()
            conn = open(url, headers, null)
        }
        try {
            val code = conn.responseCode
            if (code != 200 && code != 206) throw FatalDownloadException("Server error $code")
            val rangeTotal = conn.getHeaderField("Content-Range")?.substringAfter('/')?.toLongOrNull()
            val total = if (code == 206) rangeTotal ?: -1L
                else conn.getHeaderField("Content-Length")?.toLongOrNull() ?: -1L
            return Probe(
                total = total,
                resumable = code == 206 && total > 0,
                fileName = wrappedName(link) ?: fileName(conn.getHeaderField("Content-Disposition"), conn.url.toString()),
                contentType = conn.contentType?.substringBefore(';')?.trim(),
                etag = conn.getHeaderField("ETag")?.takeUnless { it.startsWith("W/") }
            )
        } finally {
            conn.disconnect()
        }
    }

    fun fileName(disposition: String?, url: String): String {
        fun unescape(s: String) = runCatching { URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") }.getOrDefault(s)
        val fromHeader = disposition?.let { d ->
            Regex("filename\\*=(?:UTF-8'')?([^;]+)", RegexOption.IGNORE_CASE).find(d)
                ?.groupValues?.get(1)?.let { unescape(it.trim().trim('"')) }
                ?: Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(d)?.groupValues?.get(1)
        }
        val fromUrl = unescape(url.substringBefore('?').substringBefore('#').substringAfterLast('/'))
        return sanitize(fromHeader ?: fromUrl)
    }

    private val GENERIC = setOf("video", "audio", "download", "index", "file", "stream", "playlist", "master", "movie")

    /** A name like "video.mkv" says nothing, so a page title is used instead when there is one. */
    fun betterName(name: String, title: String): String {
        val ext = name.substringAfterLast('.', "")
        val base = name.substringBeforeLast('.').lowercase()
        val clean = title.trim()
        if (base !in GENERIC || clean.length < 3) return name
        return sanitize(clean) + if (ext.isNotEmpty()) ".$ext" else ""
    }

    fun sanitize(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim().trimStart('.').takeLast(120)
            .ifBlank { "download" }

    /** Downloads every unfinished segment into [file]. Cancelling the coroutine pauses. */
    suspend fun download(
        link: String,
        file: File,
        segments: List<Segment>,
        resumable: Boolean,
        etag: String?,
        pageHeaders: Map<String, String> = emptyMap()
    ) {
        val headers = withOrigin(link, pageHeaders)
        val url = withContext(Dispatchers.IO) { resolve(link, headers) }
        coroutineScope {
            segments.forEach { seg ->
                if (seg.length >= 0 && seg.done >= seg.length) return@forEach
                launch(Dispatchers.IO) { segment(url, file, seg, resumable, etag, headers) }
            }
        }
    }

    private suspend fun segment(
        url: String,
        file: File,
        seg: Segment,
        resumable: Boolean,
        etag: String?,
        headers: Map<String, String>
    ) {
        var failures = 0
        while (true) {
            val before = seg.done
            try {
                transfer(url, file, seg, resumable, etag, headers)
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: FatalDownloadException) {
                throw e
            } catch (e: IOException) {
                if (seg.done > before) failures = 0
                if (++failures > RETRIES) throw e
                delay(1_000L * failures)
            }
        }
    }

    private suspend fun transfer(
        url: String,
        file: File,
        seg: Segment,
        resumable: Boolean,
        etag: String?,
        headers: Map<String, String>
    ) =
        coroutineScope {
            // Without range support a retry has to start over.
            if (!resumable) seg.done = 0
            val from = seg.start + seg.done
            val range = if (resumable) "bytes=$from-${seg.end}" else null
            val conn = open(url, headers, range, if (resumable) etag else null)
            try {
                val code = conn.responseCode
                val expected = if (resumable) 206 else 200
                if (code != expected) {
                    if (resumable && code == 200) throw FatalDownloadException("File changed on the server")
                    if (code in 400..499 && code != 408 && code != 429) {
                        throw FatalDownloadException("Server error $code")
                    }
                    throw IOException("Server error $code")
                }
                RandomAccessFile(file, "rw").use { out ->
                    if (!resumable) out.setLength(0)
                    out.seek(from)
                    val buffer = ByteArray(64 * 1024)
                    conn.inputStream.use { input ->
                        while (true) {
                            ensureActive()
                            val left = if (seg.length < 0) Long.MAX_VALUE else seg.length - seg.done
                            if (left <= 0) break
                            val read = input.read(buffer, 0, minOf(left, RateLimiter.chunk(buffer.size).toLong()).toInt())
                            if (read < 0) break
                            out.write(buffer, 0, read)
                            seg.done += read
                            RateLimiter.take(read)
                        }
                    }
                }
                if (seg.length >= 0 && seg.done < seg.length) throw IOException("Connection closed early")
            } finally {
                conn.disconnect()
            }
        }
}
