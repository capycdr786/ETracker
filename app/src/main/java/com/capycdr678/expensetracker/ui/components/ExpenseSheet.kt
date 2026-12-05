@file:Suppress("NewApi")

package com.capycdr678.expensetracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Expense
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.ui.theme.ExpenseTrackerTheme
import com.capycdr678.expensetracker.ui.theme.getCategoryColor
import com.capycdr678.expensetracker.ui.theme.isAppDarkTheme
import com.capycdr678.expensetracker.ui.viewmodel.toLocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.time.Duration.Companion.milliseconds

internal fun parseStrictAmount(input: String): Double? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return null
    for (ch in trimmed) {
        if (!ch.isDigit() && ch != '.') return null
    }
    return trimmed.toDoubleOrNull()?.takeIf { it.isFinite() }
}

internal fun formatAmountForInput(amount: Double): String {
    if (!amount.isFinite()) return ""
    if (amount % 1.0 == 0.0) {
        return BigDecimal.valueOf(amount).toBigInteger().toString()
    }
    return BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseSheet(
    expenseToEdit: Expense? = null,
    categories: List<Category> = emptyList(),
    subcategoriesByCategoryId: Map<Int, List<Subcategory>> = emptyMap(),
    availableTags: List<String> = listOf("Daily"),
    selectedTagFilter: String? = "Daily",
    defaultDate: LocalDate = LocalDate.now(),
    onSave: (title: String, amount: Double, date: LocalDate, categoryId: Int?, subcategoryId: Int?, notes: String, tag: String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    currencySymbol: String = "₹",
) {
    val activeTag = remember(selectedTagFilter) {
        if (selectedTagFilter.isNullOrBlank() ||
            selectedTagFilter.equals("Monthly", ignoreCase = true) ||
            selectedTagFilter.equals("Monthly Total", ignoreCase = true) ||
            selectedTagFilter.equals("All", ignoreCase = true) ||
            selectedTagFilter.equals("All Tags", ignoreCase = true)
        ) {
            "Daily"
        } else {
            selectedTagFilter
        }
    }
    var title by remember(expenseToEdit) { mutableStateOf(expenseToEdit?.title ?: "") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var amountText by remember(expenseToEdit) {
        val initial = expenseToEdit?.amount?.let(::formatAmountForInput) ?: ""
        mutableStateOf(initial)
    }
    var notes by remember(expenseToEdit) { mutableStateOf(expenseToEdit?.notes ?: "") }
    var selectedTag by remember(expenseToEdit) {
        mutableStateOf(expenseToEdit?.tag?.takeIf { it.isNotBlank() } ?: activeTag)
    }
    var selectedCategoryId by remember(expenseToEdit) {
        mutableStateOf(expenseToEdit?.categoryId ?: categories.firstOrNull()?.id)
    }
    var selectedSubcategoryId by remember(expenseToEdit) {
        mutableStateOf(expenseToEdit?.subcategoryId)
    }
    LaunchedEffect(categories, expenseToEdit) {
        if (expenseToEdit == null && selectedCategoryId == null && categories.isNotEmpty()) {
            selectedCategoryId = categories.first().id
        }
    }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showTagMenu by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    val expenseDate = remember(expenseToEdit, defaultDate) {
        expenseToEdit?.date?.toLocalDate() ?: defaultDate
    }

    val currentCategorySubcategories = remember(selectedCategoryId, subcategoriesByCategoryId) {
        selectedCategoryId?.let { subcategoriesByCategoryId[it].orEmpty() }.orEmpty()
    }
    val selectedSubcategory = remember(selectedSubcategoryId, currentCategorySubcategories) {
        currentCategorySubcategories.find { it.id == selectedSubcategoryId }
    }

    val selectableTags = remember(availableTags, selectedTag) {
        val seen = HashSet<String>()
        buildList {
            fun addIfSelectable(tag: String) {
                val trimmed = tag.trim()
                if (trimmed.isEmpty()) return
                val lower = trimmed.lowercase()
                if (lower == "monthly" || lower == "monthly total" || lower == "all" || lower == "all tags") {
                    return
                }
                if (seen.add(lower)) {
                    add(trimmed)
                }
            }
            addIfSelectable("Daily")
            availableTags.forEach(::addIfSelectable)
            addIfSelectable(selectedTag)
        }
    }

    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale) }
    val formattedDate = remember(expenseDate, dateFormatter) { expenseDate.format(dateFormatter) }

    var isTitleError by remember { mutableStateOf(value = false) }
    var isAmountError by remember { mutableStateOf(value = false) }

    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    val isEditMode = expenseToEdit != null
    val isDark = isAppDarkTheme()

    LaunchedEffect(Unit) {
        delay(150.milliseconds)
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    fun closeSheet(onComplete: () -> Unit) {
        if (isSubmitting) return
        isSubmitting = true
        coroutineScope.launch {
            try {
                sheetState.hide()
            } catch (_: Exception) {
            } finally {
                onComplete()
            }
        }
    }

    fun performSave() {
        if (isSubmitting) return
        val trimmedTitle = title.trim()
        val parsedAmount = parseStrictAmount(amountText)

        var hasError = false
        if (trimmedTitle.isBlank()) {
            isTitleError = true
            hasError = true
        }
        if (parsedAmount == null || parsedAmount <= 0.0) {
            isAmountError = true
            hasError = true
        }

        if (!hasError && parsedAmount != null) {
            onSave(
                trimmedTitle,
                parsedAmount,
                expenseDate,
                selectedCategoryId,
                selectedSubcategory?.id,
                notes.trim(),
                selectedTag,
            )
            closeSheet(onDismiss)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = if (isEditMode) "Edit Expense" else "Log Expense",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = formattedDate,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (it.isNotBlank()) isTitleError = false
                },
                label = { Text("Title / Description *") },
                isError = isTitleError,
                supportingText = if (isTitleError) {
                    { Text("Title cannot be empty") }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                shape = RoundedCornerShape(12.dp),
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    val parsed = parseStrictAmount(it)
                    if (parsed != null && parsed > 0.0) {
                        isAmountError = false
                    }
                },
                label = { Text("Amount ($currencySymbol) *") },
                placeholder = { Text("0.00") },
                isError = isAmountError,
                supportingText = if (isAmountError) {
                    { Text("Enter a valid positive amount") }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Tag",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Box {
                FilterChip(
                    selected = true,
                    onClick = { showTagMenu = true },
                    leadingIcon = {
                        Icon(
                            imageVector = TagIcons.getIcon(selectedTag),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = {
                        Text(
                            text = selectedTag,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "Select Tag",
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                )
                DropdownMenu(
                    expanded = showTagMenu,
                    onDismissRequest = { showTagMenu = false },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    selectableTags.forEach { tagOption ->
                        val isTagSelected = tagOption.equals(selectedTag, ignoreCase = true)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = tagOption,
                                    fontWeight = if (isTagSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isTagSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = TagIcons.getIcon(tagOption),
                                    contentDescription = null,
                                    tint = if (isTagSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = if (isTagSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                selectedTag = tagOption
                                showTagMenu = false
                            },
                        )
                    }
                }
            }

            if (categories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(6.dp))

                val selectedCategory = remember(selectedCategoryId, categories) {
                    categories.find { it.id == selectedCategoryId }
                }

                CategorySelectorBox(
                    selectedCategory = selectedCategory,
                    selectedSubcategory = selectedSubcategory,
                    onClick = { showCategoryDialog = true }
                )

                if (selectedCategory != null && currentCategorySubcategories.isNotEmpty()) {
                    val catColor = getCategoryColor(selectedCategory.iconName)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Subcategory (optional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "sub_general") {
                            FilterChip(
                                selected = selectedSubcategoryId == null,
                                onClick = { selectedSubcategoryId = null },
                                label = { Text("General") },
                                shape = RoundedCornerShape(10.dp),
                            )
                        }
                        items(
                            items = currentCategorySubcategories,
                            key = { "sub_${it.id}" },
                        ) { sub ->
                            val isSubSelected = selectedSubcategoryId == sub.id
                            FilterChip(
                                selected = isSubSelected,
                                onClick = {
                                    selectedSubcategoryId = if (isSubSelected) null else sub.id
                                },
                                label = { Text(sub.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = catColor.containerColor(isDark),
                                    selectedLabelColor = catColor.contentColor(isDark),
                                ),
                                shape = RoundedCornerShape(10.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        performSave()
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isEditMode && onDelete != null) {
                    IconButton(
                        enabled = !isSubmitting,
                        onClick = { showDeleteConfirmDialog = true },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete Expense",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = !isSubmitting,
                        onClick = { closeSheet(onDismiss) },
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        enabled = !isSubmitting,
                        onClick = { performSave() },
                    ) {
                        Text(if (isEditMode) "Save" else "Save Expense")
                    }
                }
            }
        }
    }

    if (showCategoryDialog && categories.isNotEmpty()) {
        CategorySelectionDialog(
            categories = categories,
            selectedCategoryId = selectedCategoryId,
            subcategoriesByCategoryId = subcategoriesByCategoryId,
            selectedSubcategoryId = selectedSubcategoryId,
            onCategorySelected = { category ->
                if (selectedCategoryId != category.id) {
                    selectedSubcategoryId = null
                }
                selectedCategoryId = category.id
            },
            onSubcategorySelected = { category, subcategory ->
                selectedCategoryId = category.id
                selectedSubcategoryId = subcategory?.id
            },
            onDismissRequest = {
                showCategoryDialog = false
            }
        )
    }

    if (showDeleteConfirmDialog && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = "Delete Expense?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete '${expenseToEdit?.title ?: "this expense"}'?",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isSubmitting,
                    onClick = {
                        showDeleteConfirmDialog = false
                        closeSheet {
                            onDelete()
                        }
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
fun ExpenseSheetPreview() {
    ExpenseTrackerTheme {
        ExpenseSheet(
            expenseToEdit = null,
            categories = listOf(
                Category(id = 1, name = "Food", color = 0, iconName = "food"),
                Category(id = 2, name = "Transport", color = 0, iconName = "bus"),
            ),
            subcategoriesByCategoryId = mapOf(
                1 to listOf(
                    Subcategory(id = 1, categoryId = 1, name = "Curd"),
                    Subcategory(id = 2, categoryId = 1, name = "Fruit"),
                )
            ),
            onSave = { _, _, _, _, _, _, _ -> },
            onDismiss = {},
        )
    }
}
