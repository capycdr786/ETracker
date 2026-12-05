package com.capycdr678.expensetracker.data.models

import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    val categories: List<Category> = emptyList(),
    val subcategories: List<Subcategory> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val currencySymbol: String = "₹"
)
