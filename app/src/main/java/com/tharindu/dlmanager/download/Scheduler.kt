package com.tharindu.dlmanager.download

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Prefs
import java.util.Calendar

/** Alarms that start and stop scheduled downloads. */
object Scheduler {
    fun inWindow(prefs: Prefs): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val start = prefs.startHour
        val end = prefs.endHour
        return if (start < end) hour in start until end else hour >= start || hour < end
    }

    fun label(hour: Int): String {
        val twelve = if (hour % 12 == 0) 12 else hour % 12
        return "$twelve ${if (hour < 12) "AM" else "PM"}"
    }

    private fun next(hour: Int): Long {
        val time = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (time.timeInMillis <= System.currentTimeMillis()) time.add(Calendar.DAY_OF_MONTH, 1)
        return time.timeInMillis
    }

    /** Sets the alarms while there are scheduled downloads, otherwise cancels them. */
    suspend fun apply(context: Context) {
        val app = context.applicationContext
        val needed = AppDatabase.get(app).downloads().scheduledCount() > 0
        val prefs = Prefs(app)
        set(app, DownloadService.ACTION_SCHEDULE_START, 2, if (needed) next(prefs.startHour) else null)
        set(app, DownloadService.ACTION_SCHEDULE_STOP, 3, if (needed) next(prefs.endHour) else null)
    }

    private fun set(context: Context, action: String, code: Int, at: Long?) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getForegroundService(
            context, code, Intent(context, DownloadService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        alarms.cancel(intent)
        if (at == null) return
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }
}

/** Starting the process is enough: DLApp sets the alarms again after a reboot or update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Unit
}
