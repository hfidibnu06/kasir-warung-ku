package com.example.kasirwarungku.ui.report

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.kasirwarungku.data.local.TransactionEntity
import com.example.kasirwarungku.data.repository.WarungRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriod(val label: String) {
    TODAY("Pertanggal"),
    WEEK("Per Minggu"),
    MONTH("Per Bulan"),
    ALL("Semua")
}

data class ChartBarItem(
    val label: String,
    val income: Long,
    val expense: Long
)

data class TopProductItem(
    val name: String,
    val soldQty: Int
)

data class ReportUiState(
    val period: ReportPeriod = ReportPeriod.ALL,
    val totalIncome: Long = 0L,
    val totalGrossProfit: Long = 0L,
    val grossMarginPercent: Double = 0.0,
    val totalExpense: Long = 0L,
    val netProfit: Long = 0L,
    val transactionCount: Int = 0,
    val totalItemsSold: Int = 0,
    val chartBars: List<ChartBarItem> = emptyList(),
    val topProducts: List<TopProductItem> = emptyList()
)

class ReportViewModel(repository: WarungRepository) : ViewModel() {

    private val allTransactions: LiveData<List<TransactionEntity>> = repository.allTransactions
    private val selectedPeriod = MutableLiveData(ReportPeriod.ALL)

    val reportState: LiveData<ReportUiState> = MediatorLiveData<ReportUiState>().apply {
        fun recompute() {
            val period = selectedPeriod.value ?: ReportPeriod.ALL
            val all = allTransactions.value.orEmpty()
            val filtered = filterByPeriod(all, period)

            val incomeTrx = filtered.filter { it.type == "INCOME" }
            val expenseTrx = filtered.filter { it.type == "EXPENSE" }

            val totalIncome = incomeTrx.sumOf { it.totalAmount }
            val totalGrossProfit = incomeTrx.sumOf { it.totalProfit }
            val totalExpense = expenseTrx.sumOf { it.totalAmount }
            val netProfit = totalGrossProfit - totalExpense
            val marginPct = if (totalIncome > 0L) {
                (totalGrossProfit.toDouble() / totalIncome.toDouble()) * 100.0
            } else {
                0.0
            }

            val topSoldMap = linkedMapOf<String, Int>()
            val qtyRegex = Regex("""(.+?)\s*\((\d+)\)""")
            for (trx in incomeTrx) {
                val raw = trx.title.removePrefix("Kasir:").trim()
                for (part in raw.split(",")) {
                    val match = qtyRegex.find(part.trim())
                    if (match != null) {
                        val pName = match.groupValues[1].trim()
                        val pQty = match.groupValues[2].toIntOrNull() ?: 0
                        topSoldMap[pName] = (topSoldMap[pName] ?: 0) + pQty
                    }
                }
            }

            val topProducts = topSoldMap.entries
                .map { TopProductItem(it.key, it.value) }
                .sortedByDescending { it.soldQty }
                .take(5)

            val totalItemsSold = topSoldMap.values.sum()

            val dayFmt = SimpleDateFormat("dd/MM", Locale("id", "ID"))
            val groupedByDay = filtered
                .groupBy { dayFmt.format(Date(it.timestamp)) }
                .entries
                .toList()
                .takeLast(6)
                .map { entry ->
                    val dayTrx: List<TransactionEntity> = entry.value
                    ChartBarItem(
                        label = entry.key,
                        income = dayTrx.filter { it.type == "INCOME" }.sumOf { it.totalAmount },
                        expense = dayTrx.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount }
                    )
                }

            value = ReportUiState(
                period = period,
                totalIncome = totalIncome,
                totalGrossProfit = totalGrossProfit,
                grossMarginPercent = marginPct,
                totalExpense = totalExpense,
                netProfit = netProfit,
                transactionCount = filtered.size,
                totalItemsSold = totalItemsSold,
                chartBars = groupedByDay,
                topProducts = topProducts
            )
        }

        addSource(allTransactions) { recompute() }
        addSource(selectedPeriod) { recompute() }
    }

    fun setPeriod(period: ReportPeriod) {
        selectedPeriod.value = period
    }

    private fun filterByPeriod(
        list: List<TransactionEntity>,
        period: ReportPeriod
    ): List<TransactionEntity> {
        if (period == ReportPeriod.ALL) return list

        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        val startMillis = when (period) {
            ReportPeriod.TODAY -> cal.timeInMillis
            ReportPeriod.WEEK -> {
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                cal.timeInMillis
            }
            ReportPeriod.MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis
            }
            ReportPeriod.ALL -> 0L
        }
        return list.filter { it.timestamp >= startMillis }
    }
}

class ReportViewModelFactory(private val repository: WarungRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReportViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ReportViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}