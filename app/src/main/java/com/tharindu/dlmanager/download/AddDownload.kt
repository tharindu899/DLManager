package com.tharindu.dlmanager.download

import android.content.Context
import android.widget.Toast
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.data.Status

/** Saves a new download and starts it, or leaves it for the scheduler. Call on the main thread. */
suspend fun addDownload(
    context: Context,
    url: String,
    name: String,
    threads: Int,
    headers: String,
    scheduled: Boolean
) {
    val now = !scheduled || Scheduler.inWindow(Prefs(context))
    AppDatabase.get(context).downloads().insert(
        Download(
            url = url, fileName = name, threads = threads, headers = headers,
            scheduled = scheduled, status = if (now) Status.QUEUED else Status.PAUSED
        )
    )
    if (now) DownloadService.send(context, DownloadService.ACTION_SYNC)
    Scheduler.apply(context)
    Toast.makeText(context, "Added to downloads", Toast.LENGTH_SHORT).show()
}
