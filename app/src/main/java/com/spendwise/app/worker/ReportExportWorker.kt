package com.spendwise.app.worker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.spendwise.app.R
import com.spendwise.app.SpendWiseApp
import com.spendwise.app.data.db.AppDatabase
import com.spendwise.app.data.entity.Transaction
import com.spendwise.app.util.DateUtils
import com.spendwise.app.util.ReportGenerator

class ReportExportWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val uriString = inputData.getString(KEY_OUTPUT_URI) ?: return Result.failure()
        val format = inputData.getString(KEY_FORMAT) ?: FORMAT_CSV
        val uri = Uri.parse(uriString)

        val db = AppDatabase.getInstance(applicationContext)
        val month = DateUtils.currentMonth()
        val year = DateUtils.currentYear()
        val (start, end) = DateUtils.monthRangeMillis(month, year)

        val transactions = db.transactionDao().getTransactionsBetweenOnce(start, end)
        val categories = db.categoryDao().getAllCategoriesOnce()

        return try {
            applicationContext.contentResolver.openOutputStream(uri)?.use { stream ->
                if (format == FORMAT_PDF) {
                    val income = transactions.filter { it.type == Transaction.TYPE_INCOME }.sumOf { it.amount }
                    val expense = transactions.filter { it.type == Transaction.TYPE_EXPENSE }.sumOf { it.amount }
                    ReportGenerator.exportToPdf(applicationContext, stream, transactions, categories, income, expense)
                } else {
                    ReportGenerator.exportToCsv(stream, transactions, categories)
                }
            } ?: return Result.failure()

            notifySuccess(format)
            Result.success()
        } catch (_: Exception) {
            Result.failure()
        }
    }

    private fun notifySuccess(format: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val notification = NotificationCompat.Builder(applicationContext, SpendWiseApp.EXPORT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(applicationContext.getString(R.string.export_notification_title))
            .setContentText(applicationContext.getString(R.string.export_notification_body, format))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(901, notification)
    }

    companion object {
        const val KEY_OUTPUT_URI = "output_uri"
        const val KEY_FORMAT = "format"
        const val FORMAT_CSV = "CSV"
        const val FORMAT_PDF = "PDF"
    }
}
