package com.capycdr678.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.capycdr678.expensetracker.data.models.Subcategory
import kotlinx.coroutines.flow.Flow

@Dao
interface SubcategoryDao {
    @Query("SELECT * FROM subcategories ORDER BY name ASC")
    fun getAllSubcategories(): Flow<List<Subcategory>>

    @Query("SELECT * FROM subcategories ORDER BY name ASC")
    suspend fun getAllSubcategoriesList(): List<Subcategory>

    @Query("SELECT * FROM subcategories WHERE categoryId = :categoryId ORDER BY name ASC")
    fun getSubcategoriesForCategory(categoryId: Int): Flow<List<Subcategory>>

    @Query("SELECT * FROM subcategories WHERE categoryId = :categoryId ORDER BY name ASC")
    suspend fun getSubcategoriesForCategoryList(categoryId: Int): List<Subcategory>

    @Query("SELECT COUNT(*) FROM subcategories")
    suspend fun getSubcategoryCount(): Int

    @Query("SELECT * FROM subcategories WHERE id = :id")
    suspend fun getSubcategoryById(id: Int): Subcategory?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubcategory(subcategory: Subcategory): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubcategories(subcategories: List<Subcategory>)

    @Query("DELETE FROM subcategories")
    suspend fun deleteAllSubcategories()

    @Update
    suspend fun updateSubcategory(subcategory: Subcategory)

    @Delete
    suspend fun deleteSubcategory(subcategory: Subcategory)
}
