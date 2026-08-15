with open("app/src/main/java/com/example/ui/viewmodel/BackupViewModel.kt", "r") as f:
    lines = f.readlines()

new_lines = []
skip = False
for i, line in enumerate(lines):
    if i == 200 and "val result = repository.performGoogleDriveBackup()" in line:
        skip = True
    if skip and i == 223 and "}" in line:
        skip = False
        continue
    if not skip:
        new_lines.append(line)

with open("app/src/main/java/com/example/ui/viewmodel/BackupViewModel.kt", "w") as f:
    f.writelines(new_lines)
