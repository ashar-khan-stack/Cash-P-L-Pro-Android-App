with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "r") as f:
    lines = f.readlines()

new_lines = []
skip = False
for i, line in enumerate(lines):
    if "imageVector = Icons.Rounded.Search" in line:
        new_lines.append(line)
        new_lines.append("                            )\n")
        continue
    if "imageVector = Icons.Rounded.Notifications," in line and "if (unreadNotificationCount > 0)" in lines[i-3]:
        new_lines.append(line)
        new_lines.append('                                    contentDescription = "Notifications",\n')
        new_lines.append('                                    tint = Color(0xFF64748B)\n')
        new_lines.append('                                )\n')
        continue
    if "contentDescription = \"Notifications\"" in line and "if (unreadNotificationCount > 0)" in lines[i-4]:
        continue
    if "tint = Color(0xFF64748B)" in line and "if (unreadNotificationCount > 0)" in lines[i-5]:
        continue
    if "imageVector = Icons.Rounded.Notifications," in line and "else {" in lines[i-1]:
        new_lines.append(line)
        new_lines.append('                                contentDescription = "Notifications",\n')
        new_lines.append('                                tint = Color(0xFF64748B)\n')
        new_lines.append('                            )\n')
        new_lines.append('                        }\n')
        continue
    if "contentDescription = \"Notifications\"" in line and "else {" in lines[i-2]:
        continue
    if "tint = Color(0xFF64748B)" in line and "else {" in lines[i-3]:
        continue
    if "}" in line and "tint = Color(0xFF64748B)" in lines[i-1] and "else {" in lines[i-4]:
        continue

    new_lines.append(line)

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "w") as f:
    f.writelines(new_lines)
