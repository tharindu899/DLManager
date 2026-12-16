package com.example.paperdl.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

object FileActions {
    fun uri(ctx: Context, f: File): Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)

    fun open(ctx: Context, f: File, ext: String) {
        if (!f.exists()) { Toast.makeText(ctx, "File not found", Toast.LENGTH_SHORT).show(); return }
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri(ctx, f), mimeOf(ext))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(i) } catch (_: ActivityNotFoundException) {
            Toast.makeText(ctx, "No app can open this file", Toast.LENGTH_SHORT).show()
        }
    }

    fun share(ctx: Context, f: File, ext: String) {
        if (!f.exists()) { Toast.makeText(ctx, "File not found", Toast.LENGTH_SHORT).show(); return }
        val i = Intent(Intent.ACTION_SEND).setType(mimeOf(ext)).putExtra(Intent.EXTRA_STREAM, uri(ctx, f))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
