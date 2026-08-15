package com.example

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.example.data.db.AppDatabase
import com.example.data.repository.AuthRepository
import com.example.data.repository.BackupRepository
import com.example.ui.CashPLApp
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.AuthViewModelFactory
import com.example.ui.viewmodel.BackupViewModel
import com.example.ui.viewmodel.BackupViewModelFactory
import com.example.ui.viewmodel.CashPLViewModel
import com.example.ui.viewmodel.CashPLViewModelFactory
import com.example.data.repository.NotificationRepository
import com.example.ui.viewmodel.NotificationViewModel
import com.example.ui.viewmodel.NotificationViewModelFactory

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val database = AppDatabase.getInstance(this)
        val authRepo = AuthRepository(database.userDao(), this)
        val backupRepo = BackupRepository(this, database.transactionDao())

        val authViewModel = ViewModelProvider(this, AuthViewModelFactory(authRepo))[AuthViewModel::class.java]
        val backupViewModel = ViewModelProvider(this, BackupViewModelFactory(backupRepo))[BackupViewModel::class.java]
        val cashViewModel = ViewModelProvider(this, CashPLViewModelFactory(database.transactionDao()))[CashPLViewModel::class.java]

        val notificationRepo = NotificationRepository(database.notificationDao())
        val notificationViewModel = ViewModelProvider(this, NotificationViewModelFactory(notificationRepo))[NotificationViewModel::class.java]

        // Schedule WorkManager background periodic hourly backup task
        val workRequest = androidx.work.PeriodicWorkRequestBuilder<com.example.worker.HourlyBackupWorker>(
            1, java.util.concurrent.TimeUnit.HOURS
        ).build()
        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "HourlyBackupWork",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )

        val initialRoute = if (intent?.getStringExtra("navigate_to") == "settings") {
            "settings"
        } else {
            null
        }

        setContent {
            CashPLApp(
                cashViewModel = cashViewModel,
                authViewModel = authViewModel,
                backupViewModel = backupViewModel,
                notificationViewModel = notificationViewModel,
                initialRoute = initialRoute
            )
        }
    }
}
