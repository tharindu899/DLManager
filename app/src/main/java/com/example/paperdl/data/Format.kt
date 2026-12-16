package com.example.paperdl.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatBytes(b: Long): String {
    if (b < 0) return "—"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var v = b.toDouble()
    var i = 0
    while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
    return if (i == 0) "$b B" else String.format(Locale.US, if (v >= 100) "%.0f %s" else "%.1f %s", v, units[i])
}

fun formatSpeed(bps: Long): String = formatBytes(bps) + "/s"

fun formatEta(sec: Long): String = when {
    sec < 0 -> "—"
    sec < 60 -> "$sec s"
    sec < 3600 -> "${sec / 60} min ${sec % 60} s"
    else -> "${sec / 3600} h ${(sec % 3600) / 60} min"
}

fun formatClock(ms: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))

fun formatMinutes(total: Int): String {
    val h = total / 60
    val m = total % 60
    val h12 = if (h % 12 == 0) 12 else h % 12
    return String.format(Locale.US, "%d:%02d %s", h12, m, if (h < 12) "AM" else "PM")
}

fun metaOf(d: DownloadItem): String = when (d.status) {
    Status.DOWNLOADING -> buildString {
        append(d.kind.label).append(" · ").append(formatBytes(d.downloaded))
        if (d.total > 0) append(" of ").append(formatBytes(d.total))
        if (d.speed > 0) append(" · ").append(formatSpeed(d.speed))
    }
    Status.QUEUED -> "${d.kind.label} · Queued"
    Status.WAITING -> "${d.kind.label} · ${d.error ?: "Waiting"}"
    Status.PAUSED -> "${d.kind.label} · Paused · ${formatBytes(d.downloaded)}" + if (d.total > 0) " of ${formatBytes(d.total)}" else ""
    Status.COMPLETED -> "${d.kind.label} · ${formatBytes(d.total)} · Done ${formatClock(d.completedAt)}"
    Status.FAILED -> "Failed · ${d.error ?: "Unknown error"}"
}
