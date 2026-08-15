package com.example.data.repository

import com.example.data.db.dao.NotificationDao
import com.example.data.db.entities.NotificationEntity
import kotlinx.coroutines.flow.Flow

class NotificationRepository(private val notificationDao: NotificationDao) {
    fun getAllNotifications(): Flow<List<NotificationEntity>> = notificationDao.getAllNotifications()

    fun getUnreadCount(): Flow<Int> = notificationDao.getUnreadCount()

    suspend fun insertNotification(title: String, message: String, actionRoute: String?) {
        val notif = NotificationEntity(
            title = title,
            message = message,
            timestamp = System.currentTimeMillis(),
            isRead = false,
            actionRoute = actionRoute
        )
        notificationDao.insert(notif)
    }

    suspend fun markAllAsRead() {
        notificationDao.markAllAsRead()
    }
}
