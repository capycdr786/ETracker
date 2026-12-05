package com.capycdr678.expensetracker.data.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "tags",
    indices = [Index(value = ["year", "month"])]
)
data class Tag(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val year: Int? = null,
    val month: Int? = null,
    val isIncludedInMonthlyTotal: Boolean = true,
    val budget: Double = 0.0
)
