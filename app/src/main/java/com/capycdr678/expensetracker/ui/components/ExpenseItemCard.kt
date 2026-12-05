package com.capycdr678.expensetracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capycdr678.expensetracker.data.models.Expense
import com.capycdr678.expensetracker.ui.screens.formatCurrency
import com.capycdr678.expensetracker.ui.theme.ExpenseTrackerTheme
import com.capycdr678.expensetracker.ui.theme.getCategoryColor
import com.capycdr678.expensetracker.ui.theme.isAppDarkTheme

private val ExpenseCardShape = RoundedCornerShape(16.dp)
private val ExpenseChipShape = RoundedCornerShape(8.dp)

private val ExpenseTitleTextStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 24.sp,
    fontWeight = FontWeight.SemiBold,
)
private val ExpenseAmountTextStyle = TextStyle(
    fontSize = 17.sp,
    lineHeight = 24.sp,
    fontWeight = FontWeight.Bold,
)
private val ExpenseChipTextStyle = TextStyle(
    fontSize = 11.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight.SemiBold,
)

@Composable
fun ExpenseItemCard(
    expense: Expense,
    categoryName: String,
    modifier: Modifier = Modifier,
    onOpenOptions: (() -> Unit)? = null,
    categoryIconName: String = "default",
    subcategoryName: String? = null,
    currencySymbol: String = "₹",
    haptic: HapticFeedback = LocalHapticFeedback.current,
    isDark: Boolean = isAppDarkTheme(),
) {
    val formattedAmount = remember(currencySymbol, expense.amount) {
        formatCurrency(expense.amount, currencySymbol)
    }
    val colorScheme = MaterialTheme.colorScheme
    val cardModifier = modifier
        .fillMaxWidth()
        .clip(ExpenseCardShape)
        .background(colorScheme.surfaceContainerLow, ExpenseCardShape)
        .border(1.dp, colorScheme.outlineVariant, ExpenseCardShape)
        .let { base ->
            if (onOpenOptions != null) {
                base.combinedClickable(
                    onClick = onOpenOptions,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenOptions()
                    },
                )
            } else {
                base
            }
        }
        .padding(horizontal = 16.dp, vertical = 14.dp)

    Column(modifier = cardModifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = expense.title,
                style = ExpenseTitleTextStyle,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Spacer(modifier = Modifier.width(8.dp))
            TagBadge(tag = expense.tag)
        }

        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CategoryChip(
                categoryName = categoryName,
                iconName = categoryIconName,
                isDark = isDark,
            )
            if (!subcategoryName.isNullOrBlank()) {
                SubcategoryChip(
                    subcategoryName = subcategoryName,
                    iconName = categoryIconName,
                    isDark = isDark,
                )
            }
        }

        if (expense.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = expense.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Amount",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )

            Text(
                text = formattedAmount,
                style = ExpenseAmountTextStyle,
                color = colorScheme.primary,
            )
        }
    }
}

@Composable
fun TagBadge(
    tag: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val badgeBg = remember(colorScheme.tertiaryContainer) {
        colorScheme.tertiaryContainer.copy(alpha = 0.7f)
    }
    Row(
        modifier = modifier
            .background(badgeBg, ExpenseChipShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = TagIcons.getIcon(tag),
            contentDescription = null,
            tint = colorScheme.onTertiaryContainer,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = tag,
            style = ExpenseChipTextStyle,
            color = colorScheme.onTertiaryContainer,
            maxLines = 1,
        )
    }
}

@Composable
fun CategoryChip(
    categoryName: String,
    modifier: Modifier = Modifier,
    iconName: String = "default",
    isDark: Boolean = isAppDarkTheme(),
) {
    val categoryColor = getCategoryColor(iconName)
    val containerColor = categoryColor.containerColor(isDark)
    val contentColor = categoryColor.contentColor(isDark)

    Row(
        modifier = modifier
            .background(containerColor, ExpenseChipShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = CategoryIcons.getIcon(iconName),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = categoryName,
            style = ExpenseChipTextStyle,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SubcategoryChip(
    subcategoryName: String,
    modifier: Modifier = Modifier,
    iconName: String = "default",
    isDark: Boolean = isAppDarkTheme(),
) {
    val categoryColor = getCategoryColor(iconName)
    val contentColor = categoryColor.contentColor(isDark)
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .border(1.dp, contentColor.copy(alpha = 0.35f), ExpenseChipShape)
            .background(colorScheme.surfaceContainerHigh, ExpenseChipShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Label,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = subcategoryName,
            style = ExpenseChipTextStyle,
            color = colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(name = "Light Theme", showBackground = true)
@Composable
fun ExpenseItemCardPreview() {
    ExpenseTrackerTheme(darkTheme = false) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExpenseItemCard(
                expense = Expense(
                    id = 1,
                    title = "Grocery Shopping",
                    amount = 54.20,
                    date = System.currentTimeMillis(),
                    categoryId = 1,
                    notes = "Supermarket groceries for the week",
                    tag = "Daily"
                ),
                categoryName = "Food",
                subcategoryName = "Groceries",
                categoryIconName = "food",
                onOpenOptions = {},
            )
        }
    }
}
