package com.spendwise.app.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.spendwise.app.R
import com.spendwise.app.data.db.AppDatabase
import com.spendwise.app.ui.BudgetActivity
import com.spendwise.app.util.BudgetChecker
import com.spendwise.app.util.BudgetStatus
import com.spendwise.app.util.DateUtils

class BudgetAlertWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val month = DateUtils.currentMonth()
        val year = DateUtils.currentYear()
        val (start, end) = DateUtils.monthRangeMillis(month, year)

        val budgets = db.budgetDao().getBudgetsForMonthOnce(month, year)
        val categories = db.categoryDao().getAllCategoriesOnce().associateBy { it.id }

        budgets.forEachIndexed { index, budget ->
            val spent = if (budget.categoryId == null) {
                db.transactionDao().getTotalExpenseOnce(start, end)
            } else {
                db.transactionDao().getCategoryExpenseOnce(budget.categoryId, start, end)
            }

            val status = BudgetChecker.checkBudget(spent, budget.limitAmount)
            if (status == BudgetStatus.NEAR_LIMIT || status == BudgetStatus.EXCEEDED) {
                val label = if (budget.categoryId == null) {
                    applicationContext.getString(R.string.overall_label)
                } else {
                    categories[budget.categoryId]?.name ?: applicationContext.getString(R.string.category)
                }
                val percent = BudgetChecker.percentage(spent, budget.limitAmount)
                sendNotification(index + 100, status, label, percent)
            }
        }
        return Result.success()
    }

    private fun sendNotification(
        notificationId: Int,
        status: BudgetStatus,
        label: String,
        percent: Double
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(applicationContext, BudgetActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (status == BudgetStatus.EXCEEDED) {
            applicationContext.getString(R.string.budget_alert_exceeded_title)
        } else {
            applicationContext.getString(R.string.budget_alert_near_title)
        }
        val body = if (status == BudgetStatus.EXCEEDED) {
            applicationContext.getString(R.string.budget_alert_exceeded_body, label, percent)
        } else {
            applicationContext.getString(R.string.budget_alert_near_body, percent, label)
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
    }

    companion object {
        const val CHANNEL_ID = "spendwise_budget_channel"
    }
}
