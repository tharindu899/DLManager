package com.tharindu.dlmanager.download

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

/** Moves finished files into the public Download folder and opens them. */
object Storage {
    fun partFile(context: Context, id: Long) =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "$id.part")

    fun freeBytes(context: Context): Long = (context.getExternalFilesDir(null) ?: context.filesDir).usableSpace

    fun mime(name: String): String =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
            ?: "application/octet-stream"

    fun publish(context: Context, part: File, name: String): String {
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mime(name))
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
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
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
        runCatching { context.contentResolver.delete(Uri.parse(uri), null, null) }
    }
}
