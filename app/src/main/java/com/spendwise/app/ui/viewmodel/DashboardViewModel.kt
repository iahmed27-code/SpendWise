package com.spendwise.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendwise.app.data.entity.Category
import com.spendwise.app.data.entity.Transaction
import com.spendwise.app.data.repository.BudgetRepository
import com.spendwise.app.data.repository.CategoryRepository
import com.spendwise.app.data.repository.TransactionRepository
import com.spendwise.app.util.BudgetChecker
import com.spendwise.app.util.BudgetStatus
import com.spendwise.app.util.DateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BudgetProgressItem(
    val title: String,
    val spent: Double,
    val limit: Double,
    val progress: Float,
    val status: BudgetStatus,
    val isOverall: Boolean
)

data class TransactionWithCategory(
    val transaction: Transaction,
    val categoryName: String,
    val categoryColorHex: String
)

data class DashboardUiState(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val balance: Double = 0.0,
    val recentTransactions: List<TransactionWithCategory> = emptyList(),
    val budgetItems: List<BudgetProgressItem> = emptyList()
)

class DashboardViewModel(
    private val transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    budgetRepository: BudgetRepository
) : ViewModel() {

    private val month = DateUtils.currentMonth()
    private val year = DateUtils.currentYear()
    private val monthRange = DateUtils.monthRangeMillis(month, year)

    val uiState: StateFlow<DashboardUiState> = combine(
        transactionRepository.getTransactionsBetween(monthRange.first, monthRange.second),
        categoryRepository.getAllCategories(),
        budgetRepository.getBudgetsForMonth(month, year)
    ) { transactions, categories, budgets ->
        val categoryMap = categories.associateBy { it.id }
        val income = transactions.filter { it.type == Transaction.TYPE_INCOME }.sumOf { it.amount }
        val expense = transactions.filter { it.type == Transaction.TYPE_EXPENSE }.sumOf { it.amount }

        val recent = transactions.take(20).map { tx ->
            val cat = categoryMap[tx.categoryId]
            TransactionWithCategory(
                transaction = tx,
                categoryName = cat?.name ?: "Other",
                categoryColorHex = cat?.colorHex ?: "#757575"
            )
        }

        val budgetItems = budgets.map { budget ->
            val spent = if (budget.categoryId == null) {
                expense
            } else {
                transactions
                    .filter { it.type == Transaction.TYPE_EXPENSE && it.categoryId == budget.categoryId }
                    .sumOf { it.amount }
            }
            val title = if (budget.categoryId == null) {
                "Overall"
            } else {
                categoryMap[budget.categoryId]?.name ?: "Category"
            }
            BudgetProgressItem(
                title = title,
                spent = spent,
                limit = budget.limitAmount,
                progress = BudgetChecker.progressFraction(spent, budget.limitAmount),
                status = BudgetChecker.checkBudget(spent, budget.limitAmount),
                isOverall = budget.categoryId == null
            )
        }

        DashboardUiState(
            totalIncome = income,
            totalExpense = expense,
            balance = income - expense,
            recentTransactions = recent,
            budgetItems = budgetItems
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            transactionRepository.delete(transaction)
        }
    }
}
