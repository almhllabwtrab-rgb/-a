package com.lawfirm.manager.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import java.io.File

/**
 * Hook for cloud providers. Implement against the Google Drive REST API when you add Google Sign-In:
 *   implementation("com.google.android.gms:play-services-auth:21.2.0")
 *   implementation("com.google.api-client:google-api-client-android:2.6.0")
 *   implementation("com.google.apis:google-api-services-drive:v3-rev20240509-2.0.0")
 * Use the drive.appdata scope so backups stay private to the app. Files are already AES-256 encrypted.
 */
interface CloudBackupProvider {
    suspend fun upload(file: File): Result<String>
    suspend fun download(fileId: String, dest: File): Result<Unit>
}

class GoogleDriveBackupProvider : CloudBackupProvider {
    override suspend fun upload(file: File) = Result.failure<String>(NotImplementedError("Wire Google Drive API here"))
    override suspend fun download(fileId: String, dest: File) = Result.failure<Unit>(NotImplementedError("Wire Google Drive API here"))
}

/** Works today without any API setup: hands the encrypted file to the Drive app via the share sheet. */
object DriveShare {
    fun share(ctx: Context, file: File) {
        val base = Intent(Intent.ACTION_SEND).setType("application/octet-stream")
            .putExtra(Intent.EXTRA_STREAM, DocStore.uriFor(ctx, file))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            ctx.startActivity(Intent(base).setPackage("com.google.android.apps.docs"))
        } catch (e: ActivityNotFoundException) {
            ctx.startActivity(Intent.createChooser(base, "حفظ النسخة الاحتياطية").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
