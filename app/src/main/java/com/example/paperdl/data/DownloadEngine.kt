package com.example.paperdl.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicLongArray

/**
 * Multi-connection HTTP downloader with resume, queue, Wi-Fi/schedule rules and a global speed limit.
 * State lives in [items]; it is persisted to filesDir/downloads.json.
 */
class DownloadEngine(private val ctx: Context, private val settings: AppSettings) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val dir: File = (ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: File(ctx.filesDir, "downloads"))
        .also { it.mkdirs() }
    private val saveFile = File(ctx.filesDir, "downloads.json")
    private val saveLock = Any()

    private val _items = MutableStateFlow(loadFromDisk())
    val items: StateFlow<List<DownloadItem>> = _items

    private val jobs = HashMap<String, Job>()
    private val liveMap = ConcurrentHashMap<String, Live>()
    private val limiter = RateLimiter { settings.speedLimitKb.value * 1024L }

    init {
        runCatching {
            val cm = ctx.getSystemService(ConnectivityManager::class.java)
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { enforce(); pump() }
                override fun onLost(network: Network) { enforce() }
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { enforce(); pump() }
            })
        }
        scope.launch { pump(); while (true) { delay(15_000); enforce(); pump() } }
    }

    // ---------------------------------------------------------------- public API

    fun file(item: DownloadItem): File = File(dir, item.name)

    fun freeBytes(): Long = runCatching { StatFs(dir.path).availableBytes }.getOrDefault(0L)

    fun add(
        url: String, name: String, connections: Int, startNow: Boolean, wifiOnly: Boolean,
        userAgent: String = "", cookie: String = "", referer: String = "",
    ): String {
        val id = UUID.randomUUID().toString()
        val safe = uniqueName(sanitize(name.ifBlank { "download" }))
        val now = System.currentTimeMillis()
        val item = DownloadItem(
            id = id, url = url, name = safe, status = Status.QUEUED, total = -1, downloaded = 0, speed = 0,
            connections = connections.coerceIn(1, 16), resumable = false, segs = emptyList(), speedHistory = emptyList(),
            error = null, createdAt = now, completedAt = 0, order = now, userAgent = userAgent, cookie = cookie,
            referer = referer, startNow = startNow, wifiOnly = wifiOnly,
        )
        _items.update { listOf(item) + it }
        persist()
        scope.launch { pump() }
        return id
    }

    fun pause(id: String) {
        stopJob(id)
        liveMap[id]?.let { snapshot(id, it, force = true) }
        update(id) {
            if (it.status == Status.DOWNLOADING || it.status == Status.QUEUED || it.status == Status.WAITING)
                it.copy(status = Status.PAUSED, speed = 0, error = null) else it
        }
        persist()
        scope.launch { pump() }
    }

    fun resume(id: String) {
        update(id) {
            if (it.status == Status.PAUSED || it.status == Status.FAILED)
                it.copy(status = Status.QUEUED, startNow = true, error = null) else it
        }
        persist()
        scope.launch { pump() }
    }

    fun remove(id: String) {
        stopJob(id)
        val item = get(id)
        _items.update { l -> l.filter { it.id != id } }
        liveMap.remove(id)
        if (item != null) runCatching { file(item).delete() }
        persist()
        scope.launch { pump() }
    }

    fun pauseAll() = _items.value.forEach { if (it.status != Status.COMPLETED && it.status != Status.FAILED) pause(it.id) }

    fun resumeAll() = _items.value.forEach { if (it.status == Status.PAUSED) resume(it.id) }

    fun moveToTop(id: String) {
        val min = _items.value.minOfOrNull { it.order } ?: 0L
        update(id) { it.copy(order = min - 1) }
        persist()
        scope.launch { pump() }
    }

    // ---------------------------------------------------------------- scheduling

    @Synchronized
    private fun pump() {
        var slots = settings.maxConcurrent.value - _items.value.count { it.status == Status.DOWNLOADING }
        val waiting = _items.value
            .filter { it.status == Status.QUEUED || it.status == Status.WAITING }
            .sortedBy { it.order }
        for (q in waiting) {
            val reason = blockReason(q)
            if (reason != null) {
                if (q.status != Status.WAITING || q.error != reason) update(q.id) { it.copy(status = Status.WAITING, error = reason) }
                continue
            }
            if (slots <= 0 && !q.startNow) {
                if (q.status == Status.WAITING) update(q.id) { it.copy(status = Status.QUEUED, error = null) }
                continue
            }
            start(q.id)
            slots--
        }
    }

    private fun enforce() {
        _items.value.filter { it.status == Status.DOWNLOADING }.forEach { item ->
            val reason = blockReason(item) ?: return@forEach
            stopJob(item.id)
            liveMap[item.id]?.let { snapshot(item.id, it, force = true) }
            update(item.id) { it.copy(status = Status.WAITING, error = reason, speed = 0) }
        }
    }

    private fun blockReason(item: DownloadItem): String? {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return "Waiting for network"
        val unmetered = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        if (item.wifiOnly && !unmetered) return "Waiting for Wi-Fi"
        if (!inSchedule()) return "Waiting for schedule"
        return null
    }

    private fun inSchedule(): Boolean {
        if (!settings.scheduleEnabled.value) return true
        val cal = Calendar.getInstance()
        val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val from = settings.scheduleFrom.value
        val to = settings.scheduleTo.value
        val dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Mon = 0 … Sun = 6
        var inWindow = false
        var dayIdx = dow
        if (from <= to) {
            inWindow = minutes in from until to
        } else if (minutes >= from) {
            inWindow = true
        } else if (minutes < to) {
            inWindow = true
            dayIdx = (dow + 6) % 7 // the window started yesterday
        }
        return inWindow && ((settings.scheduleDays.value shr dayIdx) and 1) == 1
    }

    // ---------------------------------------------------------------- running a download

    private fun start(id: String) {
        update(id) { it.copy(status = Status.DOWNLOADING, error = null, speed = 0) }
        DownloadService.start(ctx)
        val job = scope.launch {
            try {
                run(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(id, e.message ?: e.javaClass.simpleName)
            }
        }
        synchronized(jobs) { jobs[id] = job }
    }

    private fun stopJob(id: String) {
        synchronized(jobs) { jobs.remove(id) }?.cancel()
    }

    private fun fail(id: String, msg: String) {
        liveMap[id]?.let { snapshot(id, it, force = true) }
        update(id) { if (it.status == Status.DOWNLOADING) it.copy(status = Status.FAILED, error = msg, speed = 0) else it }
        persist()
        scope.launch { pump() }
    }

    private class Probe(val total: Long, val resumable: Boolean)

    private class Live(segs: List<Seg>) {
        val ends = LongArray(segs.size) { segs[it].end }
        val starts = LongArray(segs.size) { segs[it].start }
        val pos = AtomicLongArray(LongArray(segs.size) { segs[it].pos })
        var lastBytes = segs.sumOf { it.pos - it.start }
        var lastTime = SystemClock.elapsedRealtime()
        var ema = 0.0
        fun sum(): Long { var s = 0L; for (i in starts.indices) s += pos.get(i) - starts[i]; return s }
    }

    private suspend fun run(id: String) = coroutineScope {
        var item = get(id) ?: return@coroutineScope
        val file = File(dir, item.name)

        if (item.segs.isEmpty() || !item.resumable) {
            val p = withContext(Dispatchers.IO) { probe(item) }
            val canSplit = p.resumable && p.total > 0
            val n = if (canSplit && p.total >= 2L * 1024 * 1024) item.connections.coerceIn(1, 16) else 1
            val segs = if (canSplit) {
                val size = (p.total + n - 1) / n
                (0 until n).mapNotNull { i ->
                    val s = i * size
                    if (s >= p.total) null else Seg(s, minOf(p.total - 1, s + size - 1), s)
                }
            } else {
                listOf(Seg(0, if (p.total > 0) p.total - 1 else Long.MAX_VALUE, 0))
            }
            RandomAccessFile(file, "rw").use { it.setLength(if (canSplit) p.total else 0) }
            update(id) { it.copy(total = p.total, resumable = canSplit, segs = segs, downloaded = 0) }
            item = get(id) ?: return@coroutineScope
        }

        val live = Live(item.segs)
        liveMap[id] = live
        val ticker = launch {
            var k = 0
            while (isActive) {
                delay(500)
                snapshot(id, live, force = false)
                if (++k % 6 == 0) persist()
            }
        }
        try {
            item.segs.indices.map { i -> async(Dispatchers.IO) { worker(id, i, file, live) } }.awaitAll()
        } finally {
            ticker.cancel()
        }
        snapshot(id, live, force = false)
        val cur = get(id) ?: return@coroutineScope
        val sum = live.sum()
        if (cur.total > 0 && sum < cur.total) throw IOException("Download incomplete")
        val finalTotal = if (cur.total > 0) cur.total else sum
        update(id) {
            it.copy(
                status = Status.COMPLETED, total = finalTotal, downloaded = finalTotal, speed = 0,
                completedAt = System.currentTimeMillis(), segs = emptyList(), speedHistory = emptyList(), error = null,
            )
        }
        persist()
        get(id)?.let { Notifier.done(ctx, it, settings.notifyDone.value) }
        liveMap.remove(id)
        pump()
    }

    private suspend fun worker(id: String, idx: Int, file: File, live: Live) {
        val end = live.ends[idx]
        var fails = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            val pos0 = live.pos.get(idx)
            if (pos0 > end) return
            val item = get(id) ?: return
            val range = if (item.resumable) "bytes=$pos0-$end" else null
            try {
                val c = open(item.url, item, range)
                try {
                    val code = c.responseCode
                    if (item.resumable && code != 206) throw IOException("Server ignored range (HTTP $code)")
                    if (code !in 200..299) throw IOException("HTTP $code")
                    c.inputStream.use { input ->
                        RandomAccessFile(file, "rw").use { raf ->
                            raf.seek(pos0)
                            val buf = ByteArray(64 * 1024)
                            var pos = pos0
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val want = if (end == Long.MAX_VALUE) buf.size else minOf(buf.size.toLong(), end - pos + 1).toInt()
                                if (want <= 0) break
                                val n = input.read(buf, 0, want)
                                if (n < 0) break
                                limiter.acquire(n)
                                raf.write(buf, 0, n)
                                pos += n
                                live.pos.set(idx, pos)
                                fails = 0
                            }
                        }
                    }
                } finally {
                    c.disconnect()
                }
                if (end == Long.MAX_VALUE || live.pos.get(idx) > end) return
                throw IOException("Connection closed early")
            } catch (e: IOException) {
                if (++fails > 5) throw e
                delay(1500L * fails)
            }
        }
    }

    private fun snapshot(id: String, live: Live, force: Boolean) {
        val now = SystemClock.elapsedRealtime()
        val bytes = live.sum()
        val dt = (now - live.lastTime).coerceAtLeast(1)
        val inst = (bytes - live.lastBytes) * 1000.0 / dt
        live.ema = if (live.ema == 0.0) inst else live.ema * 0.6 + inst * 0.4
        live.lastBytes = bytes
        live.lastTime = now
        val speed = if (force) 0L else live.ema.toLong()
        update(id) { cur ->
            if (!force && cur.status != Status.DOWNLOADING) cur
            else cur.copy(
                downloaded = bytes, speed = speed,
                segs = cur.segs.mapIndexed { i, s -> if (i < live.starts.size) s.copy(pos = live.pos.get(i)) else s },
                speedHistory = if (force) cur.speedHistory else (cur.speedHistory + speed).takeLast(40),
            )
        }
    }

    // ---------------------------------------------------------------- HTTP

    private fun open(url: String, item: DownloadItem, range: String?): HttpURLConnection {
        var u = url
        repeat(8) {
            val c = URL(u).openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            c.setRequestProperty("User-Agent", item.userAgent.ifBlank { "Mozilla/5.0 (Linux; Android) PaperDownloader" })
            c.setRequestProperty("Accept-Encoding", "identity")
            if (item.cookie.isNotBlank()) c.setRequestProperty("Cookie", item.cookie)
            if (item.referer.isNotBlank()) c.setRequestProperty("Referer", item.referer)
            if (range != null) c.setRequestProperty("Range", range)
            val code = c.responseCode
            if (code in 300..399) {
                val loc = c.getHeaderField("Location") ?: throw IOException("Redirect without location")
                u = URL(URL(u), loc).toString()
                c.disconnect()
            } else {
                return c
            }
        }
        throw IOException("Too many redirects")
    }

    private fun probe(item: DownloadItem): Probe {
        val c = open(item.url, item, "bytes=0-0")
        try {
            val code = c.responseCode
            if (code == 206) {
                val total = c.getHeaderField("Content-Range")?.substringAfter('/')?.trim()?.toLongOrNull() ?: -1L
                return Probe(total, total > 0)
            }
            if (code in 200..299) return Probe(c.contentLengthLong.takeIf { it > 0 } ?: -1L, false)
            throw IOException("HTTP $code")
        } finally {
            c.disconnect()
        }
    }

    // ---------------------------------------------------------------- helpers + persistence

    private fun get(id: String): DownloadItem? = _items.value.firstOrNull { it.id == id }

    private fun update(id: String, f: (DownloadItem) -> DownloadItem) {
        _items.update { list -> list.map { if (it.id == id) f(it) else it } }
    }

    private fun sanitize(n: String) = n.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifEmpty { "download" }

    private fun uniqueName(name: String): String {
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "")
        var candidate = name
        var i = 1
        while (File(dir, candidate).exists() || _items.value.any { it.name == candidate }) {
            candidate = if (ext.isEmpty()) "$base ($i)" else "$base ($i).$ext"
            i++
        }
        return candidate
    }

    private fun persist() {
        val snapshot = _items.value
        synchronized(saveLock) {
            runCatching {
                val arr = JSONArray()
                snapshot.forEach { arr.put(it.toJson()) }
                val tmp = File(saveFile.parentFile, "downloads.json.tmp")
                tmp.writeText(arr.toString())
                tmp.renameTo(saveFile)
            }
        }
    }

    private fun loadFromDisk(): List<DownloadItem> = runCatching {
        if (!saveFile.exists()) return@runCatching emptyList<DownloadItem>()
        val arr = JSONArray(saveFile.readText())
        (0 until arr.length()).map { fromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun DownloadItem.toJson() = JSONObject().apply {
        put("id", id); put("url", url); put("name", name); put("status", status.name)
        put("total", total); put("downloaded", downloaded); put("connections", connections)
        put("resumable", resumable); put("error", error ?: ""); put("createdAt", createdAt)
        put("completedAt", completedAt); put("order", order); put("ua", userAgent)
        put("cookie", cookie); put("referer", referer); put("startNow", startNow); put("wifiOnly", wifiOnly)
        put("segs", JSONArray().also { a -> segs.forEach { s -> a.put(JSONArray(listOf(s.start, s.end, s.pos))) } })
    }

    private fun fromJson(o: JSONObject): DownloadItem {
        val segsJson = o.optJSONArray("segs") ?: JSONArray()
        val segs = (0 until segsJson.length()).map {
            val a = segsJson.getJSONArray(it)
            Seg(a.getLong(0), a.getLong(1), a.getLong(2))
        }
        val saved = runCatching { Status.valueOf(o.getString("status")) }.getOrDefault(Status.PAUSED)
        // A download that was running when the process died simply goes back in the queue.
        val status = if (saved == Status.DOWNLOADING || saved == Status.WAITING) Status.QUEUED else saved
        return DownloadItem(
            id = o.getString("id"), url = o.getString("url"), name = o.getString("name"), status = status,
            total = o.optLong("total", -1), downloaded = o.optLong("downloaded", 0), speed = 0,
            connections = o.optInt("connections", 8), resumable = o.optBoolean("resumable", false),
            segs = segs, speedHistory = emptyList(), error = o.optString("error").ifEmpty { null },
            createdAt = o.optLong("createdAt"), completedAt = o.optLong("completedAt"), order = o.optLong("order"),
            userAgent = o.optString("ua"), cookie = o.optString("cookie"), referer = o.optString("referer"),
            startNow = o.optBoolean("startNow"), wifiOnly = o.optBoolean("wifiOnly"),
        )
    }
}

/** Shares one global bytes/second budget between all connections (0 = unlimited). */
private class RateLimiter(private val limitProvider: () -> Long) {
    private val next = AtomicLong(0)

    suspend fun acquire(bytes: Int) {
        val limit = limitProvider()
        if (limit <= 0) return
        val cost = bytes * 1_000_000_000L / limit
        val now = System.nanoTime()
        var startAt: Long
        while (true) {
            val cur = next.get()
            startAt = maxOf(cur, now)
            if (next.compareAndSet(cur, startAt + cost)) break
        }
        val waitMs = (startAt - now) / 1_000_000
        if (waitMs > 0) delay(waitMs)
    }
}
