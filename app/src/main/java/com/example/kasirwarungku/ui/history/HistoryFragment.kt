package com.example.kasirwarungku.ui.history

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.kasirwarungku.data.local.AppDatabase
import com.example.kasirwarungku.data.local.TransactionEntity
import com.example.kasirwarungku.data.repository.WarungRepository
import com.example.kasirwarungku.databinding.FragmentHistoryBinding
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HistoryViewModel by viewModels {
        val db = AppDatabase.getDatabase(requireContext())
        HistoryViewModelFactory(WarungRepository(db.warungDao()))
    }

    private lateinit var adapter: TransactionListAdapter
    private val rupiah = NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
    }
    private val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = TransactionListAdapter(
            onShareWaClick = { trx -> shareReceiptText(trx) },
            onPdfClick = { trx -> exportReceiptPdf(trx) }
        )
        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = adapter

        binding.btnSaveExpense.setOnClickListener {
            viewModel.saveExpense(
                description = binding.etExpenseDesc.text.toString(),
                amountText = binding.etExpenseAmount.text.toString()
            )
            if (viewModel.errorMessage.value == null) {
                binding.etExpenseDesc.text?.clear()
                binding.etExpenseAmount.text?.clear()
            }
        }

        viewModel.transactions.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            val empty = list.isNullOrEmpty()
            binding.tvEmptyHistory.visibility = if (empty) View.VISIBLE else View.GONE
            binding.rvHistory.visibility = if (empty) View.GONE else View.VISIBLE
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { err ->
            if (err != null) {
                binding.tvHistoryError.text = err
                binding.tvHistoryError.visibility = View.VISIBLE
            } else {
                binding.tvHistoryError.visibility = View.GONE
            }
        }
    }

    private fun buildReceiptLines(trx: TransactionEntity): List<String> {
        val tgl = dateFormat.format(Date(trx.timestamp))
        val jenis = if (trx.type == "INCOME") "PEMASUKAN" else "KAS KELUAR"
        return listOf(
            "=== STRUK KASIR WARUNGKU ===",
            "Tanggal : $tgl",
            "Jenis   : $jenis",
            "Rincian : ${trx.title}",
            "Nominal : ${rupiah.format(trx.totalAmount)}",
            "Laba    : ${rupiah.format(trx.totalProfit)}",
            "============================"
        )
    }

    private fun shareReceiptText(trx: TransactionEntity) {
        val text = buildReceiptLines(trx).joinToString("\n")
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "Bagikan Struk ke WhatsApp / Lainnya"))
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

    private fun exportReceiptPdf(trx: TransactionEntity) {
        try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(300, 420, 1).create()
            val page = doc.startPage(pageInfo)
            val paint = Paint().apply { textSize = 12f }

            var y = 36f
            for (line in buildReceiptLines(trx)) {
                page.canvas.drawText(line, 16f, y, paint)
                y += 24f
            }
            doc.finishPage(page)

            val dir = requireContext().getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: requireContext().filesDir
            val file = File(dir, "Struk_${trx.id}_${trx.timestamp}.pdf")
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()

            Toast.makeText(requireContext(), "PDF berhasil dibuat: ${file.name}", Toast.LENGTH_SHORT).show()
            openPdfFile(file)
        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "Gagal membuat PDF: ${e.localizedMessage ?: "error"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}