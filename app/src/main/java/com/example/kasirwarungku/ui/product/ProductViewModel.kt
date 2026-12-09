package com.example.kasirwarungku.ui.product

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.kasirwarungku.data.local.ProductEntity
import com.example.kasirwarungku.data.repository.WarungRepository
import kotlinx.coroutines.launch

data class ProductSummary(
    val totalCostValue: Long = 0L,
    val productCount: Int = 0,
    val totalStockCount: Int = 0,
    val lowStockCount: Int = 0
)

class ProductViewModel(private val repository: WarungRepository) : ViewModel() {

    private val allProductsLive: LiveData<List<ProductEntity>> = repository.allProducts
    private val searchQuery = MutableLiveData("")

    private val _editingProduct = MutableLiveData<ProductEntity?>(null)
    val editingProduct: LiveData<ProductEntity?> = _editingProduct

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>(null)
    val errorMessage: LiveData<String?> = _errorMessage

    val filteredProducts: LiveData<List<ProductEntity>> = MediatorLiveData<List<ProductEntity>>().apply {
        fun recompute() {
            val list = allProductsLive.value.orEmpty()
            val q = searchQuery.value.orEmpty().trim().lowercase()
            value = if (q.isEmpty()) {
                list
            } else {
                list.filter {
                    it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
                }
            }
        }
        addSource(allProductsLive) { recompute() }
        addSource(searchQuery) { recompute() }
    }

    val summary: LiveData<ProductSummary> = MediatorLiveData<ProductSummary>().apply {
        addSource(allProductsLive) { list ->
            val items = list.orEmpty()
            value = ProductSummary(
                totalCostValue = items.sumOf { it.totalStockCost },
                productCount = items.size,
                totalStockCount = items.sumOf { it.stock },
                lowStockCount = items.count { it.stock <= 5 }
            )
        }
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun startEdit(product: ProductEntity) {
        _editingProduct.value = product
        _errorMessage.value = null
    }

    fun cancelEdit() {
        _editingProduct.value = null
        _errorMessage.value = null
    }

    fun saveProduct(
        code: String,
        name: String,
        costText: String,
        priceText: String,
        stockText: String
    ) {
        val cleanName = name.trim()
        val cleanCode = code.trim().ifEmpty {
            cleanName.take(4).uppercase().padEnd(4, '0')
        }
        val cost = costText.toLongOrNull()
        val sellingPrice = priceText.toLongOrNull()
        val stock = stockText.toIntOrNull()

        if (cleanName.isEmpty() || cost == null || sellingPrice == null || stock == null) {
            _errorMessage.value = "Lengkapi nama produk, harga beli, harga jual, dan stok dengan angka valid."
            return
        }
        if (cost < 0 || sellingPrice < 0 || stock < 0) {
            _errorMessage.value = "Harga beli, harga jual, dan stok tidak boleh negatif."
            return
        }

        _errorMessage.value = null
        _isLoading.value = true

        val currentEditId = _editingProduct.value?.id ?: 0

        viewModelScope.launch {
            try {
                repository.addOrUpdateProduct(
                    ProductEntity(
                        id = currentEditId,
                        code = cleanCode,
                        name = cleanName,
                        costPrice = cost,
                        sellingPrice = sellingPrice,
                        stock = stock
                    )
                )
                _editingProduct.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Gagal menyimpan produk: ${e.localizedMessage ?: "terjadi kesalahan"}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                if (_editingProduct.value?.id == product.id) {
                    _editingProduct.value = null
                }
                repository.deleteProduct(product)
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Gagal menghapus produk: ${e.localizedMessage ?: "terjadi kesalahan"}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}

class ProductViewModelFactory(private val repository: WarungRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProductViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ProductViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}