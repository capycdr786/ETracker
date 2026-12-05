package com.capycdr678.expensetracker

import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Expense
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.data.models.Tag
import com.capycdr678.expensetracker.ui.viewmodel.ANALYTICS_MONTHLY_INCLUDED_TAG
import com.capycdr678.expensetracker.ui.viewmodel.ANALYTICS_UNCATEGORIZED_CATEGORY_ID
import com.capycdr678.expensetracker.ui.viewmodel.ANALYTICS_UNSPECIFIED_SUBCATEGORY_ID
import com.capycdr678.expensetracker.ui.viewmodel.AnalyticsFilterState
import com.capycdr678.expensetracker.ui.viewmodel.AnalyticsPeriodMode
import com.capycdr678.expensetracker.ui.viewmodel.computeAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class AnalyticsCalculatorTest {

    private val zone = ZoneId.of("UTC")

    private fun epochMillis(year: Int, month: Int, day: Int, hour: Int = 10): Long =
        LocalDate.of(year, month, day)
            .atTime(hour, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

    private val sampleCategories = listOf(
        Category(id = 1, name = "Grocery", color = 0, iconName = "shopping"),
        Category(id = 2, name = "Food", color = 0, iconName = "food"),
        Category(id = 3, name = "Transport", color = 0, iconName = "bus"),
    )

    private val sampleTags = listOf(
        Tag(id = 1, name = "Daily", year = 2026, month = 4, isIncludedInMonthlyTotal = true, budget = 1000.0),
        Tag(id = 2, name = "Trip", year = 2026, month = 4, isIncludedInMonthlyTotal = false, budget = 500.0),
        Tag(id = 3, name = "Daily", year = 2026, month = 3, isIncludedInMonthlyTotal = true, budget = 800.0),
        Tag(id = 4, name = "Trip", year = 2026, month = 3, isIncludedInMonthlyTotal = false, budget = 400.0),
        Tag(id = 5, name = "Home", year = 2025, month = 12, isIncludedInMonthlyTotal = true, budget = 600.0),
    )

    private val sampleExpenses = listOf(
        Expense(id = 1, title = "Milk & Eggs", amount = 120.0, date = epochMillis(2026, 4, 2), categoryId = 1, notes = "Morning grocery run", tag = "Daily"),
        Expense(id = 2, title = "Cafe Latte", amount = 80.0, date = epochMillis(2026, 4, 2, 16), categoryId = 2, notes = "", tag = "Daily"),
        Expense(id = 3, title = "Airport Cab", amount = 300.0, date = epochMillis(2026, 4, 5), categoryId = 3, notes = "Flight transfer", tag = "Trip"),
        Expense(id = 4, title = "Weekly Grocery", amount = 250.0, date = epochMillis(2026, 3, 14), categoryId = 1, notes = "Supermarket", tag = "Daily"),
        Expense(id = 5, title = "Train Ticket", amount = 150.0, date = epochMillis(2026, 3, 18), categoryId = 3, notes = "grocery snack on train", tag = "Trip"),
        Expense(id = 6, title = "Misc Cash", amount = 50.0, date = epochMillis(2025, 12, 20), categoryId = 999, notes = "Unlisted cat", tag = "Home"),
        Expense(id = 7, title = "Untagged Tea", amount = 25.0, date = epochMillis(2025, 12, 21), categoryId = null, notes = "No category", tag = "   "),
    )

    @Test
    fun currentMonthModeFiltersAndAlignsTagBudgets() {
        val current = YearMonth.of(2026, 4)

        val allTagsSummary = computeAnalytics(
            expenses = sampleExpenses,
            categories = sampleCategories,
            tags = sampleTags,
            filter = AnalyticsFilterState(periodMode = AnalyticsPeriodMode.CURRENT_MONTH),
            currentMonth = current,
            zoneId = zone,
        )
        assertEquals(500.0, allTagsSummary.totalSpend, 0.001)
        assertEquals(3, allTagsSummary.expenseCount)
        assertEquals(2, allTagsSummary.activeDayCount)
        assertEquals(1, allTagsSummary.activeMonthCount)
        assertEquals(1500.0, allTagsSummary.activeBudget ?: 0.0, 0.001)
        assertEquals(listOf(3L, 2L, 1L), allTagsSummary.filteredExpenses.map { it.id.toLong() })

        val monthlyIncluded = computeAnalytics(
            expenses = sampleExpenses,
            categories = sampleCategories,
            tags = sampleTags,
            filter = AnalyticsFilterState(
                periodMode = AnalyticsPeriodMode.CURRENT_MONTH,
                selectedTag = ANALYTICS_MONTHLY_INCLUDED_TAG,
            ),
            currentMonth = current,
            zoneId = zone,
        )
        assertEquals(200.0, monthlyIncluded.totalSpend, 0.001)
        assertEquals(2, monthlyIncluded.expenseCount)
        assertEquals(1000.0, monthlyIncluded.activeBudget ?: 0.0, 0.001)

        val tripOnly = computeAnalytics(
            expenses = sampleExpenses,
            categories = sampleCategories,
            tags = sampleTags,
            filter = AnalyticsFilterState(
                periodMode = AnalyticsPeriodMode.CURRENT_MONTH,
                selectedTag = "trip",
            ),
            currentMonth = current,
            zoneId = zone,
        )
        assertEquals(300.0, tripOnly.totalSpend, 0.001)
        assertEquals(1, tripOnly.expenseCount)
        assertEquals(500.0, tripOnly.activeBudget ?: 0.0, 0.001)
    }

    @Test
    fun customMonthsModeAggregatesMultipleMonthsAcrossYearsAndFallsBackWhenEmpty() {
        val current = YearMonth.of(2026, 4)
        val picked = setOf(YearMonth.of(2025, 12), YearMonth.of(2026, 3))

        val summary = computeAnalytics(
            expenses = sampleExpenses,
            categories = sampleCategories,
            tags = sampleTags,
            filter = AnalyticsFilterState(
                periodMode = AnalyticsPeriodMode.CUSTOM_MONTHS,
                selectedMonths = picked,
            ),
            currentMonth = current,
            zoneId = zone,
        )

        assertEquals(475.0, summary.totalSpend, 0.001)
        assertEquals(4, summary.expenseCount)
        assertEquals(2, summary.activeMonthCount)
        assertEquals(4, summary.activeDayCount)
        assertEquals(1800.0, summary.activeBudget ?: 0.0, 0.001)
        assertEquals(
            listOf(YearMonth.of(2026, 3), YearMonth.of(2025, 12)),
            summary.monthBreakdowns.map { it.yearMonth },
        )
        assertEquals(400.0, summary.monthBreakdowns[0].totalAmount, 0.001)
        assertEquals(75.0, summary.monthBreakdowns[1].totalAmount, 0.001)

        val fallback = computeAnalytics(
            expenses = sampleExpenses,
            categories = sampleCategories,
            tags = sampleTags,
            filter = AnalyticsFilterState(
                periodMode = AnalyticsPeriodMode.CUSTOM_MONTHS,
                selectedMonths = emptySet(),
            ),
            currentMonth = current,
            zoneId = zone,
        )
        assertEquals(500.0, fallback.totalSpend, 0.001)
        assertEquals(3, fallback.expenseCount)
    }

    @Test
    fun allTimeModeIncludesAllExpensesAndPopulatesMonthsWithSpend() {
        val summary = computeAnalytics(
            expenses = sampleExpenses,
            categories = sampleCategories,
            tags = sampleTags,
            filter = AnalyticsFilterState(periodMode = AnalyticsPeriodMode.ALL_TIME),
            currentMonth = YearMonth.of(2026, 4),
            zoneId = zone,
        )

        assertEquals(975.0, summary.totalSpend, 0.001)
        assertEquals(7, summary.expenseCount)
        assertEquals(3, summary.activeMonthCount)
        assertNull(summary.activeBudget)
        assertEquals(500.0, summary.monthsWithSpend[YearMonth.of(2026, 4)] ?: 0.0, 0.001)
        assertEquals(400.0, summary.monthsWithSpend[YearMonth.of(2026, 3)] ?: 0.0, 0.001)
        assertEquals(75.0, summary.monthsWithSpend[YearMonth.of(2025, 12)] ?: 0.0, 0.001)
    }

    @Test
    fun categoryFilterAndUncategorizedResolutionWorkCorrectly() {
        val uncategorized = computeAnalytics(
            expenses = sampleExpenses,
            categories = sampleCategories,
            tags = sampleTags,
            filter = AnalyticsFilterState(
                periodMode = AnalyticsPeriodMode.ALL_TIME,
                selectedCategoryId = ANALYTICS_UNCATEGORIZED_CATEGORY_ID,
            ),
            currentMonth = YearMonth.of(2026, 4),
            zoneId = zone,
        )

        assertEquals(75.0, uncategorized.totalSpend, 0.001)
        assertEquals(listOf(7, 6), uncategorized.filteredExpenses.map { it.id })
        assertNull(uncategorized.activeBudget)
        assertEquals("Uncategorized", uncategorized.categoryBreakdowns.single().categoryName)
    }

    @Test
    fun combinedTagAndCategoryFiltersWorkCorrectly() {
        val dailyGrocery = computeAnalytics(
            expenses = sampleExpenses,
            categories = sampleCategories,
            tags = sampleTags,
            filter = AnalyticsFilterState(
                periodMode = AnalyticsPeriodMode.ALL_TIME,
                selectedTag = "Daily",
                selectedCategoryId = 1,
            ),
            currentMonth = YearMonth.of(2026, 4),
            zoneId = zone,
        )
        assertEquals(370.0, dailyGrocery.totalSpend, 0.001)
        assertEquals(listOf(1, 4), dailyGrocery.filteredExpenses.map { it.id })
        assertNull(dailyGrocery.activeBudget)
    }

    @Test
    fun breakdownsSortDescendingAndHandleZeroTotalsSafely() {
        val summary = computeAnalytics(
            expenses = listOf(
                Expense(id = 1, title = "Zero", amount = 0.0, date = epochMillis(2026, 4, 1), categoryId = 1, tag = "Daily")
            ),
            categories = sampleCategories,
            tags = sampleTags,
            filter = AnalyticsFilterState(periodMode = AnalyticsPeriodMode.CURRENT_MONTH),
            currentMonth = YearMonth.of(2026, 4),
            zoneId = zone,
        )
        assertEquals(0.0, summary.totalSpend, 0.001)
        assertEquals(0f, summary.tagBreakdowns.single().percentage, 0.0001f)
        assertTrue(summary.availableTags.contains("Daily"))
    }

    @Test
    fun subcategoryBreakdownsFilteringAndSearchWorkCorrectly() {
        val subs = listOf(
            Subcategory(id = 10, categoryId = 1, name = "Curd"),
            Subcategory(id = 11, categoryId = 1, name = "Fruit"),
            Subcategory(id = 12, categoryId = 3, name = "Metro"),
        )
        val expenses = listOf(
            Expense(id = 1, title = "Dairy Shop", amount = 60.0, date = epochMillis(2026, 4, 1), categoryId = 1, subcategoryId = 10, tag = "Daily"),
            Expense(id = 2, title = "Bananas", amount = 90.0, date = epochMillis(2026, 4, 2), categoryId = 1, subcategoryId = 11, tag = "Daily"),
            Expense(id = 3, title = "Station Card", amount = 150.0, date = epochMillis(2026, 4, 3), categoryId = 3, subcategoryId = 12, tag = "Daily"),
            Expense(id = 4, title = "Lunch Box", amount = 100.0, date = epochMillis(2026, 4, 4), categoryId = 1, subcategoryId = null, tag = "Daily"),
        )

        val allSummary = computeAnalytics(
            expenses = expenses,
            categories = sampleCategories,
            tags = sampleTags,
            subcategories = subs,
            filter = AnalyticsFilterState(periodMode = AnalyticsPeriodMode.CURRENT_MONTH),
            currentMonth = YearMonth.of(2026, 4),
            zoneId = zone,
        )
        assertEquals(400.0, allSummary.totalSpend, 0.001)
        assertEquals(listOf("Metro", "Fruit", "Curd"), allSummary.subcategoryBreakdowns.map { it.subcategoryName })

        val foodSummary = computeAnalytics(
            expenses = expenses,
            categories = sampleCategories,
            tags = sampleTags,
            subcategories = subs,
            filter = AnalyticsFilterState(periodMode = AnalyticsPeriodMode.CURRENT_MONTH, selectedCategoryId = 1),
            currentMonth = YearMonth.of(2026, 4),
            zoneId = zone,
        )
        assertEquals(250.0, foodSummary.totalSpend, 0.001)
        assertEquals(listOf("General", "Fruit", "Curd"), foodSummary.subcategoryBreakdowns.map { it.subcategoryName })

        val curdOnly = computeAnalytics(
            expenses = expenses,
            categories = sampleCategories,
            tags = sampleTags,
            subcategories = subs,
            filter = AnalyticsFilterState(
                periodMode = AnalyticsPeriodMode.CURRENT_MONTH,
                selectedCategoryId = 1,
                selectedSubcategoryId = 10,
            ),
            currentMonth = YearMonth.of(2026, 4),
            zoneId = zone,
        )
        assertEquals(60.0, curdOnly.totalSpend, 0.001)
        assertEquals(listOf(1), curdOnly.filteredExpenses.map { it.id })

        val generalFood = computeAnalytics(
            expenses = expenses,
            categories = sampleCategories,
            tags = sampleTags,
            subcategories = subs,
            filter = AnalyticsFilterState(
                periodMode = AnalyticsPeriodMode.CURRENT_MONTH,
                selectedCategoryId = 1,
                selectedSubcategoryId = ANALYTICS_UNSPECIFIED_SUBCATEGORY_ID,
            ),
            currentMonth = YearMonth.of(2026, 4),
            zoneId = zone,
        )
        assertEquals(100.0, generalFood.totalSpend, 0.001)
        assertEquals(listOf(4), generalFood.filteredExpenses.map { it.id })
    }

    @Test
    fun allTimeMonthlyFilterExcludesExcludedTagsAcrossMonths() {
        val monthlyAllTime = computeAnalytics(
            expenses = sampleExpenses,
            categories = sampleCategories,
            tags = sampleTags,
            filter = AnalyticsFilterState(
                periodMode = AnalyticsPeriodMode.ALL_TIME,
                selectedTag = ANALYTICS_MONTHLY_INCLUDED_TAG,
            ),
            currentMonth = YearMonth.of(2026, 4),
            zoneId = zone,
        )
        assertEquals(525.0, monthlyAllTime.totalSpend, 0.001)
        assertEquals(5, monthlyAllTime.expenseCount)
        assertNull(monthlyAllTime.activeBudget)
    }

    @Test
    fun incrementalIndexMatchesComputeAnalyticsAndIgnoresCorruptTagYearMonth() {
        val corruptTags = sampleTags + listOf(
            Tag(id = 99, name = "BadMonth0", year = 2026, month = 0, budget = 100.0),
            Tag(id = 100, name = "BadMonth13", year = 2026, month = 13, budget = 100.0),
            Tag(id = 101, name = "BadYear0", year = 0, month = 5, budget = 100.0),
        )
        val index = com.capycdr678.expensetracker.ui.viewmodel.buildAnalyticsDataIndex(
            expenses = sampleExpenses,
            categories = sampleCategories,
            tags = corruptTags,
            zoneId = zone,
        )
        val filters = listOf(
            AnalyticsFilterState(periodMode = AnalyticsPeriodMode.CURRENT_MONTH, selectedTag = "Daily"),
            AnalyticsFilterState(periodMode = AnalyticsPeriodMode.CURRENT_MONTH, selectedTag = ANALYTICS_MONTHLY_INCLUDED_TAG),
            AnalyticsFilterState(periodMode = AnalyticsPeriodMode.CURRENT_MONTH, selectedTag = null),
            AnalyticsFilterState(periodMode = AnalyticsPeriodMode.CUSTOM_MONTHS, selectedMonths = setOf(YearMonth.of(2026, 3), YearMonth.of(2026, 4))),
            AnalyticsFilterState(periodMode = AnalyticsPeriodMode.ALL_TIME, selectedCategoryId = 1),
        )
        val current = YearMonth.of(2026, 4)
        for (filter in filters) {
            val fromIndex = index.compute(filter = filter, currentMonth = current)
            val fromDirect = computeAnalytics(
                expenses = sampleExpenses,
                categories = sampleCategories,
                tags = corruptTags,
                filter = filter,
                currentMonth = current,
                zoneId = zone,
            )
            assertEquals(fromDirect, fromIndex)
            assertEquals(
                fromIndex.filteredExpenses.size,
                fromIndex.filteredExpenseLocalDates.size,
            )
        }
    }
}
