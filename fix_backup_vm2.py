with open("app/src/main/java/com/example/ui/viewmodel/BackupViewModel.kt", "r") as f:
    content = f.read()

import re

# Update backupToGoogleDrive
new_fn = """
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
"""
content = re.sub(r'    fun backupToGoogleDrive\(\) \{.*?\}', new_fn, content, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/viewmodel/BackupViewModel.kt", "w") as f:
    f.write(content)
