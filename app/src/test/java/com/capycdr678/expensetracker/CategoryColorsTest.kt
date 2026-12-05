package com.capycdr678.expensetracker

import com.capycdr678.expensetracker.ui.theme.CategoryColors
import com.capycdr678.expensetracker.ui.theme.getCategoryColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CategoryColorsTest {

    @Test
    fun testGetCategoryColorWithNullOrBlankReturnsDefault() {
        val defaultColor = CategoryColors.getCategoryColor(null)
        assertNotNull(defaultColor)

        assertEquals(defaultColor, getCategoryColor(null))
        assertEquals(defaultColor, getCategoryColor(""))
        assertEquals(defaultColor, getCategoryColor("   "))
    }

    @Test
    fun testGetCategoryColorWithUnknownNameReturnsDefault() {
        val defaultColor = getCategoryColor(null)
        val unknownColor = getCategoryColor("unknown_random_icon")
        assertEquals(defaultColor, unknownColor)
    }

    @Test
    fun testGetCategoryColorMapsSpecificCategoryIcons() {
        val foodColor = getCategoryColor("food")
        val busColor = getCategoryColor("bus")
        val movieColor = getCategoryColor("movie")
        val coffeeColor = getCategoryColor("coffee")
        val techColor = getCategoryColor("tech")

        assertNotNull(foodColor)
        assertNotNull(busColor)
        assertNotNull(movieColor)
        assertNotNull(coffeeColor)
        assertNotNull(techColor)

        assert(foodColor.containerLight != busColor.containerLight)
        assert(movieColor.containerLight != techColor.containerLight)
    }

    @Test
    fun testLightAndDarkColorResolution() {
        val foodColor = getCategoryColor("food")
        val containerLight = foodColor.containerColor(isDark = false)
        val containerDark = foodColor.containerColor(isDark = true)
        val contentLight = foodColor.contentColor(isDark = false)
        val contentDark = foodColor.contentColor(isDark = true)

        assertEquals(foodColor.containerLight, containerLight)
        assertEquals(foodColor.containerDark, containerDark)
        assertEquals(foodColor.contentLight, contentLight)
        assertEquals(foodColor.contentDark, contentDark)
    }

    @Test
    fun testFastPathAndNormalizedLookupMatchIdentically() {
        val exact = getCategoryColor("food")
        val trimmedUpper = getCategoryColor("  FOOD  ")
        assertEquals(exact, trimmedUpper)

        val defaultColor = CategoryColors.getCategoryColor(null)
        for (option in com.capycdr678.expensetracker.ui.components.CategoryIcons.options) {
            if (option.name != "default") {
                val resolved = getCategoryColor(option.name)
                assert(resolved != defaultColor) { "Missing color mapping for ${option.name}" }
            }
        }
    }
}
