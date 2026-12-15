package com.tharindu.dlmanager

import android.app.Application
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.ui.AppTheme
import com.tharindu.dlmanager.download.Scheduler
import kotlinx.coroutines.runBlocking

class DLApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppTheme.mode = Prefs(this).theme
        runBlocking {
            // A new process means nothing is downloading: show leftovers as paused.
            AppDatabase.get(this@DLApp).downloads().pauseAll()
            Scheduler.apply(this@DLApp)
        }
    }
}
