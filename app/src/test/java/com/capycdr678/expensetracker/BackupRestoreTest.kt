package com.capycdr678.expensetracker

import com.capycdr678.expensetracker.data.ExpenseRepository
import com.capycdr678.expensetracker.data.FolderBackupResult
import com.capycdr678.expensetracker.data.FolderReadResult
import com.capycdr678.expensetracker.data.local.BudgetDao
import com.capycdr678.expensetracker.data.local.CategoryDao
import com.capycdr678.expensetracker.data.local.ExpenseDao
import com.capycdr678.expensetracker.data.local.ExpenseSpendRow
import com.capycdr678.expensetracker.data.local.SubcategoryDao
import com.capycdr678.expensetracker.data.local.TagDao
import com.capycdr678.expensetracker.data.models.BackupData
import com.capycdr678.expensetracker.data.models.Budget
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Expense
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.data.models.Tag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackupRestoreTest {

    private class FakeExpenseDao : ExpenseDao {
        val expensesFlow = MutableStateFlow<List<Expense>>(emptyList())
        override fun getAllExpenses(): Flow<List<Expense>> = expensesFlow
        override suspend fun getAllExpensesList(): List<Expense> = expensesFlow.value
        override fun getExpenseSpendRows(): Flow<List<ExpenseSpendRow>> =
            expensesFlow.map { list -> list.map { ExpenseSpendRow(it.date, it.tag, it.amount) } }
        override fun getExpensesInRange(startDate: Long, endDate: Long): Flow<List<Expense>> = expensesFlow
        override suspend fun getExpenseById(id: Int): Expense? = expensesFlow.value.find { it.id == id }
        override fun getExpensesByCategory(categoryId: Int): Flow<List<Expense>> = expensesFlow
        override fun getTotalExpensesBetweenDates(startDate: Long, endDate: Long): Flow<Double?> =
            expensesFlow.map { list -> list.sumOf { it.amount } }
        override suspend fun insertExpense(expense: Expense) { expensesFlow.value += expense }
        override suspend fun insertExpenses(expenses: List<Expense>) { expensesFlow.value = expenses }
        override suspend fun deleteAllExpenses() { expensesFlow.value = emptyList() }
        override suspend fun updateExpense(expense: Expense) {}
        override suspend fun renameTagInDateRange(oldName: String, newName: String, startDate: Long, endDate: Long) {}
        override suspend fun renameTagAll(oldName: String, newName: String) {}
        override suspend fun deleteExpense(expense: Expense) {}
    }

    private class FakeCategoryDao : CategoryDao {
        val categoriesFlow = MutableStateFlow<List<Category>>(emptyList())
        private var nextId = 1
        override fun getAllCategories(): Flow<List<Category>> = categoriesFlow
        override suspend fun getAllCategoriesList(): List<Category> = categoriesFlow.value
        override suspend fun getCategoryCount(): Int = categoriesFlow.value.size
        override suspend fun getCategoryById(id: Int): Category? = categoriesFlow.value.find { it.id == id }
        override suspend fun insertCategory(category: Category) {
            val assigned = if (category.id == 0) category.copy(id = nextId++) else category.also {
                if (it.id >= nextId) nextId = it.id + 1
            }
            categoriesFlow.value += assigned
        }
        override suspend fun insertCategories(categories: List<Category>) {
            val assigned = categories.map { category ->
                if (category.id == 0) category.copy(id = nextId++) else category.also {
                    if (it.id >= nextId) nextId = it.id + 1
                }
            }
            categoriesFlow.value = assigned
        }
        override suspend fun deleteAllCategories() { categoriesFlow.value = emptyList() }
        override suspend fun updateCategory(category: Category) {}
        override suspend fun deleteCategory(category: Category) {}
    }

    private class FakeBudgetDao : BudgetDao {
        val budgetsFlow = MutableStateFlow<List<Budget>>(emptyList())
        override fun getAllBudgets(): Flow<List<Budget>> = budgetsFlow
        override suspend fun getAllBudgetsList(): List<Budget> = budgetsFlow.value
        override fun getBudgetForMonth(year: Int, month: Int): Flow<Budget?> = budgetsFlow.map { it.firstOrNull() }
        override fun getBudgetForMonth(monthYear: String): Flow<Budget?> = budgetsFlow.map { it.firstOrNull() }
        override suspend fun getBudgetForMonthSync(year: Int, month: Int): Budget? = null
        override suspend fun getBudgetForMonthSync(monthYear: String): Budget? = null
        override suspend fun insertBudget(budget: Budget) { budgetsFlow.value += budget }
        override suspend fun insertBudgets(budgets: List<Budget>) { budgetsFlow.value = budgets }
        override suspend fun deleteAllBudgets() { budgetsFlow.value = emptyList() }
        override suspend fun updateBudget(budget: Budget) {}
        override suspend fun deleteBudget(budget: Budget) {}
    }

    private class FakeTagDao : TagDao {
        val tagsFlow = MutableStateFlow<List<Tag>>(emptyList())
        override fun getAllTags(): Flow<List<Tag>> = tagsFlow
        override suspend fun getAllTagsList(): List<Tag> = tagsFlow.value
        override fun getTagsForMonth(year: Int, month: Int): Flow<List<Tag>> = tagsFlow
        override suspend fun getTagsForMonthList(year: Int, month: Int): List<Tag> =
            tagsFlow.value.filter { it.year == year && it.month == month }
        override suspend fun getDailyTagForMonth(year: Int, month: Int): Tag? =
            tagsFlow.value.find { it.name.equals("Daily", ignoreCase = true) && it.year == year && it.month == month }
        override suspend fun getLegacyDailyTag(): Tag? = null
        override suspend fun getTagById(id: Int): Tag? = tagsFlow.value.find { it.id == id }
        override suspend fun insertTag(tag: Tag) { tagsFlow.value += tag }
        override suspend fun insertTags(tags: List<Tag>) { tagsFlow.value = tags }
        override suspend fun deleteAllTags() { tagsFlow.value = emptyList() }
        override suspend fun updateTag(tag: Tag) {}
        override suspend fun deleteTag(tag: Tag) {}
    }

    private class FakeSubcategoryDao : SubcategoryDao {
        val subcategoriesFlow = MutableStateFlow<List<Subcategory>>(emptyList())
        private var nextId = 1
        override fun getAllSubcategories(): Flow<List<Subcategory>> = subcategoriesFlow
        override suspend fun getAllSubcategoriesList(): List<Subcategory> = subcategoriesFlow.value
        override fun getSubcategoriesForCategory(categoryId: Int): Flow<List<Subcategory>> =
            subcategoriesFlow.map { list -> list.filter { it.categoryId == categoryId } }
        override suspend fun getSubcategoriesForCategoryList(categoryId: Int): List<Subcategory> =
            subcategoriesFlow.value.filter { it.categoryId == categoryId }
        override suspend fun getSubcategoryCount(): Int = subcategoriesFlow.value.size
        override suspend fun getSubcategoryById(id: Int): Subcategory? = subcategoriesFlow.value.find { it.id == id }
        override suspend fun insertSubcategory(subcategory: Subcategory): Long {
            val assigned = if (subcategory.id == 0) subcategory.copy(id = nextId++) else subcategory.also {
                if (it.id >= nextId) nextId = it.id + 1
            }
            subcategoriesFlow.value += assigned
            return assigned.id.toLong()
        }
        override suspend fun insertSubcategories(subcategories: List<Subcategory>) {
            val assigned = subcategories.map { sub ->
                if (sub.id == 0) sub.copy(id = nextId++) else sub.also {
                    if (it.id >= nextId) nextId = it.id + 1
                }
            }
            subcategoriesFlow.value = assigned
        }
        override suspend fun deleteAllSubcategories() {
            subcategoriesFlow.value = emptyList()
        }
        override suspend fun updateSubcategory(subcategory: Subcategory) {}
        override suspend fun deleteSubcategory(subcategory: Subcategory) {}
    }

    @Test
    fun testBackupDataSerializationAndDeserialization() {
        val categories = listOf(
            Category(id = 1, name = "Food", color = 0xFF123456, iconName = "Fastfood"),
            Category(id = 2, name = "Transport", color = 0xFF654321, iconName = "DirectionsCar")
        )
        val budgets = listOf(
            Budget(id = 1, amount = 500.0, year = 2026, month = 3, monthYear = "2026-03")
        )
        val expenses = listOf(
            Expense(id = 10, title = "Lunch", amount = 15.50, date = 1711234567890L, categoryId = 1, notes = "Delicious")
        )
        val originalBackup = BackupData(
            categories = categories,
            budgets = budgets,
            expenses = expenses,
            currencySymbol = "$"
        )

        val jsonFormatter = Json {
            prettyPrint = true
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

        val jsonString = jsonFormatter.encodeToString(BackupData.serializer(), originalBackup)
        assertNotNull(jsonString)

        val restoredBackup = jsonFormatter.decodeFromString(BackupData.serializer(), jsonString)

        assertEquals(originalBackup.currencySymbol, restoredBackup.currencySymbol)
        assertEquals(originalBackup.categories.size, restoredBackup.categories.size)
        assertEquals(originalBackup.categories[0].name, restoredBackup.categories[0].name)
        assertEquals(originalBackup.categories[0].iconName, restoredBackup.categories[0].iconName)
        assertEquals(originalBackup.categories[1].iconName, restoredBackup.categories[1].iconName)
        assertEquals(originalBackup.budgets.size, restoredBackup.budgets.size)
        assertEquals(originalBackup.budgets[0].amount, restoredBackup.budgets[0].amount, 0.001)
        assertEquals(originalBackup.expenses.size, restoredBackup.expenses.size)
        assertEquals(originalBackup.expenses[0].title, restoredBackup.expenses[0].title)
    }

    @Test
    fun testBackwardCompatibilityDeserializationWithoutIconName() {
        val legacyJsonString = """
            {
              "categories": [
                {
                  "id": 1,
                  "name": "Groceries",
                  "color": 4294901760
                },
                {
                  "id": 2,
                  "name": "Rent",
                  "color": 4278190080
                }
              ],
              "budgets": [],
              "expenses": [],
              "currencySymbol": "$"
            }
        """.trimIndent()

        val jsonFormatter = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        val restoredBackup = jsonFormatter.decodeFromString(BackupData.serializer(), legacyJsonString)

        assertEquals(2, restoredBackup.categories.size)
        assertEquals("Groceries", restoredBackup.categories[0].name)
        assertEquals("default", restoredBackup.categories[0].iconName)
        assertEquals("Rent", restoredBackup.categories[1].name)
        assertEquals("default", restoredBackup.categories[1].iconName)

        val categoryJson = """{"id": 3, "name": "Utilities", "color": 123456}"""
        val category = jsonFormatter.decodeFromString(Category.serializer(), categoryJson)
        assertEquals("Utilities", category.name)
        assertEquals("default", category.iconName)
    }

    @Test
    fun restoreBackupSanitizesInvalidEntriesAndDanglingCategories() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repo = ExpenseRepository(
            expenseDao = expenseDao,
            categoryDao = categoryDao,
            budgetDao = budgetDao,
            tagDao = tagDao,
            ioDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        )

        val json = """
            {
              "categories": [
                {"id": 1, "name": "  Food ", "color": 1, "iconName": "food"},
                {"id": 2, "name": "   ", "color": 2, "iconName": "other"}
              ],
              "budgets": [
                {"id": 1, "amount": 1000.0, "year": 2026, "month": 4, "monthYear": "2026-04"},
                {"id": 2, "amount": -50.0, "year": 2026, "month": 5, "monthYear": "2026-05"}
              ],
              "expenses": [
                {"id": 10, "title": " Lunch ", "amount": 25.0, "date": 1711234567890, "categoryId": 999, "tag": "   "},
                {"id": 11, "title": "BadNegative", "amount": -10.0, "date": 1711234567890, "categoryId": 1, "tag": "Daily"},
                {"id": 12, "title": "   ", "amount": 10.0, "date": 1711234567890, "categoryId": 1, "tag": "Daily"}
              ],
              "tags": [
                {"id": 1, "name": "Daily", "year": 2026, "month": 4, "budget": -20.0},
                {"id": 2, "name": "daily", "year": 2026, "month": 4, "budget": 500.0},
                {"id": 3, "name": "Monthly", "year": 2026, "month": 4, "budget": 100.0},
                {"id": 4, "name": " Trip ", "year": 2026, "month": 4, "budget": 300.0}
              ],
              "currencySymbol": "€"
            }
        """.trimIndent()

        val ok = repo.restoreBackupFromJson(json)
        assertTrue(ok)
        assertEquals("€", repo.currencySymbol.value)
        assertEquals(listOf("Food"), categoryDao.categoriesFlow.value.map { it.name })
        assertEquals(1, budgetDao.budgetsFlow.value.size)
        assertEquals(1, expenseDao.expensesFlow.value.size)
        val restoredExpense = expenseDao.expensesFlow.value.single()
        assertEquals("Lunch", restoredExpense.title)
        assertNull(restoredExpense.categoryId)
        assertEquals("Daily", restoredExpense.tag)

        assertEquals(2, tagDao.tagsFlow.value.size)
        assertEquals(0.0, tagDao.tagsFlow.value[0].budget, 0.001)
        assertEquals("Trip", tagDao.tagsFlow.value[1].name)
    }

    @Test
    fun restoreBackupMalformedJsonReturnsFalseAndPreservesExistingData() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val expenseDao = FakeExpenseDao().apply {
            expensesFlow.value = listOf(Expense(id = 1, title = "Existing", amount = 40.0, date = 1000L, categoryId = 1))
        }
        val repo = ExpenseRepository(
            expenseDao = expenseDao,
            categoryDao = FakeCategoryDao(),
            budgetDao = FakeBudgetDao(),
            tagDao = FakeTagDao(),
            ioDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        )

        val ok = repo.restoreBackupFromJson("{not-valid-json")
        assertFalse(ok)
        assertEquals(1, expenseDao.expensesFlow.value.size)
        assertEquals("Existing", expenseDao.expensesFlow.value.single().title)
    }

    @Test
    fun restoreBackupPreservesAndSanitizesSubcategories() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val subcategoryDao = FakeSubcategoryDao()
        val repo = ExpenseRepository(
            expenseDao = expenseDao,
            categoryDao = categoryDao,
            budgetDao = FakeBudgetDao(),
            tagDao = FakeTagDao(),
            subcategoryDao = subcategoryDao,
            ioDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        )

        val json = """
            {
              "categories": [
                {"id": 1, "name": "Food", "color": 1, "iconName": "food"},
                {"id": 2, "name": "Transport", "color": 2, "iconName": "bus"}
              ],
              "subcategories": [
                {"id": 10, "categoryId": 1, "name": " Curd "},
                {"id": 11, "categoryId": 1, "name": "curd"},
                {"id": 12, "categoryId": 999, "name": "Ghost"},
                {"id": 13, "categoryId": 2, "name": "Metro"}
              ],
              "expenses": [
                {"id": 100, "title": "Dairy", "amount": 40.0, "date": 1711234567890, "categoryId": 1, "subcategoryId": 10, "tag": "Daily"},
                {"id": 101, "title": "MismatchedSub", "amount": 50.0, "date": 1711234567890, "categoryId": 1, "subcategoryId": 13, "tag": "Daily"}
              ]
            }
        """.trimIndent()

        assertTrue(repo.restoreBackupFromJson(json))
        assertEquals(2, subcategoryDao.subcategoriesFlow.value.size)
        assertEquals("Curd", subcategoryDao.subcategoriesFlow.value[0].name)
        assertEquals("Metro", subcategoryDao.subcategoriesFlow.value[1].name)

        val restored = expenseDao.expensesFlow.value
        assertEquals(10, restored.first { it.id == 100 }.subcategoryId)
        assertNull(restored.first { it.id == 101 }.subcategoryId)
    }

    @Test
    fun exportAndRestorePreservesNewlyAddedCategoriesAndSubcategories() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val sourceCategories = FakeCategoryDao()
        val sourceSubcategories = FakeSubcategoryDao()
        val sourceExpenses = FakeExpenseDao()
        val sourceRepo = ExpenseRepository(
            expenseDao = sourceExpenses,
            categoryDao = sourceCategories,
            budgetDao = FakeBudgetDao(),
            tagDao = FakeTagDao(),
            subcategoryDao = sourceSubcategories,
            ioDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        )

        sourceRepo.ensureDefaultCategories()
        sourceRepo.insertCategory(Category(name = "Pet Care", color = 0xFF6200EE, iconName = "pets"))
        val petCare = sourceCategories.categoriesFlow.value.first { it.name == "Pet Care" }
        sourceRepo.insertSubcategory(petCare.id, "Vet Visit")
        val vetVisit = sourceSubcategories.subcategoriesFlow.value.first { it.name == "Vet Visit" }
        sourceRepo.insertExpense(
            Expense(
                id = 55,
                title = "Annual Checkup",
                amount = 850.0,
                date = 1711234567890L,
                categoryId = petCare.id,
                subcategoryId = vetVisit.id,
                tag = "Daily",
            )
        )

        val backupJson = sourceRepo.createBackupJson()

        val targetCategories = FakeCategoryDao()
        val targetSubcategories = FakeSubcategoryDao()
        val targetExpenses = FakeExpenseDao()
        val targetRepo = ExpenseRepository(
            expenseDao = targetExpenses,
            categoryDao = targetCategories,
            budgetDao = FakeBudgetDao(),
            tagDao = FakeTagDao(),
            subcategoryDao = targetSubcategories,
            ioDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        )

        assertTrue(targetRepo.restoreBackupFromJson(backupJson))
        assertEquals(14, targetCategories.categoriesFlow.value.size)
        val restoredPetCare = targetCategories.categoriesFlow.value.firstOrNull { it.name == "Pet Care" }
        assertNotNull(restoredPetCare)
        assertEquals("pets", restoredPetCare?.iconName)

        val restoredVetVisit = targetSubcategories.subcategoriesFlow.value.firstOrNull { it.name == "Vet Visit" }
        assertNotNull(restoredVetVisit)
        assertEquals(restoredPetCare?.id, restoredVetVisit?.categoryId)

        val restoredExpense = targetExpenses.expensesFlow.value.single()
        assertEquals(restoredPetCare?.id, restoredExpense.categoryId)
        assertEquals(restoredVetVisit?.id, restoredExpense.subcategoryId)
    }

    @Test
    fun restoreBackupDeduplicatesCategoryAndSubcategoryIdsAndFallsBackOnEmptyCategories() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val categoryDao = FakeCategoryDao()
        val subcategoryDao = FakeSubcategoryDao()
        val expenseDao = FakeExpenseDao()
        val repo = ExpenseRepository(
            expenseDao = expenseDao,
            categoryDao = categoryDao,
            budgetDao = FakeBudgetDao(),
            tagDao = FakeTagDao(),
            subcategoryDao = subcategoryDao,
            ioDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        )

        val duplicateIdsJson = """
            {
              "categories": [
                {"id": 1, "name": "First", "color": 1, "iconName": "food"},
                {"id": 1, "name": "DuplicateId", "color": 2, "iconName": "bus"}
              ],
              "subcategories": [
                {"id": 10, "categoryId": 1, "name": "Snacks"},
                {"id": 10, "categoryId": 1, "name": "Meals"}
              ],
              "expenses": [
                {"id": 1, "title": "Valid", "amount": 50.0, "date": 1711234567890, "categoryId": 1, "subcategoryId": 10, "tag": "Daily"}
              ]
            }
        """.trimIndent()

        assertTrue(repo.restoreBackupFromJson(duplicateIdsJson))
        assertEquals(listOf("First"), categoryDao.categoriesFlow.value.map { it.name })
        assertEquals(listOf("Snacks"), subcategoryDao.subcategoriesFlow.value.map { it.name })
        assertEquals(10, expenseDao.expensesFlow.value.single().subcategoryId)

        val emptyCategoriesJson = """{"categories": [], "budgets": [], "expenses": []}"""
        assertTrue(repo.restoreBackupFromJson(emptyCategoriesJson))
        assertEquals(13, categoryDao.categoriesFlow.value.size)
        assertEquals("₹", repo.currencySymbol.value)
    }

    @Test
    fun backupToSelectedFolderReturnsNoFolderSelectedWhenUnset() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = ExpenseRepository(
            expenseDao = FakeExpenseDao(),
            categoryDao = FakeCategoryDao(),
            budgetDao = FakeBudgetDao(),
            tagDao = FakeTagDao(),
            ioDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        )

        val result = repo.backupToSelectedFolder("2026-12-04", "ExpBackup-04-12-26.json")
        assertEquals(FolderBackupResult.NoFolderSelected, result)
        assertNull(repo.lastBackupDate.value)
    }

    @Test
    fun backupToSelectedFolderWritesJsonUpdatesDateAndClearsOnPermissionDenied() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val expenseDao = FakeExpenseDao().apply {
            expensesFlow.value = listOf(Expense(id = 1, title = "Coffee", amount = 45.0, date = 1711234567890L, categoryId = 1))
        }
        val categoryDao = FakeCategoryDao()
        var nextWriterResult: FolderBackupResult? = null
        var capturedUri: String? = null
        var capturedFileName: String? = null
        var capturedJson: String? = null

        val repo = ExpenseRepository(
            expenseDao = expenseDao,
            categoryDao = categoryDao,
            budgetDao = FakeBudgetDao(),
            tagDao = FakeTagDao(),
            ioDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
            folderBackupWriter = { folderUri, fileName, jsonContent ->
                capturedUri = folderUri
                capturedFileName = fileName
                capturedJson = jsonContent
                nextWriterResult ?: FolderBackupResult.Success(fileName)
            }
        )
        repo.ensureDefaultCategories()

        val treeUri = "content://com.android.externalstorage.documents/tree/primary%3ADocuments%2FExpense"
        repo.setBackupFolderUri(treeUri)
        assertEquals("Documents/Expense", repo.backupFolderDisplayName.value)

        val result = repo.backupToSelectedFolder("2026-12-04", "ExpBackup-04-12-26.json")
        assertEquals(FolderBackupResult.Success("ExpBackup-04-12-26.json"), result)
        assertEquals(treeUri, capturedUri)
        assertEquals("ExpBackup-04-12-26.json", capturedFileName)
        assertEquals("2026-12-04", repo.lastBackupDate.value)
        assertNotNull(capturedJson)
        assertTrue(capturedJson!!.contains("Coffee"))

        nextWriterResult = FolderBackupResult.PermissionDenied
        val deniedResult = repo.backupToSelectedFolder("2026-12-05", "ExpBackup-05-12-26.json")
        assertEquals(FolderBackupResult.PermissionDenied, deniedResult)
        assertNull(repo.backupFolderUri.value)
        assertNull(repo.backupFolderDisplayName.value)
        assertTrue(repo.readBackupFile("content://invalid") is FolderReadResult.Failure)
    }

    @Test
    fun restoreBackupRejectsCorruptTagMonthYearAndZeroForeignKeys() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val subcategoryDao = FakeSubcategoryDao()
        val repo = ExpenseRepository(
            expenseDao = expenseDao,
            categoryDao = categoryDao,
            budgetDao = budgetDao,
            tagDao = tagDao,
            subcategoryDao = subcategoryDao,
            ioDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        )

        val json = """
            {
              "categories": [
                {"id": 0, "name": "ZeroIdCat", "color": 1, "iconName": "food"},
                {"id": 2, "name": "ValidCat", "color": 2, "iconName": "bus"}
              ],
              "subcategories": [
                {"id": 0, "categoryId": 2, "name": "ZeroIdSub"},
                {"id": 5, "categoryId": 0, "name": "ZeroParentSub"},
                {"id": 6, "categoryId": 2, "name": "Metro"}
              ],
              "budgets": [
                {"id": 1, "amount": 500.0, "year": 2026, "month": 0},
                {"id": 2, "amount": 500.0, "year": 2026, "month": 13},
                {"id": 3, "amount": 500.0, "year": 2026, "month": 4}
              ],
              "expenses": [
                {"id": 1, "title": "ZeroFk", "amount": 10.0, "date": 1711234567890, "categoryId": 0, "subcategoryId": 0, "tag": "Daily"},
                {"id": 2, "title": "ZeroSub", "amount": 20.0, "date": 1711234567890, "categoryId": 2, "subcategoryId": 0, "tag": "Daily"},
                {"id": 3, "title": "Valid", "amount": 30.0, "date": 1711234567890, "categoryId": 2, "subcategoryId": 6, "tag": "Daily"}
              ],
              "tags": [
                {"id": 1, "name": "BadMonth0", "year": 2026, "month": 0, "budget": 100.0},
                {"id": 2, "name": "BadMonth13", "year": 2026, "month": 13, "budget": 100.0},
                {"id": 3, "name": "BadYear", "year": 1800, "month": 5, "budget": 100.0},
                {"id": 4, "name": "GoodTag", "year": 2026, "month": 4, "isIncludedInMonthlyTotal": false, "budget": 250.0}
              ]
            }
        """.trimIndent()

        assertTrue(repo.restoreBackupFromJson(json))
        assertEquals(1, budgetDao.budgetsFlow.value.size)
        assertEquals(4, budgetDao.budgetsFlow.value.single().month)

        assertEquals(listOf("GoodTag"), tagDao.tagsFlow.value.map { it.name })
        assertFalse(tagDao.tagsFlow.value.single().isIncludedInMonthlyTotal)
        assertEquals(250.0, tagDao.tagsFlow.value.single().budget, 0.001)

        val restoredExpenses = expenseDao.expensesFlow.value
        assertEquals(3, restoredExpenses.size)
        assertNull(restoredExpenses.first { it.id == 1 }.categoryId)
        assertNull(restoredExpenses.first { it.id == 1 }.subcategoryId)
        assertEquals(2, restoredExpenses.first { it.id == 2 }.categoryId)
        assertNull(restoredExpenses.first { it.id == 2 }.subcategoryId)
        assertEquals(2, restoredExpenses.first { it.id == 3 }.categoryId)
        assertEquals(6, restoredExpenses.first { it.id == 3 }.subcategoryId)
    }
}
