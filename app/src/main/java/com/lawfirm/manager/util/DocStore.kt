package com.lawfirm.manager.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

class SavedDoc(val relPath: String, val mime: String, val displayName: String)

object DocStore {
    fun file(ctx: Context, relPath: String) = File(ctx.filesDir, relPath)
    fun uriFor(ctx: Context, f: File): Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)

    fun newCaptureUri(ctx: Context): Uri {
        val dir = File(ctx.cacheDir, "captures").apply { mkdirs() }
        return uriFor(ctx, File(dir, "IMG_${System.currentTimeMillis()}.jpg"))
    }

    /** Copies a picked/captured Uri into private storage: files/docs/<caseId>/<uuid>.<ext> */
    fun save(ctx: Context, caseId: Long, uri: Uri): SavedDoc? = runCatching {
        val resolver = ctx.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        var name = "مستند"
        resolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (i >= 0 && c.moveToFirst()) name = c.getString(i) ?: name
        }
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
        val rel = "docs/$caseId/${UUID.randomUUID()}.$ext"
        val dest = file(ctx, rel).also { it.parentFile?.mkdirs() }
        resolver.openInputStream(uri)?.use { i -> dest.outputStream().use { o -> i.copyTo(o) } } ?: return null
        SavedDoc(rel, mime, name)
    }.getOrNull()

    fun delete(ctx: Context, relPath: String) { file(ctx, relPath).delete() }

    fun open(ctx: Context, relPath: String, mime: String) {
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(uriFor(ctx, file(ctx, relPath)), mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, "فتح").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun share(ctx: Context, f: File, mime: String, title: String = "مشاركة") {
        val i = Intent(Intent.ACTION_SEND).setType(mime)
            .putExtra(Intent.EXTRA_STREAM, uriFor(ctx, f))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
