package com.spendwise.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.spendwise.app.SpendWiseApp

class ViewModelFactory(private val app: SpendWiseApp) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                DashboardViewModel(
                    app.transactionRepository,
                    app.categoryRepository,
                    app.budgetRepository
                ) as T
            }
            modelClass.isAssignableFrom(AddTransactionViewModel::class.java) -> {
                AddTransactionViewModel(
                    app,
                    app.transactionRepository,
                    app.categoryRepository
                ) as T
            }
            modelClass.isAssignableFrom(BudgetViewModel::class.java) -> {
                BudgetViewModel(
                    app.budgetRepository,
                    app.categoryRepository,
                    app.transactionRepository
                ) as T
            }
            modelClass.isAssignableFrom(ReportViewModel::class.java) -> {
                ReportViewModel(
                    app,
                    app.transactionRepository,
                    app.categoryRepository
                ) as T
            }
            modelClass.isAssignableFrom(ScanReceiptViewModel::class.java) -> {
                ScanReceiptViewModel(app) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(app, app.categoryRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
