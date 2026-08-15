with open("app/src/main/java/com/example/ui/screens/settings/BackupSettingsScreen.kt", "r") as f:
    content = f.read()

import re

# Remove navigationIcon = { ... },
content = re.sub(r'                navigationIcon = \{.*?\},', '', content, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/screens/settings/BackupSettingsScreen.kt", "w") as f:
    f.write(content)

