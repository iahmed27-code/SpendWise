package com.spendwise.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendwise.app.data.entity.Budget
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

data class CategoryBudgetState(
    val category: Category,
    val budget: Budget?,
    val spent: Double,
    val limit: Double,
    val progress: Float,
    val status: BudgetStatus
)

data class BudgetUiState(
    val overallBudget: Budget? = null,
    val overallSpent: Double = 0.0,
    val overallLimit: Double = 0.0,
    val overallProgress: Float = 0f,
    val overallStatus: BudgetStatus = BudgetStatus.OK,
    val categoryBudgets: List<CategoryBudgetState> = emptyList()
)

class BudgetViewModel(
    private val budgetRepository: BudgetRepository,
    categoryRepository: CategoryRepository,
    transactionRepository: TransactionRepository
) : ViewModel() {

    private val month = DateUtils.currentMonth()
    private val year = DateUtils.currentYear()
    private val monthRange = DateUtils.monthRangeMillis(month, year)

    val uiState: StateFlow<BudgetUiState> = combine(
        budgetRepository.getBudgetsForMonth(month, year),
        categoryRepository.getAllCategories(),
        transactionRepository.getTransactionsBetween(monthRange.first, monthRange.second)
    ) { budgets, categories, transactions ->
        val expenses = transactions.filter { it.type == Transaction.TYPE_EXPENSE }
        val totalSpent = expenses.sumOf { it.amount }
        val overall = budgets.firstOrNull { it.categoryId == null }
        val overallLimit = overall?.limitAmount ?: 0.0

        val categoryStates = categories.map { category ->
            val catBudget = budgets.firstOrNull { it.categoryId == category.id }
            val catSpent = expenses.filter { it.categoryId == category.id }.sumOf { it.amount }
            val catLimit = catBudget?.limitAmount ?: 0.0
            CategoryBudgetState(
                category = category,
                budget = catBudget,
                spent = catSpent,
                limit = catLimit,
                progress = BudgetChecker.progressFraction(catSpent, catLimit),
                status = BudgetChecker.checkBudget(catSpent, catLimit)
            )
        }

        BudgetUiState(
            overallBudget = overall,
            overallSpent = totalSpent,
            overallLimit = overallLimit,
            overallProgress = BudgetChecker.progressFraction(totalSpent, overallLimit),
            overallStatus = BudgetChecker.checkBudget(totalSpent, overallLimit),
            categoryBudgets = categoryStates
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BudgetUiState())

    fun saveOverallBudget(limitAmount: Double) {
        viewModelScope.launch {
            budgetRepository.saveBudget(
                Budget(
                    categoryId = null,
                    month = month,
                    year = year,
                    limitAmount = limitAmount
                )
            )
        }
    }

    fun saveCategoryBudget(categoryId: Long, limitAmount: Double) {
        viewModelScope.launch {
            budgetRepository.saveBudget(
                Budget(
                    categoryId = categoryId,
                    month = month,
                    year = year,
                    limitAmount = limitAmount
                )
            )
        }
    }
}
