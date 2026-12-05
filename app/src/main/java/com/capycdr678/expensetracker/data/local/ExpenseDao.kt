package com.capycdr678.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.capycdr678.expensetracker.data.models.Expense
import kotlinx.coroutines.flow.Flow

data class ExpenseSpendRow(
    val date: Long,
    val tag: String,
    val amount: Double
)

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Query("SELECT * FROM expenses ORDER BY date DESC")
    suspend fun getAllExpensesList(): List<Expense>

    @Query("SELECT date, tag, amount FROM expenses")
    fun getExpenseSpendRows(): Flow<List<ExpenseSpendRow>>

    @Query("SELECT * FROM expenses WHERE date >= :startDate AND date < :endDate ORDER BY date DESC")
    fun getExpensesInRange(startDate: Long, endDate: Long): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getExpenseById(id: Int): Expense?

    @Query("SELECT * FROM expenses WHERE categoryId = :categoryId ORDER BY date DESC")
    fun getExpensesByCategory(categoryId: Int): Flow<List<Expense>>

    @Query("SELECT SUM(amount) FROM expenses WHERE date >= :startDate AND date <= :endDate")
    fun getTotalExpensesBetweenDates(startDate: Long, endDate: Long): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<Expense>)

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    @Update
    suspend fun updateExpense(expense: Expense)

    @Query("UPDATE expenses SET tag = :newName WHERE LOWER(tag) = LOWER(:oldName) AND date >= :startDate AND date < :endDate")
    suspend fun renameTagInDateRange(oldName: String, newName: String, startDate: Long, endDate: Long)

    @Query("UPDATE expenses SET tag = :newName WHERE LOWER(tag) = LOWER(:oldName)")
    suspend fun renameTagAll(oldName: String, newName: String)

    @Delete
    suspend fun deleteExpense(expense: Expense)
}
