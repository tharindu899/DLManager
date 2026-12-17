package com.tharindu.dlmanager.download

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.tharindu.dlmanager.data.Prefs
import java.io.File
import java.io.IOException

/** Moves finished files into the public Download folder and opens them. */
object Storage {
    fun partFile(context: Context, id: Long) =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "$id.part")

    /** The saved .torrent data of a torrent download. */
    fun torrentFile(context: Context, id: Long) =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "$id.torrent")

    /** Where a torrent is downloaded before the files are moved to Download. */
    fun torrentDir(context: Context, id: Long) =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "torrent-$id")

    fun freeBytes(context: Context): Long = (context.getExternalFilesDir(null) ?: context.filesDir).usableSpace

    fun mime(name: String): String =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
            ?: "application/octet-stream"

    /** Name of the folder files are saved to, for display. */
    fun folderLabel(context: Context): String {
        val tree = Prefs(context).saveTree
        if (tree.isEmpty()) return "Download/"
        val id = runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(tree)) }.getOrDefault("")
        val path = id.substringAfter(':', id)
        return if (path.isEmpty()) "Storage root" else "$path/"
    }

    /** True while the app still has permission for the picked folder. */
    private fun treeUsable(context: Context, tree: String): Boolean =
        context.contentResolver.persistedUriPermissions.any { it.uri.toString() == tree && it.isWritePermission }

    private fun publishToTree(context: Context, part: File, name: String, tree: String): String {
        val resolver = context.contentResolver
        val root = Uri.parse(tree)
        val parent = DocumentsContract.buildDocumentUriUsingTree(root, DocumentsContract.getTreeDocumentId(root))
        val target = DocumentsContract.createDocument(resolver, parent, mime(name), name)
            ?: throw IOException("Could not create the file in the chosen folder")
        try {
            resolver.openOutputStream(target)!!.use { out -> part.inputStream().use { it.copyTo(out, 256 * 1024) } }
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, target) }
            throw e
        }
        return target.toString()
    }

    /** Folder inside Download for a file, or "" for the Download folder itself. */
    fun category(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v" -> "Video"
        "mp3", "m4a", "aac", "flac", "ogg", "wav", "opus" -> "Music"
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic" -> "Pictures"
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "epub", "csv" -> "Documents"
        "zip", "rar", "7z", "tar", "gz" -> "Archives"
        "apk", "xapk", "apks" -> "Apps"
        else -> ""
    }

    fun publish(context: Context, part: File, name: String, subfolder: String = ""): String {
        val tree = Prefs(context).saveTree
        if (tree.isNotEmpty() && treeUsable(context, tree)) {
            val saved = publishToTree(context, part, name, tree)
            part.delete()
            return saved
        }
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mime(name))
                val folder = subfolder.ifEmpty { if (Prefs(context).autoFolders) category(name) else "" }
                if (folder.isNotEmpty()) put(MediaStore.Downloads.RELATIVE_PATH, "Download/$folder")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val target = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not save to Download folder")
            try {
                resolver.openOutputStream(target)!!.use { out -> part.inputStream().use { it.copyTo(out, 256 * 1024) } }
                resolver.update(target, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            } catch (e: Exception) {
                resolver.delete(target, null, null)
                throw e
            }
            target
        } else {
            @Suppress("DEPRECATION")
            val root = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val folder = subfolder.ifEmpty { if (Prefs(context).autoFolders) category(name) else "" }
            val dir = if (folder.isEmpty()) root else File(root, folder)
            dir.mkdirs()
            var file = File(dir, name)
            var n = 1
            while (file.exists()) {
                val ext = name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
                file = File(dir, "${name.removeSuffix(ext)} (${n++})$ext")
            }
            part.copyTo(file)
            FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        }
        part.delete()
        return uri.toString()
    }

    fun share(context: Context, uri: String, name: String) {
        val send = Intent(Intent.ACTION_SEND)
            .setType(mime(name))
            .putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val chooser = Intent.createChooser(send, name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(chooser)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No app can share this file", Toast.LENGTH_SHORT).show()
        }
    }

    fun open(context: Context, uri: String, name: String) {
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse(uri), mime(name))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No app can open this file", Toast.LENGTH_SHORT).show()
        }
    }

    fun delete(context: Context, uri: String) {
        val target = Uri.parse(uri)
        if (DocumentsContract.isDocumentUri(context, target) && target.authority != MediaStore.AUTHORITY) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, target) }
        } else {
            runCatching { context.contentResolver.delete(target, null, null) }
        }
    }
}
