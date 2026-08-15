package com.example.data.repository

import android.content.Context
import com.example.data.db.dao.TransactionDao
import com.example.data.db.entities.TransactionEntity
import com.example.data.db.entities.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.example.worker.BackupReminderManager
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupRepository(
    val context: Context,
    private val transactionDao: TransactionDao
) {
    var lastBackupStatus: String = "Never backed up"
    var lastBackupTime: Long = 0L
    val googleDriveService = GoogleDriveService(context)

    fun recordBackupSuccess() {
        BackupReminderManager(context).recordBackupSuccess()
    }

    fun setBackupStatus(status: String) {
        lastBackupStatus = status
        lastBackupTime = System.currentTimeMillis()
        recordBackupSuccess()
    }

    private fun isInternetAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        return when {
            activeNetwork.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> true
            activeNetwork.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            activeNetwork.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) -> true
            else -> false
        }
    }

    suspend fun performGoogleDriveBackup(): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isInternetAvailable()) {
            return@withContext Result.failure(Exception("Internet connection required for Google Drive Backup."))
        }
        try {
            val email = googleDriveService.getConnectedAccountEmail()
            if (email == null) {
                return@withContext Result.failure(Exception("Google Drive is not connected. Please connect your Google account first."))
            }

            var token = googleDriveService.getAccessToken(forceRefresh = false)
            if (token == null) {
                return@withContext Result.failure(Exception("Failed to obtain Google credentials."))
            }

            val content = getJsonExportContent()

            var fileId = googleDriveService.searchBackupFile(token)
            if (fileId == null) {
                token = googleDriveService.getAccessToken(forceRefresh = true)
                if (token == null) {
                    return@withContext Result.failure(Exception("Failed to refresh Google credentials."))
                }
                fileId = googleDriveService.searchBackupFile(token)
            }

            if (fileId == null) {
                fileId = googleDriveService.createBackupFile(token)
                if (fileId == null) {
                    return@withContext Result.failure(Exception("Failed to create backup file in Google Drive."))
                }
            }

            val success = googleDriveService.uploadBackupContent(token, fileId, content)
            if (success) {
                lastBackupTime = System.currentTimeMillis()
                lastBackupStatus = "Google Drive Backup Successful"
                recordBackupSuccess()
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to upload content to Google Drive."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun performGoogleDriveRestore(): Result<Int> = withContext(Dispatchers.IO) {
        if (!isInternetAvailable()) {
            return@withContext Result.failure(Exception("Internet connection required for Google Drive Restore."))
        }
        try {
            val email = googleDriveService.getConnectedAccountEmail()
            if (email == null) {
                return@withContext Result.failure(Exception("Google Drive is not connected. Please connect your Google account first."))
            }

            var token = googleDriveService.getAccessToken(forceRefresh = false)
            if (token == null) {
                return@withContext Result.failure(Exception("Failed to obtain Google credentials."))
            }

            var fileId = googleDriveService.searchBackupFile(token)
            if (fileId == null) {
                token = googleDriveService.getAccessToken(forceRefresh = true)
                if (token == null) {
                    return@withContext Result.failure(Exception("Failed to refresh Google credentials."))
                }
                fileId = googleDriveService.searchBackupFile(token)
            }

            if (fileId == null) {
                return@withContext Result.failure(Exception("No Cash P&L Pro backup was found on this Google Drive account."))
            }

            val content = googleDriveService.downloadBackupContent(token, fileId)
            if (content == null) {
                return@withContext Result.failure(Exception("Failed to download backup file content from Google Drive."))
            }

            restoreFromJsonContent(content)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getBackupHistory(): List<File> {
        val backupDir = File(context.getExternalFilesDir(null), "backups")
        if (!backupDir.exists() || !backupDir.isDirectory) return emptyList()
        return backupDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    suspend fun performLocalBackup(): Result<File> = performJsonExport()

    suspend fun getJsonExportContent(): String = withContext(Dispatchers.IO) {
        val transactions = transactionDao.getAllTransactionsList()
        val rootObj = JSONObject()
        val txArray = JSONArray()
        for (tx in transactions) {
            val obj = JSONObject().apply {
                put("id", tx.id)
                put("type", tx.type.name)
                put("totalAmount", tx.totalAmount)
                put("timestamp", tx.timestamp)
                put("category", tx.category)
                put("notes", tx.notes)
                put("notes500Count", tx.notes500Count)
                put("notes1000Count", tx.notes1000Count)
                put("notes5000Count", tx.notes5000Count)
                put("userId", tx.userId)
            }
            txArray.put(obj)
        }
        rootObj.put("transactions", txArray)
        rootObj.put("backupFormatVersion", 1)
        rootObj.put("version", 1)
        rootObj.put("timestamp", System.currentTimeMillis())
        rootObj.toString(2)
    }

    suspend fun getCsvExportContent(): String = withContext(Dispatchers.IO) {
        val transactions = transactionDao.getAllTransactionsList()
        val sb = StringBuilder()
        sb.append("id,type,totalAmount,timestamp,category,notes,notes500Count,notes1000Count,notes5000Count,userId\n")
        fun escapeCsv(value: String): String {
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                return "\"" + value.replace("\"", "\"\"") + "\""
            }
            return value
        }
        for (tx in transactions) {
            val line = listOf(
                tx.id.toString(),
                tx.type.name,
                tx.totalAmount.toString(),
                tx.timestamp.toString(),
                escapeCsv(tx.category),
                escapeCsv(tx.notes),
                tx.notes500Count.toString(),
                tx.notes1000Count.toString(),
                tx.notes5000Count.toString(),
                tx.userId.toString()
            ).joinToString(",")
            sb.append(line).append("\n")
        }
        sb.toString()
    }

    suspend fun performJsonExport(): Result<File> = withContext(Dispatchers.IO) {
        try {
            val transactions = transactionDao.getAllTransactionsList()

            val rootObj = JSONObject()
            val txArray = JSONArray()
            for (tx in transactions) {
                val obj = JSONObject().apply {
                    put("id", tx.id)
                    put("type", tx.type.name)
                    put("totalAmount", tx.totalAmount)
                    put("timestamp", tx.timestamp)
                    put("category", tx.category)
                    put("notes", tx.notes)
                    put("notes500Count", tx.notes500Count)
                    put("notes1000Count", tx.notes1000Count)
                    put("notes5000Count", tx.notes5000Count)
                    put("userId", tx.userId)
                }
                txArray.put(obj)
            }

            rootObj.put("transactions", txArray)
            rootObj.put("backupFormatVersion", 1)
            rootObj.put("version", 1)
            rootObj.put("timestamp", System.currentTimeMillis())

            val backupDir = File(context.getExternalFilesDir(null), "backups")
            if (!backupDir.exists()) backupDir.mkdirs()

            val fileName = "CashPL_Backup_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.json"
            val file = File(backupDir, fileName)
            file.writeText(rootObj.toString(2))

            lastBackupTime = System.currentTimeMillis()
            lastBackupStatus = "JSON Export Successful (${transactions.size} txs)"
            recordBackupSuccess()
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun performCsvExport(): Result<File> = withContext(Dispatchers.IO) {
        try {
            val transactions = transactionDao.getAllTransactionsList()
            val backupDir = File(context.getExternalFilesDir(null), "backups")
            if (!backupDir.exists()) backupDir.mkdirs()

            val fileName = "CashPL_Transactions_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.csv"
            val file = File(backupDir, fileName)

            fun escapeCsv(value: String): String {
                if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                    return "\"" + value.replace("\"", "\"\"") + "\""
                }
                return value
            }

            FileWriter(file).use { writer ->
                writer.append("id,type,totalAmount,timestamp,category,notes,notes500Count,notes1000Count,notes5000Count,userId\n")
                for (tx in transactions) {
                    val line = listOf(
                        tx.id.toString(),
                        tx.type.name,
                        tx.totalAmount.toString(),
                        tx.timestamp.toString(),
                        escapeCsv(tx.category),
                        escapeCsv(tx.notes),
                        tx.notes500Count.toString(),
                        tx.notes1000Count.toString(),
                        tx.notes5000Count.toString(),
                        tx.userId.toString()
                    ).joinToString(",")
                    writer.append(line).append("\n")
                }
            }

            lastBackupTime = System.currentTimeMillis()
            lastBackupStatus = "CSV Export Successful (${transactions.size} txs)"
            recordBackupSuccess()
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromBackupFile(fileContent: String): Result<Int> = restoreFromJsonContent(fileContent)

    suspend fun restoreFromJsonContent(fileContent: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            if (fileContent.isBlank()) {
                return@withContext Result.failure(Exception("Backup file is empty."))
            }
            val rootObj = JSONObject(fileContent)
            val formatVersion = if (rootObj.has("backupFormatVersion")) {
                rootObj.optInt("backupFormatVersion", 1)
            } else if (rootObj.has("version")) {
                rootObj.optInt("version", 1)
            } else {
                1
            }

            if (formatVersion > 1) {
                return@withContext Result.failure(Exception("Unsupported backup format version: $formatVersion"))
            }

            val txArray = rootObj.optJSONArray("transactions")
                ?: return@withContext Result.failure(Exception("Invalid backup format: 'transactions' array missing."))

            val transactionsList = mutableListOf<TransactionEntity>()
            for (i in 0 until txArray.length()) {
                val obj = txArray.getJSONObject(i)
                val typeStr = obj.optString("type", TransactionType.INCOME.name)
                val type = try { TransactionType.valueOf(typeStr) } catch (e: Exception) { TransactionType.INCOME }

                transactionsList.add(
                    TransactionEntity(
                        id = obj.optLong("id", 0L),
                        type = type,
                        totalAmount = obj.optDouble("totalAmount", 0.0),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        category = obj.optString("category", "General"),
                        notes = obj.optString("notes", ""),
                        notes500Count = obj.optInt("notes500Count", 0),
                        notes1000Count = obj.optInt("notes1000Count", 0),
                        notes5000Count = obj.optInt("notes5000Count", 0),
                        userId = obj.optLong("userId", 1L)
                    )
                )
            }

            // Atomic snapshot restoration
            transactionDao.replaceAllTransactions(transactionsList)

            lastBackupStatus = "JSON Restored ${transactionsList.size} transactions"
            Result.success(transactionsList.size)
        } catch (e: Exception) {
            Result.failure(Exception("Invalid JSON format: ${e.localizedMessage}"))
        }
    }

    suspend fun restoreFromCsvContent(fileContent: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            if (fileContent.isBlank()) {
                return@withContext Result.failure(Exception("CSV file is empty."))
            }
            val lines = fileContent.lines().filter { it.isNotBlank() }
            if (lines.isEmpty()) {
                return@withContext Result.failure(Exception("CSV file has no content."))
            }
            val header = lines.first().lowercase()
            if (!header.contains("type") && !header.contains("amount") && !header.contains("totalamount")) {
                return@withContext Result.failure(Exception("Invalid CSV header format."))
            }

            val transactionsList = mutableListOf<TransactionEntity>()
            for (i in 1 until lines.size) {
                val line = lines[i]
                val tokens = mutableListOf<String>()
                var sb = StringBuilder()
                var inQuotes = false
                var j = 0
                while (j < line.length) {
                    val c = line[j]
                    if (c == '"') {
                        if (inQuotes && j + 1 < line.length && line[j + 1] == '"') {
                            sb.append('"')
                            j++
                        } else {
                            inQuotes = !inQuotes
                        }
                    } else if (c == ',' && !inQuotes) {
                        tokens.add(sb.toString().trim())
                        sb = StringBuilder()
                    } else {
                        sb.append(c)
                    }
                    j++
                }
                tokens.add(sb.toString().trim())

                if (tokens.size >= 3) {
                    val id = tokens.getOrElse(0) { "0" }.toLongOrNull() ?: 0L
                    val typeStr = tokens.getOrElse(1) { "INCOME" }
                    val type = try { TransactionType.valueOf(typeStr) } catch (e: Exception) { TransactionType.INCOME }
                    val totalAmount = tokens.getOrElse(2) { "0.0" }.toDoubleOrNull() ?: 0.0
                    val timestamp = tokens.getOrElse(3) { System.currentTimeMillis().toString() }.toLongOrNull() ?: System.currentTimeMillis()
                    val category = tokens.getOrElse(4) { "General" }
                    val notes = tokens.getOrElse(5) { "" }
                    val notes500Count = tokens.getOrElse(6) { "0" }.toIntOrNull() ?: 0
                    val notes1000Count = tokens.getOrElse(7) { "0" }.toIntOrNull() ?: 0
                    val notes5000Count = tokens.getOrElse(8) { "0" }.toIntOrNull() ?: 0
                    val userId = tokens.getOrElse(9) { "1" }.toLongOrNull() ?: 1L

                    transactionsList.add(
                        TransactionEntity(
                            id = id,
                            type = type,
                            totalAmount = totalAmount,
                            timestamp = timestamp,
                            category = category,
                            notes = notes,
                            notes500Count = notes500Count,
                            notes1000Count = notes1000Count,
                            notes5000Count = notes5000Count,
                            userId = userId
                        )
                    )
                }
            }

            // Atomic snapshot restoration
            transactionDao.replaceAllTransactions(transactionsList)
            lastBackupStatus = "CSV Restored ${transactionsList.size} transactions"
            Result.success(transactionsList.size)
        } catch (e: Exception) {
            Result.failure(Exception("Invalid CSV format: ${e.localizedMessage}"))
        }
    }
}
