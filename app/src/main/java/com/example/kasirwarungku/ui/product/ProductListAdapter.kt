package com.example.kasirwarungku.ui.product

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.kasirwarungku.data.local.ProductEntity
import com.example.kasirwarungku.databinding.ItemProductBinding
import java.text.NumberFormat
import java.util.Locale

class ProductListAdapter(
    private val onDeleteClick: (ProductEntity) -> Unit,
    private val onEditClick: ((ProductEntity) -> Unit)? = null,
    private val onItemClick: ((ProductEntity) -> Unit)? = null,
    private val showActionButtons: Boolean = true
) : ListAdapter<ProductEntity, ProductListAdapter.ProductViewHolder>(DiffCallback) {

    private val rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
    }

    inner class ProductViewHolder(val binding: ItemProductBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            tvProductName.text = "[${item.code}] ${item.name}"
            val jual = rupiah.format(item.sellingPrice)
            val beli = rupiah.format(item.costPrice)
            val marginRp = rupiah.format(item.profitPerItem)
            val marginPct = String.format(Locale("id", "ID"), "%.1f%%", item.marginPercent)
            tvProductPrice.text = "Jual: $jual | Beli: $beli | Margin: $marginRp ($marginPct)"

            val stockStatus = when {
                item.stock <= 0 -> "Stok: 0 (STOK HABIS)"
                item.stock <= 5 -> "Stok: ${item.stock} (STOK MENIPIS)"
                else -> "Stok: ${item.stock}"
            }
            tvProductStock.text = stockStatus
            tvProductStock.setTextColor(
                when {
                    item.stock <= 0 -> Color.parseColor("#C62828")
                    item.stock <= 5 -> Color.parseColor("#E65100")
                    else -> Color.parseColor("#2E7D32")
                }
            )

            val actionVisibility = if (showActionButtons) View.VISIBLE else View.GONE
            btnEditProduct.visibility = actionVisibility
            btnDeleteProduct.visibility = actionVisibility

            btnEditProduct.setOnClickListener { onEditClick?.invoke(item) }
            btnDeleteProduct.setOnClickListener { onDeleteClick(item) }
            root.setOnClickListener { onItemClick?.invoke(item) }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<ProductEntity>() {
            override fun areItemsTheSame(oldItem: ProductEntity, newItem: ProductEntity): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: ProductEntity, newItem: ProductEntity): Boolean =
                oldItem == newItem
        }
    }
}