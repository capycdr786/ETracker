@file:Suppress("NewApi")

package com.capycdr678.expensetracker.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Expense
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.ui.components.EmptyExpenseState
import com.capycdr678.expensetracker.ui.components.ExpenseItemCard
import com.capycdr678.expensetracker.ui.components.ExpenseOptionsSheet
import com.capycdr678.expensetracker.ui.components.ExpenseSheet
import com.capycdr678.expensetracker.ui.components.HeaderCalendarBar
import com.capycdr678.expensetracker.ui.components.HorizontalDateSelector
import com.capycdr678.expensetracker.ui.components.rememberWeightedFlingBehavior
import com.capycdr678.expensetracker.ui.theme.ExpenseTrackerTheme
import com.capycdr678.expensetracker.ui.theme.isAppDarkTheme
import com.capycdr678.expensetracker.ui.viewmodel.ExpenseViewModel
import com.capycdr678.expensetracker.ui.viewmodel.toEpochMillis
import java.time.LocalDate
import java.util.Locale

private val ExpenseCardItemModifier = Modifier
    .padding(horizontal = 20.dp, vertical = 6.dp)
    .fillMaxWidth()

private val SummaryCardShape = RoundedCornerShape(16.dp)

internal fun formatCurrency(amount: Double, currencySymbol: String): String =
    if (amount < 0.0) {
        String.format(Locale.US, "-%s%.2f", currencySymbol, -amount)
    } else {
        String.format(Locale.US, "%s%.2f", currencySymbol, amount)
    }

@Composable
fun DashboardScreen(
    viewModel: ExpenseViewModel,
    onNavigateToConfig: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToAnalytics: () -> Unit = {},
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val dailySpendByDate by viewModel.dailySpendByDate.collectAsState()
    val selectedDateExpenses by viewModel.selectedDateExpenses.collectAsState()
    val allCategories by viewModel.allCategories.collectAsState()
    val allSubcategories by viewModel.allSubcategories.collectAsState()
    val subcategoriesByCategoryId by viewModel.subcategoriesByCategoryId.collectAsState()
    val activeMonthTags by viewModel.activeMonthTags.collectAsState()
    val selectedTagFilter by viewModel.selectedTagFilter.collectAsState()
    val remainingBudget by viewModel.remainingBudget.collectAsState()
    val todaySpend by viewModel.todaySpend.collectAsState()
    val currencySymbol by viewModel.currencySymbol.collectAsState()

    DashboardScreenContent(
        selectedDate = selectedDate,
        dailySpendByDate = dailySpendByDate,
        selectedDateExpenses = selectedDateExpenses,
        allCategories = allCategories,
        allSubcategories = allSubcategories,
        subcategoriesByCategoryId = subcategoriesByCategoryId,
        availableTags = activeMonthTags,
        selectedTagFilter = selectedTagFilter,
        remainingBudget = remainingBudget,
        todaySpend = todaySpend,
        currencySymbol = currencySymbol,
        onDateSelected = viewModel::setSelectedDate,
        onTagFilterSelected = viewModel::setSelectedTagFilter,
        onNavigateToAnalytics = onNavigateToAnalytics,
        onNavigateToConfig = onNavigateToConfig,
        onSaveExpense = remember(viewModel) {
            { title, amount, date, categoryId, subcategoryId, notes, tag ->
                viewModel.insertExpense(
                    Expense(
                        title = title,
                        amount = amount,
                        date = date.toEpochMillis(),
                        categoryId = categoryId,
                        subcategoryId = subcategoryId,
                        notes = notes,
                        tag = tag
                    )
                )
            }
        },
        onUpdateExpense = viewModel::updateExpense,
        onDeleteExpense = viewModel::deleteExpense,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreenContent(
    selectedDate: LocalDate,
    dailySpendByDate: Map<LocalDate, Double>,
    selectedDateExpenses: List<Expense>,
    allCategories: List<Category>,
    remainingBudget: Double,
    todaySpend: Double,
    onDateSelected: (LocalDate) -> Unit,
    onNavigateToConfig: () -> Unit,
    onSaveExpense: (String, Double, LocalDate, Int?, Int?, String, String) -> Unit,
    onUpdateExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    modifier: Modifier = Modifier,
    allSubcategories: List<Subcategory> = emptyList(),
    subcategoriesByCategoryId: Map<Int, List<Subcategory>> = emptyMap(),
    availableTags: List<String> = listOf("Daily"),
    selectedTagFilter: String? = "Daily",
    onTagFilterSelected: (String?) -> Unit = {},
    onNavigateToAnalytics: () -> Unit = {},
    currencySymbol: String = "₹",
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var selectedExpenseForOptions by remember { mutableStateOf<Expense?>(null) }
    var expenseToEdit by remember { mutableStateOf<Expense?>(null) }

    val categoryById = remember(allCategories) { allCategories.associateBy { it.id } }
    val subcategoryById = remember(allSubcategories) { allSubcategories.associateBy { it.id } }
    val haptic = LocalHapticFeedback.current
    val isDark = isAppDarkTheme()

    val isMonthlyView = remember(selectedTagFilter) {
        selectedTagFilter.isNullOrBlank() ||
            selectedTagFilter.equals("Monthly", ignoreCase = true) ||
            selectedTagFilter.equals("Monthly Total", ignoreCase = true) ||
            selectedTagFilter.equals("All", ignoreCase = true) ||
            selectedTagFilter.equals("All Tags", ignoreCase = true)
    }

    val availableBudgetText = remember(currencySymbol, remainingBudget) {
        formatCurrency(remainingBudget, currencySymbol)
    }
    val dayTotalText = remember(currencySymbol, todaySpend) {
        formatCurrency(todaySpend, currencySymbol)
    }

    Scaffold(
        topBar = {
            HeaderCalendarBar(
                selectedDate = selectedDate,
                onDateSelected = onDateSelected,
                dailySpendByDate = dailySpendByDate,
                selectedTagFilter = selectedTagFilter,
                availableTags = availableTags,
                onTagFilterSelected = onTagFilterSelected,
                onNavigateToAnalytics = onNavigateToAnalytics,
                onNavigateToConfig = onNavigateToConfig,
                currencySymbol = currencySymbol,
            )
        },
        floatingActionButton = {
            if (!isMonthlyView) {
                FloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Expense",
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                ),
        ) {
            HorizontalDateSelector(
                selectedDate = selectedDate,
                onDateSelected = onDateSelected,
                dailySpendByDate = dailySpendByDate,
                currencySymbol = currencySymbol,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardSummaryCard(
                    title = "Available Budget",
                    value = availableBudgetText,
                    modifier = Modifier.weight(1f)
                )
                DashboardSummaryCard(
                    title = "Day Total",
                    value = dayTotalText,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isMonthlyView) "Expenses (Monthly)" else "Expenses ($selectedTagFilter)",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                val count = selectedDateExpenses.size
                val summaryText = remember(count, currencySymbol, todaySpend) {
                    when (count) {
                        0 -> "0 expenses"
                        1 -> "1 expense • ${formatCurrency(todaySpend, currencySymbol)}"
                        else -> "$count expenses • ${formatCurrency(todaySpend, currencySymbol)}"
                    }
                }

                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (selectedDateExpenses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding()),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyExpenseState()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    flingBehavior = rememberWeightedFlingBehavior(),
                    contentPadding = PaddingValues(
                        bottom = innerPadding.calculateBottomPadding() + if (isMonthlyView) 16.dp else 80.dp,
                    ),
                ) {
                    items(
                        items = selectedDateExpenses,
                        key = { it.id },
                        contentType = { "expense" },
                    ) { expense ->
                        val category = categoryById[expense.categoryId]
                        val categoryName = category?.name ?: "Uncategorized"
                        val categoryIconName = category?.iconName ?: "default"
                        val subcategoryName = expense.subcategoryId?.let { subId ->
                            subcategoryById[subId]?.takeIf { it.categoryId == expense.categoryId }?.name
                        }
                        ExpenseItemCard(
                            expense = expense,
                            categoryName = categoryName,
                            categoryIconName = categoryIconName,
                            subcategoryName = subcategoryName,
                            onOpenOptions = remember(expense) {
                                { selectedExpenseForOptions = expense }
                            },
                            currencySymbol = currencySymbol,
                            haptic = haptic,
                            isDark = isDark,
                            modifier = ExpenseCardItemModifier,
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        ExpenseSheet(
            expenseToEdit = null,
            categories = allCategories,
            subcategoriesByCategoryId = subcategoriesByCategoryId,
            availableTags = availableTags,
            selectedTagFilter = selectedTagFilter,
            defaultDate = selectedDate,
            currencySymbol = currencySymbol,
            onSave = { title, amount, date, categoryId, subcategoryId, notes, tag ->
                onSaveExpense(title, amount, date, categoryId, subcategoryId, notes, tag)
            },
            onDismiss = { showAddSheet = false },
        )
    }

    selectedExpenseForOptions?.let { expense ->
        val category = categoryById[expense.categoryId]
        val categoryName = category?.name ?: "Uncategorized"
        val categoryIconName = category?.iconName ?: "default"
        val subcategoryName = expense.subcategoryId?.let { subId ->
            subcategoryById[subId]?.takeIf { it.categoryId == expense.categoryId }?.name
        }
        ExpenseOptionsSheet(
            expense = expense,
            categoryName = categoryName,
            categoryIconName = categoryIconName,
            subcategoryName = subcategoryName,
            currencySymbol = currencySymbol,
            onDismiss = { selectedExpenseForOptions = null },
            onEditExpense = {
                expenseToEdit = expense
                selectedExpenseForOptions = null
            },
            onDeleteExpense = {
                onDeleteExpense(expense)
                selectedExpenseForOptions = null
            },
        )
    }

    expenseToEdit?.let { expense ->
        ExpenseSheet(
            expenseToEdit = expense,
            categories = allCategories,
            subcategoriesByCategoryId = subcategoriesByCategoryId,
            availableTags = availableTags,
            selectedTagFilter = selectedTagFilter,
            defaultDate = selectedDate,
            currencySymbol = currencySymbol,
            onSave = { title, amount, _, categoryId, subcategoryId, notes, tag ->
                onUpdateExpense(
                    expense.copy(
                        title = title,
                        amount = amount,
                        date = expense.date,
                        categoryId = categoryId,
                        subcategoryId = subcategoryId,
                        notes = notes,
                        tag = tag
                    )
                )
                expenseToEdit = null
            },
            onDelete = {
                onDeleteExpense(expense)
                expenseToEdit = null
            },
            onDismiss = { expenseToEdit = null },
        )
    }
}

@Composable
fun DashboardSummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = SummaryCardShape,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardScreenPreview() {
    ExpenseTrackerTheme {
        DashboardScreenContent(
            selectedDate = LocalDate.now(),
            dailySpendByDate = mapOf(
                LocalDate.now() to 37.50,
                LocalDate.now().plusDays(1) to 15.00,
            ),
            selectedDateExpenses = listOf(
                Expense(id = 1, title = "Lunch", amount = 15.50, date = System.currentTimeMillis(), categoryId = 1, notes = "Cafe", tag = "Daily"),
                Expense(id = 2, title = "Taxi", amount = 22.00, date = System.currentTimeMillis(), categoryId = 2, notes = "Uber to work", tag = "Hometown"),
            ),
            allCategories = listOf(
                Category(id = 1, name = "Food", color = 0, iconName = "food"),
                Category(id = 2, name = "Transport", color = 0, iconName = "bus"),
            ),
            remainingBudget = 450.00,
            todaySpend = 37.50,
            onDateSelected = {},
            onNavigateToConfig = {},
            onSaveExpense = { _, _, _, _, _, _, _ -> },
            onUpdateExpense = {},
            onDeleteExpense = {},
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun DashboardScreenDarkPreview() {
    ExpenseTrackerTheme {
        DashboardScreenContent(
            selectedDate = LocalDate.now(),
            dailySpendByDate = mapOf(
                LocalDate.now() to 15.50,
            ),
            selectedDateExpenses = listOf(
                Expense(id = 1, title = "Lunch", amount = 15.50, date = System.currentTimeMillis(), categoryId = 1, notes = "Cafe", tag = "Daily"),
            ),
            allCategories = listOf(
                Category(id = 1, name = "Food", color = 0, iconName = "food"),
            ),
            remainingBudget = 450.00,
            todaySpend = 15.50,
            onDateSelected = {},
            onNavigateToConfig = {},
            onSaveExpense = { _, _, _, _, _, _, _ -> },
            onUpdateExpense = {},
            onDeleteExpense = {},
        )
    }
}
