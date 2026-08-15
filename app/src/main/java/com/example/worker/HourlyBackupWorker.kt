package com.example.worker

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.data.db.AppDatabase
import com.example.data.repository.BackupRepository
import kotlinx.coroutines.runBlocking

class HourlyBackupWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val repo = BackupRepository(applicationContext, database.transactionDao())
        runBlocking {
            repo.performLocalBackup()
            if (repo.googleDriveService.getConnectedAccountEmail() != null) {
                repo.performGoogleDriveBackup()
            }
        }
        return Result.success()
    }
}
