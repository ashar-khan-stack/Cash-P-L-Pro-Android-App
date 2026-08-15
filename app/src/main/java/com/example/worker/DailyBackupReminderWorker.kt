package com.example.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.MainActivity

class DailyBackupReminderWorker(
    private val context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    companion object {
        const val CHANNEL_ID = "backup_reminders_channel"
        const val NOTIFICATION_ID = 2001
    }

    override fun doWork(): Result {
        val manager = BackupReminderManager(context)

        // 1. Check if reminder is still enabled
        if (!manager.isReminderEnabled()) {
            return Result.success()
        }

        // 2. Check if a backup has already been completed today
        if (manager.isBackupDoneToday()) {
            // Already backed up today, skip notification and reschedule for tomorrow
            manager.scheduleDailyReminder(manager.getReminderHour(), manager.getReminderMinute())
            return Result.success()
        }

        // 3. Trigger Notification
        showNotification()

        // 4. Reschedule for tomorrow
        manager.scheduleDailyReminder(manager.getReminderHour(), manager.getReminderMinute())

        return Result.success()
    }

    
    private fun showNotification() {
        NotificationHelper.showNotification(
            context,
            "Backup Reminder",
            "Your daily backup has not been completed yet.",
            2001,
            "settings"
        )
    }

}
