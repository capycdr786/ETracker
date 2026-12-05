package com.capycdr678.expensetracker

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WbSunny
import com.capycdr678.expensetracker.ui.components.CategoryIcons
import com.capycdr678.expensetracker.ui.components.TagIcons
import com.capycdr678.expensetracker.ui.screens.formatCurrency
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryIconsTest {

    @Test
    fun testGetCategoryIconWithNullOrBlankNameReturnsDefaultIcon() {
        assertEquals(Icons.Rounded.Category, CategoryIcons.getCategoryIcon(null))
        assertEquals(Icons.Rounded.Category, CategoryIcons.getCategoryIcon(""))
        assertEquals(Icons.Rounded.Category, CategoryIcons.getCategoryIcon("   "))
    }

    @Test
    fun testGetCategoryIconWithUnknownOrFutureIconReturnsDefaultIcon() {
        assertEquals(Icons.Rounded.Category, CategoryIcons.getCategoryIcon("future_icon_xyz"))
        assertEquals(Icons.Rounded.Category, CategoryIcons.getCategoryIcon("removed_icon"))
        assertEquals(Icons.Rounded.Category, CategoryIcons.getCategoryIcon("unknown_key_123"))
    }

    @Test
    fun testGetCategoryIconWithValidIconNameReturnsSpecificIcon() {
        val foodIcon = CategoryIcons.getCategoryIcon("food")
        val busIcon = CategoryIcons.getCategoryIcon("bus")
        val snackIcon = CategoryIcons.getCategoryIcon("snack")
        val beverageIcon = CategoryIcons.getCategoryIcon("beverage")
        assert(foodIcon != Icons.Rounded.Category)
        assert(busIcon != Icons.Rounded.Category)
        assert(snackIcon != Icons.Rounded.Category)
        assert(beverageIcon != Icons.Rounded.Category)
    }

    @Test
    fun testGetIconAliasFunctionBehavesIdentically() {
        assertEquals(Icons.Rounded.Category, CategoryIcons.getIcon(null))
        assertEquals(Icons.Rounded.Category, CategoryIcons.getIcon("future_icon_xyz"))
    }

    @Test
    fun testGetLabelReturnsExpectedLabelOrFallback() {
        assertEquals("Food", CategoryIcons.getLabel("food"))
        assertEquals("Dining", CategoryIcons.getLabel("restaurant"))
        assertEquals("Other", CategoryIcons.getLabel(null))
        assertEquals("custom_icon", CategoryIcons.getLabel("custom_icon"))
    }

    @Test
    fun testTagIconsResolveBuiltInSmartAndFallbackIcons() {
        assertEquals(Icons.Rounded.WbSunny, TagIcons.getIcon(null))
        assertEquals(Icons.Rounded.WbSunny, TagIcons.getIcon("Daily"))
        assertEquals(Icons.Rounded.DateRange, TagIcons.getIcon("Monthly"))
        assertEquals(Icons.Rounded.DateRange, TagIcons.getIcon("Monthly Included"))
        assertEquals(Icons.Rounded.Flight, TagIcons.getIcon("Goa Trip"))
        assertEquals(Icons.Rounded.Home, TagIcons.getIcon("Hometown"))
        assertEquals(Icons.Rounded.ShoppingCart, TagIcons.getIcon("Grocery"))
        assertEquals(Icons.Rounded.LocalGasStation, TagIcons.getIcon("Fuel"))
        assertEquals(Icons.Rounded.LocalOffer, TagIcons.getIcon("CustomTag"))
    }

    @Test
    fun testFormatCurrencyHandlesPositiveZeroAndNegativeValues() {
        assertEquals("₹0.00", formatCurrency(0.0, "₹"))
        assertEquals("₹125.50", formatCurrency(125.5, "₹"))
        assertEquals("-₹250.00", formatCurrency(-250.0, "₹"))
    }

    @Test
    fun testFormatCompactSpendFormatsRangesCleanly() {
        assertEquals("", com.capycdr678.expensetracker.ui.components.formatCompactSpend(0.0, "₹"))
        assertEquals("", com.capycdr678.expensetracker.ui.components.formatCompactSpend(-10.0, "₹"))
        assertEquals("₹50", com.capycdr678.expensetracker.ui.components.formatCompactSpend(50.0, "₹"))
        assertEquals("₹12.5", com.capycdr678.expensetracker.ui.components.formatCompactSpend(12.50, "₹"))
        assertEquals("₹12.35", com.capycdr678.expensetracker.ui.components.formatCompactSpend(12.35, "₹"))
        assertEquals("₹1k", com.capycdr678.expensetracker.ui.components.formatCompactSpend(1_000.0, "₹"))
        assertEquals("₹1.5k", com.capycdr678.expensetracker.ui.components.formatCompactSpend(1_500.0, "₹"))
        assertEquals("₹2M", com.capycdr678.expensetracker.ui.components.formatCompactSpend(2_000_000.0, "₹"))
        assertEquals("₹2.5M", com.capycdr678.expensetracker.ui.components.formatCompactSpend(2_500_000.0, "₹"))
    }
}
