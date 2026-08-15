with open("app/src/main/java/com/example/worker/DailyBackupReminderWorker.kt", "r") as f:
    content = f.read()

import re
content = re.sub(r'private fun showNotification\(\) \{.*?\}', """
    private fun showNotification() {
        NotificationHelper.showNotification(
            context,
            "Backup Reminder",
            "Your daily backup has not been completed yet.",
            2001,
            "settings"
        )
    }
""", content, flags=re.DOTALL)

with open("app/src/main/java/com/example/worker/DailyBackupReminderWorker.kt", "w") as f:
    f.write(content)

