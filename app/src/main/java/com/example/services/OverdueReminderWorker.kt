package com.example.services

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.SmartDebtDatabase
import com.example.data.preferences.AppPreferences
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class OverdueReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = AppPreferences(applicationContext)
        val settings = prefs.settingsFlow.first()
        if (!settings.notificationsEnabled) return Result.success()

        val dao = SmartDebtDatabase.getInstance(applicationContext).smartDebtDao()
        val now = System.currentTimeMillis()
        val debts = dao.getAllDebtsSnapshot()
        val overdueDebts = debts.filter { it.isOverdue(now) }
        val expiryThreshold = now + TimeUnit.DAYS.toMillis(30)
        val expiringItems = dao.getExpiringItems(expiryThreshold)

        if (overdueDebts.isNotEmpty()) {
            val totalOverdue = overdueDebts.sumOf { it.remainingAmount }
            val uniqueCustomers = overdueDebts.map { it.customerId }.distinct().size
            showNotification(
                id = NOTIF_ID_OVERDUE,
                title = applicationContext.getString(R.string.notif_overdue_title),
                body = "لديك $uniqueCustomers عملاء لديهم ديون متأخرة بإجمالي ${Formatters.money(totalOverdue, settings.currency)}."
            )
        }

        if (expiringItems.isNotEmpty()) {
            val expiredCount = expiringItems.count { (it.expiryDate ?: Long.MAX_VALUE) < now }
            val body = if (expiredCount > 0) {
                "يوجد $expiredCount دواء منتهي الصلاحية و${expiringItems.size - expiredCount} قريب الانتهاء خلال 30 يوماً."
            } else {
                "يوجد ${expiringItems.size} أدوية تقترب صلاحيتها من الانتهاء خلال 30 يوماً."
            }
            showNotification(
                id = NOTIF_ID_EXPIRY,
                title = applicationContext.getString(R.string.notif_expiry_title),
                body = body
            )
        }

        return Result.success()
    }

    private fun showNotification(id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        createChannel(applicationContext)
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }

    companion object {
        const val CHANNEL_ID = "smart_debt_daily_reminders"
        private const val WORK_NAME = "smart_debt_9am_overdue_reminder"
        private const val NOTIF_ID_OVERDUE = 1001
        private const val NOTIF_ID_EXPIRY = 1002

        fun createChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_overdue_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_overdue_desc)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        fun scheduleDaily9Am(context: Context) {
            val now = LocalDateTime.now()
            var nextRun = now.withHour(9).withMinute(0).withSecond(0).withNano(0)
            if (!nextRun.isAfter(now)) {
                nextRun = nextRun.plusDays(1)
            }
            val initialDelayMinutes = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1)

            val request = PeriodicWorkRequestBuilder<OverdueReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
