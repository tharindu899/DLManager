package com.example.paperdl.data

import android.net.Uri
import android.webkit.MimeTypeMap

enum class Kind(val label: String) {
    VIDEO("Video"), DOC("Document"), ARCHIVE("Archive"), APP("App")
}

enum class Status { QUEUED, WAITING, DOWNLOADING, PAUSED, COMPLETED, FAILED }

/** One byte range of a file. [end] is inclusive, [pos] is the next byte still to fetch. */
data class Seg(val start: Long, val end: Long, val pos: Long)

data class DownloadItem(
    val id: String,
    val url: String,
    val name: String,
    val status: Status,
    val total: Long,           // -1 = unknown
    val downloaded: Long,
    val speed: Long,
    val connections: Int,
    val resumable: Boolean,
    val segs: List<Seg>,
    val speedHistory: List<Long>,
    val error: String?,
    val createdAt: Long,
    val completedAt: Long,
    val order: Long,
    val userAgent: String,
    val cookie: String,
    val referer: String,
    val startNow: Boolean,
    val wifiOnly: Boolean,
) {
    val ext: String get() = name.substringAfterLast('.', "").lowercase()
    val kind: Kind get() = guessKind(ext)
    val progress: Int
        get() = when {
            status == Status.COMPLETED -> 100
            total > 0 -> ((downloaded * 100) / total).toInt().coerceIn(0, 100)
            else -> 0
        }
    val host: String get() = url.substringAfter("://").substringBefore('/')
}

fun guessKind(ext: String): Kind = when (ext.lowercase()) {
    "mp4", "mkv", "avi", "mov", "webm", "m4v", "3gp" -> Kind.VIDEO
    "zip", "rar", "7z", "iso", "tar", "gz" -> Kind.ARCHIVE
    "apk", "aab" -> Kind.APP
    else -> Kind.DOC
}

fun guessFileName(url: String): String {
    val clean = url.trim().substringBefore('?').substringBefore('#').trimEnd('/')
    if (!clean.contains("://")) return ""
    val afterScheme = clean.substringAfter("://")
    if (!afterScheme.contains('/')) return ""
    return Uri.decode(afterScheme.substringAfterLast('/'))
}

fun mimeOf(ext: String): String =
    MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext.lowercase()) ?: "*/*"
