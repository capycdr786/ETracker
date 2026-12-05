@file:Suppress("NewApi")

package com.capycdr678.expensetracker.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capycdr678.expensetracker.ui.theme.ExpenseTrackerTheme
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeaderCalendarBar(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    dailySpendByDate: Map<LocalDate, Double> = emptyMap(),
    selectedTagFilter: String? = "Daily",
    availableTags: List<String> = listOf("Daily"),
    onTagFilterSelected: (String?) -> Unit = {},
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToConfig: () -> Unit = {},
    currencySymbol: String = "₹",
) {
    var showDatePickerDialog by remember { mutableStateOf(value = false) }
    var menuExpanded by remember { mutableStateOf(value = false) }
    val today = rememberToday()

    val displayedTag = when {
        selectedTagFilter.isNullOrBlank() ||
            selectedTagFilter.equals("All", ignoreCase = true) ||
            selectedTagFilter.equals("All Tags", ignoreCase = true) ||
            selectedTagFilter.equals("Monthly", ignoreCase = true) ||
            selectedTagFilter.equals("Monthly Total", ignoreCase = true) -> "Monthly"
        else -> selectedTagFilter
    }

    val customTags = remember(availableTags) {
        availableTags
            .asSequence()
            .filterNot {
                it.equals("Daily", ignoreCase = true) ||
                    it.equals("All Tags", ignoreCase = true) ||
                    it.equals("All", ignoreCase = true) ||
                    it.equals("Monthly", ignoreCase = true) ||
                    it.equals("Monthly Total", ignoreCase = true)
            }
            .distinctBy { it.lowercase() }
            .toList()
    }

    val isMonthlySelected = displayedTag.equals("Monthly", ignoreCase = true)
    val pillContainerColor = if (isMonthlySelected) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val pillContentColor = if (isMonthlySelected) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val pillBorderColor = if (isMonthlySelected) {
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (menuExpanded) 180f else 0f,
        label = "tagMenuArrowRotation",
    )

    TopAppBar(
        title = {
            Box(
                modifier = Modifier.padding(end = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Surface(
                    onClick = { menuExpanded = true },
                    shape = RoundedCornerShape(22.dp),
                    color = pillContainerColor,
                    border = BorderStroke(1.dp, pillBorderColor),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(pillContentColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = TagIcons.getIcon(displayedTag),
                                contentDescription = null,
                                tint = pillContentColor,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = displayedTag,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            ),
                            color = pillContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 120.dp),
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Select Tag Filter",
                            tint = pillContentColor,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = arrowRotation },
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier.widthIn(min = 232.dp, max = 272.dp),
                ) {
                    Text(
                        text = "VIEW",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )

                    TagFilterMenuItem(
                        title = "Daily",
                        subtitle = "Day-by-day spends",
                        iconName = "Daily",
                        isSelected = displayedTag.equals("Daily", ignoreCase = true),
                        useTertiaryAccent = false,
                        onClick = {
                            menuExpanded = false
                            onTagFilterSelected("Daily")
                        },
                    )

                    TagFilterMenuItem(
                        title = "Monthly",
                        subtitle = "All included tags",
                        iconName = "Monthly",
                        isSelected = isMonthlySelected,
                        useTertiaryAccent = true,
                        onClick = {
                            menuExpanded = false
                            onTagFilterSelected("Monthly")
                        },
                    )

                    if (customTags.isNotEmpty()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        )
                        Text(
                            text = "TAGS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                        customTags.forEach { option ->
                            val isSelected = option.equals(displayedTag, ignoreCase = true)
                            TagFilterMenuItem(
                                title = option,
                                subtitle = "Custom tag",
                                iconName = option,
                                isSelected = isSelected,
                                useTertiaryAccent = false,
                                onClick = {
                                    menuExpanded = false
                                    onTagFilterSelected(option)
                                },
                            )
                        }
                    }
                }
            }
        },
        actions = {
            IconButton(
                onClick = { onDateSelected(today) },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Today,
                    contentDescription = "Return to Today",
                    tint = if (selectedDate == today) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            IconButton(
                onClick = { showDatePickerDialog = true },
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Open Calendar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onNavigateToAnalytics,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Insights,
                    contentDescription = "Analytics",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onNavigateToConfig,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ),
        modifier = modifier,
    )

    if (showDatePickerDialog) {
        SelectDateCalendarDialog(
            selectedDate = selectedDate,
            dailySpendByDate = dailySpendByDate,
            onDateSelected = onDateSelected,
            onDismiss = { showDatePickerDialog = false },
            currencySymbol = currencySymbol,
        )
    }
}

@Composable
private fun TagFilterMenuItem(
    title: String,
    subtitle: String,
    iconName: String,
    isSelected: Boolean,
    useTertiaryAccent: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val accentBg = when {
        isSelected && useTertiaryAccent -> colorScheme.tertiaryContainer
        isSelected -> colorScheme.primaryContainer
        useTertiaryAccent -> colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        else -> colorScheme.surfaceContainerHighest
    }
    val accentFg = when {
        isSelected && useTertiaryAccent -> colorScheme.onTertiaryContainer
        isSelected -> colorScheme.onPrimaryContainer
        useTertiaryAccent -> colorScheme.tertiary
        else -> colorScheme.onSurfaceVariant
    }
    val rowBg = when {
        isSelected && useTertiaryAccent -> colorScheme.tertiaryContainer.copy(alpha = 0.35f)
        isSelected -> colorScheme.primaryContainer.copy(alpha = 0.35f)
        else -> Color.Transparent
    }

    DropdownMenuItem(
        modifier = Modifier
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg),
        onClick = onClick,
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = TagIcons.getIcon(iconName),
                    contentDescription = null,
                    tint = accentFg,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = if (isSelected) {
                        if (useTertiaryAccent) colorScheme.tertiary else colorScheme.primary
                    } else {
                        colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingIcon = if (isSelected) {
            {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = if (useTertiaryAccent) colorScheme.tertiary else colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
    )
}

@Preview(showBackground = true)
@Composable
fun HeaderCalendarBarPreview() {
    ExpenseTrackerTheme {
        HeaderCalendarBar(
            selectedDate = LocalDate.now(),
            onDateSelected = {},
            dailySpendByDate = mapOf(
                LocalDate.now() to 25.0,
                LocalDate.now().plusDays(2) to 50.0,
            ),
            selectedTagFilter = "Daily",
            availableTags = listOf("Daily", "Hometown", "Trip"),
            onTagFilterSelected = {}
        )
    }
}
