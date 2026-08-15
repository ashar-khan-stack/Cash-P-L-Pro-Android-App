with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "r") as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    if "Spacer(modifier = Modifier.height(110.dp)) // Avoid content hiding under floating bottom bar" in line:
        new_lines.append("""
        transactionToDelete?.let { tx ->
            AlertDialog(
                onDismissRequest = { transactionToDelete = null },
                title = { Text(text = "Delete Transaction?", fontWeight = FontWeight.Bold) },
                text = { Text(text = "Are you sure you want to delete this transaction? This action cannot be undone.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteTransaction(tx.id)
                            transactionToDelete = null
                        }
                    ) {
                        Text("DELETE", color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { transactionToDelete = null }) {
                        Text("CANCEL", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
""")
    new_lines.append(line)

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "w") as f:
    f.writelines(new_lines)
