package com.spendwise.app.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.spendwise.app.data.entity.Category
import com.spendwise.app.data.entity.Transaction
import com.spendwise.app.data.repository.CategoryRepository
import com.spendwise.app.data.repository.TransactionRepository
import com.spendwise.app.util.CategoryChartEntry
import com.spendwise.app.util.DateUtils
import com.spendwise.app.util.PeriodChartEntry
import com.spendwise.app.util.ReportGenerator
import com.spendwise.app.worker.ReportExportWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ReportUiState(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val balance: Double = 0.0,
    val categoryEntries: List<CategoryChartEntry> = emptyList(),
    val weeklyEntries: List<PeriodChartEntry> = emptyList(),
    val monthlyEntries: List<PeriodChartEntry> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val categories: List<Category> = emptyList(),
    val showMonthlyTrend: Boolean = false
)

class ReportViewModel(
    private val app: Application,
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository
) : ViewModel() {

    private val month = DateUtils.currentMonth()
    private val year = DateUtils.currentYear()
    private val monthRange = DateUtils.monthRangeMillis(month, year)
    private val yearRange = DateUtils.yearRangeMillis(year)

    private val showMonthlyTrend = MutableStateFlow(false)

    val uiState: StateFlow<ReportUiState> = combine(
        transactionRepository.getTransactionsBetween(monthRange.first, monthRange.second),
        transactionRepository.getTransactionsBetween(yearRange.first, yearRange.second),
        categoryRepository.getAllCategories(),
        showMonthlyTrend
    ) { monthTxs, yearTxs, categories, isMonthly ->
        val income = monthTxs.filter { it.type == Transaction.TYPE_INCOME }.sumOf { it.amount }
        val expense = monthTxs.filter { it.type == Transaction.TYPE_EXPENSE }.sumOf { it.amount }

        ReportUiState(
            totalIncome = income,
            totalExpense = expense,
            balance = income - expense,
            categoryEntries = ReportGenerator.calculateCategoryExpenses(monthTxs, categories),
            weeklyEntries = ReportGenerator.calculateWeeklyTrend(monthTxs),
            monthlyEntries = ReportGenerator.calculateMonthlyTrend(yearTxs, year),
            transactions = monthTxs,
            categories = categories,
            showMonthlyTrend = isMonthly
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportUiState())

    fun setTrendMode(monthly: Boolean) {
        showMonthlyTrend.value = monthly
    }

    fun exportWithWorker(uri: Uri, format: String) {
        val data = Data.Builder()
            .putString(ReportExportWorker.KEY_OUTPUT_URI, uri.toString())
            .putString(ReportExportWorker.KEY_FORMAT, format)
            .build()
        val request = OneTimeWorkRequestBuilder<ReportExportWorker>()
            .setInputData(data)
            .build()
        WorkManager.getInstance(app).enqueue(request)
    }

    fun createShareableCsvFile(onReady: (File?) -> Unit) {
        val state = uiState.value
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                try {
                    val dir = File(app.filesDir, "reports").apply { mkdirs() }
                    val outFile = File(dir, "spendwise_report.csv")
                    outFile.outputStream().use { stream ->
                        ReportGenerator.exportToCsv(stream, state.transactions, state.categories)
                    }
                    outFile
                } catch (_: Exception) {
                    null
                }
            }
            onReady(file)
        }
    }
}
