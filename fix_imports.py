with open("app/src/main/java/com/example/ui/screens/settings/BackupSettingsScreen.kt", "r") as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    new_lines.append(line)
    if line.strip() == "import androidx.compose.foundation.shape.RoundedCornerShape":
        new_lines.append("import androidx.compose.foundation.background\n")
        new_lines.append("import androidx.compose.foundation.shape.CircleShape\n")
    if "ListAlt" in line:
        new_lines[-1] = line.replace("ListAlt", "List")

with open("app/src/main/java/com/example/ui/screens/settings/BackupSettingsScreen.kt", "w") as f:
    f.writelines(new_lines)
