package com.tharindu.dlmanager

import android.app.Application
import com.tharindu.dlmanager.data.AppDatabase
import kotlinx.coroutines.runBlocking

class DLApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // A new process means nothing is downloading: show leftovers as paused.
        runBlocking { AppDatabase.get(this@DLApp).downloads().pauseAll() }
    }
}
