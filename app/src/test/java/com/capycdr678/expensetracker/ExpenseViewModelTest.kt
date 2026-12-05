package com.capycdr678.expensetracker

import com.capycdr678.expensetracker.data.ExpenseRepository
import com.capycdr678.expensetracker.data.FolderBackupResult
import com.capycdr678.expensetracker.data.local.BudgetDao
import com.capycdr678.expensetracker.data.local.CategoryDao
import com.capycdr678.expensetracker.data.local.ExpenseDao
import com.capycdr678.expensetracker.data.local.ExpenseSpendRow
import com.capycdr678.expensetracker.data.local.SubcategoryDao
import com.capycdr678.expensetracker.data.local.TagDao
import com.capycdr678.expensetracker.data.models.Budget
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Expense
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.data.models.Tag
import com.capycdr678.expensetracker.ui.screens.formatCurrency
import com.capycdr678.expensetracker.ui.viewmodel.ANALYTICS_MONTHLY_INCLUDED_TAG
import com.capycdr678.expensetracker.ui.viewmodel.AnalyticsPeriodMode
import com.capycdr678.expensetracker.ui.viewmodel.ExpenseViewModel
import com.capycdr678.expensetracker.ui.viewmodel.toEpochMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeExpenseDao : ExpenseDao {
        val expensesFlow = MutableStateFlow<List<Expense>>(emptyList())
        override fun getAllExpenses(): Flow<List<Expense>> = expensesFlow
        override suspend fun getAllExpensesList(): List<Expense> = expensesFlow.value
        override fun getExpenseSpendRows(): Flow<List<ExpenseSpendRow>> =
            expensesFlow.map { list -> list.map { ExpenseSpendRow(it.date, it.tag, it.amount) } }
        override fun getExpensesInRange(startDate: Long, endDate: Long): Flow<List<Expense>> =
            expensesFlow.map { list -> list.filter { it.date in startDate until endDate } }
        override suspend fun getExpenseById(id: Int): Expense? = expensesFlow.value.find { it.id == id }
        override fun getExpensesByCategory(categoryId: Int): Flow<List<Expense>> =
            expensesFlow.map { list -> list.filter { it.categoryId == categoryId } }
        override fun getTotalExpensesBetweenDates(startDate: Long, endDate: Long): Flow<Double?> =
            expensesFlow.map { list -> list.filter { it.date in startDate..endDate }.sumOf { it.amount } }
        override suspend fun insertExpense(expense: Expense) {
            val current = expensesFlow.value.toMutableList()
            current.add(expense)
            expensesFlow.value = current
        }
        override suspend fun insertExpenses(expenses: List<Expense>) {
            expensesFlow.value = expenses
        }
        override suspend fun deleteAllExpenses() {
            expensesFlow.value = emptyList()
        }
        override suspend fun updateExpense(expense: Expense) {
            val current = expensesFlow.value.toMutableList()
            val index = current.indexOfFirst { it.id == expense.id }
            if (index != -1) current[index] = expense
            expensesFlow.value = current
        }
        override suspend fun renameTagInDateRange(oldName: String, newName: String, startDate: Long, endDate: Long) {
            expensesFlow.value = expensesFlow.value.map { expense ->
                if (expense.tag.equals(oldName, ignoreCase = true) && expense.date in startDate until endDate) {
                    expense.copy(tag = newName)
                } else {
                    expense
                }
            }
        }
        override suspend fun renameTagAll(oldName: String, newName: String) {
            expensesFlow.value = expensesFlow.value.map { expense ->
                if (expense.tag.equals(oldName, ignoreCase = true)) {
                    expense.copy(tag = newName)
                } else {
                    expense
                }
            }
        }
        override suspend fun deleteExpense(expense: Expense) {
            val current = expensesFlow.value.toMutableList()
            current.removeAll { it.id == expense.id }
            expensesFlow.value = current
        }
    }

    private class FakeCategoryDao : CategoryDao {
        val categoriesFlow = MutableStateFlow<List<Category>>(emptyList())
        override fun getAllCategories(): Flow<List<Category>> = categoriesFlow
        override suspend fun getAllCategoriesList(): List<Category> = categoriesFlow.value
        override suspend fun getCategoryCount(): Int = categoriesFlow.value.size
        override suspend fun getCategoryById(id: Int): Category? = categoriesFlow.value.find { it.id == id }
        override suspend fun insertCategory(category: Category) {
            val nextId = if (category.id == 0) (categoriesFlow.value.maxOfOrNull { it.id } ?: 0) + 1 else category.id
            categoriesFlow.value = categoriesFlow.value + category.copy(id = nextId)
        }
        override suspend fun insertCategories(categories: List<Category>) {
            var nextId = (categoriesFlow.value.maxOfOrNull { it.id } ?: 0) + 1
            categoriesFlow.value = categories.map { cat ->
                if (cat.id == 0) cat.copy(id = nextId++) else cat
            }
        }
        override suspend fun deleteAllCategories() {
            categoriesFlow.value = emptyList()
        }
        override suspend fun updateCategory(category: Category) {
            categoriesFlow.value = categoriesFlow.value.map { if (it.id == category.id) category else it }
        }
        override suspend fun deleteCategory(category: Category) {
            categoriesFlow.value = categoriesFlow.value.filterNot { it.id == category.id }
        }
    }

    private class FakeBudgetDao : BudgetDao {
        val budgetsFlow = MutableStateFlow<List<Budget>>(emptyList())
        override fun getAllBudgets(): Flow<List<Budget>> = budgetsFlow
        override suspend fun getAllBudgetsList(): List<Budget> = budgetsFlow.value
        override fun getBudgetForMonth(year: Int, month: Int): Flow<Budget?> =
            budgetsFlow.map { list -> list.find { it.year == year && it.month == month } }
        override fun getBudgetForMonth(monthYear: String): Flow<Budget?> =
            budgetsFlow.map { list -> list.find { it.monthYear == monthYear } }
        override suspend fun getBudgetForMonthSync(year: Int, month: Int): Budget? =
            budgetsFlow.value.find { it.year == year && it.month == month }
        override suspend fun getBudgetForMonthSync(monthYear: String): Budget? =
            budgetsFlow.value.find { it.monthYear == monthYear }
        override suspend fun insertBudget(budget: Budget) {
            budgetsFlow.value = budgetsFlow.value + budget
        }
        override suspend fun insertBudgets(budgets: List<Budget>) {
            budgetsFlow.value = budgets
        }
        override suspend fun deleteAllBudgets() {
            budgetsFlow.value = emptyList()
        }
        override suspend fun updateBudget(budget: Budget) {}
        override suspend fun deleteBudget(budget: Budget) {}
    }

    private class FakeTagDao : TagDao {
        val tagsFlow = MutableStateFlow<List<Tag>>(emptyList())
        override fun getAllTags(): Flow<List<Tag>> = tagsFlow
        override suspend fun getAllTagsList(): List<Tag> = tagsFlow.value
        override fun getTagsForMonth(year: Int, month: Int): Flow<List<Tag>> =
            tagsFlow.map { list -> list.filter { it.year == year && it.month == month } }
        override suspend fun getTagsForMonthList(year: Int, month: Int): List<Tag> =
            tagsFlow.value.filter { it.year == year && it.month == month }
        override suspend fun getDailyTagForMonth(year: Int, month: Int): Tag? =
            tagsFlow.value.find { it.name.equals("Daily", ignoreCase = true) && it.year == year && it.month == month }
        override suspend fun getLegacyDailyTag(): Tag? =
            tagsFlow.value.find { it.name.equals("Daily", ignoreCase = true) && (it.year == null || it.month == null) }
        override suspend fun getTagById(id: Int): Tag? = tagsFlow.value.find { it.id == id }
        override suspend fun insertTag(tag: Tag) {
            val current = tagsFlow.value.toMutableList()
            val nextId = if (tag.id == 0) (current.maxOfOrNull { it.id } ?: 0) + 1 else tag.id
            val index = current.indexOfFirst { it.id == nextId }
            if (index != -1) {
                current[index] = tag.copy(id = nextId)
            } else {
                current.add(tag.copy(id = nextId))
            }
            tagsFlow.value = current
        }
        override suspend fun insertTags(tags: List<Tag>) {
            tagsFlow.value = tags
        }
        override suspend fun deleteAllTags() {
            tagsFlow.value = emptyList()
        }
        override suspend fun updateTag(tag: Tag) {
            val current = tagsFlow.value.toMutableList()
            val index = current.indexOfFirst { it.id == tag.id }
            if (index != -1) current[index] = tag
            tagsFlow.value = current
        }
        override suspend fun deleteTag(tag: Tag) {
            val current = tagsFlow.value.toMutableList()
            current.removeAll { it.id == tag.id }
            tagsFlow.value = current
        }
    }

    private class FakeSubcategoryDao : SubcategoryDao {
        val subcategoriesFlow = MutableStateFlow<List<Subcategory>>(emptyList())
        override fun getAllSubcategories(): Flow<List<Subcategory>> = subcategoriesFlow
        override suspend fun getAllSubcategoriesList(): List<Subcategory> = subcategoriesFlow.value
        override fun getSubcategoriesForCategory(categoryId: Int): Flow<List<Subcategory>> =
            subcategoriesFlow.map { list -> list.filter { it.categoryId == categoryId } }
        override suspend fun getSubcategoriesForCategoryList(categoryId: Int): List<Subcategory> =
            subcategoriesFlow.value.filter { it.categoryId == categoryId }
        override suspend fun getSubcategoryCount(): Int = subcategoriesFlow.value.size
        override suspend fun getSubcategoryById(id: Int): Subcategory? = subcategoriesFlow.value.find { it.id == id }
        override suspend fun insertSubcategory(subcategory: Subcategory): Long {
            val current = subcategoriesFlow.value.toMutableList()
            val nextId = if (subcategory.id == 0) (current.maxOfOrNull { it.id } ?: 0) + 1 else subcategory.id
            current.add(subcategory.copy(id = nextId))
            subcategoriesFlow.value = current
            return nextId.toLong()
        }
        override suspend fun insertSubcategories(subcategories: List<Subcategory>) {
            var nextId = (subcategoriesFlow.value.maxOfOrNull { it.id } ?: 0) + 1
            subcategoriesFlow.value = subcategories.map { sub ->
                if (sub.id == 0) sub.copy(id = nextId++) else sub
            }
        }
        override suspend fun deleteAllSubcategories() {
            subcategoriesFlow.value = emptyList()
        }
        override suspend fun updateSubcategory(subcategory: Subcategory) {
            subcategoriesFlow.value = subcategoriesFlow.value.map { if (it.id == subcategory.id) subcategory else it }
        }
        override suspend fun deleteSubcategory(subcategory: Subcategory) {
            subcategoriesFlow.value = subcategoriesFlow.value.filterNot { it.id == subcategory.id }
        }
    }

    @Test
    fun testDailyTagMonthIndependence() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        var decTags = emptyList<Tag>()
        var janTags = emptyList<Tag>()

        val tagsCollector = backgroundScope.launch { viewModel.allTags.collect {} }
        val decCollector = backgroundScope.launch { viewModel.getTagsForMonth(2026, 12).collect { decTags = it } }
        val janCollector = backgroundScope.launch { viewModel.getTagsForMonth(2027, 1).collect { janTags = it } }
        testScheduler.advanceUntilIdle()

        val decDailyTag = decTags.find { it.name.equals("Daily", ignoreCase = true) }
        val janDailyTag = janTags.find { it.name.equals("Daily", ignoreCase = true) }

        assertNotNull(decDailyTag)
        assertNotNull(janDailyTag)
        assertEquals(2026, decDailyTag?.year)
        assertEquals(12, decDailyTag?.month)
        assertEquals(2027, janDailyTag?.year)
        assertEquals(1, janDailyTag?.month)

        viewModel.updateTagBudget(decDailyTag!!, 5000.0)
        testScheduler.advanceUntilIdle()

        val decTagWithBudget = viewModel.allTags.value.find { it.id == decDailyTag.id }!!
        viewModel.updateTagInclusion(decTagWithBudget, false)
        testScheduler.advanceUntilIdle()

        val updatedDecTag = viewModel.allTags.value.find { it.id == decDailyTag.id }
        val updatedJanTag = viewModel.allTags.value.find { it.id == janDailyTag!!.id }

        assertEquals(5000.0, updatedDecTag?.budget ?: 0.0, 0.001)
        assertEquals(false, updatedDecTag?.isIncludedInMonthlyTotal)

        assertEquals(0.0, updatedJanTag?.budget ?: 0.0, 0.001)
        assertEquals(true, updatedJanTag?.isIncludedInMonthlyTotal)

        decCollector.cancel()
        janCollector.cancel()
        tagsCollector.cancel()
    }

    @Test
    fun testDailySpendByDateWithSpecificTagFilter() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val date1 = LocalDate.of(2026, 3, 25)
        val date2 = LocalDate.of(2026, 3, 26)

        val collector = backgroundScope.launch {
            viewModel.dailySpendByDate.collect {}
        }
        testScheduler.advanceUntilIdle()

        tagDao.insertTags(
            listOf(
                Tag(id = 1, name = "Daily", year = 2026, month = 3, isIncludedInMonthlyTotal = true),
                Tag(id = 2, name = "Trip", year = 2026, month = 3, isIncludedInMonthlyTotal = false),
                Tag(id = 3, name = "Hometown", year = 2026, month = 3, isIncludedInMonthlyTotal = true)
            )
        )

        expenseDao.insertExpenses(
            listOf(
                Expense(id = 1, title = "Lunch", amount = 100.0, date = date1.toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 2, title = "Taxi", amount = 500.0, date = date1.toEpochMillis(), categoryId = 1, tag = "Trip"),
                Expense(id = 3, title = "Coffee", amount = 50.0, date = date2.toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 4, title = "Gift", amount = 200.0, date = date2.toEpochMillis(), categoryId = 1, tag = "Hometown")
            )
        )
        testScheduler.advanceUntilIdle()

        viewModel.setSelectedTagFilter("Daily")
        testScheduler.advanceUntilIdle()
        val dailySpend = viewModel.dailySpendByDate.value
        assertEquals(100.0, dailySpend[date1] ?: 0.0, 0.001)
        assertEquals(50.0, dailySpend[date2] ?: 0.0, 0.001)

        viewModel.setSelectedTagFilter("Trip")
        val tripSpend = viewModel.dailySpendByDate.value
        assertEquals(500.0, tripSpend[date1] ?: 0.0, 0.001)
        assertEquals(0.0, tripSpend[date2] ?: 0.0, 0.001)

        viewModel.setSelectedTagFilter("Hometown")
        val hometownSpend = viewModel.dailySpendByDate.value
        assertEquals(0.0, hometownSpend[date1] ?: 0.0, 0.001)
        assertEquals(200.0, hometownSpend[date2] ?: 0.0, 0.001)

        collector.cancel()
    }

    @Test
    fun testDailySpendByDateWithMonthlyTagFilter() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val date1 = LocalDate.of(2026, 3, 25)

        val collector = backgroundScope.launch {
            viewModel.dailySpendByDate.collect {}
        }
        testScheduler.advanceUntilIdle()

        tagDao.insertTags(
            listOf(
                Tag(id = 1, name = "Daily", year = 2026, month = 3, isIncludedInMonthlyTotal = true),
                Tag(id = 2, name = "Trip", year = 2026, month = 3, isIncludedInMonthlyTotal = false),
                Tag(id = 3, name = "Hometown", year = 2026, month = 3, isIncludedInMonthlyTotal = true)
            )
        )

        expenseDao.insertExpenses(
            listOf(
                Expense(id = 1, title = "Lunch", amount = 100.0, date = date1.toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 2, title = "Flight", amount = 5000.0, date = date1.toEpochMillis(), categoryId = 1, tag = "Trip"),
                Expense(id = 3, title = "Dinner", amount = 300.0, date = date1.toEpochMillis(), categoryId = 1, tag = "Hometown")
            )
        )
        testScheduler.advanceUntilIdle()

        viewModel.setSelectedTagFilter("Monthly")
        testScheduler.advanceUntilIdle()
        val monthlyTotalSpend = viewModel.dailySpendByDate.value
        assertEquals(400.0, monthlyTotalSpend[date1] ?: 0.0, 0.001)

        collector.cancel()
    }

    @Test
    fun testTagCreationWithMonthAndYear() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val collector = backgroundScope.launch {
            viewModel.allTags.collect {}
        }
        testScheduler.advanceUntilIdle()

        viewModel.insertTag(Tag(name = "Vacation", year = 2026, month = 4, isIncludedInMonthlyTotal = true))
        testScheduler.advanceUntilIdle()

        val tags = viewModel.allTags.value
        val createdTag = tags.find { it.name == "Vacation" }
        assertEquals(2026, createdTag?.year)
        assertEquals(4, createdTag?.month)
        assertEquals(true, createdTag?.isIncludedInMonthlyTotal)

        collector.cancel()
    }

    @Test
    fun testRenameTagUpdatesTagAndExpenses() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val date = LocalDate.of(2026, 3, 15)

        val tagsCollector = backgroundScope.launch { viewModel.allTags.collect {} }
        val expensesCollector = backgroundScope.launch { viewModel.allExpenses.collect {} }
        testScheduler.advanceUntilIdle()

        val tag = Tag(id = 10, name = "Trip", year = 2026, month = 3)
        tagDao.insertTag(tag)
        expenseDao.insertExpense(
            Expense(id = 100, title = "Flight", amount = 1200.0, date = date.toEpochMillis(), categoryId = 1, tag = "Trip")
        )
        testScheduler.advanceUntilIdle()

        viewModel.renameTag(tag, "Vacation")
        testScheduler.advanceUntilIdle()

        val updatedTags = viewModel.allTags.value
        assertEquals("Vacation", updatedTags.find { it.id == 10 }?.name)

        val updatedExpenses = viewModel.allExpenses.value
        assertEquals("Vacation", updatedExpenses.find { it.id == 100 }?.tag)

        tagsCollector.cancel()
        expensesCollector.cancel()
    }

    @Test
    fun testRemainingBudgetWithPerTagBudgets() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val date1 = LocalDate.of(2026, 3, 15)
        viewModel.setSelectedDate(date1)

        val tagsCollector = backgroundScope.launch { viewModel.allTags.collect {} }
        val expensesCollector = backgroundScope.launch { viewModel.allExpenses.collect {} }
        val remainingCollector = backgroundScope.launch { viewModel.remainingBudget.collect {} }
        testScheduler.advanceUntilIdle()

        tagDao.insertTags(
            listOf(
                Tag(id = 1, name = "Daily", year = 2026, month = 3, isIncludedInMonthlyTotal = true, budget = 10000.0),
                Tag(id = 2, name = "Trip", year = 2026, month = 3, isIncludedInMonthlyTotal = false, budget = 5000.0),
                Tag(id = 3, name = "Hometown", year = 2026, month = 3, isIncludedInMonthlyTotal = true, budget = 3000.0)
            )
        )

        expenseDao.insertExpenses(
            listOf(
                Expense(id = 1, title = "Groceries", amount = 2000.0, date = date1.toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 2, title = "Hotel", amount = 1000.0, date = date1.toEpochMillis(), categoryId = 1, tag = "Trip"),
                Expense(id = 3, title = "Train", amount = 500.0, date = date1.toEpochMillis(), categoryId = 1, tag = "Hometown")
            )
        )
        testScheduler.advanceUntilIdle()

        viewModel.setSelectedTagFilter("Daily")
        testScheduler.advanceUntilIdle()
        assertEquals(8000.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedTagFilter("Trip")
        testScheduler.advanceUntilIdle()
        assertEquals(4000.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedTagFilter("Hometown")
        testScheduler.advanceUntilIdle()
        assertEquals(2500.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedTagFilter("Monthly")
        testScheduler.advanceUntilIdle()
        assertEquals(10500.0, viewModel.remainingBudget.value, 0.001)

        tagsCollector.cancel()
        expensesCollector.cancel()
        remainingCollector.cancel()
    }

    @Test
    fun testUpdateTagBudget() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val tagsCollector = backgroundScope.launch { viewModel.allTags.collect {} }
        testScheduler.advanceUntilIdle()

        val tag = Tag(id = 1, name = "Daily", year = 2026, month = 3, isIncludedInMonthlyTotal = true, budget = 5000.0)
        tagDao.insertTag(tag)
        testScheduler.advanceUntilIdle()

        viewModel.updateTagBudget(tag, 12000.0)
        testScheduler.advanceUntilIdle()

        val updatedTag = viewModel.allTags.value.find { it.id == 1 }
        assertEquals(12000.0, updatedTag?.budget ?: 0.0, 0.001)

        tagsCollector.cancel()
    }

    @Test
    fun testRenameTagOnlyAffectsMatchingMonth() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val marchDate = LocalDate.of(2026, 3, 15)
        val aprilDate = LocalDate.of(2026, 4, 15)

        val tagsCollector = backgroundScope.launch { viewModel.allTags.collect {} }
        val expensesCollector = backgroundScope.launch { viewModel.allExpenses.collect {} }
        testScheduler.advanceUntilIdle()

        val marchTripTag = Tag(id = 10, name = "Trip", year = 2026, month = 3)
        tagDao.insertTag(marchTripTag)
        expenseDao.insertExpenses(
            listOf(
                Expense(id = 100, title = "March Flight", amount = 1200.0, date = marchDate.toEpochMillis(), categoryId = 1, tag = "Trip"),
                Expense(id = 101, title = "April Flight", amount = 1500.0, date = aprilDate.toEpochMillis(), categoryId = 1, tag = "Trip")
            )
        )
        testScheduler.advanceUntilIdle()

        viewModel.renameTag(marchTripTag, "Vacation")
        testScheduler.advanceUntilIdle()

        val updatedExpenses = viewModel.allExpenses.value
        assertEquals("Vacation", updatedExpenses.find { it.id == 100 }?.tag)
        assertEquals("Trip", updatedExpenses.find { it.id == 101 }?.tag)

        tagsCollector.cancel()
        expensesCollector.cancel()
    }

    @Test
    fun testEnsureDailyTagForMonthIsIdempotent() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)

        val first = repository.ensureDailyTagForMonth(2026, 5)
        val second = repository.ensureDailyTagForMonth(2026, 5)
        val dailyTagsForMay = tagDao.getTagsForMonthList(2026, 5).filter { it.name.equals("Daily", ignoreCase = true) }

        assertEquals(1, dailyTagsForMay.size)
        assertEquals(first.id, second.id)
    }

    @Test
    fun testSelectedDateExpensesUsesDateRangeAndTagFilter() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val day1 = LocalDate.of(2026, 6, 10)
        val day2 = LocalDate.of(2026, 6, 11)
        viewModel.setSelectedDate(day1)

        val expCollector = backgroundScope.launch { viewModel.selectedDateExpenses.collect {} }
        val activeTagsCollector = backgroundScope.launch { viewModel.activeMonthTags.collect {} }
        testScheduler.advanceUntilIdle()

        tagDao.insertTags(
            listOf(
                Tag(id = 1, name = "Daily", year = 2026, month = 6, isIncludedInMonthlyTotal = true),
                Tag(id = 2, name = "Trip", year = 2026, month = 6, isIncludedInMonthlyTotal = false)
            )
        )
        expenseDao.insertExpenses(
            listOf(
                Expense(id = 1, title = "Coffee", amount = 50.0, date = day1.toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 2, title = "Cab", amount = 200.0, date = day1.toEpochMillis(), categoryId = 1, tag = "Trip"),
                Expense(id = 3, title = "Lunch", amount = 120.0, date = day2.toEpochMillis(), categoryId = 1, tag = "Daily")
            )
        )
        testScheduler.advanceUntilIdle()

        assertEquals(listOf("Daily", "Trip"), viewModel.activeMonthTags.value)
        assertEquals(1, viewModel.selectedDateExpenses.value.size)
        assertEquals("Coffee", viewModel.selectedDateExpenses.value.first().title)

        viewModel.setSelectedTagFilter("Monthly")
        testScheduler.advanceUntilIdle()
        assertEquals(1, viewModel.selectedDateExpenses.value.size)

        viewModel.setSelectedTagFilter("Trip")
        testScheduler.advanceUntilIdle()
        assertEquals("Cab", viewModel.selectedDateExpenses.value.single().title)

        expCollector.cancel()
        activeTagsCollector.cancel()
    }

    @Test
    fun testMonthlyRemainingBudgetCountsUntaggedExpensesConsistently() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val date = LocalDate.of(2026, 7, 15)
        viewModel.setSelectedDate(date)

        val remainingCollector = backgroundScope.launch { viewModel.remainingBudget.collect {} }
        val spendCollector = backgroundScope.launch { viewModel.dailySpendByDate.collect {} }
        testScheduler.advanceUntilIdle()

        tagDao.insertTags(
            listOf(
                Tag(id = 1, name = "Daily", year = 2026, month = 7, isIncludedInMonthlyTotal = true, budget = 5000.0),
                Tag(id = 2, name = "Trip", year = 2026, month = 7, isIncludedInMonthlyTotal = false, budget = 2000.0)
            )
        )
        expenseDao.insertExpenses(
            listOf(
                Expense(id = 1, title = "Lunch", amount = 200.0, date = date.toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 2, title = "Flight", amount = 1000.0, date = date.toEpochMillis(), categoryId = 1, tag = "Trip"),
                Expense(id = 3, title = "Legacy", amount = 300.0, date = date.toEpochMillis(), categoryId = 1, tag = "CustomOld")
            )
        )
        testScheduler.advanceUntilIdle()

        viewModel.setSelectedTagFilter("Monthly")
        testScheduler.advanceUntilIdle()

        assertEquals(500.0, viewModel.dailySpendByDate.value[date] ?: 0.0, 0.001)
        assertEquals(4500.0, viewModel.remainingBudget.value, 0.001)

        remainingCollector.cancel()
        spendCollector.cancel()
    }

    @Test
    fun testSwitchingMonthResetsMissingCustomTagFilterToDaily() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val marchDate = LocalDate.of(2026, 3, 10)
        val aprilDate = LocalDate.of(2026, 4, 10)
        viewModel.setSelectedDate(marchDate)

        val tagsCollector = backgroundScope.launch { viewModel.allTags.collect {} }
        testScheduler.advanceUntilIdle()

        tagDao.insertTag(Tag(id = 1, name = "Trip", year = 2026, month = 3))
        testScheduler.advanceUntilIdle()

        viewModel.setSelectedTagFilter("Trip")
        assertEquals("Trip", viewModel.selectedTagFilter.value)

        viewModel.setSelectedDate(aprilDate)
        testScheduler.advanceUntilIdle()
        assertEquals("Daily", viewModel.selectedTagFilter.value)

        tagsCollector.cancel()
    }

    @Test
    fun testUpdateSyntheticDailyTagWithIdZeroPersists() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val syntheticDaily = Tag(id = 0, name = "Daily", year = 2026, month = 8, isIncludedInMonthlyTotal = true)
        viewModel.updateTagBudget(syntheticDaily, 7500.0)
        testScheduler.advanceUntilIdle()

        val saved = tagDao.getDailyTagForMonth(2026, 8)
        assertNotNull(saved)
        assertEquals(7500.0, saved?.budget ?: 0.0, 0.001)
    }

    @Test
    fun testDeleteTagReassignsExpensesToDailyAndResetsFilter() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val date = LocalDate.of(2026, 9, 5)
        val tripTag = Tag(id = 5, name = "Trip", year = 2026, month = 9)
        tagDao.insertTag(tripTag)
        expenseDao.insertExpense(
            Expense(id = 50, title = "Train", amount = 450.0, date = date.toEpochMillis(), categoryId = 1, tag = "Trip")
        )

        viewModel.setSelectedTagFilter("Trip")
        viewModel.deleteTag(tripTag)
        testScheduler.advanceUntilIdle()

        assertEquals("Daily", viewModel.selectedTagFilter.value)
        assertEquals("Daily", expenseDao.getExpenseById(50)?.tag)
    }

    @Test
    fun testInsertTagRejectsDuplicatesReservedNamesAndNegativeBudgets() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val date = LocalDate.of(2026, 10, 1)
        viewModel.setSelectedDate(date)
        testScheduler.advanceUntilIdle()

        viewModel.insertTag(Tag(name = "Monthly", year = 2026, month = 10, budget = 500.0))
        viewModel.insertTag(Tag(name = "All Tags", year = 2026, month = 10, budget = 500.0))
        viewModel.insertTag(Tag(name = "   ", year = 2026, month = 10, budget = 500.0))
        viewModel.insertTag(Tag(name = "Trip", year = 2026, month = 10, budget = -100.0))
        viewModel.insertTag(Tag(name = "trip", year = 2026, month = 10, budget = 999.0))
        viewModel.insertTag(Tag(name = "Daily", year = 2026, month = 10, budget = 1500.0))
        testScheduler.advanceUntilIdle()

        val octTags = tagDao.getTagsForMonthList(2026, 10)
        assertEquals(2, octTags.size)
        val daily = octTags.single { it.name == "Daily" }
        val trip = octTags.single { it.name == "Trip" }
        assertEquals(1500.0, daily.budget, 0.001)
        assertEquals(0.0, trip.budget, 0.001)
    }

    @Test
    fun testRenameTagRejectsDailyReservedOrDuplicateTargets() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val dailyTag = Tag(id = 1, name = "Daily", year = 2026, month = 11)
        val tripTag = Tag(id = 2, name = "Trip", year = 2026, month = 11)
        val workTag = Tag(id = 3, name = "Work", year = 2026, month = 11)
        tagDao.insertTags(listOf(dailyTag, tripTag, workTag))

        viewModel.setSelectedTagFilter("Trip")

        viewModel.renameTag(dailyTag, "Custom")
        viewModel.renameTag(tripTag, "Monthly")
        viewModel.renameTag(tripTag, "Daily")
        viewModel.renameTag(tripTag, "work")
        testScheduler.advanceUntilIdle()

        assertEquals("Daily", tagDao.getTagById(1)?.name)
        assertEquals("Trip", tagDao.getTagById(2)?.name)
        assertEquals("Trip", viewModel.selectedTagFilter.value)
    }

    @Test
    fun testUpdateCategoryPersistsChanges() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val collector = backgroundScope.launch { viewModel.allCategories.collect {} }
        testScheduler.advanceUntilIdle()

        val initial = viewModel.allCategories.value.first()
        viewModel.updateCategory(initial.copy(name = "Groceries", iconName = "shopping"))
        testScheduler.advanceUntilIdle()

        val updated = categoryDao.getCategoryById(initial.id)
        assertEquals("Groceries", updated?.name)
        assertEquals("shopping", updated?.iconName)

        collector.cancel()
    }

    @Test
    fun testRemainingBudgetActsAsDailyCheckpointUpToSelectedDate() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val day1 = LocalDate.of(2026, 12, 1)
        val day2 = LocalDate.of(2026, 12, 2)
        val day3 = LocalDate.of(2026, 12, 3)
        val day5 = LocalDate.of(2026, 12, 5)
        val nextMonthDay1 = LocalDate.of(2027, 1, 1)

        val remainingCollector = backgroundScope.launch { viewModel.remainingBudget.collect {} }
        testScheduler.advanceUntilIdle()

        tagDao.insertTags(
            listOf(
                Tag(id = 1, name = "Daily", year = 2026, month = 12, isIncludedInMonthlyTotal = true, budget = 10000.0),
                Tag(id = 2, name = "Hometown", year = 2026, month = 12, isIncludedInMonthlyTotal = true, budget = 2000.0),
                Tag(id = 3, name = "Trip", year = 2026, month = 12, isIncludedInMonthlyTotal = false, budget = 5000.0),
                Tag(id = 4, name = "Daily", year = 2027, month = 1, isIncludedInMonthlyTotal = true, budget = 8000.0),
            )
        )
        expenseDao.insertExpenses(
            listOf(
                Expense(id = 1, title = "D1 Lunch", amount = 500.0, date = day1.toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 2, title = "D2 Coffee", amount = 300.0, date = day2.toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 3, title = "D2 Gift", amount = 400.0, date = day2.toEpochMillis(), categoryId = 1, tag = "Hometown"),
                Expense(id = 4, title = "D2 Flight", amount = 1500.0, date = day2.toEpochMillis(), categoryId = 1, tag = "Trip"),
                Expense(id = 5, title = "D5 Groceries", amount = 1200.0, date = day5.toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 6, title = "Jan Dinner", amount = 250.0, date = nextMonthDay1.toEpochMillis(), categoryId = 1, tag = "Daily"),
            )
        )
        testScheduler.advanceUntilIdle()

        viewModel.setSelectedTagFilter("Daily")

        viewModel.setSelectedDate(day1)
        testScheduler.advanceUntilIdle()
        assertEquals(9500.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedDate(day2)
        testScheduler.advanceUntilIdle()
        assertEquals(9200.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedDate(day3)
        testScheduler.advanceUntilIdle()
        assertEquals(9200.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedDate(day5)
        testScheduler.advanceUntilIdle()
        assertEquals(8000.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedTagFilter("Monthly")
        viewModel.setSelectedDate(day1)
        testScheduler.advanceUntilIdle()
        assertEquals(11500.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedDate(day2)
        testScheduler.advanceUntilIdle()
        assertEquals(10800.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedDate(day5)
        testScheduler.advanceUntilIdle()
        assertEquals(9600.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedTagFilter("Daily")
        viewModel.setSelectedDate(nextMonthDay1)
        testScheduler.advanceUntilIdle()
        assertEquals(7750.0, viewModel.remainingBudget.value, 0.001)

        remainingCollector.cancel()
    }

    @Test
    fun testNewMonthDoesNotCarryForwardPreviousMonthBudgetUntilManuallyAdded() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val decDay = LocalDate.of(2026, 12, 10)
        val febDay1 = LocalDate.of(2027, 2, 1)
        val febDay2 = LocalDate.of(2027, 2, 2)

        val tagsCollector = backgroundScope.launch { viewModel.allTags.collect {} }
        val remainingCollector = backgroundScope.launch { viewModel.remainingBudget.collect {} }
        testScheduler.advanceUntilIdle()

        tagDao.insertTag(
            Tag(id = 1, name = "Daily", year = 2026, month = 12, isIncludedInMonthlyTotal = true, budget = 10000.0)
        )
        expenseDao.insertExpense(
            Expense(id = 1, title = "Dec Lunch", amount = 500.0, date = decDay.toEpochMillis(), categoryId = 1, tag = "Daily")
        )
        viewModel.setSelectedDate(decDay)
        testScheduler.advanceUntilIdle()
        assertEquals(9500.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedDate(febDay1)
        testScheduler.advanceUntilIdle()
        assertEquals(0.0, viewModel.remainingBudget.value, 0.001)

        expenseDao.insertExpenses(
            expenseDao.expensesFlow.value + listOf(
                Expense(id = 2, title = "Feb1", amount = 400.0, date = febDay1.toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 3, title = "Feb2", amount = 250.0, date = febDay2.toEpochMillis(), categoryId = 1, tag = "Daily"),
            )
        )
        testScheduler.advanceUntilIdle()
        assertEquals(0.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedTagFilter("Monthly")
        testScheduler.advanceUntilIdle()
        assertEquals(0.0, viewModel.remainingBudget.value, 0.001)

        viewModel.setSelectedTagFilter("Daily")
        val febDaily = tagDao.getDailyTagForMonth(2027, 2)!!
        viewModel.updateTagBudget(febDaily, 500.0)
        testScheduler.advanceUntilIdle()

        assertEquals(100.0, viewModel.remainingBudget.value, 0.001)
        viewModel.setSelectedDate(febDay2)
        testScheduler.advanceUntilIdle()
        assertEquals(-150.0, viewModel.remainingBudget.value, 0.001)

        remainingCollector.cancel()
        tagsCollector.cancel()
    }

    @Test
    fun testFormatCurrencyPlacesMinusBeforeSymbol() {
        assertEquals("₹0.00", formatCurrency(0.0, "₹"))
        assertEquals("₹250.50", formatCurrency(250.5, "₹"))
        assertEquals("-₹250.00", formatCurrency(-250.0, "₹"))
        assertEquals("-$12.34", formatCurrency(-12.34, "$"))
    }

    @Test
    fun testAnalyticsSummaryPeriodModesAndCombinedFilters() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val currentYm = YearMonth.now()
        val prevYm = currentYm.minusMonths(1)
        val olderYm = currentYm.minusMonths(4)

        val curDate = currentYm.atDay(3)
        val prevDate = prevYm.atDay(10)
        val olderDate = olderYm.atDay(15)

        val summaryCollector = backgroundScope.launch { viewModel.analyticsSummary.collect {} }
        val filterCollector = backgroundScope.launch { viewModel.analyticsFilter.collect {} }
        testScheduler.advanceUntilIdle()

        categoryDao.insertCategories(
            listOf(
                Category(id = 1, name = "Grocery", color = 0, iconName = "shopping"),
                Category(id = 2, name = "Travel", color = 0, iconName = "bus"),
            )
        )
        tagDao.insertTags(
            listOf(
                Tag(id = 1, name = "Daily", year = currentYm.year, month = currentYm.monthValue, isIncludedInMonthlyTotal = true, budget = 5000.0),
                Tag(id = 2, name = "Trip", year = currentYm.year, month = currentYm.monthValue, isIncludedInMonthlyTotal = false, budget = 2000.0),
                Tag(id = 3, name = "Daily", year = prevYm.year, month = prevYm.monthValue, isIncludedInMonthlyTotal = true, budget = 4000.0),
            )
        )
        expenseDao.insertExpenses(
            listOf(
                Expense(id = 1, title = "Fresh Mart", amount = 350.0, date = curDate.toEpochMillis(), categoryId = 1, notes = "weekly grocery", tag = "Daily"),
                Expense(id = 2, title = "Bus Pass", amount = 150.0, date = curDate.toEpochMillis(), categoryId = 2, notes = "", tag = "Trip"),
                Expense(id = 3, title = "Organic Store", amount = 200.0, date = prevDate.toEpochMillis(), categoryId = 1, notes = "", tag = "Daily"),
                Expense(id = 4, title = "Old Hotel", amount = 900.0, date = olderDate.toEpochMillis(), categoryId = 2, notes = "vacation", tag = "Trip"),
            )
        )
        testScheduler.advanceUntilIdle()

        assertEquals(AnalyticsPeriodMode.CURRENT_MONTH, viewModel.analyticsFilter.value.periodMode)
        assertEquals("Daily", viewModel.analyticsFilter.value.selectedTag)
        assertEquals(350.0, viewModel.analyticsSummary.value.totalSpend, 0.001)
        assertEquals(1, viewModel.analyticsSummary.value.expenseCount)
        assertEquals(5000.0, viewModel.analyticsSummary.value.activeBudget ?: 0.0, 0.001)

        viewModel.setAnalyticsTagFilter(null)
        testScheduler.advanceUntilIdle()
        assertNull(viewModel.analyticsFilter.value.selectedTag)
        assertEquals(500.0, viewModel.analyticsSummary.value.totalSpend, 0.001)
        assertEquals(2, viewModel.analyticsSummary.value.expenseCount)

        viewModel.setAnalyticsTagFilter(ANALYTICS_MONTHLY_INCLUDED_TAG)
        testScheduler.advanceUntilIdle()
        assertEquals(ANALYTICS_MONTHLY_INCLUDED_TAG, viewModel.analyticsFilter.value.selectedTag)
        assertEquals(350.0, viewModel.analyticsSummary.value.totalSpend, 0.001)

        viewModel.setAnalyticsTagFilter(null)
        viewModel.setAnalyticsCustomMonths(setOf(currentYm, prevYm))
        testScheduler.advanceUntilIdle()
        assertEquals(AnalyticsPeriodMode.CUSTOM_MONTHS, viewModel.analyticsFilter.value.periodMode)
        assertEquals(700.0, viewModel.analyticsSummary.value.totalSpend, 0.001)
        assertEquals(2, viewModel.analyticsSummary.value.monthBreakdowns.size)

        viewModel.setAnalyticsCategoryFilter(1)
        testScheduler.advanceUntilIdle()
        assertEquals(550.0, viewModel.analyticsSummary.value.totalSpend, 0.001)

        viewModel.selectAllTimeAnalytics()
        viewModel.clearAnalyticsFilters()
        testScheduler.advanceUntilIdle()
        assertEquals(AnalyticsPeriodMode.ALL_TIME, viewModel.analyticsFilter.value.periodMode)
        assertEquals("Daily", viewModel.analyticsFilter.value.selectedTag)
        assertEquals(550.0, viewModel.analyticsSummary.value.totalSpend, 0.001)
        assertEquals(2, viewModel.analyticsSummary.value.expenseCount)

        viewModel.setAnalyticsTagFilter(ANALYTICS_MONTHLY_INCLUDED_TAG)
        testScheduler.advanceUntilIdle()
        assertEquals(1450.0, viewModel.analyticsSummary.value.totalSpend, 0.001)
        assertEquals(3, viewModel.analyticsSummary.value.expenseCount)

        viewModel.setAnalyticsTagFilter(null)
        testScheduler.advanceUntilIdle()
        assertEquals(1600.0, viewModel.analyticsSummary.value.totalSpend, 0.001)
        assertEquals(4, viewModel.analyticsSummary.value.expenseCount)

        viewModel.setAnalyticsCustomMonths(setOf(currentYm))
        testScheduler.advanceUntilIdle()
        assertEquals(AnalyticsPeriodMode.CURRENT_MONTH, viewModel.analyticsFilter.value.periodMode)

        viewModel.selectAllTimeAnalytics()
        viewModel.setAnalyticsCustomMonths(emptySet())
        testScheduler.advanceUntilIdle()
        assertEquals(AnalyticsPeriodMode.CURRENT_MONTH, viewModel.analyticsFilter.value.periodMode)

        summaryCollector.cancel()
        filterCollector.cancel()
    }

    @Test
    fun testDefaultCategoriesEmptySubcategoriesCrudAndAnalyticsFilter() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val subcategoryDao = FakeSubcategoryDao()
        val repository = ExpenseRepository(
            expenseDao = expenseDao,
            categoryDao = categoryDao,
            budgetDao = budgetDao,
            tagDao = tagDao,
            subcategoryDao = subcategoryDao,
        )
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val catCollector = backgroundScope.launch { viewModel.allCategories.collect {} }
        val subCollector = backgroundScope.launch { viewModel.subcategoriesByCategoryId.collect {} }
        val summaryCollector = backgroundScope.launch { viewModel.analyticsSummary.collect {} }
        testScheduler.advanceUntilIdle()

        val expectedCategories = listOf(
            "Food",
            "Grocery",
            "Snack",
            "Beverage",
            "Transport",
            "Tech & Electronics",
            "Subscription",
            "Recharge",
            "Bills",
            "Tea/Coffee",
            "Miscellaneous",
            "Shopping",
            "Health",
        )
        assertEquals(expectedCategories, viewModel.allCategories.value.map { it.name })
        assertEquals(true, viewModel.allSubcategories.value.isEmpty())

        val grocery = viewModel.allCategories.value.first { it.name == "Grocery" }
        val health = viewModel.allCategories.value.first { it.name == "Health" }

        viewModel.insertSubcategory(grocery.id, "Dairy")
        viewModel.insertSubcategory(grocery.id, "dairy")
        viewModel.insertSubcategory(grocery.id, "Vegetables")
        viewModel.insertSubcategory(health.id, "Medicine")
        testScheduler.advanceUntilIdle()

        val grocerySubs = viewModel.subcategoriesByCategoryId.value[grocery.id].orEmpty()
        val healthSubs = viewModel.subcategoriesByCategoryId.value[health.id].orEmpty()
        assertEquals(2, grocerySubs.size)
        assertEquals(1, healthSubs.size)

        val vegetables = grocerySubs.first { it.name == "Vegetables" }
        viewModel.updateSubcategory(vegetables.copy(name = "Fresh Produce"))
        testScheduler.advanceUntilIdle()
        assertEquals(true, viewModel.subcategoriesByCategoryId.value[grocery.id].orEmpty().any { it.name == "Fresh Produce" })

        val dairy = grocerySubs.first { it.name == "Dairy" }
        val medicine = healthSubs.first { it.name == "Medicine" }
        val todayMillis = LocalDate.now().toEpochMillis()
        expenseDao.insertExpenses(
            listOf(
                Expense(id = 1, title = "Milk & Curd", amount = 45.0, date = todayMillis, categoryId = grocery.id, subcategoryId = dairy.id, tag = "Daily"),
                Expense(id = 2, title = "Pharmacy", amount = 60.0, date = todayMillis, categoryId = health.id, subcategoryId = medicine.id, tag = "Daily"),
            )
        )
        testScheduler.advanceUntilIdle()

        assertEquals(105.0, viewModel.analyticsSummary.value.totalSpend, 0.001)
        viewModel.setAnalyticsSubcategoryFilter(dairy.id)
        testScheduler.advanceUntilIdle()
        assertEquals(45.0, viewModel.analyticsSummary.value.totalSpend, 0.001)
        assertEquals(1, viewModel.analyticsSummary.value.expenseCount)

        val freshProduce = viewModel.subcategoriesByCategoryId.value[grocery.id].orEmpty().first { it.name == "Fresh Produce" }
        viewModel.deleteSubcategory(freshProduce)
        testScheduler.advanceUntilIdle()
        assertEquals(false, viewModel.subcategoriesByCategoryId.value[grocery.id].orEmpty().any { it.name == "Fresh Produce" })

        viewModel.setAnalyticsTagFilter("daily")
        testScheduler.advanceUntilIdle()
        assertEquals("Daily", viewModel.analyticsFilter.value.selectedTag)
        viewModel.setAnalyticsTagFilter("Trip")
        testScheduler.advanceUntilIdle()
        assertEquals("Trip", viewModel.analyticsFilter.value.selectedTag)
        viewModel.setAnalyticsTagFilter("trip")
        testScheduler.advanceUntilIdle()
        assertEquals("Daily", viewModel.analyticsFilter.value.selectedTag)

        catCollector.cancel()
        subCollector.cancel()
        summaryCollector.cancel()
    }

    @Test
    fun testDeletingCategorySubcategoryOrTagAndRestoringBackupCleansStaleFilters() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val subcategoryDao = FakeSubcategoryDao()
        val repository = ExpenseRepository(
            expenseDao = expenseDao,
            categoryDao = categoryDao,
            budgetDao = budgetDao,
            tagDao = tagDao,
            subcategoryDao = subcategoryDao,
        )
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val catCollector = backgroundScope.launch { viewModel.allCategories.collect {} }
        val subCollector = backgroundScope.launch { viewModel.allSubcategories.collect {} }
        val tagsCollector = backgroundScope.launch { viewModel.allTags.collect {} }
        val filterCollector = backgroundScope.launch { viewModel.analyticsFilter.collect {} }
        testScheduler.advanceUntilIdle()

        val food = viewModel.allCategories.value.first { it.name == "Food" }
        val grocery = viewModel.allCategories.value.first { it.name == "Grocery" }
        viewModel.insertSubcategory(food.id, "Snacks")
        viewModel.insertSubcategory(grocery.id, "Milk")
        val now = LocalDate.now()
        val tripTag = Tag(id = 10, name = "Trip", year = now.year, month = now.monthValue, isIncludedInMonthlyTotal = false)
        tagDao.insertTag(tripTag)
        testScheduler.advanceUntilIdle()

        val snacks = viewModel.allSubcategories.value.first { it.name == "Snacks" }
        val milk = viewModel.allSubcategories.value.first { it.name == "Milk" }

        viewModel.setAnalyticsCategoryFilter(food.id)
        viewModel.setAnalyticsSubcategoryFilter(snacks.id)
        viewModel.deleteSubcategory(snacks)
        testScheduler.advanceUntilIdle()
        assertEquals(food.id, viewModel.analyticsFilter.value.selectedCategoryId)
        assertNull(viewModel.analyticsFilter.value.selectedSubcategoryId)

        viewModel.setAnalyticsSubcategoryFilter(milk.id)
        viewModel.deleteCategory(food)
        testScheduler.advanceUntilIdle()
        assertNull(viewModel.analyticsFilter.value.selectedCategoryId)
        assertNull(viewModel.analyticsFilter.value.selectedSubcategoryId)

        viewModel.setSelectedTagFilter("Trip")
        viewModel.setAnalyticsTagFilter("Trip")
        viewModel.renameTag(tripTag, "Holiday")
        testScheduler.advanceUntilIdle()
        assertEquals("Holiday", viewModel.selectedTagFilter.value)
        assertEquals("Holiday", viewModel.analyticsFilter.value.selectedTag)

        val renamedTag = viewModel.allTags.value.first { it.name == "Holiday" }
        viewModel.deleteTag(renamedTag)
        testScheduler.advanceUntilIdle()
        assertEquals("Daily", viewModel.selectedTagFilter.value)
        assertEquals("Daily", viewModel.analyticsFilter.value.selectedTag)

        viewModel.setSelectedTagFilter("CustomTemp")
        viewModel.setAnalyticsCategoryFilter(grocery.id)
        viewModel.setAnalyticsSubcategoryFilter(milk.id)
        viewModel.setAnalyticsTagFilter("CustomTemp")

        val restored = viewModel.restoreBackupFromJson("""{"categories":[],"budgets":[],"expenses":[]}""")
        testScheduler.advanceUntilIdle()
        assertEquals(true, restored)
        assertEquals("Daily", viewModel.selectedTagFilter.value)
        assertEquals("Daily", viewModel.analyticsFilter.value.selectedTag)
        assertNull(viewModel.analyticsFilter.value.selectedCategoryId)
        assertNull(viewModel.analyticsFilter.value.selectedSubcategoryId)

        catCollector.cancel()
        subCollector.cancel()
        tagsCollector.cancel()
        filterCollector.cancel()
    }

    @Test
    fun autoBackupPromptsForFolderOnFreshInstallThenAutoSavesOncePerDay() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val subcategoryDao = FakeSubcategoryDao()
        val writtenFiles = mutableListOf<String>()
        var simulatedDenied = false
        val repository = ExpenseRepository(
            expenseDao = expenseDao,
            categoryDao = categoryDao,
            budgetDao = budgetDao,
            tagDao = tagDao,
            subcategoryDao = subcategoryDao,
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            folderBackupWriter = { _, fileName, _ ->
                if (simulatedDenied) {
                    FolderBackupResult.PermissionDenied
                } else {
                    writtenFiles += fileName
                    FolderBackupResult.Success(fileName)
                }
            }
        )

        var currentDate = LocalDate.of(2026, 12, 4)
        val viewModel = ExpenseViewModel(
            repository = repository,
            computationDispatcher = testDispatcher,
            todayProvider = { currentDate }
        )
        testScheduler.advanceUntilIdle()

        assertEquals(true, viewModel.autoBackupEnabled.value)
        viewModel.checkAutoBackupOnOpen()
        testScheduler.advanceUntilIdle()
        assertEquals(true, viewModel.showBackupFolderPrompt.value)
        assertEquals(emptyList<String>(), writtenFiles)

        viewModel.dismissBackupFolderPrompt()
        assertEquals(false, viewModel.showBackupFolderPrompt.value)

        viewModel.checkAutoBackupOnOpen()
        testScheduler.advanceUntilIdle()
        assertEquals(false, viewModel.showBackupFolderPrompt.value)

        val secondOpenSameDay = ExpenseViewModel(
            repository = repository,
            computationDispatcher = testDispatcher,
            todayProvider = { currentDate }
        )
        secondOpenSameDay.checkAutoBackupOnOpen()
        testScheduler.advanceUntilIdle()
        assertEquals(false, secondOpenSameDay.showBackupFolderPrompt.value)

        currentDate = LocalDate.of(2026, 12, 5)
        secondOpenSameDay.checkAutoBackupOnOpen()
        testScheduler.advanceUntilIdle()
        assertEquals(true, secondOpenSameDay.showBackupFolderPrompt.value)

        secondOpenSameDay.setBackupFolderUri("content://com.android.externalstorage.documents/tree/primary%3ABackups")
        val initialBackup = secondOpenSameDay.backupToSelectedFolder()
        assertEquals(FolderBackupResult.Success("ExpBackup-05-12-26.json"), initialBackup)
        secondOpenSameDay.dismissBackupFolderPrompt()
        assertEquals(listOf("ExpBackup-05-12-26.json"), writtenFiles)
        assertEquals("2026-12-05", secondOpenSameDay.lastBackupDate.value)

        currentDate = LocalDate.of(2026, 12, 6)
        expenseDao.insertExpense(
            Expense(id = 1, title = "Tea", amount = 20.0, date = currentDate.toEpochMillis(), categoryId = 1)
        )
        val day6Open = ExpenseViewModel(
            repository = repository,
            computationDispatcher = testDispatcher,
            todayProvider = { currentDate }
        )
        day6Open.checkAutoBackupOnOpen()
        testScheduler.advanceUntilIdle()
        assertEquals(false, day6Open.showBackupFolderPrompt.value)
        assertEquals(listOf("ExpBackup-05-12-26.json", "ExpBackup-06-12-26.json"), writtenFiles)
        assertEquals("2026-12-06", day6Open.lastBackupDate.value)
        assertEquals("Auto-backup saved: ExpBackup-06-12-26.json", day6Open.autoBackupMessage.value)
        day6Open.consumeAutoBackupMessage()
        assertNull(day6Open.autoBackupMessage.value)

        val day6SecondOpen = ExpenseViewModel(
            repository = repository,
            computationDispatcher = testDispatcher,
            todayProvider = { currentDate }
        )
        day6SecondOpen.checkAutoBackupOnOpen()
        testScheduler.advanceUntilIdle()
        assertEquals(2, writtenFiles.size)

        currentDate = LocalDate.of(2026, 12, 7)
        day6SecondOpen.setAutoBackupEnabled(false)
        day6SecondOpen.checkAutoBackupOnOpen()
        testScheduler.advanceUntilIdle()
        assertEquals(2, writtenFiles.size)
        assertEquals(false, day6SecondOpen.showBackupFolderPrompt.value)

        val manualResult = day6SecondOpen.backupToSelectedFolder()
        assertEquals(FolderBackupResult.Success("ExpBackup-07-12-26.json"), manualResult)
        assertEquals(3, writtenFiles.size)

        currentDate = LocalDate.of(2026, 12, 8)
        day6SecondOpen.setAutoBackupEnabled(true)
        simulatedDenied = true
        val day8Open = ExpenseViewModel(
            repository = repository,
            computationDispatcher = testDispatcher,
            todayProvider = { currentDate }
        )
        day8Open.checkAutoBackupOnOpen()
        testScheduler.advanceUntilIdle()
        assertEquals(true, day8Open.showBackupFolderPrompt.value)
        assertNull(day8Open.backupFolderUri.value)
        assertEquals("Backup folder permission expired", day8Open.autoBackupMessage.value)
    }

    @Test
    fun refreshCurrentDateAndSelectCurrentMonthHonorTodayProviderAcrossRollover() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)

        var currentDate = LocalDate.of(2026, 12, 31)
        val viewModel = ExpenseViewModel(
            repository = repository,
            computationDispatcher = testDispatcher,
            todayProvider = { currentDate }
        )
        val summaryCollector = backgroundScope.launch { viewModel.analyticsSummary.collect {} }
        val filterCollector = backgroundScope.launch { viewModel.analyticsFilter.collect {} }
        testScheduler.advanceUntilIdle()

        expenseDao.insertExpenses(
            listOf(
                Expense(id = 1, title = "Dec Lunch", amount = 100.0, date = LocalDate.of(2026, 12, 31).toEpochMillis(), categoryId = 1, tag = "Daily"),
                Expense(id = 2, title = "Jan Coffee", amount = 60.0, date = LocalDate.of(2027, 1, 1).toEpochMillis(), categoryId = 1, tag = "Daily"),
            )
        )
        testScheduler.advanceUntilIdle()
        assertEquals(100.0, viewModel.analyticsSummary.value.totalSpend, 0.001)

        currentDate = LocalDate.of(2027, 1, 1)
        viewModel.refreshCurrentDate()
        testScheduler.advanceUntilIdle()
        assertEquals(setOf(YearMonth.of(2027, 1)), viewModel.analyticsFilter.value.selectedMonths)
        assertEquals(60.0, viewModel.analyticsSummary.value.totalSpend, 0.001)

        viewModel.selectAllTimeAnalytics()
        testScheduler.advanceUntilIdle()
        assertEquals(160.0, viewModel.analyticsSummary.value.totalSpend, 0.001)

        viewModel.selectCurrentMonthAnalytics()
        testScheduler.advanceUntilIdle()
        assertEquals(setOf(YearMonth.of(2027, 1)), viewModel.analyticsFilter.value.selectedMonths)
        assertEquals(60.0, viewModel.analyticsSummary.value.totalSpend, 0.001)

        summaryCollector.cancel()
        filterCollector.cancel()
    }

    @Test
    fun updateAndDeleteExpensePropagateToTodaySpendDailySpendAndRemainingBudget() = runTest {
        val expenseDao = FakeExpenseDao()
        val categoryDao = FakeCategoryDao()
        val budgetDao = FakeBudgetDao()
        val tagDao = FakeTagDao()
        val repository = ExpenseRepository(expenseDao, categoryDao, budgetDao, tagDao)
        val viewModel = ExpenseViewModel(repository, testDispatcher)

        val date = LocalDate.of(2026, 5, 10)
        viewModel.setSelectedDate(date)

        val spendCollector = backgroundScope.launch { viewModel.dailySpendByDate.collect {} }
        val todaySpendCollector = backgroundScope.launch { viewModel.todaySpend.collect {} }
        val remainingCollector = backgroundScope.launch { viewModel.remainingBudget.collect {} }
        testScheduler.advanceUntilIdle()

        viewModel.insertTag(Tag(name = "Daily", year = 2026, month = 5, isIncludedInMonthlyTotal = true, budget = 1000.0))
        val initial = Expense(id = 42, title = "Dinner", amount = 250.0, date = date.toEpochMillis(), categoryId = 1, tag = "daily")
        viewModel.insertExpense(initial)
        testScheduler.advanceUntilIdle()

        assertEquals(250.0, viewModel.todaySpend.value, 0.001)
        assertEquals(250.0, viewModel.dailySpendByDate.value[date] ?: 0.0, 0.001)
        assertEquals(750.0, viewModel.remainingBudget.value, 0.001)

        val updated = initial.copy(amount = 400.0, tag = "Daily")
        viewModel.updateExpense(updated)
        testScheduler.advanceUntilIdle()
        assertEquals(400.0, viewModel.todaySpend.value, 0.001)
        assertEquals(600.0, viewModel.remainingBudget.value, 0.001)

        viewModel.deleteExpense(updated)
        testScheduler.advanceUntilIdle()
        assertEquals(0.0, viewModel.todaySpend.value, 0.001)
        assertEquals(0.0, viewModel.dailySpendByDate.value[date] ?: 0.0, 0.001)
        assertEquals(1000.0, viewModel.remainingBudget.value, 0.001)

        spendCollector.cancel()
        todaySpendCollector.cancel()
        remainingCollector.cancel()
    }
}
