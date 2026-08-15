package com.example.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "backup_account")
data class BackupAccountEntity(
    @PrimaryKey val id: Long = 1L,
    val email: String = "muhammadannus0333@gmail.com",
    val googleAccountId: String? = "google-oauth-user-0333",
    val isOAuthVerified: Boolean = false,
    val isOtpVerified: Boolean = false,
    val driveFolderId: String? = null,
    val driveFolderName: String = "Cash P&L Pro Backup",
    val autoBackupEnabled: Boolean = true,
    val backupFrequency: String = "Hourly",
    val lastBackupTimestamp: Long? = null,
    val nextBackupTimestamp: Long? = null,
    val lastBackupStatus: String = "Pending Setup"
)

@Entity(tableName = "backup_records")
data class BackupRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val cloudFileId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val recordCount: Int,
    val sizeBytes: Long,
    val status: String, // "SUCCESS", "FAILED"
    val accountEmail: String
)
