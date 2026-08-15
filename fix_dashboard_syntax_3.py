import re

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "r") as f:
    content = f.read()

# Fix spacing missing `)` for Icon and Text
content = re.sub(r'color = Color\(0xFF475569\)\s*\n\s*Spacer', r'color = Color(0xFF475569)\n                                )\n                                Spacer', content)

content = re.sub(r'modifier = Modifier\.size\(16\.dp\)\s*\n\s*\}', r'modifier = Modifier.size(16.dp)\n                                )\n                            }', content)

content = re.sub(r'onClick = \{\s*\n\s*chartPeriod = period\s*\n\s*isPeriodDropdownExpanded = false\s*\n\s*\}\s*\n\s*\}', r'onClick = {\n                                            chartPeriod = period\n                                            isPeriodDropdownExpanded = false\n                                        }\n                                    )', content)


with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "w") as f:
    f.write(content)
