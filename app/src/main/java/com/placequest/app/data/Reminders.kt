package com.placequest.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.placequest.app.MainActivity
import com.placequest.app.R
import com.placequest.app.repo
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object Reminders {
    private const val WORK = "daily_reminder"
    private fun prefs(c: Context) = c.getSharedPreferences("dsa_prefs", Context.MODE_PRIVATE)

    fun isOn(c: Context) = prefs(c).getBoolean("reminder_on", false)
    fun savedHour(c: Context) = prefs(c).getInt("reminder_hour", 19)

    fun enable(c: Context, h: Int) {
        prefs(c).edit().putBoolean("reminder_on", true).putInt("reminder_hour", h).apply()
        schedule(c, h)
    }

    fun disable(c: Context) {
        prefs(c).edit().putBoolean("reminder_on", false).apply()
        WorkManager.getInstance(c).cancelUniqueWork(WORK)
    }

    fun setHour(c: Context, h: Int) {
        prefs(c).edit().putInt("reminder_hour", h).apply()
        if (isOn(c)) schedule(c, h)
    }

    private fun schedule(c: Context, h: Int) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(h, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
    }
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        val c = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val days = c.repo().studyDays.first()
        if (days.firstOrNull() == LocalDate.now().toEpochDay()) return Result.success()
        val streak = computeStreak(days)

        val nm = NotificationManagerCompat.from(c)
        nm.createNotificationChannel(
            NotificationChannelCompat.Builder("study", NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName("Study reminders").build()
        )
        val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, "study")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (streak > 0) "Keep your $streak-day streak alive" else "Time for a quick placement-prep quiz")
            .setContentText("Today's daily challenge takes about two minutes.")
            .setContentIntent(pi).setAutoCancel(true).build()
        nm.notify(1, n)
        return Result.success()
    }
}
