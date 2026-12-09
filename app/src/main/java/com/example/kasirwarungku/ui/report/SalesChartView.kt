package com.example.kasirwarungku.ui.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

class SalesChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var items: List<ChartBarItem> = emptyList()

    private val incomePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2E7D32")
    }
    private val expensePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C62828")
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.DKGRAY
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.GRAY
        textSize = 32f
        textAlign = Paint.Align.CENTER
    }

    fun setData(newItems: List<ChartBarItem>) {
        items = newItems
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (items.isEmpty()) {
            canvas.drawText(
                "Belum ada data grafik pada periode ini",
                width / 2f,
                height / 2f,
                emptyPaint
            )
            return
        }

        val maxVal = max(
            1L,
            items.maxOf { max(it.income, it.expense) }
        )

        val bottomMargin = 48f
        val topMargin = 20f
        val chartHeight = max(40f, height - topMargin - bottomMargin)
        val slotWidth = width.toFloat() / items.size

        items.forEachIndexed { index, bar ->
            val centerX = slotWidth * index + slotWidth / 2f
            val barWidth = (slotWidth * 0.28f).coerceAtLeast(14f)

            val incHeight = (bar.income.toFloat() / maxVal.toFloat()) * chartHeight
            val expHeight = (bar.expense.toFloat() / maxVal.toFloat()) * chartHeight

            val baseY = height - bottomMargin

            // Batang Pemasukan (kiri)
            canvas.drawRect(
                centerX - barWidth - 4f,
                baseY - incHeight,
                centerX - 4f,
                baseY,
                incomePaint
            )

            // Batang Kas Keluar (kanan)
            canvas.drawRect(
                centerX + 4f,
                baseY - expHeight,
                centerX + barWidth + 4f,
                baseY,
                expensePaint
            )

            canvas.drawText(bar.label, centerX, height - 12f, labelPaint)
        }
    }
}