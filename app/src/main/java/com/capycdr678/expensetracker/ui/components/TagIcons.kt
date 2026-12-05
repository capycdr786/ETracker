package com.capycdr678.expensetracker.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

object TagIcons {
    fun getIcon(tagName: String?): ImageVector {
        if (tagName == null) return Icons.Rounded.WbSunny
        if (tagName == "Daily") return Icons.Rounded.WbSunny
        if (tagName == "Monthly") return Icons.Rounded.DateRange
        val normalized = tagName.trim().lowercase()
        return when {
            normalized.isEmpty() || normalized == "daily" -> Icons.Rounded.WbSunny
            normalized == "monthly" || normalized == "monthly total" || normalized == "monthly included" ->
                Icons.Rounded.DateRange
            normalized.contains("trip") || normalized.contains("travel") ||
                normalized.contains("vacation") || normalized.contains("flight") ->
                Icons.Rounded.Flight
            normalized.contains("home") || normalized.contains("rent") || normalized.contains("house") ->
                Icons.Rounded.Home
            normalized.contains("grocer") || normalized.contains("shop") || normalized.contains("market") ->
                Icons.Rounded.ShoppingCart
            normalized.contains("work") || normalized.contains("office") || normalized.contains("business") ->
                Icons.Rounded.Work
            normalized.contains("fuel") || normalized.contains("gas") || normalized.contains("petrol") ->
                Icons.Rounded.LocalGasStation
            normalized.contains("health") || normalized.contains("med") || normalized.contains("doctor") ->
                Icons.Rounded.MedicalServices
            normalized.contains("gift") || normalized.contains("party") || normalized.contains("event") ->
                Icons.Rounded.CardGiftcard
            else -> Icons.Rounded.LocalOffer
        }
    }
}
