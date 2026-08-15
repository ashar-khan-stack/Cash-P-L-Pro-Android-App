package com.example.worker

import android.content.Context
import android.content.SharedPreferences
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

class BackupReminderManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("backup_reminder_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_TIME_HOUR = "reminder_time_hour"
        private const val KEY_REMINDER_TIME_MINUTE = "reminder_time_minute"
        private const val KEY_LAST_BACKUP_DATE = "last_backup_date" // yyyy-MM-dd
        const val WORK_NAME = "DailyBackupReminderWork"
    }

    fun isReminderEnabled(): Boolean {
        return prefs.getBoolean(KEY_REMINDER_ENABLED, false)
    }

    fun getReminderHour(): Int {
        return prefs.getInt(KEY_REMINDER_TIME_HOUR, 20) // default 8 PM
    }

    fun getReminderMinute(): Int {
        return prefs.getInt(KEY_REMINDER_TIME_MINUTE, 0) // default 00
    }

    fun getFormattedTime(): String {
        val h = getReminderHour()
        val m = getReminderMinute()
        val ampm = if (h >= 12) "PM" else "AM"
        val displayHour = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format("%02d:%02d %s", displayHour, m, ampm)
    }

    fun saveReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        prefs.edit()
            .putBoolean(KEY_REMINDER_ENABLED, enabled)
            .putInt(KEY_REMINDER_TIME_HOUR, hour)
            .putInt(KEY_REMINDER_TIME_MINUTE, minute)
            .apply()

        if (enabled) {
            scheduleDailyReminder(hour, minute)
        } else {
            cancelDailyReminder()
        }
    }

    fun recordBackupSuccess() {
        val todayStr = getTodayDateString()
        prefs.edit().putString(KEY_LAST_BACKUP_DATE, todayStr).apply()
    }

    fun isBackupDoneToday(): Boolean {
        val lastDate = prefs.getString(KEY_LAST_BACKUP_DATE, null)
        return lastDate == getTodayDateString()
    }

    private fun getTodayDateString(): String {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return String.format("%04d-%02d-%02d", year, month, day)
    }

    fun scheduleDailyReminder(hour: Int, minute: Int) {
        val delayMs = calculateDelay(hour, minute)

        val workRequest = OneTimeWorkRequestBuilder<DailyBackupReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .addTag(WORK_NAME)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }

    fun cancelDailyReminder() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private fun calculateDelay(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (target.before(now)) {
            target.add(Calendar.DAY_OF_MONTH, 1)
        }

        return target.timeInMillis - now.timeInMillis
    }
}
