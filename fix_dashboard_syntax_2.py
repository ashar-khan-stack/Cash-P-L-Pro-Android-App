import re

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "r") as f:
    content = f.read()

# Fix `horizontalAlignment = Alignment.CenterHorizontally\n     {`
content = re.sub(r'horizontalAlignment = (Alignment\.[A-Za-z]+)\s*\n\s*\{', r'horizontalAlignment = \1\n                            ) {', content)

# Fix `verticalAlignment = Alignment.CenterVertically\n     {`
content = re.sub(r'verticalAlignment = (Alignment\.[A-Za-z]+)\s*\n\s*\{', r'verticalAlignment = \1\n                            ) {', content)

# Fix `onDismissRequest = { ... }\n     {`
content = re.sub(r'onDismissRequest = \{([^\}]+)\}\s*\n\s*\{', r'onDismissRequest = {\1}\n                            ) {', content)

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "w") as f:
    f.write(content)
