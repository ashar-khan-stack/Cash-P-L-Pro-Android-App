sed -i 's/\.clickable { \/\* Notification action \*\/ }/.clickable { onNavigateToNotifications() }/g' app/src/main/java/com/example/ui/screens/dashboard/DashboardScreen.kt
