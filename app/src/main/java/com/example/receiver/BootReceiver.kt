package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.worker.BackupReminderManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val manager = BackupReminderManager(context)
            if (manager.isReminderEnabled()) {
                val hour = manager.getReminderHour()
                val minute = manager.getReminderMinute()
                manager.scheduleDailyReminder(hour, minute)
            }
        }
    }
}
