package com.example.kasirwarungku.ui.report

import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.kasirwarungku.data.local.AppDatabase
import com.example.kasirwarungku.data.repository.WarungRepository
import com.example.kasirwarungku.databinding.FragmentReportBinding
import com.example.kasirwarungku.worker.DailyRecapWorker
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

class ReportFragment : Fragment() {

    private var _binding: FragmentReportBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ReportViewModel by viewModels {
        val db = AppDatabase.getDatabase(requireContext())
        ReportViewModelFactory(WarungRepository(db.warungDao()))
    }

    private val rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
    }

    private var latestState: ReportUiState = ReportUiState()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnPeriodToday.setOnClickListener { viewModel.setPeriod(ReportPeriod.TODAY) }
        binding.btnPeriodWeek.setOnClickListener { viewModel.setPeriod(ReportPeriod.WEEK) }
        binding.btnPeriodMonth.setOnClickListener { viewModel.setPeriod(ReportPeriod.MONTH) }
        binding.btnPeriodAll.setOnClickListener { viewModel.setPeriod(ReportPeriod.ALL) }

        binding.btnExportReportPdf.setOnClickListener {
            exportReportPdf(latestState)
        }

        viewModel.reportState.observe(viewLifecycleOwner) { state ->
            latestState = state
            renderState(state)
        }

        binding.btnTestWorkerNow.setOnClickListener {
            val testRequest = OneTimeWorkRequestBuilder<DailyRecapWorker>()
                .setInitialDelay(5, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(requireContext()).enqueue(testRequest)
            Toast.makeText(
                requireContext(),
                "WorkManager dijadwalkan (5 detik). Coba tutup aplikasi sekarang!",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun renderState(state: ReportUiState) {
        val marginStr = String.format(Locale("id", "ID"), "%.1f%%", state.grossMarginPercent)
        binding.tvActivePeriod.text = "Periode: ${state.period.label}"
        binding.tvReportIncome.text = "Total Omzet: ${rupiah.format(state.totalIncome)}"
        binding.tvReportNetProfit.text = "Laba Bersih Akhir: ${rupiah.format(state.netProfit)}"
        binding.tvReportGrossProfit.text =
            "Laba Kotor Produk: ${rupiah.format(state.totalGrossProfit)} ($marginStr)"
        binding.tvReportExpense.text = "Total Kas Keluar: ${rupiah.format(state.totalExpense)}"
        binding.tvReportCounts.text =
            "Transaksi: ${state.transactionCount} | Item Terjual: ${state.totalItemsSold}"

        binding.salesChartView.setData(state.chartBars)

        binding.tvTopProducts.text = if (state.topProducts.isEmpty()) {
            "Belum ada data penjualan produk"
        } else {
            state.topProducts.mapIndexed { idx, item ->
                "${idx + 1}. ${item.name} — ${item.soldQty} terjual"
            }.joinToString("\n")
        }
    }

    private fun openPdfFile(file: File) {
        try {
            val authority = "${requireContext().packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(requireContext(), authority, file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Buka File PDF"))
        } catch (_: Exception) {
            Toast.makeText(
                requireContext(),
                "PDF tersimpan di: ${file.absolutePath} (buka lewat aplikasi pembaca PDF)",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun exportReportPdf(state: ReportUiState) {
        try {
            val marginStr = String.format(Locale("id", "ID"), "%.1f%%", state.grossMarginPercent)
            val lines = mutableListOf(
                "LAPORAN KEUANGAN - KASIR WARUNGKU",
                "Periode           : ${state.period.label}",
                "Total Omzet       : ${rupiah.format(state.totalIncome)}",
                "Laba Kotor Produk : ${rupiah.format(state.totalGrossProfit)} ($marginStr)",
                "Total Kas Keluar  : ${rupiah.format(state.totalExpense)}",
                "Laba Bersih Akhir : ${rupiah.format(state.netProfit)}",
                "Jumlah Transaksi  : ${state.transactionCount}",
                "Total Item Terjual: ${state.totalItemsSold}",
                "------------------------------------",
                "PRODUK TERLARIS:"
            )
            if (state.topProducts.isEmpty()) {
                lines.add("- Belum ada data")
            } else {
                state.topProducts.forEachIndexed { idx, p ->
                    lines.add("${idx + 1}. ${p.name} (${p.soldQty} pcs)")
                }
            }

            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(420, 600, 1).create()
            val page = doc.startPage(pageInfo)
            val paint = Paint().apply { textSize = 13f }

            var y = 40f
            for (line in lines) {
                page.canvas.drawText(line, 20f, y, paint)
                y += 28f
            }
            doc.finishPage(page)

            val dir = requireContext().getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: requireContext().filesDir
            val file = File(dir, "Laporan_KasirWarungKu_${state.period.name}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()

            Toast.makeText(requireContext(), "Laporan PDF dibuat: ${file.name}", Toast.LENGTH_SHORT).show()
            openPdfFile(file)
        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "Gagal export PDF: ${e.localizedMessage ?: "error"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}