package com.example.kasirwarungku.ui.cashier

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.kasirwarungku.R
import com.example.kasirwarungku.data.local.AppDatabase
import com.example.kasirwarungku.data.repository.WarungRepository
import com.example.kasirwarungku.databinding.FragmentCashierBinding
import com.example.kasirwarungku.ui.product.ProductListAdapter
import java.text.NumberFormat
import java.util.Locale

class CashierFragment : Fragment() {

    private var _binding: FragmentCashierBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CashierViewModel by viewModels {
        val db = AppDatabase.getDatabase(requireContext())
        CashierViewModelFactory(WarungRepository(db.warungDao()))
    }

    private lateinit var productAdapter: ProductListAdapter
    private val rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCashierBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        productAdapter = ProductListAdapter(
            onDeleteClick = {},
            onItemClick = { product -> viewModel.selectProduct(product) },
            showActionButtons = false
        )
        binding.rvCashierProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCashierProducts.adapter = productAdapter

        binding.etSearchCashierProduct.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        viewModel.filteredProducts.observe(viewLifecycleOwner) { list ->
            productAdapter.submitList(list)
            val empty = list.isNullOrEmpty()
            val hasSearchQuery = binding.etSearchCashierProduct.text?.toString()?.trim().orEmpty().isNotEmpty()

            if (empty) {
                binding.tvEmptyCashierProducts.text = if (hasSearchQuery) {
                    "Produk tidak ditemukan untuk pencarian tersebut."
                } else {
                    "Belum ada produk. Tambahkan dulu di tab Produk."
                }
                binding.tvEmptyCashierProducts.visibility = View.VISIBLE
                binding.btnGoToProduct.visibility = if (hasSearchQuery) View.GONE else View.VISIBLE
                binding.rvCashierProducts.visibility = View.GONE
            } else {
                binding.tvEmptyCashierProducts.visibility = View.GONE
                binding.btnGoToProduct.visibility = View.GONE
                binding.rvCashierProducts.visibility = View.VISIBLE
            }
        }

        binding.btnGoToProduct.setOnClickListener {
            navigateToProductTab()
        }

        viewModel.selectedProduct.observe(viewLifecycleOwner) { product ->
            binding.tvSelectedProduct.text = if (product != null) {
                "Terpilih: [${product.code}] ${product.name} (${rupiah.format(product.sellingPrice)}, stok ${product.stock})"
            } else {
                "Produk terpilih: belum ada (ketuk produk di bawah)"
            }
        }

        binding.btnAddToCart.setOnClickListener {
            viewModel.addSelectedProductToCart(binding.etQty.text.toString())
            binding.etQty.text?.clear()
        }

        binding.btnClearCart.setOnClickListener {
            viewModel.clearCart()
        }

        binding.btnOpenPaymentDialog.setOnClickListener {
            showPaymentDialog()
        }

        viewModel.cart.observe(viewLifecycleOwner) { items ->
            renderCartRows(items)
        }

        viewModel.totalAmount.observe(viewLifecycleOwner) { total ->
            binding.tvTotalAmount.text = "Total Tagihan: ${rupiah.format(total)}"
        }

        viewModel.statusMessage.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                binding.tvCashierStatus.text = msg
                val isErr = viewModel.isError.value == true
                binding.tvCashierStatus.setTextColor(
                    if (isErr) Color.parseColor("#B00020") else Color.parseColor("#1B5E20")
                )
                binding.tvCashierStatus.visibility = View.VISIBLE
            } else {
                binding.tvCashierStatus.visibility = View.GONE
            }
        }
    }

    private fun navigateToProductTab() {
        try {
            findNavController().navigate(R.id.productFragment)
        } catch (_: Exception) {
            // Jika ID destinasi berbeda di nav_graph, sesuaikan R.id.productFragment dengan ID fragment Produk
        }
    }

    private fun renderCartRows(items: List<CartItem>) {
        binding.containerCartItems.removeAllViews()
        if (items.isEmpty()) {
            binding.tvEmptyCart.visibility = View.VISIBLE
            return
        }
        binding.tvEmptyCart.visibility = View.GONE

        for (item in items) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 6, 0, 6)
            }

            val label = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = "${item.product.name} (${item.qty}x) = ${rupiah.format(item.subtotal)}"
                textSize = 14f
            }

            val btnMinus = Button(requireContext()).apply {
                text = "-"
                minWidth = 0
                minimumWidth = 0
                setOnClickListener { viewModel.decrementQty(item.product.id) }
            }

            val btnPlus = Button(requireContext()).apply {
                text = "+"
                minWidth = 0
                minimumWidth = 0
                setOnClickListener { viewModel.incrementQty(item.product.id) }
            }

            row.addView(label)
            row.addView(btnMinus)
            row.addView(btnPlus)
            binding.containerCartItems.addView(row)
        }
    }

    private fun showPaymentDialog() {
        val total = viewModel.totalAmount.value ?: 0L
        if (viewModel.cart.value.orEmpty().isEmpty()) {
            viewModel.checkout("0")
            return
        }

        val dialogLayout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }

        val tvTotal = TextView(requireContext()).apply {
            text = "Total Tagihan: ${rupiah.format(total)}"
            textSize = 16f
            setTextColor(Color.BLACK)
        }

        val etPaid = EditText(requireContext()).apply {
            hint = "Masukkan uang diterima (Rp)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        val tvChange = TextView(requireContext()).apply {
            text = "Kembalian: ${rupiah.format(0)}"
            textSize = 15f
            setPadding(0, 12, 0, 0)
        }

        etPaid.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val paid = s?.toString()?.toLongOrNull() ?: 0L
                val diff = paid - total
                tvChange.text = if (diff >= 0L) {
                    "Kembalian: ${rupiah.format(diff)}"
                } else {
                    "Kurang bayar: ${rupiah.format(-diff)}"
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        dialogLayout.addView(tvTotal)
        dialogLayout.addView(etPaid)
        dialogLayout.addView(tvChange)

        AlertDialog.Builder(requireContext())
            .setTitle("Pembayaran Kasir")
            .setView(dialogLayout)
            .setPositiveButton("Konfirmasi Bayar") { _, _ ->
                viewModel.checkout(etPaid.text.toString())
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}