package com.capycdr678.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.capycdr678.expensetracker.data.models.Tag
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY id ASC")
    fun getAllTags(): Flow<List<Tag>>

    @Query("SELECT * FROM tags ORDER BY id ASC")
    suspend fun getAllTagsList(): List<Tag>

    @Query("SELECT * FROM tags WHERE year = :year AND month = :month ORDER BY id ASC")
    fun getTagsForMonth(year: Int, month: Int): Flow<List<Tag>>

    @Query("SELECT * FROM tags WHERE year = :year AND month = :month ORDER BY id ASC")
    suspend fun getTagsForMonthList(year: Int, month: Int): List<Tag>

    @Query("SELECT * FROM tags WHERE LOWER(name) = 'daily' AND year = :year AND month = :month LIMIT 1")
    suspend fun getDailyTagForMonth(year: Int, month: Int): Tag?

    @Query("SELECT * FROM tags WHERE LOWER(name) = 'daily' AND (year IS NULL OR month IS NULL) LIMIT 1")
    suspend fun getLegacyDailyTag(): Tag?

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getTagById(id: Int): Tag?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: Tag)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTags(tags: List<Tag>)

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()

    @Update
    suspend fun updateTag(tag: Tag)

    @Delete
    suspend fun deleteTag(tag: Tag)
}
