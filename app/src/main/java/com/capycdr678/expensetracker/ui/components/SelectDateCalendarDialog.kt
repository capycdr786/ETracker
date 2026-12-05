@file:Suppress("NewApi")

package com.capycdr678.expensetracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.capycdr678.expensetracker.ui.theme.DoneBadgeContainerDark
import com.capycdr678.expensetracker.ui.theme.DoneBadgeContainerLight
import com.capycdr678.expensetracker.ui.theme.DoneBadgeContentDark
import com.capycdr678.expensetracker.ui.theme.DoneBadgeContentLight
import com.capycdr678.expensetracker.ui.theme.ExpenseTrackerTheme
import com.capycdr678.expensetracker.ui.theme.isAppDarkTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.WeekFields

private val CalendarCellShape = RoundedCornerShape(12.dp)
private val CalendarDialogShape = RoundedCornerShape(28.dp)
private val CalendarGreenBorderColor = Color(0xFF22C55E)
private val CalendarGreenBorderStroke = BorderStroke(1.5.dp, CalendarGreenBorderColor)
private val CalendarSelectedSpendBg = Color(0xFF15803D)
private val CalendarBadgeTextStyle = TextStyle(
    fontSize = 7.5.sp,
    fontWeight = FontWeight.Bold,
)
private val CalendarDayBoldStyle = TextStyle(
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
)
private val CalendarDayNormalStyle = TextStyle(
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
)

@Composable
fun SelectDateCalendarDialog(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dailySpendByDate: Map<LocalDate, Double> = emptyMap(),
    currencySymbol: String = "₹",
) {
    var currentYearMonth by remember(selectedDate) {
        mutableStateOf(YearMonth.from(selectedDate))
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = CalendarDialogShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                val locale = LocalConfiguration.current.locales[0]
                val monthYearFormatter = remember(locale) {
                    DateTimeFormatter.ofPattern("MMMM yyyy", locale)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = currentYearMonth.format(monthYearFormatter),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { currentYearMonth = currentYearMonth.minusMonths(1) },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                                contentDescription = "Previous Month",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { currentYearMonth = currentYearMonth.plusMonths(1) },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                                contentDescription = "Next Month",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
                val daysOfWeek = remember(firstDayOfWeek) {
                    DayOfWeek.entries.let { days ->
                        val shift = days.indexOf(firstDayOfWeek)
                        days.drop(shift) + days.take(shift)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    daysOfWeek.forEach { dayOfWeek ->
                        Text(
                            text = dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val firstOfMonth = currentYearMonth.atDay(1)
                val daysInMonth = currentYearMonth.lengthOfMonth()
                val firstDayOfWeekInMonth = firstOfMonth.dayOfWeek
                val emptySlots = (((firstDayOfWeekInMonth.value - firstDayOfWeek.value) % 7) + 7) % 7
                val totalCells = emptySlots + daysInMonth
                val numRows = (totalCells + 6) / 7

                val today = rememberToday()
                val isDark = isAppDarkTheme()
                val greenBg = if (isDark) DoneBadgeContainerDark else DoneBadgeContainerLight
                val greenText = if (isDark) DoneBadgeContentDark else DoneBadgeContentLight
                val greenBadgeBg = if (isDark) CalendarGreenBorderColor else CalendarSelectedSpendBg
                val greenBadgeText = if (isDark) Color(0xFF052E16) else Color.White
                val primaryColor = MaterialTheme.colorScheme.primary
                val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer
                val primaryContainerSoft = remember(primaryContainerColor) {
                    primaryContainerColor.copy(alpha = 0.4f)
                }
                val todayBorderStroke = remember(primaryColor) { BorderStroke(1.dp, primaryColor) }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (rowIndex in 0 until numRows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (colIndex in 0..6) {
                                val cellIndex = (rowIndex * 7) + colIndex
                                val dayNumber = (cellIndex - emptySlots) + 1

                                if (dayNumber in 1..daysInMonth) {
                                    val date = currentYearMonth.atDay(dayNumber)
                                    val totalSpend = dailySpendByDate[date] ?: 0.0
                                    val isSelected = (date == selectedDate)
                                    val isToday = (date == today)
                                    val hasSpend = totalSpend > 0.0

                                    val containerColor = when {
                                        hasSpend && isSelected -> CalendarSelectedSpendBg
                                        hasSpend -> greenBg
                                        isSelected -> primaryColor
                                        isToday -> primaryContainerSoft
                                        else -> Color.Transparent
                                    }

                                    val borderStroke = when {
                                        hasSpend -> CalendarGreenBorderStroke
                                        isToday && !isSelected -> todayBorderStroke
                                        else -> null
                                    }

                                    val textColor = when {
                                        hasSpend && isSelected -> Color.White
                                        hasSpend -> greenText
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isToday -> primaryColor
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }

                                    val cellModifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CalendarCellShape)
                                        .background(containerColor, CalendarCellShape)
                                        .let { mod ->
                                            if (borderStroke != null) mod.border(borderStroke, CalendarCellShape) else mod
                                        }
                                        .clickable {
                                            onDateSelected(date)
                                            onDismiss()
                                        }

                                    Box(
                                        modifier = cellModifier,
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (hasSpend) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(top = 2.dp, end = 2.dp)
                                                    .background(
                                                        color = if (isSelected) Color.White else greenBadgeBg,
                                                        shape = CircleShape,
                                                    )
                                                    .padding(horizontal = 3.dp, vertical = 0.5.dp),
                                            ) {
                                                Text(
                                                    text = formatCompactSpend(totalSpend, currencySymbol),
                                                    style = CalendarBadgeTextStyle,
                                                    color = if (isSelected) CalendarSelectedSpendBg else greenBadgeText,
                                                )
                                            }
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = dayNumber.toString(),
                                                style = if (isSelected || hasSpend || isToday) {
                                                    CalendarDayBoldStyle
                                                } else {
                                                    CalendarDayNormalStyle
                                                },
                                                color = textColor,
                                            )

                                            if (hasSpend) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .background(
                                                            color = if (isSelected) Color.White else CalendarGreenBorderColor,
                                                            shape = CircleShape,
                                                        ),
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            val today = LocalDate.now()
                            currentYearMonth = YearMonth.from(today)
                            onDateSelected(today)
                            onDismiss()
                        },
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SelectDateCalendarDialogPreview() {
    ExpenseTrackerTheme {
        SelectDateCalendarDialog(
            selectedDate = LocalDate.now(),
            dailySpendByDate = mapOf(
                LocalDate.now() to 45.50,
                LocalDate.now().plusDays(2) to 12.00,
                LocalDate.now().minusDays(5) to 150.00,
            ),
            onDateSelected = {},
            onDismiss = {},
        )
    }
}
