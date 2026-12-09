package com.example.kasirwarungku.ui.cashier

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.kasirwarungku.data.local.ProductEntity
import com.example.kasirwarungku.data.repository.WarungRepository
import kotlinx.coroutines.launch

data class CartItem(
    val product: ProductEntity,
    val qty: Int
) {
    val subtotal: Long get() = product.sellingPrice * qty
    val profit: Long get() = product.profitPerItem * qty
}

class CashierViewModel(private val repository: WarungRepository) : ViewModel() {

    private val allProductsLive: LiveData<List<ProductEntity>> = repository.allProducts
    private val searchQuery = MutableLiveData("")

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

    private val _selectedProduct = MutableLiveData<ProductEntity?>(null)
    val selectedProduct: LiveData<ProductEntity?> = _selectedProduct

    private val _cart = MutableLiveData<List<CartItem>>(emptyList())
    val cart: LiveData<List<CartItem>> = _cart

    private val _totalAmount = MutableLiveData(0L)
    val totalAmount: LiveData<Long> = _totalAmount

    private val _totalProfit = MutableLiveData(0L)
    val totalProfit: LiveData<Long> = _totalProfit

    private val _statusMessage = MutableLiveData<String?>(null)
    val statusMessage: LiveData<String?> = _statusMessage

    private val _isError = MutableLiveData(false)
    val isError: LiveData<Boolean> = _isError

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectProduct(product: ProductEntity) {
        _selectedProduct.value = product
        _statusMessage.value = null
        _isError.value = false
    }

    fun addSelectedProductToCart(qtyText: String) {
        val product = _selectedProduct.value
        val qty = qtyText.trim().ifEmpty { "1" }.toIntOrNull()

        if (product == null) {
            _isError.value = true
            _statusMessage.value = "Pilih produk terlebih dahulu."
            return
        }
        if (qty == null || qty <= 0) {
            _isError.value = true
            _statusMessage.value = "Jumlah beli harus lebih dari 0."
            return
        }

        val currentCart = _cart.value.orEmpty().toMutableList()
        val existingIndex = currentCart.indexOfFirst { it.product.id == product.id }
        val newQty = if (existingIndex >= 0) currentCart[existingIndex].qty + qty else qty

        if (newQty > product.stock) {
            _isError.value = true
            _statusMessage.value = "Stok ${product.name} tersisa ${product.stock}."
            return
        }

        if (existingIndex >= 0) {
            currentCart[existingIndex] = currentCart[existingIndex].copy(qty = newQty)
        } else {
            currentCart.add(CartItem(product = product, qty = qty))
        }

        _isError.value = false
        _statusMessage.value = "Ditambahkan: ${product.name} x$qty"
        recalculateCart(currentCart)
    }

    fun incrementQty(productId: Int) {
        val currentCart = _cart.value.orEmpty().toMutableList()
        val idx = currentCart.indexOfFirst { it.product.id == productId }
        if (idx < 0) return

        val item = currentCart[idx]
        if (item.qty + 1 > item.product.stock) {
            _isError.value = true
            _statusMessage.value = "Stok ${item.product.name} maksimal ${item.product.stock}."
            return
        }
        currentCart[idx] = item.copy(qty = item.qty + 1)
        _isError.value = false
        _statusMessage.value = null
        recalculateCart(currentCart)
    }

    fun decrementQty(productId: Int) {
        val currentCart = _cart.value.orEmpty().toMutableList()
        val idx = currentCart.indexOfFirst { it.product.id == productId }
        if (idx < 0) return

        val item = currentCart[idx]
        if (item.qty <= 1) {
            currentCart.removeAt(idx)
        } else {
            currentCart[idx] = item.copy(qty = item.qty - 1)
        }
        _isError.value = false
        _statusMessage.value = null
        recalculateCart(currentCart)
    }

    fun clearCart() {
        _selectedProduct.value = null
        _isError.value = false
        _statusMessage.value = null
        recalculateCart(emptyList())
    }

    fun checkout(cashPaidText: String) {
        val currentCart = _cart.value.orEmpty()
        if (currentCart.isEmpty()) {
            _isError.value = true
            _statusMessage.value = "Keranjang masih kosong."
            return
        }

        val total = _totalAmount.value ?: 0L
        val profit = _totalProfit.value ?: 0L
        val cashPaid = cashPaidText.trim().toLongOrNull()

        if (cashPaid == null || cashPaid < total) {
            _isError.value = true
            _statusMessage.value = "Uang bayar kurang dari total tagihan."
            return
        }

        val change = cashPaid - total
        val summary = currentCart.joinToString(", ") { "${it.product.name} (${it.qty})" }

        viewModelScope.launch {
            try {
                for (item in currentCart) {
                    val updatedStock = (item.product.stock - item.qty).coerceAtLeast(0)
                    repository.addOrUpdateProduct(item.product.copy(stock = updatedStock))
                }
                repository.recordSale(
                    itemsSummary = "Kasir: $summary",
                    totalAmount = total,
                    totalProfit = profit
                )
                _isError.value = false
                _statusMessage.value = "Transaksi tersimpan! Kembalian: Rp$change"
                recalculateCart(emptyList())
                _selectedProduct.value = null
            } catch (e: Exception) {
                _isError.value = true
                _statusMessage.value = "Gagal memproses transaksi: ${e.localizedMessage ?: "error"}"
            }
        }
    }

    private fun recalculateCart(items: List<CartItem>) {
        _cart.value = items
        _totalAmount.value = items.sumOf { it.subtotal }
        _totalProfit.value = items.sumOf { it.profit }
    }
}

class CashierViewModelFactory(private val repository: WarungRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CashierViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CashierViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}