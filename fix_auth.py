with open("app/src/main/java/com/example/ui/screens/auth/AuthScreen.kt", "r") as f:
    content = f.read()

import re

# Insert LaunchedEffect(uiState.isAuthenticated) { if (uiState.isAuthenticated) onAuthSuccess() }
effect = """
    LaunchedEffect(uiState.isAuthenticated) {
        if (uiState.isAuthenticated) {
            onAuthSuccess()
        }
    }
    LaunchedEffect(uiState.isBiometricPromptRequired) {
"""

content = content.replace("    LaunchedEffect(uiState.isBiometricPromptRequired) {", effect)

with open("app/src/main/java/com/example/ui/screens/auth/AuthScreen.kt", "w") as f:
    f.write(content)
