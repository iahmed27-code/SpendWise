package com.spendwise.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.spendwise.app.data.db.AppDatabase
import com.spendwise.app.data.repository.BudgetRepository
import com.spendwise.app.data.repository.CategoryRepository
import com.spendwise.app.data.repository.TransactionRepository
import com.spendwise.app.util.PreferenceManager
import com.spendwise.app.worker.BudgetAlertWorker
import java.util.concurrent.TimeUnit

class SpendWiseApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val transactionRepository: TransactionRepository by lazy { TransactionRepository(database.transactionDao()) }
    val categoryRepository: CategoryRepository by lazy { CategoryRepository(database.categoryDao()) }
    val budgetRepository: BudgetRepository by lazy { BudgetRepository(database.budgetDao()) }

    override fun onCreate() {
        super.onCreate()
        PreferenceManager.init(this)
        createNotificationChannels()
        scheduleBudgetAlerts()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val budgetChannel = NotificationChannel(
                BudgetAlertWorker.CHANNEL_ID,
                getString(R.string.budget_notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.budget_notification_channel_desc)
            }
            val exportChannel = NotificationChannel(
                EXPORT_CHANNEL_ID,
                getString(R.string.export_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(budgetChannel)
            manager.createNotificationChannel(exportChannel)
        }
    }

    private fun scheduleBudgetAlerts() {
        val workRequest = PeriodicWorkRequestBuilder<BudgetAlertWorker>(12, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "budget_alert_periodic",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    companion object {
        const val EXPORT_CHANNEL_ID = "spendwise_export_channel"
    }
}
