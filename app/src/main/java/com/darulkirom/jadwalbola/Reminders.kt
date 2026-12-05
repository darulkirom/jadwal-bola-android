package com.darulkirom.jadwalbola

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

object Reminders {
    const val LEAD_MIN = 30L
    const val CHANNEL_ID = "kickoff"

    val netConstraint: Constraints =
        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Jadwalkan notifikasi LEAD_MIN menit sebelum kickoff. false kalau kickoff sudah lewat. */
    fun schedule(ctx: Context, m: Match): Boolean {
        val now = System.currentTimeMillis()
        val ko = m.kickoff.toEpochMilli()
        if (ko <= now) return false
        val delay = (ko - LEAD_MIN * 60_000L - now).coerceAtLeast(0L)
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    "id" to m.id.toString(),
                    "title" to "${m.home} vs ${m.away}",
                    "league" to m.leagueName,
                    "ko" to ko,
                )
            )
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("remind-${m.id}", ExistingWorkPolicy.REPLACE, req)
        return true
    }

    fun cancel(ctx: Context, matchId: Long) {
        WorkManager.getInstance(ctx).cancelUniqueWork("remind-$matchId")
    }

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Pengingat kickoff", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Pengingat sebelum pertandingan dimulai" }
            )
        }
    }
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    @SuppressLint("MissingPermission")
    override fun doWork(): Result {
        val c = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val title = inputData.getString("title") ?: return Result.success()
        val league = inputData.getString("league").orEmpty()
        val id = inputData.getString("id").orEmpty()
        val ko = inputData.getLong("ko", 0L)
        val time = DateTimeFormatter.ofPattern("HH:mm")
            .format(Instant.ofEpochMilli(ko).atZone(ZoneId.systemDefault()))

        Reminders.ensureChannel(c)
        val pi = PendingIntent.getActivity(
            c, 0,
            Intent(c, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(c, Reminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_ball)
            .setContentTitle(title)
            .setContentText("Kickoff $time \u2022 $league")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        NotificationManagerCompat.from(c).notify(id.hashCode(), n)
        return Result.success()
    }
}

/** Berkala: cari laga tim favorit (hari ini s/d lusa) lalu pasang pengingat otomatis. */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        val prefs = Prefs(c)
        val fav = prefs.favorites
        if (fav.isEmpty()) return Result.success()

        val muted = prefs.muted
        val rem = prefs.reminders.toMutableSet()
        val today = LocalDate.now()
        try {
            for (i in 0..2) {
                val list = BolaApi.matches(today.plusDays(i.toLong()))
                for (m in list) {
                    if (m.status != "scheduled") continue
                    if (m.home !in fav && m.away !in fav) continue
                    val id = m.id.toString()
                    if (id in muted) continue
                    if (Reminders.schedule(c, m)) rem.add(id)
                }
            }
        } catch (e: Exception) {
            return Result.retry()
        }
        prefs.reminders = rem
        return Result.success()
    }
}
