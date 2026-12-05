@file:Suppress("NewApi")

package com.capycdr678.expensetracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capycdr678.expensetracker.ui.theme.ExpenseTrackerTheme
import com.capycdr678.expensetracker.ui.theme.isAppDarkTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

internal val LocalToday = compositionLocalOf { LocalDate.now() }

@Composable
internal fun rememberToday(): LocalDate = LocalToday.current

@Immutable
private data class DateSlot(
    val date: LocalDate,
    val epochDay: Long,
    val dayLabel: String,
    val dayNumberText: String,
    val isToday: Boolean,
)

private val DateCardShape = RoundedCornerShape(20.dp)
private val DateBadgeShape = RoundedCornerShape(8.dp)
private val SpendGreenText = Color(0xFF16A34A)
private val SpendGreenBgDefault = Color(0xFF22C55E).copy(alpha = 0.12f)
private val SpendGreenBorder = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.4f))

private val DayLabelSelectedStyle = TextStyle(
    fontWeight = FontWeight.Bold,
    fontSize = 11.sp,
    letterSpacing = 0.5.sp,
)
private val DayLabelUnselectedStyle = TextStyle(
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    letterSpacing = 0.5.sp,
)
private val DayNumberTextStyle = TextStyle(
    fontWeight = FontWeight.Bold,
    fontSize = 19.sp,
)
private val SpendBadgeTextStyle = TextStyle(
    fontSize = 10.sp,
    fontWeight = FontWeight.Bold,
)

fun formatCompactSpend(amount: Double, currencySymbol: String = "₹"): String {
    if (amount <= 0.0) return ""
    return when {
        amount >= 1_000_000 -> {
            val v = amount / 1_000_000.0
            if ((v % 1.0) == 0.0) "$currencySymbol${v.toInt()}M" else String.format(Locale.US, "%s%.1fM", currencySymbol, v)
        }
        amount >= 1_000 -> {
            val v = amount / 1_000.0
            if ((v % 1.0) == 0.0) "$currencySymbol${v.toInt()}k" else String.format(Locale.US, "%s%.1fk", currencySymbol, v)
        }
        amount % 1.0 == 0.0 -> "$currencySymbol${amount.toInt()}"
        else -> {
            val formatted = String.format(Locale.US, "%.2f", amount)
            if (formatted.endsWith("0")) "$currencySymbol${String.format(Locale.US, "%.1f", amount)}"
            else "$currencySymbol$formatted"
        }
    }
}

@Composable
fun HorizontalDateSelector(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    dailySpendByDate: Map<LocalDate, Double> = emptyMap(),
    currencySymbol: String = "₹",
) {
    val today = rememberToday()
    val locale = LocalConfiguration.current.locales[0]
    val dayFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEE", locale) }
    val headerFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMMM yyyy", locale) }

    val minDate = remember(today, selectedDate) {
        if (selectedDate.isBefore(today.minusDays(90))) {
            selectedDate.minusDays(30)
        } else {
            today.minusDays(90)
        }
    }
    val maxDate = remember(today, selectedDate) {
        if (selectedDate.isAfter(today.plusDays(60))) {
            selectedDate.plusDays(30)
        } else {
            today.plusDays(60)
        }
    }

    val dateSlots = remember(minDate, maxDate, locale, today, dayFormatter) {
        val totalDays = ChronoUnit.DAYS.between(minDate, maxDate).toInt() + 1
        List(totalDays) { offset ->
            val d = minDate.plusDays(offset.toLong())
            DateSlot(
                date = d,
                epochDay = d.toEpochDay(),
                dayLabel = d.format(dayFormatter).uppercase(locale),
                dayNumberText = d.dayOfMonth.toString(),
                isToday = d == today,
            )
        }
    }

    val spendLabelsByEpochDay = remember(dailySpendByDate, currencySymbol) {
        if (dailySpendByDate.isEmpty()) {
            emptyMap()
        } else {
            val map = HashMap<Long, String>(dailySpendByDate.size)
            for ((date, amount) in dailySpendByDate) {
                if (amount > 0.0) {
                    map[date.toEpochDay()] = formatCompactSpend(amount, currencySymbol)
                }
            }
            map
        }
    }

    val selectedEpochDay = selectedDate.toEpochDay()
    val initialScrollIndex = remember(dateSlots) {
        val index = dateSlots.indexOfFirst { it.epochDay == selectedEpochDay }
        if (index >= 0) (index - 2).coerceIn(0, dateSlots.lastIndex) else 0
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)
    val wheelFlingBehavior = rememberInertialWheelFlingBehavior(lazyListState = listState)
    var isInitialScroll by remember { mutableStateOf(true) }

    LaunchedEffect(selectedEpochDay, dateSlots) {
        if (isInitialScroll) {
            isInitialScroll = false
            return@LaunchedEffect
        }
        val index = dateSlots.indexOfFirst { it.epochDay == selectedEpochDay }
        if (index >= 0) {
            val targetIndex = (index - 2).coerceIn(0, dateSlots.lastIndex)
            if (abs(targetIndex - listState.firstVisibleItemIndex) > 15) {
                listState.scrollToItem(targetIndex)
            } else {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = isAppDarkTheme()
    val selectedBorder = remember(colorScheme.primary) { BorderStroke(1.5.dp, colorScheme.primary) }
    val defaultBorder = remember(colorScheme.outlineVariant) {
        BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.2f))
    }
    val selectedBadgeBg = remember(colorScheme.primary, isDark) {
        if (isDark) colorScheme.primary.copy(alpha = 0.18f) else colorScheme.primary
    }
    val selectedBadgeTextColor = if (isDark) Color.White else colorScheme.onPrimary
    val primaryContainerBg = colorScheme.primaryContainer
    val surfaceHighBg = colorScheme.surfaceContainerHigh
    val onPrimaryContainerColor = colorScheme.onPrimaryContainer
    val onSurfaceColor = colorScheme.onSurface
    val selectedDayLabelColor = remember(onPrimaryContainerColor) {
        onPrimaryContainerColor.copy(alpha = 0.9f)
    }
    val unselectedDayColor = remember(colorScheme.onSurfaceVariant) {
        colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    }
    val todayDotColor = remember(colorScheme.primary) { colorScheme.primary.copy(alpha = 0.7f) }
    val headerText = remember(selectedDate, headerFormatter) {
        selectedDate.format(headerFormatter)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = headerText,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp,
            ),
            color = onSurfaceColor,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 6.dp),
        )

        LazyRow(
            state = listState,
            flingBehavior = wheelFlingBehavior,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                items = dateSlots,
                key = { it.epochDay },
                contentType = { "date_item" },
            ) { slot ->
                val isSelected = slot.epochDay == selectedEpochDay
                val spendLabel = spendLabelsByEpochDay[slot.epochDay] ?: ""

                DateSelectorItem(
                    slot = slot,
                    isSelected = isSelected,
                    spendLabel = spendLabel,
                    primaryContainerBg = primaryContainerBg,
                    surfaceHighBg = surfaceHighBg,
                    onPrimaryContainerColor = onPrimaryContainerColor,
                    onSurfaceColor = onSurfaceColor,
                    selectedDayLabelColor = selectedDayLabelColor,
                    unselectedDayColor = unselectedDayColor,
                    primaryColor = colorScheme.primary,
                    todayDotColor = todayDotColor,
                    selectedBorder = selectedBorder,
                    defaultBorder = defaultBorder,
                    selectedBadgeBg = selectedBadgeBg,
                    selectedBadgeTextColor = selectedBadgeTextColor,
                    onSelect = onDateSelected,
                )
            }
        }
    }
}

@Composable
private fun DateSelectorItem(
    slot: DateSlot,
    isSelected: Boolean,
    spendLabel: String,
    primaryContainerBg: Color,
    surfaceHighBg: Color,
    onPrimaryContainerColor: Color,
    onSurfaceColor: Color,
    selectedDayLabelColor: Color,
    unselectedDayColor: Color,
    primaryColor: Color,
    todayDotColor: Color,
    selectedBorder: BorderStroke,
    defaultBorder: BorderStroke,
    selectedBadgeBg: Color,
    selectedBadgeTextColor: Color,
    onSelect: (LocalDate) -> Unit,
) {
    val hasSpend = spendLabel.isNotEmpty()
    val backgroundColor = if (isSelected) primaryContainerBg else surfaceHighBg
    val contentColor = if (isSelected) onPrimaryContainerColor else onSurfaceColor
    val borderStroke = when {
        isSelected -> selectedBorder
        hasSpend -> SpendGreenBorder
        else -> defaultBorder
    }

    Column(
        modifier = Modifier
            .width(64.dp)
            .height(90.dp)
            .clip(DateCardShape)
            .background(backgroundColor, DateCardShape)
            .border(borderStroke, DateCardShape)
            .clickable { onSelect(slot.date) }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = slot.dayLabel,
            style = if (isSelected) DayLabelSelectedStyle else DayLabelUnselectedStyle,
            color = if (isSelected) selectedDayLabelColor else unselectedDayColor,
            maxLines = 1,
        )

        Text(
            text = slot.dayNumberText,
            style = DayNumberTextStyle,
            color = contentColor,
            maxLines = 1,
        )

        if (hasSpend) {
            Box(
                modifier = Modifier
                    .background(
                        color = if (isSelected) selectedBadgeBg else SpendGreenBgDefault,
                        shape = DateBadgeShape,
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = spendLabel,
                    style = SpendBadgeTextStyle,
                    color = if (isSelected) selectedBadgeTextColor else SpendGreenText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (slot.isToday) {
            Box(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .size(6.dp)
                    .background(
                        color = if (isSelected) primaryColor else todayDotColor,
                        shape = CircleShape,
                    ),
            )
        } else {
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HorizontalDateSelectorPreview() {
    ExpenseTrackerTheme {
        HorizontalDateSelector(
            selectedDate = LocalDate.now(),
            onDateSelected = {},
            dailySpendByDate = mapOf(
                LocalDate.now() to 50.0,
                LocalDate.now().plusDays(1) to 12.50,
            ),
        )
    }
}
