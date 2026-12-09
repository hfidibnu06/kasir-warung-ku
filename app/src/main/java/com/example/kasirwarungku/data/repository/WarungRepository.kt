package com.example.kasirwarungku.data.repository

import androidx.lifecycle.LiveData
import com.example.kasirwarungku.data.local.ProductEntity
import com.example.kasirwarungku.data.local.TransactionEntity
import com.example.kasirwarungku.data.local.WarungDao

class WarungRepository(private val dao: WarungDao) {

    val allProducts: LiveData<List<ProductEntity>> = dao.getAllProducts()
    val allTransactions: LiveData<List<TransactionEntity>> = dao.getAllTransactions()
    val totalIncome: LiveData<Long> = dao.getTotalIncome()
    val totalExpense: LiveData<Long> = dao.getTotalExpense()
    val totalGrossProfit: LiveData<Long> = dao.getTotalGrossProfit()

    suspend fun addOrUpdateProduct(product: ProductEntity) {
        if (product.id == 0) dao.insertProduct(product) else dao.updateProduct(product)
    }

    suspend fun deleteProduct(product: ProductEntity) {
        dao.deleteProduct(product)
    }

    suspend fun recordSale(itemsSummary: String, totalAmount: Long, totalProfit: Long) {
        val trx = TransactionEntity(
            title = itemsSummary,
            type = "INCOME",
            totalAmount = totalAmount,
            totalProfit = totalProfit
        )
        dao.insertTransaction(trx)
    }

    suspend fun recordExpense(description: String, amount: Long) {
        val trx = TransactionEntity(
            title = description,
            type = "EXPENSE",
            totalAmount = amount,
            totalProfit = 0L
        )
        dao.insertTransaction(trx)
    }
}