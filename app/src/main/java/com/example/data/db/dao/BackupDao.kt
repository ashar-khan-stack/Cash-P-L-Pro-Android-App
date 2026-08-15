package com.example.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.db.entities.BackupAccountEntity
import com.example.data.db.entities.BackupRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BackupDao {
    @Query("SELECT * FROM backup_account WHERE id = 1 LIMIT 1")
    fun getBackupAccountFlow(): Flow<BackupAccountEntity?>

    @Query("SELECT * FROM backup_account WHERE id = 1 LIMIT 1")
    suspend fun getBackupAccount(): BackupAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAccount(account: BackupAccountEntity)

    @Query("SELECT * FROM backup_records ORDER BY timestamp DESC")
    fun getBackupRecordsFlow(): Flow<List<BackupRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupRecord(record: BackupRecordEntity)

    @Query("DELETE FROM backup_account")
    suspend fun clearBackupAccount()

    @Query("DELETE FROM backup_records")
    suspend fun clearBackupRecords()
}
