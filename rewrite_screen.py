import re

with open("app/src/main/java/com/example/ui/screens/settings/BackupSettingsScreen.kt", "r") as f:
    code = f.read()

# We want to replace the `Scaffold(...)` call all the way to the end of the `}` that closes `Scaffold`.
# It's better to just replace the whole Scaffold block, but we need to keep the Dialogs that are below it.

# Let's find the start of Scaffold
scaffold_start = code.find("    Scaffold(")
if scaffold_start == -1:
    print("Scaffold not found")
    exit(1)

# Find the end of Scaffold (which is right before `if (showConfirmRestoreDialog) {`)
dialog_start = code.find("    if (showConfirmRestoreDialog) {")

if dialog_start == -1:
    print("Dialog not found")
    exit(1)

scaffold_code = code[scaffold_start:dialog_start]

# We will build a new Scaffold content
new_scaffold = """    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF8FAFC),
                    titleContentColor = Color(0xFF1E293B)
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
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
                            Icon(Icons.Default.ListAlt, contentDescription = null, tint = Color(0xFF64748B))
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
"""

with open("app/src/main/java/com/example/ui/screens/settings/BackupSettingsScreen.kt", "w") as f:
    f.write(code[:scaffold_start] + new_scaffold + code[dialog_start:])

