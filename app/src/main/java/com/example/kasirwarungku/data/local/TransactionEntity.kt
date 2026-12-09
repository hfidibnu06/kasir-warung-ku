package com.example.kasirwarungku.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val type: String, // "INCOME" atau "EXPENSE"
    val totalAmount: Long,
    val totalProfit: Long,
    val timestamp: Long = System.currentTimeMillis()
)