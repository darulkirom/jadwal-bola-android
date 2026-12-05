package com.darulkirom.jadwalbola

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

data class UpdateInfo(val code: Int, val name: String, val url: String, val size: Long)

/** Cek rilis baru di GitHub Releases, unduh lewat DownloadManager, lalu buka installer. */
object Updater {
    private const val API =
        "https://api.github.com/repos/darulkirom/jadwal-bola-android/releases?per_page=5"
    private val assetRx = Regex("""JadwalBola-(\d+\.\d+\.(\d+))\.apk""")

    @Volatile private var downloadId = -1L
    @Volatile private var pendingCode = 0

    /** Rilis dengan versionCode (nomor run) lebih besar dari yang terpasang, atau null. */
    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        val arr = JSONArray(Http.get(API, mapOf("Accept" to "application/vnd.github+json")))
        var best: UpdateInfo? = null
        for (i in 0 until arr.length()) {
            val r = arr.getJSONObject(i)
            if (r.optBoolean("draft")) continue
            val assets = r.optJSONArray("assets") ?: continue
            for (j in 0 until assets.length()) {
                val a = assets.getJSONObject(j)
                val m = assetRx.matchEntire(a.optString("name")) ?: continue
                val code = m.groupValues[2].toInt()
                val cur = best
                if (code > BuildConfig.VERSION_CODE && (cur == null || code > cur.code)) {
                    best = UpdateInfo(code, m.groupValues[1], a.getString("browser_download_url"), a.optLong("size"))
                }
            }
        }
        best
    }

    private fun file(ctx: Context, code: Int) =
        File(ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "JadwalBola-$code.apk")

    /** true = tidak ada unduhan berjalan (langsung install / gagal); false = unduhan dimulai. */
    fun begin(ctx: Context, info: UpdateInfo): Boolean {
        val f = file(ctx, info.code)
        if (f.exists() && Prefs(ctx).readyUpdate == info.code) {
            install(ctx, f)
            return true
        }
        return try {
            f.delete()
            val dm = ctx.getSystemService(DownloadManager::class.java)
            val req = DownloadManager.Request(Uri.parse(info.url))
                .setTitle("Jadwal Bola ${info.name}")
                .setDescription("Mengunduh pembaruan")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(ctx, Environment.DIRECTORY_DOWNLOADS, f.name)
            pendingCode = info.code
            downloadId = dm.enqueue(req)
            false
        } catch (e: Exception) {
            Toast.makeText(ctx, "Gagal memulai unduhan", Toast.LENGTH_SHORT).show()
            true
        }
    }

    /** Dipanggil saat ada broadcast unduhan selesai. true kalau itu unduhan update kita. */
    fun finish(ctx: Context, id: Long): Boolean {
        if (id != downloadId) return false
        downloadId = -1L
        val dm = ctx.getSystemService(DownloadManager::class.java)
        var ok = false
        dm.query(DownloadManager.Query().setFilterById(id))?.use { c ->
            if (c.moveToFirst()) {
                val st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                ok = st == DownloadManager.STATUS_SUCCESSFUL
            }
        }
        if (ok) {
            Prefs(ctx).readyUpdate = pendingCode
            install(ctx, file(ctx, pendingCode))
        } else {
            Toast.makeText(ctx, "Unduhan update gagal", Toast.LENGTH_SHORT).show()
        }
        return true
    }

    fun install(ctx: Context, f: File) {
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(ctx, "Izinkan instalasi dari app ini, lalu tekan Perbarui lagi", Toast.LENGTH_LONG).show()
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
