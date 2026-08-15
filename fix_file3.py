with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "r") as f:
    lines = f.readlines()

new_lines = []
skip = False
for i, line in enumerate(lines):
    if "Row(" in line and "horizontalArrangement = Arrangement.spacedBy(8.dp)" in lines[i+1]:
        skip = True
        new_lines.append("""                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Search icon action
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { /* Search action */ }
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = Color(0xFF64748B)
                        )
                    }
                    
                    // Notification icon action
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { onNavigateToNotifications() }
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (unreadNotificationCount > 0) {
                            BadgedBox(badge = { Badge { Text(unreadNotificationCount.toString()) } }) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color(0xFF64748B)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notifications",
                                tint = Color(0xFF64748B)
                            )
                        }
                    }
                }
""")
        continue
    if skip:
        if "Spacer(modifier = Modifier.height(20.dp))" in line:
            skip = False
            new_lines.append(line)
        continue
    if not skip:
        new_lines.append(line)

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "w") as f:
    f.writelines(new_lines)
