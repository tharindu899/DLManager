package com.example.paperdl

import android.app.Application
import com.example.paperdl.data.AppSettings
import com.example.paperdl.data.DownloadEngine
import com.example.paperdl.data.Notifier

class PaperDlApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.init(this)
        settings = AppSettings(this)
        engine = DownloadEngine(this, settings)
    }

    companion object {
        lateinit var settings: AppSettings
        lateinit var engine: DownloadEngine
    }
}
