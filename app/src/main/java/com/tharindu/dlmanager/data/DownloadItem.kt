package com.tharindu.dlmanager.data

enum class Status { ACTIVE, PAUSED, DONE }

enum class FileType { VIDEO, AUDIO, APP, DOC, OTHER }

data class DownloadItem(
    val id: Long,
    val name: String,
    val type: FileType,
    val status: Status,
    val progress: Float,
    val info: String
)

/** Placeholder rows until the download engine arrives in part 2. */
val sampleDownloads = listOf(
    DownloadItem(1, "Nature_Documentary_1080p.mp4", FileType.VIDEO, Status.ACTIVE, 0.62f, "868 MB / 1.4 GB · 5.1 MB/s · 1m 44s"),
    DownloadItem(2, "linux-image-arm64.iso", FileType.OTHER, Status.ACTIVE, 0.28f, "812 MB / 2.9 GB · 2.3 MB/s · 15m"),
    DownloadItem(3, "podcast_episode_42.mp3", FileType.AUDIO, Status.PAUSED, 0.45f, "38 MB / 84 MB"),
    DownloadItem(4, "study_notes.pdf", FileType.DOC, Status.DONE, 1f, "6.2 MB · Done"),
    DownloadItem(5, "my-app-release.apk", FileType.APP, Status.DONE, 1f, "48 MB · Done")
)
