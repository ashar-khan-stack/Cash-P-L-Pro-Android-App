package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.BackupRepository
import com.example.worker.BackupReminderManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.worker.NotificationHelper
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class BackupUiState(
    val isLoading: Boolean = false,
    val lastStatus: String = "Never backed up",
    val lastBackupTime: Long = 0L,
    val backupHistory: List<File> = emptyList(),
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val googleAccountEmail: String? = null,
    val isGoogleDriveConnected: Boolean = false,
    val isReminderEnabled: Boolean = false,
    val reminderTimeStr: String = "08:00 PM"
)

class BackupViewModel(private val backupRepository: BackupRepository) : ViewModel() {
    val repository = backupRepository
    private val reminderManager = BackupReminderManager(backupRepository.context)

    private val _uiState = MutableStateFlow(
        BackupUiState(
            lastStatus = backupRepository.lastBackupStatus,
            lastBackupTime = backupRepository.lastBackupTime,
            backupHistory = backupRepository.getBackupHistory(),
            googleAccountEmail = backupRepository.googleDriveService.getConnectedAccountEmail(),
            isGoogleDriveConnected = backupRepository.googleDriveService.getConnectedAccountEmail() != null,
            isReminderEnabled = BackupReminderManager(backupRepository.context).isReminderEnabled(),
            reminderTimeStr = BackupReminderManager(backupRepository.context).getFormattedTime()
        )
    )
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun loadReminderSettings() {
        _uiState.update {
            it.copy(
                isReminderEnabled = reminderManager.isReminderEnabled(),
                reminderTimeStr = reminderManager.getFormattedTime()
            )
        }
    }

    fun toggleReminder(enabled: Boolean) {
        val hour = reminderManager.getReminderHour()
        val minute = reminderManager.getReminderMinute()
        reminderManager.saveReminderSettings(enabled, hour, minute)
        loadReminderSettings()
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        val enabled = reminderManager.isReminderEnabled()
        reminderManager.saveReminderSettings(enabled, hour, minute)
        loadReminderSettings()
    }

    fun createBackup() {
        exportJson {}
    }

    fun generateCsvContent(onReady: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            try {
                val content = backupRepository.getCsvExportContent()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        lastStatus = backupRepository.lastBackupStatus,
                        lastBackupTime = backupRepository.lastBackupTime,
                        backupHistory = backupRepository.getBackupHistory()
                    )
                }
                onReady(content)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate CSV content"
                    )
                }
            }
        }
    }

    fun generateJsonContent(onReady: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            try {
                val content = backupRepository.getJsonExportContent()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        lastStatus = backupRepository.lastBackupStatus,
                        lastBackupTime = backupRepository.lastBackupTime,
                        backupHistory = backupRepository.getBackupHistory()
                    )
                }
                onReady(content)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate JSON content"
                    )
                }
            }
        }
    }

    fun updateBackupStatus(status: String) {
        backupRepository.setBackupStatus(status)
        _uiState.update {
            it.copy(
                lastStatus = backupRepository.lastBackupStatus,
                lastBackupTime = backupRepository.lastBackupTime,
                backupHistory = backupRepository.getBackupHistory(),
                googleAccountEmail = backupRepository.googleDriveService.getConnectedAccountEmail(),
                isGoogleDriveConnected = backupRepository.googleDriveService.getConnectedAccountEmail() != null
            )
        }
    }

    fun connectGoogleDrive(email: String) {
        _uiState.update {
            it.copy(
                googleAccountEmail = email,
                isGoogleDriveConnected = true,
                successMessage = "Google Drive connected: $email"
            )
        }
    }

    fun disconnectGoogleDrive(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            try {
                repository.googleDriveService.getGoogleSignInClient().signOut()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        googleAccountEmail = null,
                        isGoogleDriveConnected = false,
                        successMessage = "Google Drive disconnected successfully."
                    )
                }
                onComplete()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Failed to disconnect: ${e.localizedMessage}"
                    )
                }
            }
        }
    }


    fun backupToGoogleDrive() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.performGoogleDriveBackup()
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastStatus = repository.lastBackupStatus,
                            lastBackupTime = repository.lastBackupTime,
                            successMessage = "Google Drive Backup Successful"
                        )
                    }
                    NotificationHelper.showNotification(repository.context, "Backup Successful", "Google Drive backup completed.", 2002, "settings")
                },
                onFailure = { e ->
                    val errorMsg = e.message ?: "Google Drive backup failed"
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = errorMsg
                        )
                    }
                    NotificationHelper.showNotification(repository.context, "Backup Failed", errorMsg, 2003, "settings")
                }
            )
        }
    }


    fun restoreFromGoogleDrive(onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.performGoogleDriveRestore()
            result.fold(
                onSuccess = { count ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastStatus = repository.lastBackupStatus,
                            successMessage = "Restored $count records from Google Drive successfully."
                        )
                    }
                    onComplete(count)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Google Drive restore failed."
                        )
                    }
                }
            )
        }
    }

    fun exportCsv(onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.performCsvExport()
            result.fold(
                onSuccess = { file ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastStatus = repository.lastBackupStatus,
                            lastBackupTime = repository.lastBackupTime,
                            backupHistory = repository.getBackupHistory(),
                            successMessage = "CSV Exported successfully."
                        )
                    }
                    onFileReady(file)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "CSV Export failed"
                        )
                    }
                }
            )
        }
    }

    fun exportJson(onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.performJsonExport()
            result.fold(
                onSuccess = { file ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastStatus = repository.lastBackupStatus,
                            lastBackupTime = repository.lastBackupTime,
                            backupHistory = repository.getBackupHistory(),
                            successMessage = "JSON Exported successfully."
                        )
                    }
                    onFileReady(file)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "JSON Export failed"
                        )
                    }
                }
            )
        }
    }

    fun restoreCsvContent(content: String, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.restoreFromCsvContent(content)
            result.fold(
                onSuccess = { count ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastStatus = repository.lastBackupStatus,
                            successMessage = "CSV backup restored successfully ($count transactions)."
                        )
                    }
                    onComplete(count)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "CSV Restore failed"
                        )
                    }
                }
            )
        }
    }

    fun restoreJsonContent(content: String, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.restoreFromJsonContent(content)
            result.fold(
                onSuccess = { count ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastStatus = repository.lastBackupStatus,
                            successMessage = "JSON backup restored successfully ($count transactions)."
                        )
                    }
                    onComplete(count)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "JSON Restore failed"
                        )
                    }
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}

class BackupViewModelFactory(private val repository: BackupRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BackupViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BackupViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
