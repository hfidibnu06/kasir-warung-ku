package com.example.kasirwarungku.data.local

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface WarungDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): LiveData<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): LiveData<List<TransactionEntity>>

    @Insert
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Query("SELECT COALESCE(SUM(totalAmount), 0) FROM transactions WHERE type = 'INCOME'")
    fun getTotalIncome(): LiveData<Long>

    @Query("SELECT COALESCE(SUM(totalAmount), 0) FROM transactions WHERE type = 'EXPENSE'")
    fun getTotalExpense(): LiveData<Long>

    @Query("SELECT COALESCE(SUM(totalProfit), 0) FROM transactions WHERE type = 'INCOME'")
    fun getTotalGrossProfit(): LiveData<Long>
}