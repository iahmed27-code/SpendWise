package com.spendwise.app.util

enum class BudgetStatus {
    OK,
    NEAR_LIMIT,
    EXCEEDED
}

object BudgetChecker {
    fun checkBudget(spent: Double, limit: Double): BudgetStatus {
        if (limit <= 0.0) return BudgetStatus.OK
        val ratio = spent / limit
        return when {
            ratio >= 1.0 -> BudgetStatus.EXCEEDED
            ratio >= 0.8 -> BudgetStatus.NEAR_LIMIT
            else -> BudgetStatus.OK
        }
    }

    fun progressFraction(spent: Double, limit: Double): Float {
        if (limit <= 0.0) return 0f
        return (spent / limit).toFloat().coerceIn(0f, 1f)
    }

    fun percentage(spent: Double, limit: Double): Double {
        if (limit <= 0.0) return 0.0
        return (spent / limit) * 100.0
    }
}
