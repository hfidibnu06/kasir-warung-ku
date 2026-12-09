package com.example.kasirwarungku.ui.history

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.kasirwarungku.data.local.TransactionEntity
import com.example.kasirwarungku.databinding.ItemTransactionBinding
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TransactionListAdapter(
    private val onShareWaClick: (TransactionEntity) -> Unit,
    private val onPdfClick: (TransactionEntity) -> Unit
) : ListAdapter<TransactionEntity, TransactionListAdapter.TrxViewHolder>(DiffCallback) {

    private val rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
    }
    private val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))

    inner class TrxViewHolder(val binding: ItemTransactionBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrxViewHolder {
        val binding = ItemTransactionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TrxViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TrxViewHolder, position: Int) {
        val item = getItem(position)
        val isIncome = item.type == "INCOME"
        with(holder.binding) {
            tvTrxTitle.text = item.title
            val prefix = if (isIncome) "+" else "-"
            tvTrxAmount.text = "$prefix ${rupiah.format(item.totalAmount)}"
            tvTrxAmount.setTextColor(
                if (isIncome) Color.parseColor("#1B5E20") else Color.parseColor("#B00020")
            )
            tvTrxProfit.text = if (isIncome) {
                "Laba Kotor: ${rupiah.format(item.totalProfit)}"
            } else {
                "Jenis: Kas Keluar"
            }
            tvTrxDate.text = dateFormat.format(Date(item.timestamp))

            btnShareWa.setOnClickListener { onShareWaClick(item) }
            btnSavePdf.setOnClickListener { onPdfClick(item) }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<TransactionEntity>() {
            override fun areItemsTheSame(oldItem: TransactionEntity, newItem: TransactionEntity): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: TransactionEntity, newItem: TransactionEntity): Boolean =
                oldItem == newItem
        }
    }
}