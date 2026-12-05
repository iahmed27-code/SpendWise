package com.spendwise.app.data.repository

import com.spendwise.app.data.dao.BudgetDao
import com.spendwise.app.data.entity.Budget
import kotlinx.coroutines.flow.Flow

class BudgetRepository(private val budgetDao: BudgetDao) {
    fun getBudgetsForMonth(month: Int, year: Int): Flow<List<Budget>> =
        budgetDao.getBudgetsForMonth(month, year)

    suspend fun getBudgetsForMonthOnce(month: Int, year: Int): List<Budget> =
        budgetDao.getBudgetsForMonthOnce(month, year)

    suspend fun getOverallBudget(month: Int, year: Int): Budget? =
        budgetDao.getOverallBudget(month, year)

    suspend fun getCategoryBudget(categoryId: Long, month: Int, year: Int): Budget? =
        budgetDao.getCategoryBudget(categoryId, month, year)

    suspend fun saveBudget(budget: Budget): Long {
        val existing = if (budget.categoryId == null) {
            budgetDao.getOverallBudget(budget.month, budget.year)
        } else {
            budgetDao.getCategoryBudget(budget.categoryId, budget.month, budget.year)
        }
        return if (existing != null) {
            budgetDao.update(existing.copy(limitAmount = budget.limitAmount))
            existing.id
        } else {
            budgetDao.insert(budget)
        }
    }

    suspend fun delete(budget: Budget) = budgetDao.delete(budget)
}
