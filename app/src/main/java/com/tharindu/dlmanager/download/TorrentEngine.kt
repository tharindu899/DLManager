package com.tharindu.dlmanager.download

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.libtorrent4j.Priority
import org.libtorrent4j.SessionManager
import org.libtorrent4j.TorrentHandle
import org.libtorrent4j.TorrentInfo

/** One file inside a torrent. [path] is relative and may contain folders. */
class TorrentFile(val index: Int, val path: String, val size: Long)

/** What a torrent contains. [bytes] is the .torrent data, [magnet] a link that identifies it. */
class TorrentMeta(val name: String, val files: List<TorrentFile>, val bytes: ByteArray, val magnet: String)

/** Live numbers of a running torrent. Swarm totals are -1 when no tracker has reported them. */
class TorrentStats(
    val state: String,
    val seeds: Int,
    val leechers: Int,
    val swarmSeeds: Int,
    val swarmLeechers: Int,
    val upload: Long,
    val trackers: List<String>
)

fun torrentStateLabel(state: String) = when (state) {
    "CHECKING_FILES", "CHECKING_RESUME_DATA" -> "Checking files"
    "DOWNLOADING_METADATA" -> "Getting info"
    "ALLOCATING" -> "Preparing"
    "DOWNLOADING" -> "Downloading"
    "FINISHED", "SEEDING" -> "Finished"
    else -> "Starting"
}

/** True for magnet links and for links to a .torrent file. */
fun isTorrentLink(link: String): Boolean {
    val text = link.trim()
    if (text.startsWith("magnet:", ignoreCase = true)) return true
    val web = text.startsWith("http://", ignoreCase = true) || text.startsWith("https://", ignoreCase = true)
    return web && text.substringBefore('#').substringBefore('?').endsWith(".torrent", ignoreCase = true)
}

/** Wraps libtorrent: reads torrents, starts and stops them. */
object TorrentEngine {
    private const val MAX_TORRENT_BYTES = 8 * 1024 * 1024
    private var manager: SessionManager? = null
    private val fetching = AtomicInteger(0)

    @Synchronized
    private fun session(): SessionManager {
        val current = manager
        if (current != null && current.isRunning) return current
        return SessionManager().also {
            it.start()
            manager = it
        }
    }

    /** Stops the engine, unless a magnet link is still being read. */
    @Synchronized
    fun stop() {
        if (fetching.get() > 0) return
        manager?.stop()
        manager = null
    }

    /** Bytes per second for all torrents together, 0 for no limit. Does nothing while stopped. */
    @Synchronized
    fun setLimit(bytesPerSecond: Long) {
        manager?.downloadRateLimit(bytesPerSecond.coerceIn(0, Int.MAX_VALUE.toLong()).toInt())
    }

    fun parse(bytes: ByteArray): TorrentMeta {
        val info = try {
            TorrentInfo.bdecode(bytes)
        } catch (e: Exception) {
            throw IOException("This is not a valid torrent")
        }
        val storage = info.files()
        val files = (0 until storage.numFiles())
            .map { TorrentFile(it, storage.filePath(it), storage.fileSize(it)) }
            // Padding files only align the pieces: they are not real files.
            .filterNot { it.path.startsWith(".pad/") || "/.pad/" in it.path }
        if (files.isEmpty()) throw IOException("The torrent has no files")
        return TorrentMeta(info.name(), files, bytes, info.makeMagnetUri())
    }

    /** Reads the torrent from [bytes], a magnet link or a link to a .torrent file. */
    suspend fun load(context: Context, link: String, bytes: ByteArray?): TorrentMeta = withContext(Dispatchers.IO) {
        val data = when {
            bytes != null -> bytes
            link.trim().startsWith("magnet:", ignoreCase = true) -> fetchMagnet(context, link.trim())
            else -> fetchFile(link.trim())
        }
        parse(data)
    }

    private fun fetchMagnet(context: Context, link: String): ByteArray {
        val dir = File(context.cacheDir, "magnet").apply { mkdirs() }
        fetching.incrementAndGet()
        try {
            return session().fetchMagnet(link, 60, dir)
                ?: throw IOException("No peers answered. Check the link or try again later")
        } finally {
            fetching.decrementAndGet()
        }
    }

    private fun fetchFile(link: String): ByteArray {
        val conn = URL(link).openConnection() as? HttpURLConnection
            ?: throw IOException("Only http and https links work")
        conn.connectTimeout = 15_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) DLManager")
        try {
            if (conn.responseCode !in 200..299) throw IOException("The server answered ${conn.responseCode}")
            val out = ByteArrayOutputStream()
            conn.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > MAX_TORRENT_BYTES) throw IOException("The .torrent file is too large")
                }
            }
            return out.toByteArray()
        } finally {
            conn.disconnect()
        }
    }

    /** Starts the torrent into [dir] and downloads only the files in [selected]. */
    fun start(bytes: ByteArray, dir: File, selected: Set<Int>): TorrentHandle {
        val info = TorrentInfo.bdecode(bytes)
        // The enum's names differ between versions: any level except IGNORE means "download".
        val wanted = Priority.values().first { it != Priority.IGNORE }
        val priorities = Array(info.numFiles()) { if (it in selected) wanted else Priority.IGNORE }
        val sm = session()
        dir.mkdirs()
        sm.download(info, dir)
        val handle = sm.find(info.infoHash()) ?: throw IOException("Could not start the torrent")
        handle.prioritizeFiles(priorities)
        handle.resume()
        return handle
    }

    /** Takes the torrent out of the engine. Downloaded data stays on disk. */
    fun release(handle: TorrentHandle) {
        runCatching { session().remove(handle) }
    }
}
