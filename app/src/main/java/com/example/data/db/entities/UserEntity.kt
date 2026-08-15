package com.example.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val email: String,
    val passwordHash: String,
    val fullName: String,
    val isEmailVerified: Boolean = false,
    val securityPin: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
