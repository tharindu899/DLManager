package com.tharindu.dlmanager.download

import android.content.Context
import android.widget.Toast
import com.tharindu.dlmanager.data.AppDatabase
import com.tharindu.dlmanager.data.Download
import com.tharindu.dlmanager.data.DownloadType
import com.tharindu.dlmanager.data.Prefs
import com.tharindu.dlmanager.data.Status
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

/** Saves a torrent with the files the person chose and starts it. Call on the main thread. */
suspend fun addTorrent(context: Context, meta: TorrentMeta, selected: List<Int>, scheduled: Boolean) {
    val now = !scheduled || Scheduler.inWindow(Prefs(context))
    val dao = AppDatabase.get(context).downloads()
    val total = meta.files.filter { it.index in selected }.sumOf { it.size }
    // Saved as paused first: the service must not look for the .torrent data before it exists.
    val id = dao.insert(
        Download(
            url = meta.magnet, fileName = Engine.sanitize(meta.name), threads = 1,
            total = total, resumable = true, scheduled = scheduled, status = Status.PAUSED,
            kind = DownloadType.TORRENT, files = selected.sorted().joinToString(",")
        )
    )
    withContext(Dispatchers.IO) { Storage.torrentFile(context, id).writeBytes(meta.bytes) }
    if (now) {
        dao.startOne(id)
        DownloadService.send(context, DownloadService.ACTION_SYNC)
    }
    Scheduler.apply(context)
    Toast.makeText(context, "Torrent added", Toast.LENGTH_SHORT).show()
}
