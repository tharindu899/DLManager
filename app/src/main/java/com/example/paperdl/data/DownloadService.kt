package com.example.paperdl.data

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.paperdl.PaperDlApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Foreground service that keeps the process alive while downloads are running. */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val first = build(0, 0L, 0)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(ID, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(ID, first)
        }
        job?.cancel()
        job = scope.launch {
            PaperDlApp.engine.items.collect { list ->
                val active = list.filter { it.status == Status.DOWNLOADING }
                val pending = list.count { it.status == Status.QUEUED }
                if (active.isEmpty() && pending == 0) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    val total = active.sumOf { maxOf(it.total, 0L) }
                    val done = active.sumOf { it.downloaded }
                    val pct = if (total > 0) (done * 100 / total).toInt() else 0
                    getSystemService(NotificationManager::class.java)
                        .notify(ID, build(active.size, active.sumOf { it.speed }, pct))
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun build(count: Int, speed: Long, pct: Int): Notification {
        val title = if (count <= 1) "Downloading" else "Downloading $count files"
        val text = if (speed > 0) formatSpeed(speed) else "Starting…"
        return NotificationCompat.Builder(this, Notifier.CH_PROGRESS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(text)
            .setProgress(100, pct, count == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(Notifier.openAppIntent(this))
            .build()
    }

    companion object {
        private const val ID = 1001

        fun start(ctx: Context) {
            try {
                ContextCompat.startForegroundService(ctx, Intent(ctx, DownloadService::class.java))
            } catch (_: Exception) {
                // Starting a foreground service from the background can be refused; downloads still run while the app lives.
            }
        }
    }
}
