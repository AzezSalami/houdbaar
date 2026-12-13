package app.houdbaar.reminders

import android.Manifest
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
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.houdbaar.HoudbaarApp
import app.houdbaar.MainActivity
import app.houdbaar.R
import app.houdbaar.data.Item
import app.houdbaar.data.Settings
import app.houdbaar.ui.relativeDays
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Once a day, at the time chosen in Settings, checks which products are about to expire.
 * Each product gives one reminder, [Settings.leadDays] days before its date (or as soon as
 * possible if it was added later than that). If nothing is due, nothing is shown.
 */
object ReminderScheduler {
    private const val WORK_NAME = "expiry-reminder"

    fun schedule(context: Context, settings: Settings, fromWorker: Boolean = false) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(settings.notifyHour, settings.notifyMinute)
        if (!next.isAfter(now.plusSeconds(30))) next = next.plusDays(1)
        val request = OneTimeWorkRequestBuilder<ExpiryWorker>()
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .build()
        // From inside the running worker we append, so we don't cancel ourselves.
        val policy = if (fromWorker) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }
}

class ExpiryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as HoudbaarApp
        val settings = app.settings.current
        val today = LocalDate.now()
        val due = app.repository.dueForReminder(today, settings.leadDays)
        if (due.isNotEmpty() && Notifications.showExpiring(applicationContext, due, today)) {
            app.repository.markNotified(due.map { it.id })
        }
        ReminderScheduler.schedule(applicationContext, settings, fromWorker = true)
        return Result.success()
    }
}

object Notifications {
    private const val CHANNEL_ID = "expiry"
    private const val NOTIFICATION_ID = 1001

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Returns true if the notification was shown. */
    fun showExpiring(context: Context, items: List<Item>, today: LocalDate): Boolean {
        if (!canNotify(context) || items.isEmpty()) return false
        val res = context.resources
        val title = res.getQuantityString(R.plurals.notification_title, items.size, items.size)
        val lines = items.map { "${it.name} (${relativeDays(res, it.daysLeft(today))})" }
        val intent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val style = NotificationCompat.InboxStyle().also { s -> lines.take(7).forEach { s.addLine(it) } }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(lines.joinToString(", "))
            .setStyle(style)
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
