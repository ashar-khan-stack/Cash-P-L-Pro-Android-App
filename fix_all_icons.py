import re

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "r") as f:
    content = f.read()

bad_block = r"""[ \t]*if \(unreadNotificationCount > 0\) \{
[ \t]*BadgedBox\(badge = \{ Badge \{ Text\(unreadNotificationCount\.toString\(\)\) \} \}\) \{
[ \t]*Icon\(
[ \t]*imageVector = Icons\.Rounded\.Notifications,
[ \t]*contentDescription = "Notifications",
[ \t]*tint = Color\(0xFF64748B\)
[ \t]*\)
[ \t]*
[ \t]*\}
[ \t]*\} else \{
[ \t]*Icon\("""

# Let's count how many
matches = len(re.findall(bad_block, content))
print("Found", matches, "bad blocks")

# Revert all to Icon(
content = re.sub(bad_block, "Icon(", content)

with open("app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt", "w") as f:
    f.write(content)
