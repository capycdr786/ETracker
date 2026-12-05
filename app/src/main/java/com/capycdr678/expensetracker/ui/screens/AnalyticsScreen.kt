@file:Suppress("NewApi")

package com.capycdr678.expensetracker.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.ui.components.CategoryIcons
import com.capycdr678.expensetracker.ui.components.DonutSlice
import com.capycdr678.expensetracker.ui.components.ExpenseItemCard
import com.capycdr678.expensetracker.ui.components.SpendDonutChartCard
import com.capycdr678.expensetracker.ui.components.TagIcons
import com.capycdr678.expensetracker.ui.components.formatCompactSpend
import com.capycdr678.expensetracker.ui.components.pickDistinctSliceColor
import com.capycdr678.expensetracker.ui.components.rememberToday
import com.capycdr678.expensetracker.ui.components.rememberWeightedFlingBehavior
import com.capycdr678.expensetracker.ui.theme.getCategoryColor
import com.capycdr678.expensetracker.ui.theme.isAppDarkTheme
import com.capycdr678.expensetracker.ui.viewmodel.ANALYTICS_MONTHLY_INCLUDED_TAG
import com.capycdr678.expensetracker.ui.viewmodel.ANALYTICS_UNCATEGORIZED_CATEGORY_ID
import com.capycdr678.expensetracker.ui.viewmodel.ANALYTICS_UNSPECIFIED_SUBCATEGORY_ID
import com.capycdr678.expensetracker.ui.viewmodel.AnalyticsFilterState
import com.capycdr678.expensetracker.ui.viewmodel.AnalyticsPeriodMode
import com.capycdr678.expensetracker.ui.viewmodel.AnalyticsSummary
import com.capycdr678.expensetracker.ui.viewmodel.ExpenseViewModel
import com.capycdr678.expensetracker.ui.viewmodel.MonthSpendBreakdown
import com.capycdr678.expensetracker.ui.viewmodel.SubcategorySpendBreakdown
import com.capycdr678.expensetracker.ui.viewmodel.TagSpendBreakdown
import com.capycdr678.expensetracker.ui.viewmodel.toLocalDate
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val CardShape = RoundedCornerShape(18.dp)
private val SelectorCardShape = RoundedCornerShape(14.dp)
private val BarTrackShape = RoundedCornerShape(6.dp)
private val MonthCellShape = RoundedCornerShape(10.dp)
private val ChipShape = RoundedCornerShape(12.dp)
private val AnalyticsExpenseModifier = Modifier
    .padding(horizontal = 16.dp, vertical = 5.dp)
    .fillMaxWidth()
private val ANALYTICS_MONTH_LABELS = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

private enum class AnalyticsSelectorSection {
    TAG,
    CATEGORY,
    SUBCATEGORY,
}

@Composable
fun AnalyticsScreen(
    viewModel: ExpenseViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filter by viewModel.analyticsFilter.collectAsState()
    val summary by viewModel.analyticsSummary.collectAsState()
    val allCategories by viewModel.allCategories.collectAsState()
    val allSubcategories by viewModel.allSubcategories.collectAsState()
    val subcategoriesByCategoryId by viewModel.subcategoriesByCategoryId.collectAsState()
    val currencySymbol by viewModel.currencySymbol.collectAsState()

    AnalyticsScreenContent(
        filter = filter,
        summary = summary,
        categories = allCategories,
        subcategories = allSubcategories,
        subcategoriesByCategoryId = subcategoriesByCategoryId,
        currencySymbol = currencySymbol,
        onBack = onBack,
        onSelectCurrentMonth = viewModel::selectCurrentMonthAnalytics,
        onSelectAllTime = viewModel::selectAllTimeAnalytics,
        onSelectCustomMonths = viewModel::setAnalyticsCustomMonths,
        onSelectTag = viewModel::setAnalyticsTagFilter,
        onSelectCategory = viewModel::setAnalyticsCategoryFilter,
        onSelectSubcategory = viewModel::setAnalyticsSubcategoryFilter,
        onClearFilters = viewModel::clearAnalyticsFilters,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreenContent(
    filter: AnalyticsFilterState,
    summary: AnalyticsSummary,
    categories: List<Category>,
    currencySymbol: String,
    onBack: () -> Unit,
    onSelectCurrentMonth: () -> Unit,
    onSelectAllTime: () -> Unit,
    onSelectCustomMonths: (Set<YearMonth>) -> Unit,
    onSelectTag: (String?) -> Unit,
    onSelectCategory: (Int?) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
    subcategories: List<Subcategory> = emptyList(),
    subcategoriesByCategoryId: Map<Int, List<Subcategory>> = emptyMap(),
    onSelectSubcategory: (Int?) -> Unit = {},
) {
    var showMonthPicker by remember { mutableStateOf(value = false) }
    var expandedSelector by remember { mutableStateOf<AnalyticsSelectorSection?>(null) }

    val today = rememberToday()
    val currentMonth = YearMonth.from(today)
    val locale = LocalConfiguration.current.locales[0]
    val fullMonthFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMMM yyyy", locale) }
    val shortMonthFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMM yyyy", locale) }
    val expenseDateFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale) }
    val formattedDatesCache = remember(expenseDateFormatter) { HashMap<LocalDate, String>() }
    val categoryById = remember(categories) { categories.associateBy { it.id } }
    val subcategoryById = remember(subcategories) { subcategories.associateBy { it.id } }
    val isDark = isAppDarkTheme()

    val hasActiveSubFilters = (filter.selectedTag?.equals("Daily", ignoreCase = true) != true) ||
        (filter.selectedCategoryId != null) ||
        (filter.selectedSubcategoryId != null)

    val periodLabel = remember(filter.periodMode, filter.selectedMonths, currentMonth, fullMonthFormatter, shortMonthFormatter) {
        when (filter.periodMode) {
            AnalyticsPeriodMode.CURRENT_MONTH -> currentMonth.format(fullMonthFormatter)
            AnalyticsPeriodMode.ALL_TIME -> "All Time"
            AnalyticsPeriodMode.CUSTOM_MONTHS -> {
                val sorted = filter.selectedMonths.sorted()
                when (sorted.size) {
                    0 -> currentMonth.format(fullMonthFormatter)
                    1 -> sorted.first().format(fullMonthFormatter)
                    2 -> "${sorted[0].format(shortMonthFormatter)} & ${sorted[1].format(shortMonthFormatter)}"
                    else -> "${sorted.size} Months (${sorted.first().format(shortMonthFormatter)} – ${sorted.last().format(shortMonthFormatter)})"
                }
            }
        }
    }

    val monthsButtonLabel = remember(filter.periodMode, filter.selectedMonths, shortMonthFormatter) {
        when {
            filter.periodMode == AnalyticsPeriodMode.CUSTOM_MONTHS && filter.selectedMonths.size == 1 ->
                filter.selectedMonths.first().format(shortMonthFormatter)
            filter.periodMode == AnalyticsPeriodMode.CUSTOM_MONTHS && filter.selectedMonths.size > 1 ->
                "${filter.selectedMonths.size} Months"
            else -> "Pick Months"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Analytics",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (hasActiveSubFilters) {
                        TextButton(onClick = onClearFilters) {
                            Icon(
                                imageVector = Icons.Rounded.FilterAltOff,
                                contentDescription = "Reset Filters",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset")
                        }
                    }
                },
            )
        },
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            flingBehavior = rememberWeightedFlingBehavior(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item(key = "period_bar", contentType = "period_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = filter.periodMode == AnalyticsPeriodMode.CURRENT_MONTH,
                        onClick = onSelectCurrentMonth,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text("Current", maxLines = 1) },
                        shape = ChipShape,
                    )

                    FilterChip(
                        selected = filter.periodMode == AnalyticsPeriodMode.CUSTOM_MONTHS,
                        onClick = { showMonthPicker = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(monthsButtonLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        shape = ChipShape,
                    )

                    FilterChip(
                        selected = filter.periodMode == AnalyticsPeriodMode.ALL_TIME,
                        onClick = onSelectAllTime,
                        label = { Text("All Time", maxLines = 1) },
                        shape = ChipShape,
                    )
                }
            }

            item(key = "vertical_selectors", contentType = "vertical_selectors") {
                val selectedTagDisplay = when (filter.selectedTag) {
                    null -> "All Tags"
                    ANALYTICS_MONTHLY_INCLUDED_TAG -> "Monthly"
                    else -> filter.selectedTag
                }
                val selectedTagIcon = when (filter.selectedTag) {
                    null -> Icons.Rounded.AllInclusive
                    ANALYTICS_MONTHLY_INCLUDED_TAG -> TagIcons.getIcon("Monthly")
                    else -> TagIcons.getIcon(filter.selectedTag)
                }

                val selectedCategoryObj = filter.selectedCategoryId
                    ?.takeIf { it != ANALYTICS_UNCATEGORIZED_CATEGORY_ID }
                    ?.let { categoryById[it] }
                val selectedCategoryDisplay = when (filter.selectedCategoryId) {
                    null -> "All Categories"
                    ANALYTICS_UNCATEGORIZED_CATEGORY_ID -> "Uncategorized"
                    else -> selectedCategoryObj?.name ?: "All Categories"
                }
                val selectedCategoryColor = selectedCategoryObj?.let { getCategoryColor(it.iconName) }
                val selectedCategoryIcon = selectedCategoryObj?.let { CategoryIcons.getIcon(it.iconName) }
                    ?: Icons.Rounded.Category

                val activeCategorySubs = filter.selectedCategoryId
                    ?.takeIf { it != ANALYTICS_UNCATEGORIZED_CATEGORY_ID }
                    ?.let { subcategoriesByCategoryId[it].orEmpty() }
                    .orEmpty()
                val selectedSubDisplay = when (filter.selectedSubcategoryId) {
                    null -> "All Items"
                    ANALYTICS_UNSPECIFIED_SUBCATEGORY_ID -> "General"
                    else -> subcategoryById[filter.selectedSubcategoryId]?.name ?: "All Items"
                }
                val showUncategorizedOption = filter.selectedCategoryId == ANALYTICS_UNCATEGORIZED_CATEGORY_ID ||
                    summary.categoryBreakdowns.any { it.categoryId == ANALYTICS_UNCATEGORIZED_CATEGORY_ID }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpandableFilterSelectorCard(
                        title = "Tag",
                        selectedLabel = selectedTagDisplay,
                        isFiltered = !(filter.selectedTag?.equals("Daily", ignoreCase = true) == true),
                        expanded = expandedSelector == AnalyticsSelectorSection.TAG,
                        leadingIcon = selectedTagIcon,
                        accentTint = MaterialTheme.colorScheme.primary,
                        accentContainer = MaterialTheme.colorScheme.primaryContainer,
                        onToggle = {
                            expandedSelector = if (expandedSelector == AnalyticsSelectorSection.TAG) {
                                null
                            } else {
                                AnalyticsSelectorSection.TAG
                            }
                        },
                    ) {
                        FilterSelectorOptionRow(
                            label = "Monthly",
                            icon = TagIcons.getIcon("Monthly"),
                            isSelected = filter.selectedTag == ANALYTICS_MONTHLY_INCLUDED_TAG,
                            tint = MaterialTheme.colorScheme.primary,
                            containerBg = MaterialTheme.colorScheme.primaryContainer,
                            onClick = {
                                if (filter.selectedTag != ANALYTICS_MONTHLY_INCLUDED_TAG) {
                                    onSelectTag(ANALYTICS_MONTHLY_INCLUDED_TAG)
                                }
                                expandedSelector = null
                            },
                        )
                        FilterSelectorOptionRow(
                            label = "All Tags",
                            icon = Icons.Rounded.AllInclusive,
                            isSelected = filter.selectedTag == null,
                            tint = MaterialTheme.colorScheme.primary,
                            containerBg = MaterialTheme.colorScheme.primaryContainer,
                            onClick = {
                                if (filter.selectedTag != null) onSelectTag(null)
                                expandedSelector = null
                            },
                        )
                        summary.availableTags.forEach { tagName ->
                            val isSelected = filter.selectedTag?.equals(tagName, ignoreCase = true) == true
                            FilterSelectorOptionRow(
                                label = tagName,
                                icon = TagIcons.getIcon(tagName),
                                isSelected = isSelected,
                                tint = MaterialTheme.colorScheme.primary,
                                containerBg = MaterialTheme.colorScheme.primaryContainer,
                                onClick = {
                                    if (!isSelected) onSelectTag(tagName)
                                    expandedSelector = null
                                },
                            )
                        }
                    }

                    if (categories.isNotEmpty()) {
                        ExpandableFilterSelectorCard(
                            title = "Category",
                            selectedLabel = selectedCategoryDisplay,
                            isFiltered = filter.selectedCategoryId != null,
                            expanded = expandedSelector == AnalyticsSelectorSection.CATEGORY,
                            leadingIcon = selectedCategoryIcon,
                            accentTint = selectedCategoryColor?.contentColor(isDark)
                                ?: MaterialTheme.colorScheme.primary,
                            accentContainer = selectedCategoryColor?.containerColor(isDark)
                                ?: MaterialTheme.colorScheme.primaryContainer,
                            onToggle = {
                                expandedSelector = if (expandedSelector == AnalyticsSelectorSection.CATEGORY) {
                                    null
                                } else {
                                    AnalyticsSelectorSection.CATEGORY
                                }
                            },
                        ) {
                            FilterSelectorOptionRow(
                                label = "All Categories",
                                icon = Icons.Rounded.Category,
                                isSelected = filter.selectedCategoryId == null,
                                tint = MaterialTheme.colorScheme.primary,
                                containerBg = MaterialTheme.colorScheme.primaryContainer,
                                onClick = {
                                    if (filter.selectedCategoryId != null) onSelectCategory(null)
                                    expandedSelector = null
                                },
                            )
                            categories.forEach { category ->
                                val isSelected = filter.selectedCategoryId == category.id
                                val catColor = getCategoryColor(category.iconName)
                                FilterSelectorOptionRow(
                                    label = category.name,
                                    icon = CategoryIcons.getIcon(category.iconName),
                                    isSelected = isSelected,
                                    tint = catColor.contentColor(isDark),
                                    containerBg = catColor.containerColor(isDark),
                                    onClick = {
                                        onSelectCategory(category.id)
                                        expandedSelector = null
                                    },
                                )
                            }
                            if (showUncategorizedOption) {
                                FilterSelectorOptionRow(
                                    label = "Uncategorized",
                                    icon = CategoryIcons.getIcon("default"),
                                    isSelected = filter.selectedCategoryId == ANALYTICS_UNCATEGORIZED_CATEGORY_ID,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    containerBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    onClick = {
                                        onSelectCategory(ANALYTICS_UNCATEGORIZED_CATEGORY_ID)
                                        expandedSelector = null
                                    },
                                )
                            }
                        }
                    }

                    if (activeCategorySubs.isNotEmpty()) {
                        ExpandableFilterSelectorCard(
                            title = "Subcategory",
                            selectedLabel = selectedSubDisplay,
                            isFiltered = filter.selectedSubcategoryId != null,
                            expanded = expandedSelector == AnalyticsSelectorSection.SUBCATEGORY,
                            leadingIcon = Icons.AutoMirrored.Rounded.Label,
                            accentTint = selectedCategoryColor?.contentColor(isDark)
                                ?: MaterialTheme.colorScheme.primary,
                            accentContainer = selectedCategoryColor?.containerColor(isDark)
                                ?: MaterialTheme.colorScheme.primaryContainer,
                            onToggle = {
                                expandedSelector = if (expandedSelector == AnalyticsSelectorSection.SUBCATEGORY) {
                                    null
                                } else {
                                    AnalyticsSelectorSection.SUBCATEGORY
                                }
                            },
                        ) {
                            FilterSelectorOptionRow(
                                label = "All Items",
                                icon = Icons.Rounded.AllInclusive,
                                isSelected = filter.selectedSubcategoryId == null,
                                tint = selectedCategoryColor?.contentColor(isDark)
                                    ?: MaterialTheme.colorScheme.primary,
                                containerBg = selectedCategoryColor?.containerColor(isDark)
                                    ?: MaterialTheme.colorScheme.primaryContainer,
                                onClick = {
                                    if (filter.selectedSubcategoryId != null) onSelectSubcategory(null)
                                    expandedSelector = null
                                },
                            )
                            FilterSelectorOptionRow(
                                label = "General",
                                icon = Icons.AutoMirrored.Rounded.Label,
                                isSelected = filter.selectedSubcategoryId == ANALYTICS_UNSPECIFIED_SUBCATEGORY_ID,
                                tint = selectedCategoryColor?.contentColor(isDark)
                                    ?: MaterialTheme.colorScheme.primary,
                                containerBg = selectedCategoryColor?.containerColor(isDark)
                                    ?: MaterialTheme.colorScheme.primaryContainer,
                                onClick = {
                                    onSelectSubcategory(ANALYTICS_UNSPECIFIED_SUBCATEGORY_ID)
                                    expandedSelector = null
                                },
                            )
                            activeCategorySubs.forEach { sub ->
                                FilterSelectorOptionRow(
                                    label = sub.name,
                                    icon = Icons.AutoMirrored.Rounded.Label,
                                    isSelected = filter.selectedSubcategoryId == sub.id,
                                    tint = selectedCategoryColor?.contentColor(isDark)
                                        ?: MaterialTheme.colorScheme.primary,
                                    containerBg = selectedCategoryColor?.containerColor(isDark)
                                        ?: MaterialTheme.colorScheme.primaryContainer,
                                    onClick = {
                                        onSelectSubcategory(sub.id)
                                        expandedSelector = null
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "hero_summary", contentType = "hero_summary") {
                AnalyticsHeroCard(
                    periodLabel = periodLabel,
                    filter = filter,
                    summary = summary,
                    categoryById = categoryById,
                    subcategoryById = subcategoryById,
                    currencySymbol = currencySymbol,
                )
            }

            if (summary.expenseCount == 0) {
                item(key = "empty_analytics", contentType = "empty_analytics") {
                    AnalyticsEmptyCard(
                        hasActiveSubFilters = hasActiveSubFilters,
                        onClearFilters = onClearFilters,
                    )
                }
            } else {
                if (summary.categoryBreakdowns.isNotEmpty() && summary.totalSpend > 0.0) {
                    item(key = "spend_donut_chart", contentType = "donut_chart") {
                        val selectedCatId = filter.selectedCategoryId
                        val showingSubcategories = selectedCatId != null && summary.subcategoryBreakdowns.isNotEmpty()
                        val selectedCategoryName = when (selectedCatId) {
                            null -> ""
                            ANALYTICS_UNCATEGORIZED_CATEGORY_ID -> "Uncategorized"
                            else -> categoryById[selectedCatId]?.name ?: "Category"
                        }

                        if (showingSubcategories) {
                            val slices = remember(summary.subcategoryBreakdowns, isDark) {
                                val usedColors = HashSet<Color>(summary.subcategoryBreakdowns.size)
                                summary.subcategoryBreakdowns.mapIndexed { index, item ->
                                    val baseColor = getCategoryColor(item.iconName).contentColor(isDark)
                                    val sliceColor = pickDistinctSliceColor(baseColor, usedColors, index, isDark)
                                    DonutSlice(
                                        id = item.subcategoryId,
                                        label = item.subcategoryName,
                                        amount = item.totalAmount,
                                        percentage = item.percentage,
                                        expenseCount = item.expenseCount,
                                        color = sliceColor,
                                    )
                                }
                            }
                            val selectedSlice = filter.selectedSubcategoryId?.let { subId ->
                                slices.firstOrNull { it.id == subId }
                            }
                            val centerLabel = selectedSlice?.label ?: selectedCategoryName
                            val centerAmount = selectedSlice?.amount ?: summary.totalSpend
                            val itemCount = selectedSlice?.expenseCount ?: summary.expenseCount
                            val centerSubtitle = "$itemCount ${if (itemCount == 1) "item" else "items"}"

                            SpendDonutChartCard(
                                title = "$selectedCategoryName • Subcategories",
                                centerLabel = centerLabel,
                                centerAmount = centerAmount,
                                centerSubtitle = centerSubtitle,
                                slices = slices,
                                selectedSliceId = filter.selectedSubcategoryId,
                                currencySymbol = currencySymbol,
                                showBackAction = true,
                                backActionLabel = if (filter.selectedSubcategoryId != null) {
                                    "All $selectedCategoryName"
                                } else {
                                    "All Categories"
                                },
                                onBackAction = {
                                    if (filter.selectedSubcategoryId != null) {
                                        onSelectSubcategory(null)
                                    } else {
                                        onSelectCategory(null)
                                    }
                                },
                                onSliceClick = { subId -> onSelectSubcategory(subId) },
                                onCenterClick = {
                                    if (filter.selectedSubcategoryId != null) {
                                        onSelectSubcategory(null)
                                    } else {
                                        onSelectCategory(null)
                                    }
                                },
                            )
                        } else {
                            val slices = remember(summary.categoryBreakdowns, isDark) {
                                val usedColors = HashSet<Color>(summary.categoryBreakdowns.size)
                                summary.categoryBreakdowns.mapIndexed { index, item ->
                                    val preferred = getCategoryColor(item.iconName).contentColor(isDark)
                                    val sliceColor = pickDistinctSliceColor(preferred, usedColors, index, isDark)
                                    DonutSlice(
                                        id = item.categoryId,
                                        label = item.categoryName,
                                        amount = item.totalAmount,
                                        percentage = item.percentage,
                                        expenseCount = item.expenseCount,
                                        color = sliceColor,
                                        icon = CategoryIcons.getIcon(item.iconName),
                                    )
                                }
                            }
                            val isSingleCategorySelected = selectedCatId != null
                            val centerLabel = if (isSingleCategorySelected) selectedCategoryName else "Total Spend"
                            val centerSubtitle = "${summary.expenseCount} ${if (summary.expenseCount == 1) "item" else "items"}"

                            SpendDonutChartCard(
                                title = if (isSingleCategorySelected) "$selectedCategoryName Share" else "Category Share",
                                centerLabel = centerLabel,
                                centerAmount = summary.totalSpend,
                                centerSubtitle = centerSubtitle,
                                slices = slices,
                                selectedSliceId = selectedCatId,
                                currencySymbol = currencySymbol,
                                showBackAction = isSingleCategorySelected,
                                backActionLabel = "All Categories",
                                onBackAction = { onSelectCategory(null) },
                                onSliceClick = { catId -> onSelectCategory(catId) },
                                onCenterClick = {
                                    if (isSingleCategorySelected) onSelectCategory(null)
                                },
                            )
                        }
                    }
                }

                if (summary.tagBreakdowns.isNotEmpty()) {
                    item(key = "tag_breakdown", contentType = "breakdown_card") {
                        TagBreakdownCard(
                            breakdowns = summary.tagBreakdowns,
                            selectedTag = filter.selectedTag,
                            currencySymbol = currencySymbol,
                            onTagClick = onSelectTag,
                        )
                    }
                }

                if (filter.selectedCategoryId == null && summary.subcategoryBreakdowns.isNotEmpty()) {
                    item(key = "subcategory_breakdown", contentType = "breakdown_card") {
                        SubcategoryBreakdownCard(
                            breakdowns = summary.subcategoryBreakdowns,
                            selectedSubcategoryId = filter.selectedSubcategoryId,
                            currencySymbol = currencySymbol,
                            isDark = isDark,
                            onSubcategoryClick = { item ->
                                if (item.categoryId != ANALYTICS_UNCATEGORIZED_CATEGORY_ID) {
                                    onSelectCategory(item.categoryId)
                                }
                                onSelectSubcategory(item.subcategoryId)
                            },
                        )
                    }
                }

                if (summary.monthBreakdowns.size > 1) {
                    item(key = "month_breakdown", contentType = "breakdown_card") {
                        MonthBreakdownCard(
                            breakdowns = summary.monthBreakdowns,
                            currencySymbol = currencySymbol,
                            monthFormatter = shortMonthFormatter,
                        )
                    }
                }

                item(key = "expenses_header", contentType = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Matching Expenses",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val itemWord = if (summary.expenseCount == 1) "item" else "items"
                        Text(
                            text = "${summary.expenseCount} $itemWord • ${formatCurrency(summary.totalSpend, currencySymbol)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                itemsIndexed(
                    items = summary.filteredExpenses,
                    key = { _, expense -> expense.id },
                    contentType = { _, _ -> "analytics_expense" },
                ) { index, expense ->
                    val category = categoryById[expense.categoryId]
                    val categoryName = category?.name ?: "Uncategorized"
                    val categoryIconName = category?.iconName ?: "default"
                    val subcategoryName = expense.subcategoryId?.let { subId ->
                        subcategoryById[subId]?.takeIf { it.categoryId == expense.categoryId }?.name
                    }
                    val localDate = summary.filteredExpenseLocalDates.getOrNull(index)
                        ?: expense.date.toLocalDate()
                    val formattedExpenseDate = formattedDatesCache.getOrPut(localDate) {
                        localDate.format(expenseDateFormatter)
                    }

                    Column(modifier = AnalyticsExpenseModifier) {
                        Text(
                            text = formattedExpenseDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 3.dp),
                        )
                        ExpenseItemCard(
                            expense = expense,
                            categoryName = categoryName,
                            categoryIconName = categoryIconName,
                            subcategoryName = subcategoryName,
                            onOpenOptions = null,
                            currencySymbol = currencySymbol,
                            isDark = isDark,
                        )
                    }
                }
            }
        }
    }

    if (showMonthPicker) {
        MultiMonthPickerDialog(
            initialSelectedMonths = if (filter.periodMode == AnalyticsPeriodMode.CUSTOM_MONTHS && filter.selectedMonths.isNotEmpty()) {
                filter.selectedMonths
            } else {
                setOf(currentMonth)
            },
            currentMonth = currentMonth,
            monthsWithSpend = summary.monthsWithSpend,
            currencySymbol = currencySymbol,
            onApply = { picked ->
                onSelectCustomMonths(picked)
                showMonthPicker = false
            },
            onDismiss = { showMonthPicker = false },
        )
    }
}

@Composable
private fun AnalyticsHeroCard(
    periodLabel: String,
    filter: AnalyticsFilterState,
    summary: AnalyticsSummary,
    categoryById: Map<Int, Category>,
    subcategoryById: Map<Int, Subcategory>,
    currencySymbol: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    val filterParts = buildList {
        when {
            filter.selectedTag == null -> add("All Tags")
            filter.selectedTag == ANALYTICS_MONTHLY_INCLUDED_TAG -> add("Monthly")
            filter.selectedTag.equals("Daily", ignoreCase = true) -> Unit
            else -> add(filter.selectedTag)
        }
        when (val catId = filter.selectedCategoryId) {
            null -> Unit
            ANALYTICS_UNCATEGORIZED_CATEGORY_ID -> add("Uncategorized")
            else -> categoryById[catId]?.name?.let { add(it) }
        }
        when (val subId = filter.selectedSubcategoryId) {
            null -> Unit
            ANALYTICS_UNSPECIFIED_SUBCATEGORY_ID -> add("General")
            else -> subcategoryById[subId]?.name?.let { add(it) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(CardShape)
            .background(colorScheme.primaryContainer.copy(alpha = 0.55f), CardShape)
            .border(1.dp, colorScheme.primary.copy(alpha = 0.25f), CardShape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = periodLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${summary.expenseCount} ${if (summary.expenseCount == 1) "expense" else "expenses"}",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )
        }

        if (filterParts.isNotEmpty()) {
            Text(
                text = "Filtered: ${filterParts.joinToString(" • ")}",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Text(
            text = formatCurrency(summary.totalSpend, currencySymbol),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = colorScheme.onSurface,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val avgPerActiveDay = if (summary.activeDayCount > 0) {
                summary.totalSpend / summary.activeDayCount
            } else {
                0.0
            }
            Text(
                text = "Avg/active day: ${formatCurrency(avgPerActiveDay, currencySymbol)}",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
            if (summary.activeMonthCount > 1) {
                val avgPerMonth = summary.totalSpend / summary.activeMonthCount
                Text(
                    text = "Avg/month: ${formatCurrency(avgPerMonth, currencySymbol)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }

        val budget = summary.activeBudget
        if (budget != null && budget > 0.0) {
            val ratio = (summary.totalSpend / budget).toFloat()
            val isOver = summary.totalSpend > budget
            val barColor = if (isOver) colorScheme.error else colorScheme.primary
            val pctText = "${(ratio * 100).toInt()}%"
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Budget: ${formatCurrency(budget, currencySymbol)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (isOver) {
                        "Over by ${formatCurrency(summary.totalSpend - budget, currencySymbol)} ($pctText)"
                    } else {
                        "${formatCurrency(budget - summary.totalSpend, currencySymbol)} left ($pctText)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = barColor,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(BarTrackShape)
                    .background(colorScheme.surface.copy(alpha = 0.7f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(barColor, BarTrackShape),
                )
            }
        }
    }
}

@Composable
private fun TagBreakdownCard(
    breakdowns: List<TagSpendBreakdown>,
    selectedTag: String?,
    currencySymbol: String,
    onTagClick: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(CardShape)
            .background(colorScheme.surfaceContainerLow, CardShape)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f), CardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Spend by Tag",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurface,
        )

        breakdowns.forEach { item ->
            val isSelected = selectedTag?.equals(item.tagName, ignoreCase = true) == true
            val pct = (item.percentage * 100f).toInt()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MonthCellShape)
                    .background(
                        if (isSelected) colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else Color.Transparent,
                    )
                    .clickable { onTagClick(item.tagName) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = TagIcons.getIcon(item.tagName),
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${item.tagName} (${item.expenseCount})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${formatCurrency(item.totalAmount, currencySymbol)} • $pct%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(BarTrackShape)
                        .background(colorScheme.surfaceContainerHigh),
                ) {
                    val barFraction = if (item.percentage <= 0f) 0f else item.percentage.coerceIn(0.02f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFraction)
                            .fillMaxHeight()
                            .background(colorScheme.primary, BarTrackShape),
                    )
                }

                if (item.budget != null) {
                    val left = item.budget - item.totalAmount
                    Text(
                        text = if (left >= 0.0) {
                            "Budget ${formatCurrency(item.budget, currencySymbol)} • ${formatCurrency(left, currencySymbol)} left"
                        } else {
                            "Budget ${formatCurrency(item.budget, currencySymbol)} • Over by ${formatCurrency(-left, currencySymbol)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (left >= 0.0) colorScheme.onSurfaceVariant else colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun SubcategoryBreakdownCard(
    breakdowns: List<SubcategorySpendBreakdown>,
    selectedSubcategoryId: Int?,
    currencySymbol: String,
    isDark: Boolean,
    onSubcategoryClick: (SubcategorySpendBreakdown) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(CardShape)
            .background(colorScheme.surfaceContainerLow, CardShape)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f), CardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Spend by Subcategory",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurface,
        )

        breakdowns.forEach { item ->
            val catColor = getCategoryColor(item.iconName)
            val tintColor = catColor.contentColor(isDark)
            val containerBg = catColor.containerColor(isDark)
            val isSelected = selectedSubcategoryId == item.subcategoryId
            val pct = (item.percentage * 100f).toInt()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MonthCellShape)
                    .background(
                        if (isSelected) containerBg.copy(alpha = 0.45f)
                        else Color.Transparent,
                    )
                    .clickable { onSubcategoryClick(item) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${item.categoryName} • ${item.subcategoryName} (${item.expenseCount})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${formatCurrency(item.totalAmount, currencySymbol)} • $pct%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = tintColor,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(BarTrackShape)
                        .background(colorScheme.surfaceContainerHigh),
                ) {
                    val barFraction = if (item.percentage <= 0f) 0f else item.percentage.coerceIn(0.02f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFraction)
                            .fillMaxHeight()
                            .background(tintColor, BarTrackShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthBreakdownCard(
    breakdowns: List<MonthSpendBreakdown>,
    currencySymbol: String,
    monthFormatter: DateTimeFormatter,
) {
    val colorScheme = MaterialTheme.colorScheme
    val maxAmount = remember(breakdowns) { breakdowns.maxOfOrNull { it.totalAmount } ?: 1.0 }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(CardShape)
            .background(colorScheme.surfaceContainerLow, CardShape)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f), CardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Monthly Breakdown",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurface,
        )

        breakdowns.forEach { item ->
            val ratio = if (maxAmount > 0.0 && item.totalAmount > 0.0) {
                (item.totalAmount / maxAmount).toFloat().coerceIn(0.03f, 1f)
            } else {
                0f
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${item.yearMonth.format(monthFormatter)} (${item.expenseCount})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = formatCurrency(item.totalAmount, currencySymbol),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.secondary,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(BarTrackShape)
                        .background(colorScheme.surfaceContainerHigh),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio)
                            .fillMaxHeight()
                            .background(colorScheme.secondary, BarTrackShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsEmptyCard(
    hasActiveSubFilters: Boolean,
    onClearFilters: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp)
            .clip(CardShape)
            .background(colorScheme.surfaceContainerLow, CardShape)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Insights,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = "No matching expenses",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (hasActiveSubFilters) {
                "No expenses match the selected filters."
            } else {
                "No expenses were logged during the selected period."
            },
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (hasActiveSubFilters) {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(onClick = onClearFilters) {
                Text("Reset Filters")
            }
        }
    }
}

@Composable
private fun MultiMonthPickerDialog(
    initialSelectedMonths: Set<YearMonth>,
    currentMonth: YearMonth,
    monthsWithSpend: Map<YearMonth, Double>,
    currencySymbol: String,
    onApply: (Set<YearMonth>) -> Unit,
    onDismiss: () -> Unit,
) {
    var displayYear by remember {
        mutableIntStateOf(initialSelectedMonths.maxOrNull()?.year ?: currentMonth.year)
    }
    var draftSelection by remember { mutableStateOf(initialSelectedMonths) }
    val colorScheme = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "Select Months",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { displayYear-- }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Year")
                    }
                    Text(
                        text = displayYear.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = { displayYear++ }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Year")
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    for (row in 0 until 4) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            for (col in 0 until 3) {
                                val monthNum = row * 3 + col + 1
                                val ym = YearMonth.of(displayYear, monthNum)
                                val isSelected = ym in draftSelection
                                val spend = monthsWithSpend[ym] ?: 0.0
                                val spendText = if (spend > 0.0) formatCompactSpend(spend, currencySymbol) else "-"

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(MonthCellShape)
                                        .background(
                                            color = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerLow,
                                            shape = MonthCellShape,
                                        )
                                        .border(
                                            border = if (isSelected) {
                                                BorderStroke(1.5.dp, colorScheme.primary)
                                            } else {
                                                BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f))
                                            },
                                            shape = MonthCellShape,
                                        )
                                        .clickable {
                                            draftSelection = if (isSelected) {
                                                draftSelection - ym
                                            } else {
                                                draftSelection + ym
                                            }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = colorScheme.primary,
                                                    modifier = Modifier.size(12.dp),
                                                )
                                            }
                                            Text(
                                                text = ANALYTICS_MONTH_LABELS[monthNum - 1],
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                            )
                                        }
                                        Text(
                                            text = spendText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (spend > 0.0) colorScheme.primary else colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(
                        onClick = {
                            displayYear = currentMonth.year
                            draftSelection = setOf(currentMonth)
                        },
                    ) {
                        Text("Current")
                    }
                    TextButton(
                        onClick = {
                            val yearMonths = (1..12).map { YearMonth.of(displayYear, it) }.toSet()
                            draftSelection += yearMonths
                        },
                    ) {
                        Text("All $displayYear")
                    }
                    TextButton(
                        onClick = { draftSelection = emptySet() },
                    ) {
                        Text("Clear")
                    }
                }

                Text(
                    text = if (draftSelection.isEmpty()) {
                        "Select at least 1 month"
                    } else {
                        "${draftSelection.size} ${if (draftSelection.size == 1) "month" else "months"} selected"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                enabled = draftSelection.isNotEmpty(),
                onClick = { onApply(draftSelection) },
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun ExpandableFilterSelectorCard(
    title: String,
    selectedLabel: String,
    isFiltered: Boolean,
    expanded: Boolean,
    leadingIcon: ImageVector,
    accentTint: Color,
    accentContainer: Color,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "selector_arrow_$title",
    )
    val borderColor = if (isFiltered || expanded) {
        accentTint.copy(alpha = 0.45f)
    } else {
        colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SelectorCardShape)
            .background(colorScheme.surfaceContainerLow, SelectorCardShape)
            .border(1.dp, borderColor, SelectorCardShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (isFiltered) accentContainer else colorScheme.surfaceContainerHigh,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (isFiltered) accentTint else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isFiltered) FontWeight.Bold else FontWeight.Medium,
                    color = if (isFiltered) accentTint else colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = arrowRotation },
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    color = colorScheme.outlineVariant.copy(alpha = 0.35f),
                )
                content()
            }
        }
    }
}

@Composable
private fun FilterSelectorOptionRow(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    tint: Color,
    containerBg: Color,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MonthCellShape)
            .background(if (isSelected) containerBg.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) containerBg else colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) tint else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) tint else colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Selected",
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
