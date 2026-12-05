package com.capycdr678.expensetracker

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.capycdr678.expensetracker.data.local.AppDatabase
import kotlinx.coroutines.runBlocking

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.capycdr678.expensetracker", appContext.packageName)
    }

    @Test
    fun freshDatabaseCreationSeedsCategoriesAndDailyTagWithoutCrash() = runBlocking {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val db = AppDatabase.getDatabase(appContext)
        val categories = db.categoryDao().getAllCategoriesList()
        val tags = db.tagDao().getAllTagsList()
        assertTrue(categories.size >= 13)
        val daily = tags.firstOrNull { it.name.equals("Daily", ignoreCase = true) }
        assertNotNull(daily)
        assertEquals(0.0, daily!!.budget, 0.001)
    }
}