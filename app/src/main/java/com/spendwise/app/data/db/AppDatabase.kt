package com.spendwise.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.spendwise.app.data.dao.BudgetDao
import com.spendwise.app.data.dao.CategoryDao
import com.spendwise.app.data.dao.TransactionDao
import com.spendwise.app.data.entity.Budget
import com.spendwise.app.data.entity.Category
import com.spendwise.app.data.entity.Transaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Transaction::class, Category::class, Budget::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "spendwise.db"
                )
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateDefaultCategories(database.categoryDao())
                    }
                }
            }
        }

        suspend fun populateDefaultCategories(categoryDao: CategoryDao) {
            if (categoryDao.getAllCategoriesOnce().isEmpty()) {
                val defaults = listOf(
                    Category(name = "Food", colorHex = "#E53935", isCustom = 0),
                    Category(name = "Transport", colorHex = "#1E88E5", isCustom = 0),
                    Category(name = "Education", colorHex = "#8E24AA", isCustom = 0),
                    Category(name = "Bills", colorHex = "#FB8C00", isCustom = 0),
                    Category(name = "Entertainment", colorHex = "#43A047", isCustom = 0)
                )
                categoryDao.insertAll(defaults)
            }
        }
    }
}
