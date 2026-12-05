package com.capycdr678.expensetracker.data.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
@Entity(
    tableName = "budgets",
    indices = [
        Index(value = ["year", "month"]),
        Index(value = ["monthYear"])
    ]
)
data class Budget(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val amount: Double,
    val year: Int = 2026,
    val month: Int = 1,
    val monthYear: String = String.format(Locale.US, "%04d-%02d", year, month)
)

