package com.capycdr678.expensetracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

@Composable
fun isAppDarkTheme(): Boolean =
    isSystemInDarkTheme() || MaterialTheme.colorScheme.surface.luminance() < 0.5f

data class CategoryColor(
    val containerLight: Color,
    val contentLight: Color,
    val containerDark: Color,
    val contentDark: Color,
) {
    @Composable
    fun containerColor(): Color = if (isAppDarkTheme()) containerDark else containerLight

    @Composable
    fun contentColor(): Color = if (isAppDarkTheme()) contentDark else contentLight

    fun containerColor(isDark: Boolean): Color = if (isDark) containerDark else containerLight
    fun contentColor(isDark: Boolean): Color = if (isDark) contentDark else contentLight
}

object CategoryColors {
    private val defaultColor = CategoryColor(
        containerLight = Color(0xFFF1F5F9),
        contentLight = Color(0xFF475569),
        containerDark = Color(0xFF1E293B),
        contentDark = Color(0xFF94A3B8),
    )

    private val colorMap: Map<String, CategoryColor> = mapOf(
        "food" to CategoryColor(
            containerLight = Color(0xFFFFF3E0),
            contentLight = Color(0xFFE65100),
            containerDark = Color(0xFF3E2723),
            contentDark = Color(0xFFFFB74D)
        ),
        "fastfood" to CategoryColor(
            containerLight = Color(0xFFFFF3E0),
            contentLight = Color(0xFFE65100),
            containerDark = Color(0xFF3E2723),
            contentDark = Color(0xFFFFB74D)
        ),
        "bus" to CategoryColor(
            containerLight = Color(0xFFE3F2FD),
            contentLight = Color(0xFF1565C0),
            containerDark = Color(0xFF0D47A1).copy(alpha = 0.35f),
            contentDark = Color(0xFF90CAF9)
        ),
        "directionsbus" to CategoryColor(
            containerLight = Color(0xFFE3F2FD),
            contentLight = Color(0xFF1565C0),
            containerDark = Color(0xFF0D47A1).copy(alpha = 0.35f),
            contentDark = Color(0xFF90CAF9)
        ),
        "car" to CategoryColor(
            containerLight = Color(0xFFE8EAF6),
            contentLight = Color(0xFF283593),
            containerDark = Color(0xFF1A237E).copy(alpha = 0.35f),
            contentDark = Color(0xFF9FA8DA)
        ),
        "taxi" to CategoryColor(
            containerLight = Color(0xFFFFFDE7),
            contentLight = Color(0xFFF57F17),
            containerDark = Color(0xFF3E2723),
            contentDark = Color(0xFFFFF59D)
        ),
        "movie" to CategoryColor(
            containerLight = Color(0xFFF3E5F5),
            contentLight = Color(0xFF7B1FA2),
            containerDark = Color(0xFF4A148C).copy(alpha = 0.4f),
            contentDark = Color(0xFFCE93D8)
        ),
        "movies" to CategoryColor(
            containerLight = Color(0xFFF3E5F5),
            contentLight = Color(0xFF7B1FA2),
            containerDark = Color(0xFF4A148C).copy(alpha = 0.4f),
            contentDark = Color(0xFFCE93D8)
        ),
        "games" to CategoryColor(
            containerLight = Color(0xFFEDE7F6),
            contentLight = Color(0xFF512DA8),
            containerDark = Color(0xFF311B92).copy(alpha = 0.4f),
            contentDark = Color(0xFFB388FF)
        ),
        "music" to CategoryColor(
            containerLight = Color(0xFFFCE4EC),
            contentLight = Color(0xFFC2185B),
            containerDark = Color(0xFF880E4F).copy(alpha = 0.4f),
            contentDark = Color(0xFFF48FB1)
        ),
        "coffee" to CategoryColor(
            containerLight = Color(0xFFEFEBE9),
            contentLight = Color(0xFF4E342E),
            containerDark = Color(0xFF3E2723),
            contentDark = Color(0xDDBCAAA4)
        ),
        "localcafe" to CategoryColor(
            containerLight = Color(0xFFEFEBE9),
            contentLight = Color(0xFF4E342E),
            containerDark = Color(0xFF3E2723),
            contentDark = Color(0xDDBCAAA4)
        ),
        "tech" to CategoryColor(
            containerLight = Color(0xFFE0F7FA),
            contentLight = Color(0xFF00838F),
            containerDark = Color(0xFF006064).copy(alpha = 0.4f),
            contentDark = Color(0xFF80DEEA)
        ),
        "computer" to CategoryColor(
            containerLight = Color(0xFFE0F7FA),
            contentLight = Color(0xFF00838F),
            containerDark = Color(0xFF006064).copy(alpha = 0.4f),
            contentDark = Color(0xFF80DEEA)
        ),
        "phone" to CategoryColor(
            containerLight = Color(0xFFE0F2F1),
            contentLight = Color(0xFF00695C),
            containerDark = Color(0xFF004D40).copy(alpha = 0.4f),
            contentDark = Color(0xFF80CBC4)
        ),
        "wifi" to CategoryColor(
            containerLight = Color(0xFFE8EAF6),
            contentLight = Color(0xFF303F9F),
            containerDark = Color(0xFF1A237E).copy(alpha = 0.4f),
            contentDark = Color(0xFFC5CAE9)
        ),
        "subscription" to CategoryColor(
            containerLight = Color(0xFFE0F2F1),
            contentLight = Color(0xFF00796B),
            containerDark = Color(0xFF004D40).copy(alpha = 0.4f),
            contentDark = Color(0xFF4DB6AC)
        ),
        "subscriptions" to CategoryColor(
            containerLight = Color(0xFFE0F2F1),
            contentLight = Color(0xFF00796B),
            containerDark = Color(0xFF004D40).copy(alpha = 0.4f),
            contentDark = Color(0xFF4DB6AC)
        ),
        "health" to CategoryColor(
            containerLight = Color(0xFFE8F5E9),
            contentLight = Color(0xFF2E7D32),
            containerDark = Color(0xFF1B5E20).copy(alpha = 0.4f),
            contentDark = Color(0xFFA5D6A7)
        ),
        "medicalservices" to CategoryColor(
            containerLight = Color(0xFFE8F5E9),
            contentLight = Color(0xFF2E7D32),
            containerDark = Color(0xFF1B5E20).copy(alpha = 0.4f),
            contentDark = Color(0xFFA5D6A7)
        ),
        "shopping" to CategoryColor(
            containerLight = Color(0xFFFCE4EC),
            contentLight = Color(0xFFAD1457),
            containerDark = Color(0xFF880E4F).copy(alpha = 0.4f),
            contentDark = Color(0xFFF48FB1)
        ),
        "shoppingbag" to CategoryColor(
            containerLight = Color(0xFFFCE4EC),
            contentLight = Color(0xFFAD1457),
            containerDark = Color(0xFF880E4F).copy(alpha = 0.4f),
            contentDark = Color(0xFFF48FB1)
        ),
        "shopping_cart" to CategoryColor(
            containerLight = Color(0xFFFCE4EC),
            contentLight = Color(0xFFC2185B),
            containerDark = Color(0xFF880E4F).copy(alpha = 0.4f),
            contentDark = Color(0xFFF8BBD0)
        ),
        "clothing" to CategoryColor(
            containerLight = Color(0xFFF3E5F5),
            contentLight = Color(0xFF8E24AA),
            containerDark = Color(0xFF4A148C).copy(alpha = 0.4f),
            contentDark = Color(0xE1E1BEE7)
        ),
        "beauty" to CategoryColor(
            containerLight = Color(0xFFFCE4EC),
            contentLight = Color(0xFFD81B60),
            containerDark = Color(0xFF880E4F).copy(alpha = 0.4f),
            contentDark = Color(0xFFFF80AB)
        ),
        "fuel" to CategoryColor(
            containerLight = Color(0xFFFBE9E7),
            contentLight = Color(0xFFD84315),
            containerDark = Color(0xFFBF360C).copy(alpha = 0.4f),
            contentDark = Color(0xFFFFAB91)
        ),
        "localgasstation" to CategoryColor(
            containerLight = Color(0xFFFBE9E7),
            contentLight = Color(0xFFD84315),
            containerDark = Color(0xFFBF360C).copy(alpha = 0.4f),
            contentDark = Color(0xFFFFAB91)
        ),
        "home" to CategoryColor(
            containerLight = Color(0xFFECEFF1),
            contentLight = Color(0xFF37474F),
            containerDark = Color(0xFF263238),
            contentDark = Color(0xFFB0BEC5)
        ),
        "bills" to CategoryColor(
            containerLight = Color(0xFFE1F5FE),
            contentLight = Color(0xFF0277BD),
            containerDark = Color(0xFF01579B).copy(alpha = 0.4f),
            contentDark = Color(0xFF81D4FA)
        ),
        "receipt" to CategoryColor(
            containerLight = Color(0xFFE1F5FE),
            contentLight = Color(0xFF0277BD),
            containerDark = Color(0xFF01579B).copy(alpha = 0.4f),
            contentDark = Color(0xFF81D4FA)
        ),
        "recharge" to CategoryColor(
            containerLight = Color(0xFFFFF8E1),
            contentLight = Color(0xFFF57F17),
            containerDark = Color(0xFFF57F17).copy(alpha = 0.35f),
            contentDark = Color(0xFFFFE082)
        ),
        "bolt" to CategoryColor(
            containerLight = Color(0xFFFFF8E1),
            contentLight = Color(0xFFF57F17),
            containerDark = Color(0xFFF57F17).copy(alpha = 0.35f),
            contentDark = Color(0xFFFFE082)
        ),
        "utilities" to CategoryColor(
            containerLight = Color(0xFFECEFF1),
            contentLight = Color(0xFF455A64),
            containerDark = Color(0xFF263238),
            contentDark = Color(0xFFCFD8DC)
        ),
        "repairs" to CategoryColor(
            containerLight = Color(0xFFFFF3E0),
            contentLight = Color(0xFFEF6C00),
            containerDark = Color(0xFFE65100).copy(alpha = 0.35f),
            contentDark = Color(0xFFFFCC80)
        ),
        "grocery" to CategoryColor(
            containerLight = Color(0xFFE8F5E9),
            contentLight = Color(0xFF1B5E20),
            containerDark = Color(0xFF1B5E20).copy(alpha = 0.4f),
            contentDark = Color(0xFFA5D6A7)
        ),
        "snack" to CategoryColor(
            containerLight = Color(0xFFFFF8E1),
            contentLight = Color(0xFFEF6C00),
            containerDark = Color(0xFFE65100).copy(alpha = 0.35f),
            contentDark = Color(0xFFFFCC80)
        ),
        "beverage" to CategoryColor(
            containerLight = Color(0xFFE0F7FA),
            contentLight = Color(0xFF00796B),
            containerDark = Color(0xFF004D40).copy(alpha = 0.4f),
            contentDark = Color(0xFF80CBC4)
        ),
        "restaurant" to CategoryColor(
            containerLight = Color(0xFFFFEBEE),
            contentLight = Color(0xFFC62828),
            containerDark = Color(0xFFB71C1C).copy(alpha = 0.4f),
            contentDark = Color(0xFFEF9A9A)
        ),
        "education" to CategoryColor(
            containerLight = Color(0xFFF3E5F5),
            contentLight = Color(0xFF6A1B9A),
            containerDark = Color(0xFF4A148C).copy(alpha = 0.4f),
            contentDark = Color(0xFFD1C4E9)
        ),
        "fitness" to CategoryColor(
            containerLight = Color(0xFFF1F8E9),
            contentLight = Color(0xFF33691E),
            containerDark = Color(0xFF1B5E20).copy(alpha = 0.35f),
            contentDark = Color(0xFFC5E1A5)
        ),
        "travel" to CategoryColor(
            containerLight = Color(0xFFE1F5FE),
            contentLight = Color(0xFF0288D1),
            containerDark = Color(0xFF01579B).copy(alpha = 0.4f),
            contentDark = Color(0xFF81D4FA)
        ),
        "pets" to CategoryColor(
            containerLight = Color(0xFFFFF3E0),
            contentLight = Color(0xFFD84315),
            containerDark = Color(0xFFBF360C).copy(alpha = 0.35f),
            contentDark = Color(0xFFFFB74D)
        ),
        "gifts" to CategoryColor(
            containerLight = Color(0xFFFCE4EC),
            contentLight = Color(0xFFC2185B),
            containerDark = Color(0xFF880E4F).copy(alpha = 0.4f),
            contentDark = Color(0xFFF8BBD0)
        ),
        "savings" to CategoryColor(
            containerLight = Color(0xFFE8F5E9),
            contentLight = Color(0xFF2E7D32),
            containerDark = Color(0xFF1B5E20).copy(alpha = 0.4f),
            contentDark = Color(0xFFA5D6A7)
        ),
        "bank" to CategoryColor(
            containerLight = Color(0xFFE8EAF6),
            contentLight = Color(0xFF1A237E),
            containerDark = Color(0xFF1A237E).copy(alpha = 0.4f),
            contentDark = Color(0xFF9FA8DA)
        ),
        "wallet" to CategoryColor(
            containerLight = Color(0xFFE0F2F1),
            contentLight = Color(0xFF004D40),
            containerDark = Color(0xFF004D40).copy(alpha = 0.4f),
            contentDark = Color(0xFF80CBC4)
        ),
        "tag" to CategoryColor(
            containerLight = Color(0xFFFFF8E1),
            contentLight = Color(0xFFF57F17),
            containerDark = Color(0xFF3E2723),
            contentDark = Color(0xFFFFE082)
        ),
        "work" to CategoryColor(
            containerLight = Color(0xFFECEFF1),
            contentLight = Color(0xFF37474F),
            containerDark = Color(0xFF263238),
            contentDark = Color(0xFFB0BEC5)
        )
    )

    fun getCategoryColor(iconName: String?): CategoryColor {
        if (iconName.isNullOrBlank()) return defaultColor
        return colorMap[iconName] ?: colorMap[iconName.trim().lowercase()] ?: defaultColor
    }
}

fun getCategoryColor(iconName: String?): CategoryColor = CategoryColors.getCategoryColor(iconName)
