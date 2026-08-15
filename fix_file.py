with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "r") as f:
    lines = f.readlines()

new_lines = []
skip = False
for i, line in enumerate(lines):
    if "imageVector = Icons.Rounded.Search" in line and not skip:
        # replace everything down to Spacer
        skip = True
        new_lines.append("""                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = Color(0xFF64748B)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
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
