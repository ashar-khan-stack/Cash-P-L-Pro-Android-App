with open("app/src/main/java/com/example/ui/viewmodel/BackupViewModel.kt", "r") as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    new_lines.append(line)
    if "fun backupToGoogleDrive()" in line:
        pass

# I just need to add a closing brace after backupToGoogleDrive block
# Actually let's just do it directly.
