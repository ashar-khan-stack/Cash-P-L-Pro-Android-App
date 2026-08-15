package com.example.data.db.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType {
    INCOME, EXPENSE
}

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["timestamp"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    val totalAmount: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val category: String, // "Denomination Income", "Rent", "Utilities", "Supplies", etc.
    val notes: String = "",
    // Note Denomination Quantities (specifically for Income)
    val notes500Count: Int = 0,
    val notes1000Count: Int = 0,
    val notes5000Count: Int = 0,
    val userId: Long = 1L
)
