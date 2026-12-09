package com.example.kasirwarungku.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val code: String,
    val name: String,
    val costPrice: Long,
    val sellingPrice: Long,
    val stock: Int
) {
    val profitPerItem: Long get() = sellingPrice - costPrice
    val marginPercent: Double
        get() = if (sellingPrice > 0L) ((sellingPrice - costPrice).toDouble() / sellingPrice.toDouble()) * 100.0 else 0.0
    val totalStockCost: Long get() = costPrice * stock.toLong()
}