package com.capycdr678.expensetracker

import android.app.Application
import com.capycdr678.expensetracker.data.ExpenseRepository
import com.capycdr678.expensetracker.data.local.AppDatabase

class ExpenseTrackerApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }

    val repository: ExpenseRepository by lazy {
        ExpenseRepository(
            expenseDao = database.expenseDao(),
            categoryDao = database.categoryDao(),
            budgetDao = database.budgetDao(),
            tagDao = database.tagDao(),
            subcategoryDao = database.subcategoryDao(),
            context = applicationContext,
            database = database,
        )
    }
}
