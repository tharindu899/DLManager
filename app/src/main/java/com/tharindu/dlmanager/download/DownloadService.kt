package com.tharindu.dlmanager.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.BatteryManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.tharindu.dlmanager.MainActivity
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.DownloadType
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.data.Status
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<Long, Job>()
    private val mutex = Mutex()
    private var handledStartId = 0
    private lateinit var wakeLock: PowerManager.WakeLock
    private val dao by lazy { AppDatabase.get(this).downloads() }
    private val prefs by lazy { Prefs(this) }
    private val connectivity by lazy { getSystemService(ConnectivityManager::class.java) }
    @Volatile private var onWifi = false
    @Volatile private var waiting = false
    @Volatile private var charging = true
    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            charging = intent.action == Intent.ACTION_POWER_CONNECTED
            scope.launch { mutex.withLock { pump() } }
        }
    }
    private val titles = ConcurrentHashMap<Long, String>()
    private val percents = ConcurrentHashMap<Long, Int>()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) =
            networkChanged(isWifi(capabilities))

        override fun onLost(network: Network) = networkChanged(false)
    }

    // A VPN over Wi-Fi still reports the Wi-Fi transport, even when it calls itself metered.
    private fun isWifi(capabilities: NetworkCapabilities?) = capabilities != null &&
        (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))

    private fun networkChanged(wifi: Boolean) {
        if (wifi == onWifi) return
        onWifi = wifi
        scope.launch { mutex.withLock { pump() } }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).apply {
            createNotificationChannel(NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_LOW))
            createNotificationChannel(NotificationChannel(DONE_CHANNEL, "Finished downloads", NotificationManager.IMPORTANCE_DEFAULT))
        }
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dlmanager:download")
        wakeLock.setReferenceCounted(false)
        onWifi = isWifi(connectivity.activeNetwork?.let { connectivity.getNetworkCapabilities(it) })
        connectivity.registerDefaultNetworkCallback(networkCallback)
        charging = getSystemService(BatteryManager::class.java).isCharging
        ContextCompat.registerReceiver(
            this, powerReceiver,
            IntentFilter().apply { addAction(Intent.ACTION_POWER_CONNECTED); addAction(Intent.ACTION_POWER_DISCONNECTED) },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        // Combined speed for the home screen graph, one sample per second.
        scope.launch {
            while (true) {
                delay(1_000)
                totalHistory.update { (it + speeds.value.values.sum()).takeLast(60) }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        foreground()
        val action = intent?.action
        val id = intent?.getLongExtra(EXTRA_ID, -1) ?: -1
        val deleteFile = intent?.getBooleanExtra(EXTRA_DELETE_FILE, false) ?: false
        scope.launch {
            mutex.withLock {
                when (action) {
                    ACTION_PAUSE -> { dao.pause(id); jobs[id]?.cancel() }
                    ACTION_PAUSE_ALL -> { dao.pauseAll(); jobs.values.forEach { it.cancel() } }
                    ACTION_RESUME -> dao.queue(id)
                    ACTION_RESUME_ALL -> dao.resumeAll()
                    ACTION_REMOVE -> remove(id, deleteFile)
                    ACTION_SCHEDULE_START -> dao.startScheduled()
                    ACTION_SCHEDULE_STOP -> {
                        dao.stopScheduled()
                        jobs.forEach { (jobId, job) -> if (dao.get(jobId)?.status == Status.PAUSED) job.cancel() }
                    }
                }
                handledStartId = maxOf(handledStartId, startId)
                Scheduler.apply(this@DownloadService)
                pump()
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun remove(id: Long, deleteFile: Boolean) {
        jobs[id]?.cancelAndJoin()
        val row = dao.get(id) ?: return
        Storage.partFile(this, id).delete()
        Storage.torrentFile(this, id).delete()
        Storage.torrentDir(this, id).deleteRecursively()
        if (deleteFile) row.savedUri?.let { Storage.delete(this, it) }
        dao.delete(id)
    }

    /** Starts queued downloads and stops the service when there is nothing left. Call under [mutex]. */
    private suspend fun pump() {
        RateLimiter.bytesPerSecond = prefs.speedLimitKb * 1024L
        TorrentEngine.setLimit(prefs.speedLimitKb * 1024L)
        val allowed = (!prefs.wifiOnly || onWifi) && (!prefs.chargingOnly || charging)
        if (!allowed) {
            // Put running downloads back in the queue until the conditions are met again.
            jobs.forEach { (id, job) -> dao.requeue(id); job.cancel() }
        }
        while (allowed && jobs.size < prefs.maxActive) {
            val next = dao.queued().firstOrNull { it.id !in jobs.keys } ?: break
            if (dao.activate(next.id) == 0) continue
            val job = scope.launch(start = CoroutineStart.LAZY) { run(next.id) }
            jobs[next.id] = job
            job.invokeOnCompletion {
                scope.launch {
                    mutex.withLock {
                        jobs.remove(next.id, job)
                        titles.remove(next.id)
                        percents.remove(next.id)
                        speeds.update { it - next.id }
                        torrentStats.update { it - next.id }
                        history.update { it - next.id }
                        pump()
                    }
                }
            }
            job.start()
        }
        waiting = !allowed && dao.queued().isNotEmpty()
        if (waiting) {
            if (wakeLock.isHeld) wakeLock.release()
            foreground()
        } else if (jobs.isEmpty()) {
            if (wakeLock.isHeld) wakeLock.release()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf(handledStartId)
        } else {
            wakeLock.acquire(6 * 60 * 60 * 1000L)
            foreground()
        }
    }

    private suspend fun run(id: Long) {
        val first = dao.get(id) ?: return
        if (first.kind == DownloadType.TORRENT) {
            runTorrent(id, first)
            return
        }
        var segments: List<Segment> = emptyList()
        // Bytes and time already added to the statistics.
        var counted = 0L
        var mark = SystemClock.elapsedRealtime()
        try {
            val item = dao.get(id) ?: return
            titles[id] = item.fileName
            val part = Storage.partFile(this, id)
            segments = Segment.decode(item.segments)
            var resumable = item.resumable
            var etag = item.etag
            val headers = RequestHeaders.decode(item.headers)
            if (!part.exists()) segments.forEach { it.done = 0 }
            counted = segments.sumOf { it.done }

            coroutineScope {
                val ticker = launch {
                    while (true) {
                        delay(1_000)
                        val done = segments.sumOf { it.done }
                        val rate = (done - counted).coerceAtLeast(0)
                        speeds.update { it + (id to rate) }
                        history.update { it + (id to (it[id].orEmpty() + rate).takeLast(60)) }
                        counted = done
                        percents[id] = if (segments.sumOf { it.length }.let { t -> t > 0 }) (done * 100 / segments.sumOf { it.length }).toInt() else 0
                        prefs.addTodayBytes(rate)
                        val now = SystemClock.elapsedRealtime()
                        dao.addTime(id, now - mark, rate)
                        mark = now
                        // Before the server is probed there is no plan to save.
                        if (segments.isNotEmpty()) dao.progress(id, done, Segment.encode(segments))
                        foreground()
                    }
                }
                try {
                    var failures = 0
                    while (true) {
                        val before = segments.sumOf { it.done }
                        try {
                            if (segments.isEmpty()) {
                                val probe = Engine.probe(item.url, headers)
                                resumable = probe.resumable
                                etag = probe.etag
                                segments = Segment.split(probe.total, if (resumable) item.threads else 1)
                                dao.setPlan(id, probe.total, resumable, etag, Segment.encode(segments))
                            }
                            if (!resumable) segments.forEach { it.done = 0 }
                            Engine.download(item.url, part, segments, resumable, etag, headers)
                            break
                        } catch (e: FatalDownloadException) {
                            throw e
                        } catch (e: IOException) {
                            if (segments.sumOf { it.done } > before) failures = 0
                            if (!prefs.autoResume || ++failures > 30) throw e
                            // 5s, 10s, 20s, 40s, then every minute.
                            delay(minOf(5_000L shl (failures - 1).coerceIn(0, 4), 60_000L))
                        }
                    }
                } finally {
                    ticker.cancel()
                }
            }
            withContext(NonCancellable) {
                val size = segments.sumOf { it.done }
                dao.progress(id, size, Segment.encode(segments))
                if (!part.exists()) part.createNewFile()
                val saved = Storage.publish(this@DownloadService, part, item.fileName)
                dao.complete(id, saved, size)
                notifyFinished(id, item.fileName, true, null, saved)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            dao.fail(id, e.message ?: e.javaClass.simpleName)
            notifyFinished(id, titles[id] ?: "Download", false, e.message, null)
        } finally {
            withContext(NonCancellable) {
                // The part of a second after the last tick.
                prefs.addTodayBytes(segments.sumOf { it.done } - counted)
                dao.addTime(id, SystemClock.elapsedRealtime() - mark, 0)
                if (segments.isNotEmpty()) {
                    val current = dao.get(id)
                    if (current != null && current.status != Status.DONE) {
                        dao.progress(id, segments.sumOf { it.done }, Segment.encode(segments))
                    }
                }
            }
        }
    }

    /** Downloads the chosen files of a torrent, then moves them to the Download folder. */
    private suspend fun runTorrent(id: Long, item: Download) {
        var mark = SystemClock.elapsedRealtime()
        try {
            titles[id] = item.fileName
            val source = Storage.torrentFile(this, id)
            if (!source.exists()) throw FatalDownloadException("The torrent data is missing. Add it again")
            val bytes = source.readBytes()
            val selected = item.files.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
            val dir = Storage.torrentDir(this, id)
            TorrentEngine.setLimit(prefs.speedLimitKb * 1024L)
            val handle = withContext(Dispatchers.IO) { TorrentEngine.start(bytes, dir, selected) }
            var wanted = item.total
            try {
                while (true) {
                    delay(1_000)
                    val status = handle.status()
                    val done = status.totalWantedDone()
                    if (status.totalWanted() > 0) wanted = status.totalWanted()
                    val rate = status.downloadPayloadRate().toLong().coerceAtLeast(0)
                    speeds.update { it + (id to rate) }
                    history.update { it + (id to (it[id].orEmpty() + rate).takeLast(60)) }
                    percents[id] = if (wanted > 0) (done * 100 / wanted).toInt().coerceIn(0, 100) else 0
                    prefs.addTodayBytes(rate)
                    val now = SystemClock.elapsedRealtime()
                    dao.addTime(id, now - mark, rate)
                    mark = now
                    val trackerUrls = runCatching { handle.trackers().map { it.url() } }.getOrDefault(emptyList())
                    torrentStats.update {
                        it + (id to TorrentStats(
                            status.state().name,
                            status.numSeeds(),
                            (status.numPeers() - status.numSeeds()).coerceAtLeast(0),
                            status.numComplete(),
                            status.numIncomplete(),
                            status.uploadPayloadRate().toLong(),
                            trackerUrls
                        ))
                    }
                    dao.setPlan(id, wanted, true, null, "")
                    dao.progress(id, done, "")
                    foreground()
                    if (status.isFinished || (wanted > 0 && done >= wanted)) break
                }
            } finally {
                TorrentEngine.release(handle)
            }
            withContext(NonCancellable) {
                var firstUri: String? = null
                withContext(Dispatchers.IO) {
                    TorrentEngine.parse(bytes).files.filter { it.index in selected }.forEach { f ->
                        val file = File(dir, f.path)
                        if (file.exists()) {
                            val uri = Storage.publish(
                                this@DownloadService, file, file.name, f.path.substringBeforeLast('/', "")
                            )
                            if (firstUri == null) firstUri = uri
                        }
                    }
                }
                val saved = firstUri ?: throw IOException("The files were not found after downloading")
                dir.deleteRecursively()
                dao.complete(id, saved, wanted)
                notifyFinished(id, item.fileName, true, null, saved)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            dao.fail(id, e.message ?: e.javaClass.simpleName)
            notifyFinished(id, titles[id] ?: "Torrent", false, e.message, null)
        } finally {
            withContext(NonCancellable) { dao.addTime(id, SystemClock.elapsedRealtime() - mark, 0) }
        }
    }

    private fun foreground() {
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val pauseAll = PendingIntent.getService(
            this, 1, Intent(this, DownloadService::class.java).setAction(ACTION_PAUSE_ALL),
            PendingIntent.FLAG_IMMUTABLE
        )
        val average = if (percents.isEmpty()) 0 else percents.values.sum() / percents.size
        val lines = jobs.keys.take(5).map { "${percents[it] ?: 0}%  ${titles[it] ?: "…"}" }
        val inbox = NotificationCompat.InboxStyle().also { style -> lines.forEach { style.addLine(it) } }
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(if (waiting) "Waiting for Wi-Fi or charger" else "Downloading ${jobs.size.coerceAtLeast(1)}")
            .setContentText(if (waiting) "Downloads are queued" else "${formatBytes(speeds.value.values.sum())}/s")
            .apply {
                if (!waiting && lines.isNotEmpty()) setStyle(inbox)
                if (!waiting) setProgress(100, average, percents.isEmpty())
            }
            .setContentIntent(open)
            .addAction(android.R.drawable.ic_media_pause, "Pause all", pauseAll)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun notifyFinished(id: Long, name: String, ok: Boolean, error: String?, uri: String?) {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val note = NotificationCompat.Builder(this, DONE_CHANNEL)
            .setSmallIcon(if (ok) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error)
            .setContentTitle(if (ok) "Download finished" else "Download failed")
            .setContentText(if (ok) name else "$name: ${error ?: "error"}")
            .setContentIntent(open)
            .setAutoCancel(true)
            .apply {
                if (ok && uri != null) {
                    val view = Intent(Intent.ACTION_VIEW)
                        .setDataAndType(Uri.parse(uri), Storage.mime(name))
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addAction(
                        android.R.drawable.ic_menu_view, "Open",
                        PendingIntent.getActivity(this@DownloadService, (1000 + id % 100000).toInt(), view, PendingIntent.FLAG_IMMUTABLE)
                    )
                }
            }
            .build()
        runCatching { getSystemService(NotificationManager::class.java).notify(1000 + (id % 100000).toInt(), note) }
    }

    /** Android 15 limits how long a data sync service may run. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        scope.launch {
            dao.pauseAll()
            jobs.values.forEach { it.cancel() }
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        connectivity.unregisterNetworkCallback(networkCallback)
        runCatching { unregisterReceiver(powerReceiver) }
        if (wakeLock.isHeld) wakeLock.release()
        speeds.value = emptyMap()
        torrentStats.value = emptyMap()
        history.value = emptyMap()
        scope.cancel()
        TorrentEngine.stop()
        totalHistory.value = emptyList()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "downloads"
        private const val DONE_CHANNEL = "finished"
        private const val NOTIFICATION_ID = 1
        private const val EXTRA_ID = "id"
        private const val EXTRA_DELETE_FILE = "deleteFile"
        const val ACTION_SYNC = "sync"
        const val ACTION_PAUSE = "pause"
        const val ACTION_PAUSE_ALL = "pauseAll"
        const val ACTION_RESUME = "resume"
        const val ACTION_RESUME_ALL = "resumeAll"
        const val ACTION_REMOVE = "remove"
        const val ACTION_SCHEDULE_START = "scheduleStart"
        const val ACTION_SCHEDULE_STOP = "scheduleStop"

        /** Bytes per second for each running download. */
        val speeds = MutableStateFlow<Map<Long, Long>>(emptyMap())

        /** Seeds, leechers and trackers of each running torrent. */
        val torrentStats = MutableStateFlow<Map<Long, TorrentStats>>(emptyMap())

        /** Recent speeds for each running download, one per second. */
        val history = MutableStateFlow<Map<Long, List<Long>>>(emptyMap())

        /** Recent speed of all downloads together. */
        val totalHistory = MutableStateFlow<List<Long>>(emptyList())

        fun send(context: Context, action: String, id: Long = -1, deleteFile: Boolean = false) {
            val intent = Intent(context, DownloadService::class.java)
                .setAction(action)
                .putExtra(EXTRA_ID, id)
                .putExtra(EXTRA_DELETE_FILE, deleteFile)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
