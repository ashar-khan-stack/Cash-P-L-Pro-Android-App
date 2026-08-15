import re

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "r") as f:
    content = f.read()

# Fix `contentAlignment = Alignment.Center\n {` -> `) {`
content = re.sub(r'contentAlignment = (Alignment\.[A-Za-z]+)\s*\n\s*\{', r'contentAlignment = \1\n                        ) {', content)

# Fix `horizontalArrangement = Arrangement.spacedBy(X.dp)\n {` -> `) {`
content = re.sub(r'horizontalArrangement = Arrangement.spacedBy\(([^)]+)\)\s*\n\s*\{', r'horizontalArrangement = Arrangement.spacedBy(\1)\n                        ) {', content)

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "w") as f:
    f.write(content)
