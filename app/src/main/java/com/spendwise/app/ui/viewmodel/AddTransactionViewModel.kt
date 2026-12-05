package com.spendwise.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.spendwise.app.data.entity.Category
import com.spendwise.app.data.entity.Transaction
import com.spendwise.app.data.repository.CategoryRepository
import com.spendwise.app.data.repository.TransactionRepository
import com.spendwise.app.worker.BudgetAlertWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AddTransactionViewModel(
    private val app: Application,
    private val transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository
) : ViewModel() {

    val categories: StateFlow<List<Category>> = categoryRepository.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _loadedTransaction = MutableStateFlow<Transaction?>(null)
    val loadedTransaction: StateFlow<Transaction?> = _loadedTransaction.asStateFlow()

    fun loadTransaction(id: Long) {
        if (id <= 0L) return
        viewModelScope.launch {
            _loadedTransaction.value = transactionRepository.getTransactionById(id)
        }
    }

    fun saveTransaction(
        existingId: Long,
        type: String,
        amount: Double,
        dateMillis: Long,
        categoryId: Long,
        note: String?,
        receiptImagePath: String?,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val tx = Transaction(
                id = if (existingId > 0L) existingId else 0L,
                type = type,
                amount = amount,
                date = dateMillis,
                categoryId = categoryId,
                note = note?.takeIf { it.isNotBlank() },
                receiptImagePath = receiptImagePath
            )
            if (existingId > 0L) {
                transactionRepository.update(tx)
            } else {
                transactionRepository.insert(tx)
            }
            WorkManager.getInstance(app).enqueue(
                OneTimeWorkRequestBuilder<BudgetAlertWorker>().build()
            )
            onSaved()
        }
    }
}
