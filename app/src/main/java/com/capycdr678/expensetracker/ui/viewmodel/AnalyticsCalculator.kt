@file:Suppress("NewApi")

package com.capycdr678.expensetracker.ui.viewmodel

import androidx.compose.runtime.Immutable
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Expense
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.data.models.Tag
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

const val ANALYTICS_MONTHLY_INCLUDED_TAG = "__MONTHLY_INCLUDED__"
const val ANALYTICS_UNCATEGORIZED_CATEGORY_ID = -1
const val ANALYTICS_UNSPECIFIED_SUBCATEGORY_ID = -1

enum class AnalyticsPeriodMode {
    CURRENT_MONTH,
    CUSTOM_MONTHS,
    ALL_TIME,
}

data class AnalyticsFilterState(
    val periodMode: AnalyticsPeriodMode = AnalyticsPeriodMode.CURRENT_MONTH,
    val selectedMonths: Set<YearMonth> = emptySet(),
    val selectedTag: String? = null,
    val selectedCategoryId: Int? = null,
    val selectedSubcategoryId: Int? = null,
)

@Immutable
data class TagSpendBreakdown(
    val tagName: String,
    val totalAmount: Double,
    val expenseCount: Int,
    val percentage: Float,
    val budget: Double?,
)

@Immutable
data class CategorySpendBreakdown(
    val categoryId: Int,
    val categoryName: String,
    val iconName: String,
    val totalAmount: Double,
    val expenseCount: Int,
    val percentage: Float,
)

@Immutable
data class SubcategorySpendBreakdown(
    val subcategoryId: Int,
    val categoryId: Int,
    val categoryName: String,
    val subcategoryName: String,
    val iconName: String,
    val totalAmount: Double,
    val expenseCount: Int,
    val percentage: Float,
)

@Immutable
data class MonthSpendBreakdown(
    val yearMonth: YearMonth,
    val totalAmount: Double,
    val expenseCount: Int,
    val percentage: Float,
)

data class AnalyticsSummary(
    val totalSpend: Double = 0.0,
    val expenseCount: Int = 0,
    val activeBudget: Double? = null,
    val activeDayCount: Int = 0,
    val activeMonthCount: Int = 0,
    val availableTags: List<String> = listOf("Daily"),
    val monthsWithSpend: Map<YearMonth, Double> = emptyMap(),
    val tagBreakdowns: List<TagSpendBreakdown> = emptyList(),
    val categoryBreakdowns: List<CategorySpendBreakdown> = emptyList(),
    val subcategoryBreakdowns: List<SubcategorySpendBreakdown> = emptyList(),
    val monthBreakdowns: List<MonthSpendBreakdown> = emptyList(),
    val filteredExpenses: List<Expense> = emptyList(),
    val filteredExpenseLocalDates: List<LocalDate> = emptyList(),
)

private fun packCatSub(categoryId: Int, subcategoryId: Int): Long =
    (categoryId.toLong() shl 32) or (subcategoryId.toLong() and 0xFFFFFFFFL)

private fun unpackCatId(packed: Long): Int = (packed shr 32).toInt()

private fun unpackSubId(packed: Long): Int = packed.toInt()

internal class IndexedAnalyticsExpense(
    val expense: Expense,
    val localDate: LocalDate,
    val yearMonth: YearMonth,
    val epochDay: Long,
    val tag: String,
    val tagLower: String,
    val resolvedCatId: Int,
    val resolvedSubId: Int,
    val hasNamedSubcategory: Boolean,
)

internal class AnalyticsDataIndex(
    private val categoryById: Map<Int, Category>,
    private val subcategoryById: Map<Int, Subcategory>,
    private val excludedByMonth: Map<YearMonth, Set<String>>,
    private val includedBudgetByMonth: Map<YearMonth, Double>,
    private val allBudgetByMonth: Map<YearMonth, Double>,
    private val tagBudgetByMonthAndName: Map<YearMonth, Map<String, Double>>,
    private val allKnownTagNames: List<String>,
    private val monthsWithSpend: Map<YearMonth, Double>,
    private val allIndexed: List<IndexedAnalyticsExpense>,
    private val byMonth: Map<YearMonth, List<IndexedAnalyticsExpense>>,
) {
    fun compute(
        filter: AnalyticsFilterState,
        currentMonth: YearMonth = YearMonth.now(),
    ): AnalyticsSummary {
        val effectiveMonths: Set<YearMonth>? = when (filter.periodMode) {
            AnalyticsPeriodMode.CURRENT_MONTH -> setOf(currentMonth)
            AnalyticsPeriodMode.CUSTOM_MONTHS ->
                if (filter.selectedMonths.isEmpty()) setOf(currentMonth) else filter.selectedMonths
            AnalyticsPeriodMode.ALL_TIME -> null
        }

        val tagFilter = filter.selectedTag
        val tagFilterLower = tagFilter?.lowercase()
        val isMonthlyIncludedFilter = tagFilter == ANALYTICS_MONTHLY_INCLUDED_TAG
        val selectedCategoryId = filter.selectedCategoryId
        val selectedSubcategoryId = filter.selectedSubcategoryId

        val matchingEntries = ArrayList<IndexedAnalyticsExpense>()
        val tagTotals = HashMap<String, Double>()
        val tagCounts = HashMap<String, Int>()
        val tagDisplayNames = HashMap<String, String>()
        val catTotals = HashMap<Int, Double>()
        val catCounts = HashMap<Int, Int>()
        val subTotals = HashMap<Long, Double>()
        val subCounts = HashMap<Long, Int>()
        var hasAnyNamedSubcategory = false
        val monthTotals = HashMap<YearMonth, Double>()
        val monthCounts = HashMap<YearMonth, Int>()
        val activeEpochDays = HashSet<Long>()
        var totalSpend = 0.0

        fun processEntry(entry: IndexedAnalyticsExpense) {
            val expYm = entry.yearMonth
            if (tagFilter != null) {
                if (isMonthlyIncludedFilter) {
                    val excluded = excludedByMonth[expYm]
                    if (excluded != null && entry.tagLower in excluded) return
                } else if (entry.tagLower != tagFilterLower) {
                    return
                }
            }

            if (selectedCategoryId != null && entry.resolvedCatId != selectedCategoryId) {
                return
            }

            if (selectedSubcategoryId != null && entry.resolvedSubId != selectedSubcategoryId) {
                return
            }

            val expense = entry.expense
            matchingEntries.add(entry)
            totalSpend += expense.amount
            activeEpochDays.add(entry.epochDay)

            val expTagLower = entry.tagLower
            tagTotals[expTagLower] = (tagTotals[expTagLower] ?: 0.0) + expense.amount
            tagCounts[expTagLower] = (tagCounts[expTagLower] ?: 0) + 1
            tagDisplayNames.putIfAbsent(expTagLower, entry.tag)

            val resolvedCatId = entry.resolvedCatId
            catTotals[resolvedCatId] = (catTotals[resolvedCatId] ?: 0.0) + expense.amount
            catCounts[resolvedCatId] = (catCounts[resolvedCatId] ?: 0) + 1

            if (entry.hasNamedSubcategory) {
                hasAnyNamedSubcategory = true
            }
            val subKey = packCatSub(resolvedCatId, entry.resolvedSubId)
            subTotals[subKey] = (subTotals[subKey] ?: 0.0) + expense.amount
            subCounts[subKey] = (subCounts[subKey] ?: 0) + 1

            monthTotals[expYm] = (monthTotals[expYm] ?: 0.0) + expense.amount
            monthCounts[expYm] = (monthCounts[expYm] ?: 0) + 1
        }

        if (effectiveMonths == null) {
            for (i in allIndexed.indices) {
                processEntry(allIndexed[i])
            }
        } else {
            for (ym in effectiveMonths) {
                val monthEntries = byMonth[ym] ?: continue
                for (i in monthEntries.indices) {
                    processEntry(monthEntries[i])
                }
            }
        }

        matchingEntries.sortByDescending { it.expense.date }
        val matchingExpenses = List(matchingEntries.size) { matchingEntries[it].expense }
        val matchingLocalDates = List(matchingEntries.size) { matchingEntries[it].localDate }

        val activeBudget: Double? = if (
            effectiveMonths != null &&
            selectedCategoryId == null &&
            selectedSubcategoryId == null
        ) {
            var sum = 0.0
            for (ym in effectiveMonths) {
                sum += when {
                    tagFilter == null -> allBudgetByMonth[ym] ?: 0.0
                    isMonthlyIncludedFilter -> includedBudgetByMonth[ym] ?: 0.0
                    else -> tagBudgetByMonthAndName[ym]?.get(tagFilterLower) ?: 0.0
                }
            }
            sum.takeIf { it > 0.0 }
        } else {
            null
        }

        val safeTotal = if (totalSpend > 0.0) totalSpend else 1.0

        val tagBreakdowns = tagTotals.entries
            .sortedByDescending { it.value }
            .map { (lower, amount) ->
                val display = tagDisplayNames[lower] ?: lower
                val singleMonthBudget = if (effectiveMonths != null && effectiveMonths.size == 1) {
                    tagBudgetByMonthAndName[effectiveMonths.first()]?.get(lower)?.takeIf { it > 0.0 }
                } else {
                    null
                }
                TagSpendBreakdown(
                    tagName = display,
                    totalAmount = amount,
                    expenseCount = tagCounts[lower] ?: 0,
                    percentage = (amount / safeTotal).toFloat().coerceIn(0f, 1f),
                    budget = singleMonthBudget,
                )
            }

        val categoryBreakdowns = catTotals.entries
            .sortedByDescending { it.value }
            .map { (catId, amount) ->
                val cat = categoryById[catId]
                CategorySpendBreakdown(
                    categoryId = catId,
                    categoryName = cat?.name ?: "Uncategorized",
                    iconName = cat?.iconName ?: "default",
                    totalAmount = amount,
                    expenseCount = catCounts[catId] ?: 0,
                    percentage = (amount / safeTotal).toFloat().coerceIn(0f, 1f),
                )
            }

        val subcategoryBreakdowns = if (hasAnyNamedSubcategory || selectedSubcategoryId != null) {
            subTotals.entries
                .filter { (key, _) ->
                    selectedCategoryId != null || unpackSubId(key) != ANALYTICS_UNSPECIFIED_SUBCATEGORY_ID
                }
                .sortedByDescending { it.value }
                .map { (key, amount) ->
                    val catId = unpackCatId(key)
                    val subId = unpackSubId(key)
                    val cat = categoryById[catId]
                    val sub = subcategoryById[subId]
                    SubcategorySpendBreakdown(
                        subcategoryId = subId,
                        categoryId = catId,
                        categoryName = cat?.name ?: "Uncategorized",
                        subcategoryName = sub?.name ?: "General",
                        iconName = cat?.iconName ?: "default",
                        totalAmount = amount,
                        expenseCount = subCounts[key] ?: 0,
                        percentage = (amount / safeTotal).toFloat().coerceIn(0f, 1f),
                    )
                }
        } else {
            emptyList()
        }

        val monthBreakdowns = monthTotals.entries
            .sortedByDescending { it.key }
            .map { (ym, amount) ->
                MonthSpendBreakdown(
                    yearMonth = ym,
                    totalAmount = amount,
                    expenseCount = monthCounts[ym] ?: 0,
                    percentage = (amount / safeTotal).toFloat().coerceIn(0f, 1f),
                )
            }

        return AnalyticsSummary(
            totalSpend = totalSpend,
            expenseCount = matchingExpenses.size,
            activeBudget = activeBudget,
            activeDayCount = activeEpochDays.size,
            activeMonthCount = monthTotals.size,
            availableTags = allKnownTagNames,
            monthsWithSpend = monthsWithSpend,
            tagBreakdowns = tagBreakdowns,
            categoryBreakdowns = categoryBreakdowns,
            subcategoryBreakdowns = subcategoryBreakdowns,
            monthBreakdowns = monthBreakdowns,
            filteredExpenses = matchingExpenses,
            filteredExpenseLocalDates = matchingLocalDates,
        )
    }

    companion object {
        val EMPTY = AnalyticsDataIndex(
            categoryById = emptyMap(),
            subcategoryById = emptyMap(),
            excludedByMonth = emptyMap(),
            includedBudgetByMonth = emptyMap(),
            allBudgetByMonth = emptyMap(),
            tagBudgetByMonthAndName = emptyMap(),
            allKnownTagNames = listOf("Daily"),
            monthsWithSpend = emptyMap(),
            allIndexed = emptyList(),
            byMonth = emptyMap(),
        )
    }
}

internal fun buildAnalyticsDataIndex(
    expenses: List<Expense>,
    categories: List<Category>,
    tags: List<Tag>,
    subcategories: List<Subcategory> = emptyList(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): AnalyticsDataIndex {
    val categoryById = categories.associateBy { it.id }
    val subcategoryById = subcategories.associateBy { it.id }

    val excludedByMonth = HashMap<YearMonth, HashSet<String>>()
    val includedBudgetByMonth = HashMap<YearMonth, Double>()
    val allBudgetByMonth = HashMap<YearMonth, Double>()
    val tagBudgetByMonthAndName = HashMap<YearMonth, HashMap<String, Double>>()
    val allKnownTagNames = ArrayList<String>(tags.size + 1)
    val seenTagNamesLower = HashSet<String>(tags.size + 1)
    allKnownTagNames.add("Daily")
    seenTagNamesLower.add("daily")

    for (tag in tags) {
        val trimmed = tag.name.trim()
        if (trimmed.isNotEmpty() && seenTagNamesLower.add(trimmed.lowercase())) {
            allKnownTagNames.add(trimmed)
        }
        val y = tag.year
        val m = tag.month
        if (y != null && m != null && m in 1..12 && y in 1..9999) {
            val ym = YearMonth.of(y, m)
            val lower = trimmed.lowercase()
            tagBudgetByMonthAndName.getOrPut(ym) { HashMap() }[lower] = tag.budget
            allBudgetByMonth[ym] = (allBudgetByMonth[ym] ?: 0.0) + tag.budget
            if (tag.isIncludedInMonthlyTotal) {
                includedBudgetByMonth[ym] = (includedBudgetByMonth[ym] ?: 0.0) + tag.budget
            } else {
                excludedByMonth.getOrPut(ym) { HashSet() }.add(lower)
            }
        }
    }

    val monthsWithSpend = HashMap<YearMonth, Double>()
    val allIndexed = ArrayList<IndexedAnalyticsExpense>(expenses.size)
    val byMonth = HashMap<YearMonth, ArrayList<IndexedAnalyticsExpense>>()

    for (expense in expenses) {
        val localDate = Instant.ofEpochMilli(expense.date).atZone(zoneId).toLocalDate()
        val expYm = YearMonth.from(localDate)
        monthsWithSpend[expYm] = (monthsWithSpend[expYm] ?: 0.0) + expense.amount

        val expTag = expense.tag.trim().ifBlank { "Daily" }
        val expTagLower = expTag.lowercase()
        if (seenTagNamesLower.add(expTagLower)) {
            allKnownTagNames.add(expTag)
        }

        val resolvedCatId = if (expense.categoryId != null && categoryById.containsKey(expense.categoryId)) {
            expense.categoryId
        } else {
            ANALYTICS_UNCATEGORIZED_CATEGORY_ID
        }

        val resolvedSub = if (resolvedCatId != ANALYTICS_UNCATEGORIZED_CATEGORY_ID && expense.subcategoryId != null) {
            subcategoryById[expense.subcategoryId]?.takeIf { it.categoryId == resolvedCatId }
        } else {
            null
        }
        val resolvedSubId = resolvedSub?.id ?: ANALYTICS_UNSPECIFIED_SUBCATEGORY_ID

        val entry = IndexedAnalyticsExpense(
            expense = expense,
            localDate = localDate,
            yearMonth = expYm,
            epochDay = localDate.toEpochDay(),
            tag = expTag,
            tagLower = expTagLower,
            resolvedCatId = resolvedCatId,
            resolvedSubId = resolvedSubId,
            hasNamedSubcategory = resolvedSub != null,
        )
        allIndexed.add(entry)
        byMonth.getOrPut(expYm) { ArrayList() }.add(entry)
    }

    return AnalyticsDataIndex(
        categoryById = categoryById,
        subcategoryById = subcategoryById,
        excludedByMonth = excludedByMonth,
        includedBudgetByMonth = includedBudgetByMonth,
        allBudgetByMonth = allBudgetByMonth,
        tagBudgetByMonthAndName = tagBudgetByMonthAndName,
        allKnownTagNames = allKnownTagNames,
        monthsWithSpend = monthsWithSpend,
        allIndexed = allIndexed,
        byMonth = byMonth,
    )
}

internal fun computeAnalytics(
    expenses: List<Expense>,
    categories: List<Category>,
    tags: List<Tag>,
    filter: AnalyticsFilterState,
    subcategories: List<Subcategory> = emptyList(),
    currentMonth: YearMonth = YearMonth.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): AnalyticsSummary = buildAnalyticsDataIndex(
    expenses = expenses,
    categories = categories,
    tags = tags,
    subcategories = subcategories,
    zoneId = zoneId,
).compute(
    filter = filter,
    currentMonth = currentMonth,
)
