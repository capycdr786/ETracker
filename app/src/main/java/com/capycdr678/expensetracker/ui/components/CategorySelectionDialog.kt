@file:Suppress("NewApi")

package com.capycdr678.expensetracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.ui.theme.ExpenseTrackerTheme
import com.capycdr678.expensetracker.ui.theme.getCategoryColor
import com.capycdr678.expensetracker.ui.theme.isAppDarkTheme

@Composable
fun CategorySelectorBox(
    selectedCategory: Category?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedSubcategory: Subcategory? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (selectedCategory != null) {
                    val catColor = getCategoryColor(selectedCategory.iconName)
                    Surface(
                        shape = CircleShape,
                        color = catColor.containerColor(),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = CategoryIcons.getIcon(selectedCategory.iconName),
                                contentDescription = null,
                                tint = catColor.contentColor(),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (selectedSubcategory != null) {
                            "${selectedCategory.name} • ${selectedSubcategory.name}"
                        } else {
                            selectedCategory.name
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = CategoryIcons.getIcon(null),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Select Category",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = "Select Category Dropdown",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun CategorySelectionDialog(
    categories: List<Category>,
    selectedCategoryId: Int?,
    onCategorySelected: (Category) -> Unit,
    onDismissRequest: () -> Unit,
    subcategoriesByCategoryId: Map<Int, List<Subcategory>> = emptyMap(),
    selectedSubcategoryId: Int? = null,
    onSubcategorySelected: ((Category, Subcategory?) -> Unit)? = null,
) {
    var searchQuery by remember { mutableStateOf("") }
    var expandedCategoryId by remember(selectedCategoryId) { mutableStateOf(selectedCategoryId) }

    val trimmedQuery = searchQuery.trim()
    val filteredCategories = remember(categories, subcategoriesByCategoryId, trimmedQuery) {
        if (trimmedQuery.isBlank()) {
            categories
        } else {
            categories.filter { cat ->
                cat.name.contains(trimmedQuery, ignoreCase = true) ||
                    subcategoriesByCategoryId[cat.id].orEmpty().any {
                        it.name.contains(trimmedQuery, ignoreCase = true)
                    }
            }
        }
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Select Category",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search categories or items...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Clear Search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (filteredCategories.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No categories found",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val isDark = isAppDarkTheme()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(
                            items = filteredCategories,
                            key = { it.id },
                            contentType = { "category_item" }
                        ) { category ->
                            val isSelected = selectedCategoryId == category.id
                            val catColor = getCategoryColor(category.iconName)
                            val allSubs = subcategoriesByCategoryId[category.id].orEmpty()
                            val matchingSubs = remember(allSubs, trimmedQuery, category.name) {
                                if (trimmedQuery.isBlank() || category.name.contains(trimmedQuery, ignoreCase = true)) {
                                    allSubs
                                } else {
                                    allSubs.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
                                }
                            }
                            val hasSubs = onSubcategorySelected != null && allSubs.isNotEmpty()
                            val isExpanded = hasSubs && (
                                expandedCategoryId == category.id ||
                                    (trimmedQuery.isNotBlank() && matchingSubs.isNotEmpty())
                                )

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (hasSubs) {
                                                expandedCategoryId = if (expandedCategoryId == category.id) null else category.id
                                            } else {
                                                onCategorySelected(category)
                                                onSubcategorySelected?.invoke(category, null)
                                                onDismissRequest()
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = catColor.containerColor(isDark),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = CategoryIcons.getIcon(category.iconName),
                                                    contentDescription = null,
                                                    tint = catColor.contentColor(isDark),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(14.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = category.name,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (hasSubs) {
                                                Text(
                                                    text = if (allSubs.size == 1) "1 subcategory" else "${allSubs.size} subcategories",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        if (hasSubs) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }

                                if (isExpanded) {
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 52.dp, end = 8.dp, bottom = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FilterChip(
                                            selected = isSelected && selectedSubcategoryId == null,
                                            onClick = {
                                                onCategorySelected(category)
                                                onSubcategorySelected(category, null)
                                                onDismissRequest()
                                            },
                                            label = { Text("General") },
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        matchingSubs.forEach { sub ->
                                            val isSubSelected = isSelected && selectedSubcategoryId == sub.id
                                            FilterChip(
                                                selected = isSubSelected,
                                                onClick = {
                                                    onCategorySelected(category)
                                                    onSubcategorySelected(category, sub)
                                                    onDismissRequest()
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
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CategorySelectionDialogPreview() {
    ExpenseTrackerTheme {
        CategorySelectionDialog(
            categories = listOf(
                Category(id = 1, name = "Food", color = 0, iconName = "food"),
                Category(id = 2, name = "Transport", color = 0, iconName = "bus"),
                Category(id = 3, name = "Shopping", color = 0, iconName = "shopping")
            ),
            selectedCategoryId = 1,
            subcategoriesByCategoryId = mapOf(
                1 to listOf(
                    Subcategory(id = 1, categoryId = 1, name = "Curd"),
                    Subcategory(id = 2, categoryId = 1, name = "Fruit"),
                ),
                2 to listOf(
                    Subcategory(id = 3, categoryId = 2, name = "Metro"),
                    Subcategory(id = 4, categoryId = 2, name = "Bus"),
                )
            ),
            selectedSubcategoryId = 1,
            onCategorySelected = {},
            onSubcategorySelected = { _, _ -> },
            onDismissRequest = {}
        )
    }
}
