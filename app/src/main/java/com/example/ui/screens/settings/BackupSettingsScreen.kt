package com.example.ui.screens.settings

import android.net.Uri
import android.widget.Toast
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.common.api.ApiException
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightSurface
import com.example.ui.viewmodel.BackupViewModel
import com.example.ui.viewmodel.CashPLViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSettingsScreen(
    backupViewModel: BackupViewModel,
    cashViewModel: CashPLViewModel,
    isBiometricsEnabled: Boolean,
    onToggleBiometrics: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val backupUiState by backupViewModel.uiState.collectAsState()
    val context = LocalContext.current

    var selectedFormat by remember { mutableStateOf<String?>(null) } // "CSV" or "JSON"
    var expandedFormatMenu by remember { mutableStateOf(false) }
    var showConfirmRestoreDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var pendingExportContent by remember { mutableStateOf<String?>(null) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            if (account != null && account.email != null) {
                backupViewModel.connectGoogleDrive(account.email!!)
            } else {
                Toast.makeText(context, "Sign-In completed but no email returned.", Toast.LENGTH_SHORT).show()
            }
        } catch (e: ApiException) {
            if (e.statusCode == 12501) {
                android.util.Log.w("BackupSettingsScreen", "Google Sign-In cancelled by user.")
            } else {
                val errorMessage = "Google Sign-In failed (Status Code: ${e.statusCode}, Message: ${e.localizedMessage ?: "Unknown"})"
                android.util.Log.e("BackupSettingsScreen", errorMessage, e)
                Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            val errorMessage = "Google Sign-In failed: ${e.localizedMessage ?: e.javaClass.simpleName}"
            android.util.Log.e("BackupSettingsScreen", errorMessage, e)
            Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
        }
    }

    val createCsvDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val content = pendingExportContent
            if (content != null) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(content.toByteArray())
                    }
                    Toast.makeText(context, "CSV backup exported successfully.", Toast.LENGTH_LONG).show()
                    backupViewModel.updateBackupStatus("CSV Export Successful")
                } catch (e: Exception) {
                    Toast.makeText(context, "Unable to save the backup file. Please choose another location and try again.", Toast.LENGTH_LONG).show()
                }
            }
            pendingExportContent = null
        }
    }

    val createJsonDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val content = pendingExportContent
            if (content != null) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(content.toByteArray())
                    }
                    Toast.makeText(context, "JSON backup exported successfully.", Toast.LENGTH_LONG).show()
                    backupViewModel.updateBackupStatus("JSON Export Successful")
                } catch (e: Exception) {
                    Toast.makeText(context, "Unable to save the backup file. Please choose another location and try again.", Toast.LENGTH_LONG).show()
                }
            }
            pendingExportContent = null
        }
    }

    val restoreFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            val name = cursor?.use {
                val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && it.moveToFirst()) it.getString(nameIndex) else uri.lastPathSegment
            } ?: uri.lastPathSegment
            selectedFileName = name
            showConfirmRestoreDialog = true
        }
    }

    val reminderManager = remember { com.example.worker.BackupReminderManager(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            backupViewModel.toggleReminder(true)
            Toast.makeText(context, "Daily Backup Reminder Enabled!", Toast.LENGTH_SHORT).show()
        } else {
            backupViewModel.toggleReminder(false)
            Toast.makeText(context, "Permission denied. You can enable reminders later in system Settings.", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(backupUiState.successMessage) {
        backupUiState.successMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            backupViewModel.clearMessages()
        }
    }

    LaunchedEffect(backupUiState.errorMessage) {
        backupUiState.errorMessage?.let {
            Toast.makeText(context, "Error: $it", Toast.LENGTH_LONG).show()
            backupViewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF8FAFC),
                    titleContentColor = Color(0xFF1E293B)
                ),

                actions = {
                    IconButton(onClick = onLogout, modifier = Modifier.testTag("logout_icon_button")) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Log Out", tint = Color(0xFFD32F2F))
                    }
                }
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Header
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Backup & Restore",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Keep your financial data safe and accessible.",
                    fontSize = 16.sp,
                    color = Color(0xFF64748B)
                )
            }

            // Backup Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Backup Your Data", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Choose how you want to protect your financial records.", fontSize = 14.sp, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(24.dp))

                    // Option 1: Google Drive
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.size(48.dp).background(Color(0xFFE8F5E9), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, tint = EmeraldPrimary)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Google Drive Backup", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color(0xFF1E293B))
                            Text("Backup securely to Google Drive", fontSize = 13.sp, color = Color(0xFF64748B))
                        }
                        Button(
                            onClick = {
                                if (backupUiState.isGoogleDriveConnected) {
                                    backupViewModel.backupToGoogleDrive()
                                } else {
                                    val signInIntent = backupViewModel.repository.googleDriveService.getGoogleSignInClient().signInIntent
                                    googleSignInLauncher.launch(signInIntent)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(if (backupUiState.isGoogleDriveConnected) "Backup" else "Connect", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    Spacer(modifier = Modifier.height(16.dp))

                    // Option 2: CSV
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.size(48.dp).background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = Color(0xFF64748B))
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export CSV", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color(0xFF1E293B))
                            Text("Save your financial data as a CSV file", fontSize = 13.sp, color = Color(0xFF64748B))
                        }
                        OutlinedButton(
                            onClick = {
                                backupViewModel.generateCsvContent { content ->
                                    pendingExportContent = content
                                    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                                    createCsvDocLauncher.launch("Backup_$dateStr.csv")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("Export", color = Color(0xFF1E293B), fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    Spacer(modifier = Modifier.height(16.dp))

                    // Option 3: JSON
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.size(48.dp).background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Code, contentDescription = null, tint = Color(0xFF64748B))
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export JSON", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color(0xFF1E293B))
                            Text("Save a complete JSON backup", fontSize = 13.sp, color = Color(0xFF64748B))
                        }
                        OutlinedButton(
                            onClick = {
                                backupViewModel.generateJsonContent { content ->
                                    pendingExportContent = content
                                    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                                    createJsonDocLauncher.launch("Backup_$dateStr.json")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("Export", color = Color(0xFF1E293B), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Restore Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Restore Your Data", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Restore your financial records from a backup file.", fontSize = 14.sp, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(24.dp))

                    Text("Choose restore method", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { expandedFormatMenu = true },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFF8FAFC), contentColor = Color(0xFF1E293B))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (selectedFormat) {
                                        "CSV" -> "Import CSV"
                                        "JSON" -> "Import JSON"
                                        "DRIVE" -> "Import from Google Drive"
                                        else -> "Select method"
                                    },
                                    color = if (selectedFormat != null) Color(0xFF1E293B) else Color(0xFF94A3B8),
                                    fontSize = 16.sp
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF64748B))
                            }
                        }

                        DropdownMenu(
                            expanded = expandedFormatMenu,
                            onDismissRequest = { expandedFormatMenu = false },
                            modifier = Modifier.background(Color.White)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Import CSV", color = Color(0xFF1E293B)) },
                                onClick = { selectedFormat = "CSV"; expandedFormatMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Import JSON", color = Color(0xFF1E293B)) },
                                onClick = { selectedFormat = "JSON"; expandedFormatMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Import from Google Drive", color = Color(0xFF1E293B)) },
                                onClick = { selectedFormat = "DRIVE"; expandedFormatMenu = false }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (selectedFormat == "DRIVE") {
                        var showDriveRestoreConfirm by remember { mutableStateOf(false) }
                        Button(
                            onClick = {
                                if (backupUiState.isGoogleDriveConnected) {
                                    showDriveRestoreConfirm = true
                                } else {
                                    Toast.makeText(context, "Please connect to Google Drive first by clicking Backup.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Restore from Cloud", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                        
                        if (showDriveRestoreConfirm) {
                            AlertDialog(
                                onDismissRequest = { showDriveRestoreConfirm = false },
                                title = { Text("Confirm Cloud Restore") },
                                text = { Text("Are you sure you want to download and restore the backup from Google Drive? This will overwrite your current transaction history.") },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            showDriveRestoreConfirm = false
                                            backupViewModel.restoreFromGoogleDrive { count ->
                                                Toast.makeText(context, "Restored $count transactions from Google Drive", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    ) {
                                        Text("Restore", color = EmeraldPrimary)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showDriveRestoreConfirm = false }) {
                                        Text("Cancel")
                                    }
                                }
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (selectedFormat == "CSV") {
                                    restoreFileLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*"))
                                } else if (selectedFormat == "JSON") {
                                    restoreFileLauncher.launch(arrayOf("application/json", "*/*"))
                                }
                            },
                            enabled = selectedFormat != null && !backupUiState.isLoading,
                            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("select_file_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                disabledContainerColor = Color(0xFFE2E8F0),
                                disabledContentColor = Color(0xFF94A3B8)
                            )
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (selectedFileName != null) "Selected: ${selectedFileName?.take(15)}..." else "Select Backup File", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (backupUiState.isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            }

            // Backup Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isSuccess = backupUiState.lastStatus.contains("Success", ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(if (isSuccess) Color(0xFFE8F5E9) else Color(0xFFF1F5F9), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (isSuccess) EmeraldPrimary else Color(0xFF64748B),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Last Backup",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B)
                        )
                        val timeText = if (backupUiState.lastBackupTime > 0) {
                            SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(backupUiState.lastBackupTime))
                        } else {
                            "No previous backup"
                        }
                        Text(
                            text = timeText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        if (backupUiState.lastStatus.isNotEmpty()) {
                            Text(
                                text = backupUiState.lastStatus,
                                fontSize = 13.sp,
                                color = if (isSuccess) EmeraldPrimary else Color(0xFF64748B),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Other Settings (Daily Reminder & Biometrics)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Advanced Settings", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                    
                    // Reminder
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Backup Reminder", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Color(0xFF1E293B))
                            Text(if (backupUiState.isReminderEnabled) "Scheduled: ${backupUiState.reminderTimeStr}" else "Disabled", fontSize = 13.sp, color = Color(0xFF64748B))
                        }
                        Switch(
                            checked = backupUiState.isReminderEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val hasPermission = ContextCompat.checkSelfPermission(
                                            context,
                                            android.Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED

                                        if (hasPermission) {
                                            backupViewModel.toggleReminder(true)
                                            Toast.makeText(context, "Daily Backup Reminder Enabled!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        backupViewModel.toggleReminder(true)
                                        Toast.makeText(context, "Daily Backup Reminder Enabled!", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    backupViewModel.toggleReminder(false)
                                    Toast.makeText(context, "Reminder Disabled", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = EmeraldPrimary
                            )
                        )
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    // Biometric
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric Unlock", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Color(0xFF1E293B))
                            Text("Require fingerprint/face lock", fontSize = 13.sp, color = Color(0xFF64748B))
                        }
                        Switch(
                            checked = isBiometricsEnabled,
                            onCheckedChange = onToggleBiometrics,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = EmeraldPrimary
                            )
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    if (showConfirmRestoreDialog) {
        AlertDialog(
            onDismissRequest = {
                showConfirmRestoreDialog = false
                pendingRestoreUri = null
            },
            title = { Text("Confirm Restore") },
            text = { Text("Restoring this backup will replace your current transaction history with an exact snapshot from the backup file. Do you want to continue?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmRestoreDialog = false
                        val uri = pendingRestoreUri
                        val format = selectedFormat
                        if (uri != null && format != null) {
                            try {
                                val inputStream = context.contentResolver.openInputStream(uri)
                                val content = inputStream?.bufferedReader()?.use { it.readText() } ?: ""
                                if (format == "CSV") {
                                    backupViewModel.restoreCsvContent(content) { count ->
                                        Toast.makeText(context, "CSV restored successfully ($count records)", Toast.LENGTH_SHORT).show()
                                    }
                                } else if (format == "JSON") {
                                    backupViewModel.restoreJsonContent(content) { count ->
                                        Toast.makeText(context, "JSON restored successfully ($count records)", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed to read file: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                        }
                        pendingRestoreUri = null
                    },
                    modifier = Modifier.testTag("dialog_continue_button")
                ) {
                    Text("Continue", color = EmeraldPrimary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConfirmRestoreDialog = false
                        pendingRestoreUri = null
                    },
                    modifier = Modifier.testTag("dialog_cancel_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
