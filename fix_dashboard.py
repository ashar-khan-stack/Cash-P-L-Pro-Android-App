import re

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "r") as f:
    content = f.read()

# Fix copy( without closing )
content = re.sub(r'(\.copy\([^)]*?\n\s+color = [^\n]+)\n\n\s+\)', r'\1\n                        )\n                    )', content)
content = re.sub(r'(letterSpacing = [^\n]+)\n\n\s+\)', r'\1\n                        )\n                    )', content)

# Fix Modifier missing )
content = re.sub(r'(modifier = Modifier\.[^\n]+)\n\n\s+\)', r'\1\n                    )', content)

# Write back
with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "w") as f:
    f.write(content)

