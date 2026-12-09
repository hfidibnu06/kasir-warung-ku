package com.example.kasirwarungku.ui.product

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.kasirwarungku.data.local.AppDatabase
import com.example.kasirwarungku.data.repository.WarungRepository
import com.example.kasirwarungku.databinding.FragmentProductBinding
import java.text.NumberFormat
import java.util.Locale

class ProductFragment : Fragment() {

    private var _binding: FragmentProductBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProductViewModel by viewModels {
        val db = AppDatabase.getDatabase(requireContext())
        ProductViewModelFactory(WarungRepository(db.warungDao()))
    }

    private lateinit var adapter: ProductListAdapter
    private val rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = ProductListAdapter(
            onDeleteClick = { product -> viewModel.deleteProduct(product) },
            onEditClick = { product -> viewModel.startEdit(product) }
        )

        binding.rvProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvProducts.adapter = adapter

        binding.btnSaveProduct.setOnClickListener {
            viewModel.saveProduct(
                code = binding.etProductCode.text.toString(),
                name = binding.etProductName.text.toString(),
                costText = binding.etCostPrice.text.toString(),
                priceText = binding.etSellingPrice.text.toString(),
                stockText = binding.etStock.text.toString()
            )
            if (viewModel.errorMessage.value == null) {
                clearInputs()
            }
        }

        binding.btnCancelEdit.setOnClickListener {
            viewModel.cancelEdit()
            clearInputs()
        }

        binding.etSearchProduct.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        viewModel.editingProduct.observe(viewLifecycleOwner) { product ->
            if (product != null) {
                binding.etProductCode.setText(product.code)
                binding.etProductName.setText(product.name)
                binding.etCostPrice.setText(product.costPrice.toString())
                binding.etSellingPrice.setText(product.sellingPrice.toString())
                binding.etStock.setText(product.stock.toString())
                binding.btnSaveProduct.text = "Update"
                binding.btnCancelEdit.visibility = View.VISIBLE
            } else {
                binding.btnSaveProduct.text = "Simpan"
                binding.btnCancelEdit.visibility = View.GONE
            }
        }

        viewModel.summary.observe(viewLifecycleOwner) { sum ->
            binding.tvTotalModalStok.text = "Total Modal Stok (HPP): ${rupiah.format(sum.totalCostValue)}"
            binding.tvRingkasanProduk.text =
                "Jenis Produk: ${sum.productCount} | Total Stok: ${sum.totalStockCount} | Stok Menipis (<=5): ${sum.lowStockCount}"
        }

        viewModel.filteredProducts.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            val isEmpty = list.isNullOrEmpty()
            binding.tvEmptyProduct.visibility =
                if (isEmpty && viewModel.isLoading.value != true) View.VISIBLE else View.GONE
            binding.rvProducts.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressProduct.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                binding.tvErrorProduct.text = error
                binding.tvErrorProduct.visibility = View.VISIBLE
            } else {
                binding.tvErrorProduct.visibility = View.GONE
            }
        }
    }

    private fun clearInputs() {
        binding.etProductCode.text?.clear()
        binding.etProductName.text?.clear()
        binding.etCostPrice.text?.clear()
        binding.etSellingPrice.text?.clear()
        binding.etStock.text?.clear()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}