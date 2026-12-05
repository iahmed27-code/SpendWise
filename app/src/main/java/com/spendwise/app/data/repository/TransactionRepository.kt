package com.spendwise.app.data.repository

import com.spendwise.app.data.dao.TransactionDao
import com.spendwise.app.data.entity.Transaction
import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val transactionDao: TransactionDao) {
    fun getAllTransactions(): Flow<List<Transaction>> = transactionDao.getAllTransactions()

    fun getTransactionsBetween(startMillis: Long, endMillis: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsBetween(startMillis, endMillis)

    suspend fun getTransactionsBetweenOnce(startMillis: Long, endMillis: Long): List<Transaction> =
        transactionDao.getTransactionsBetweenOnce(startMillis, endMillis)

    suspend fun getTransactionById(id: Long): Transaction? =
        transactionDao.getTransactionById(id)

    fun getTotalByTypeBetween(type: String, startMillis: Long, endMillis: Long): Flow<Double> =
        transactionDao.getTotalByTypeBetween(type, startMillis, endMillis)

    suspend fun getCategoryExpenseOnce(categoryId: Long, startMillis: Long, endMillis: Long): Double =
        transactionDao.getCategoryExpenseOnce(categoryId, startMillis, endMillis)

    suspend fun getTotalExpenseOnce(startMillis: Long, endMillis: Long): Double =
        transactionDao.getTotalExpenseOnce(startMillis, endMillis)

    suspend fun insert(transaction: Transaction): Long = transactionDao.insert(transaction)

    suspend fun update(transaction: Transaction) = transactionDao.update(transaction)

    suspend fun delete(transaction: Transaction) = transactionDao.delete(transaction)

    suspend fun deleteById(id: Long) = transactionDao.deleteById(id)
}
