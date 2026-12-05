package com.spendwise.app.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.spendwise.app.data.entity.Category
import com.spendwise.app.data.entity.Transaction
import java.io.OutputStream
import java.util.Calendar

data class CategoryChartEntry(
    val categoryName: String,
    val colorHex: String,
    val totalAmount: Double
)

data class PeriodChartEntry(
    val label: String,
    val income: Double,
    val expense: Double
)

object ReportGenerator {

    fun calculateCategoryExpenses(
        transactions: List<Transaction>,
        categories: List<Category>
    ): List<CategoryChartEntry> {
        val categoryMap = categories.associateBy { it.id }
        return transactions
            .filter { it.type == Transaction.TYPE_EXPENSE }
            .groupBy { it.categoryId }
            .map { (catId, txs) ->
                val cat = categoryMap[catId]
                CategoryChartEntry(
                    categoryName = cat?.name ?: "Other",
                    colorHex = cat?.colorHex ?: "#757575",
                    totalAmount = txs.sumOf { it.amount }
                )
            }
            .sortedByDescending { it.totalAmount }
    }

    fun calculateWeeklyTrend(transactions: List<Transaction>): List<PeriodChartEntry> {
        val buckets = Array(4) { mutableListOf<Transaction>() }
        val cal = Calendar.getInstance()
        for (tx in transactions) {
            cal.timeInMillis = tx.date
            val weekOfMonth = (cal.get(Calendar.WEEK_OF_MONTH) - 1).coerceIn(0, 3)
            buckets[weekOfMonth].add(tx)
        }
        return buckets.mapIndexed { index, list ->
            PeriodChartEntry(
                label = "W${index + 1}",
                income = list.filter { it.type == Transaction.TYPE_INCOME }.sumOf { it.amount },
                expense = list.filter { it.type == Transaction.TYPE_EXPENSE }.sumOf { it.amount }
            )
        }
    }

    fun calculateMonthlyTrend(transactions: List<Transaction>, year: Int): List<PeriodChartEntry> {
        val buckets = Array(12) { mutableListOf<Transaction>() }
        val cal = Calendar.getInstance()
        for (tx in transactions) {
            cal.timeInMillis = tx.date
            if (cal.get(Calendar.YEAR) == year) {
                val m = cal.get(Calendar.MONTH).coerceIn(0, 11)
                buckets[m].add(tx)
            }
        }
        val labels = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return buckets.mapIndexed { index, list ->
            PeriodChartEntry(
                label = labels[index],
                income = list.filter { it.type == Transaction.TYPE_INCOME }.sumOf { it.amount },
                expense = list.filter { it.type == Transaction.TYPE_EXPENSE }.sumOf { it.amount }
            )
        }
    }

    fun exportToCsv(
        outputStream: OutputStream,
        transactions: List<Transaction>,
        categories: List<Category>
    ) {
        val categoryMap = categories.associateBy { it.id }
        outputStream.bufferedWriter().use { writer ->
            writer.write("ID,Type,Amount,Date,Category,Note")
            writer.newLine()
            for (tx in transactions) {
                val categoryName = categoryMap[tx.categoryId]?.name ?: "Other"
                val safeNote = (tx.note ?: "").replace("\"", "\"\"")
                val dateText = DateUtils.formatDate(tx.date)
                writer.write("${tx.id},${tx.type},${tx.amount},$dateText,\"$categoryName\",\"$safeNote\"")
                writer.newLine()
            }
        }
    }

    fun exportToPdf(
        context: Context,
        outputStream: OutputStream,
        transactions: List<Transaction>,
        categories: List<Category>,
        totalIncome: Double,
        totalExpense: Double
    ) {
        val categoryMap = categories.associateBy { it.id }
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(27, 94, 32)
            textSize = 20f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 13f
            isFakeBoldText = true
        }
        val textPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
        }

        var y = 50f
        canvas.drawText("SpendWise - Financial Report", 40f, y, titlePaint)
        y += 30f
        canvas.drawText(
            String.format("Total Income: %.2f   |   Total Expense: %.2f   |   Balance: %.2f", totalIncome, totalExpense, totalIncome - totalExpense),
            40f,
            y,
            headerPaint
        )
        y += 28f
        canvas.drawText("Date", 40f, y, headerPaint)
        canvas.drawText("Type", 130f, y, headerPaint)
        canvas.drawText("Category", 210f, y, headerPaint)
        canvas.drawText("Amount", 340f, y, headerPaint)
        canvas.drawText("Note", 420f, y, headerPaint)
        y += 16f

        for (tx in transactions) {
            if (y > pageHeight - 50) {
                pdfDocument.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                y = 50f
            }
            val dateStr = DateUtils.formatDate(tx.date)
            val catName = categoryMap[tx.categoryId]?.name ?: "Other"
            val noteStr = (tx.note ?: "").take(22)
            canvas.drawText(dateStr, 40f, y, textPaint)
            canvas.drawText(tx.type, 130f, y, textPaint)
            canvas.drawText(catName.take(16), 210f, y, textPaint)
            canvas.drawText(String.format("%.2f", tx.amount), 340f, y, textPaint)
            canvas.drawText(noteStr, 420f, y, textPaint)
            y += 18f
        }

        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }
}
