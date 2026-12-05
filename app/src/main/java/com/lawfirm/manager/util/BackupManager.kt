package com.lawfirm.manager.util

import android.content.Context
import android.content.Intent
import com.lawfirm.manager.data.AppDatabase
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupException(message: String) : Exception(message)

/**
 * Encrypted backup: [DB + documents] -> ZIP -> AES-256-GCM (chunked, 1 MB) with a PBKDF2-HMAC-SHA256 key.
 * File format: "LFBK1" | salt(16) | baseIv(12) | chunkCount(int) | { len(int) | ciphertext+tag }*
 */
object BackupManager {
    private const val MAGIC = "LFBK1"
    private const val CHUNK = 1 shl 20
    private const val ITER = 150_000

    private fun key(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITER, 256)
        val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(raw, "AES")
    }

    private fun iv(base: ByteArray, index: Int): ByteArray =
        base.copyOf().also { ByteBuffer.wrap(it).putInt(8, ByteBuffer.wrap(it).getInt(8) xor index) }

    private fun readFully(ins: InputStream, buf: ByteArray): Int {
        var off = 0
        while (off < buf.size) {
            val n = ins.read(buf, off, buf.size - off)
            if (n < 0) break
            off += n
        }
        return off
    }

    fun export(ctx: Context, password: CharArray, out: OutputStream) {
        val db = AppDatabase.get(ctx)
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        val tmp = File(ctx.cacheDir, "backup_tmp.zip")
        try {
            ZipOutputStream(tmp.outputStream().buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(AppDatabase.NAME))
                ctx.getDatabasePath(AppDatabase.NAME).inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                val docs = File(ctx.filesDir, "docs")
                docs.walkTopDown().filter { it.isFile }.forEach { f ->
                    zip.putNextEntry(ZipEntry("docs/" + f.relativeTo(docs).path.replace('\\', '/')))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            val rnd = SecureRandom()
            val salt = ByteArray(16).also(rnd::nextBytes)
            val baseIv = ByteArray(12).also(rnd::nextBytes)
            val k = key(password, salt)
            val chunks = ((tmp.length() + CHUNK - 1) / CHUNK).toInt()
            val dos = DataOutputStream(out.buffered())
            dos.write(MAGIC.toByteArray()); dos.write(salt); dos.write(baseIv); dos.writeInt(chunks)
            val buf = ByteArray(CHUNK)
            tmp.inputStream().use { ins ->
                for (i in 0 until chunks) {
                    val n = readFully(ins, buf)
                    val c = Cipher.getInstance("AES/GCM/NoPadding")
                    c.init(Cipher.ENCRYPT_MODE, k, GCMParameterSpec(128, iv(baseIv, i)))
                    val enc = c.doFinal(buf, 0, n)
                    dos.writeInt(enc.size); dos.write(enc)
                }
            }
            dos.flush(); out.close()
        } finally { tmp.delete() }
    }

    /** Restores a backup. The caller must restart the app afterwards. */
    fun restore(ctx: Context, password: CharArray, input: InputStream) {
        val dis = DataInputStream(input.buffered())
        val magic = ByteArray(MAGIC.length).also { runCatching { dis.readFully(it) } }
        if (String(magic) != MAGIC) throw BackupException("ملف النسخة الاحتياطية غير صالح")
        val salt = ByteArray(16).also(dis::readFully)
        val baseIv = ByteArray(12).also(dis::readFully)
        val chunks = dis.readInt()
        val k = key(password, salt)
        val tmpZip = File(ctx.cacheDir, "restore_tmp.zip")
        val tmpDir = File(ctx.cacheDir, "restore_tmp").apply { deleteRecursively(); mkdirs() }
        try {
            try {
                tmpZip.outputStream().use { o ->
                    for (i in 0 until chunks) {
                        val len = dis.readInt()
                        if (len <= 0 || len > CHUNK + 64) throw BackupException("الملف تالف")
                        val enc = ByteArray(len).also(dis::readFully)
                        val c = Cipher.getInstance("AES/GCM/NoPadding")
                        c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, iv(baseIv, i)))
                        o.write(c.doFinal(enc))
                    }
                }
            } catch (e: GeneralSecurityException) {
                throw BackupException("كلمة المرور غير صحيحة أو الملف تالف")
            }
            ZipInputStream(tmpZip.inputStream().buffered()).use { z ->
                var e = z.nextEntry
                while (e != null) {
                    val dest = File(tmpDir, e.name)
                    if (!dest.canonicalPath.startsWith(tmpDir.canonicalPath + File.separator)) throw BackupException("ملف غير آمن")
                    if (!e.isDirectory) { dest.parentFile?.mkdirs(); dest.outputStream().use { z.copyTo(it) } }
                    e = z.nextEntry
                }
            }
            val newDb = File(tmpDir, AppDatabase.NAME)
            if (!newDb.exists()) throw BackupException("قاعدة البيانات غير موجودة داخل النسخة")

            AppDatabase.closeInstance()
            val dbFile = ctx.getDatabasePath(AppDatabase.NAME)
            listOf("", "-wal", "-shm", "-journal").forEach { File(dbFile.path + it).delete() }
            newDb.copyTo(dbFile, overwrite = true)
            val docs = File(ctx.filesDir, "docs").apply { deleteRecursively() }
            File(tmpDir, "docs").takeIf { it.exists() }?.copyRecursively(docs, overwrite = true)
        } finally { tmpZip.delete(); tmpDir.deleteRecursively() }
    }

    /** Creates an encrypted backup in cache (for sharing, e.g. to Google Drive). */
    fun exportToCache(ctx: Context, password: CharArray): File {
        val dir = File(ctx.cacheDir, "backups").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val f = File(dir, "lawfirm_backup_${System.currentTimeMillis()}.lfbk")
        export(ctx, password, f.outputStream())
        return f
    }

    fun restartApp(ctx: Context) {
        val i = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        ctx.startActivity(i)
        Runtime.getRuntime().exit(0)
    }
}
