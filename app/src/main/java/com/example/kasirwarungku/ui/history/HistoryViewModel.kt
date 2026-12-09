package com.example.kasirwarungku.ui.history

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.kasirwarungku.data.local.TransactionEntity
import com.example.kasirwarungku.data.repository.WarungRepository
import kotlinx.coroutines.launch

class HistoryViewModel(private val repository: WarungRepository) : ViewModel() {

    val transactions: LiveData<List<TransactionEntity>> = repository.allTransactions

    private val _errorMessage = MutableLiveData<String?>(null)
    val errorMessage: LiveData<String?> = _errorMessage

    fun saveExpense(description: String, amountText: String) {
        val cleanDesc = description.trim()
        val amount = amountText.toLongOrNull()

        if (cleanDesc.isEmpty() || amount == null || amount <= 0L) {
            _errorMessage.value = "Isi keterangan pengeluaran dan nominal lebih dari 0."
            return
        }

        _errorMessage.value = null
        viewModelScope.launch {
            try {
                repository.recordExpense("Kas Keluar: $cleanDesc", amount)
            } catch (e: Exception) {
                _errorMessage.value = "Gagal menyimpan kas keluar: ${e.localizedMessage ?: "error"}"
            }
        }
    }
}

class HistoryViewModelFactory(private val repository: WarungRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HistoryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}