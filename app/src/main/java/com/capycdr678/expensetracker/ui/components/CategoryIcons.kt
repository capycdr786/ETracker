package com.capycdr678.expensetracker.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.rounded.Category
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconOption(
    val name: String,
    val icon: ImageVector,
    val label: String
)

object CategoryIcons {
    val options: List<CategoryIconOption> = listOf(
        CategoryIconOption("food", Icons.Default.Fastfood, "Food"),
        CategoryIconOption("bus", Icons.Default.DirectionsBus, "Bus"),
        CategoryIconOption("movie", Icons.Default.Movie, "Movie"),
        CategoryIconOption("coffee", Icons.Default.LocalCafe, "Coffee"),
        CategoryIconOption("tech", Icons.Default.Computer, "Tech"),
        CategoryIconOption("subscription", Icons.Default.Subscriptions, "Subscription"),
        CategoryIconOption("recharge", Icons.Default.Bolt, "Recharge"),
        CategoryIconOption("shopping", Icons.Default.ShoppingBag, "Shopping"),
        CategoryIconOption("health", Icons.Default.MedicalServices, "Health"),
        CategoryIconOption("fuel", Icons.Default.LocalGasStation, "Fuel"),
        CategoryIconOption("home", Icons.Default.Home, "Home"),
        CategoryIconOption("bills", Icons.AutoMirrored.Filled.ReceiptLong, "Bills"),
        CategoryIconOption("fitness", Icons.Default.FitnessCenter, "Fitness"),
        CategoryIconOption("travel", Icons.Default.Flight, "Travel"),
        CategoryIconOption("education", Icons.Default.School, "Education"),
        CategoryIconOption("pets", Icons.Default.Pets, "Pets"),
        CategoryIconOption("gifts", Icons.Default.CardGiftcard, "Gifts"),
        CategoryIconOption("games", Icons.Default.SportsEsports, "Games"),
        CategoryIconOption("music", Icons.Default.MusicNote, "Music"),
        CategoryIconOption("work", Icons.Default.Work, "Work"),
        CategoryIconOption("savings", Icons.Default.Savings, "Savings"),
        CategoryIconOption("utilities", Icons.Default.Build, "Utilities"),
        CategoryIconOption("car", Icons.Default.DirectionsCar, "Car"),
        CategoryIconOption("repairs", Icons.Default.Construction, "Repairs"),
        CategoryIconOption("shopping_cart", Icons.Default.ShoppingCart, "Cart"),
        CategoryIconOption("wallet", Icons.Default.AccountBalanceWallet, "Wallet"),
        CategoryIconOption("tag", Icons.Default.LocalOffer, "Tag"),
        CategoryIconOption("grocery", Icons.Default.LocalGroceryStore, "Grocery"),
        CategoryIconOption("snack", Icons.Default.BakeryDining, "Snack"),
        CategoryIconOption("beverage", Icons.Default.LocalDrink, "Beverage"),
        CategoryIconOption("restaurant", Icons.Default.Restaurant, "Dining"),
        CategoryIconOption("taxi", Icons.Default.LocalTaxi, "Taxi"),
        CategoryIconOption("phone", Icons.Default.PhoneAndroid, "Phone"),
        CategoryIconOption("wifi", Icons.Default.Wifi, "Wifi"),
        CategoryIconOption("bank", Icons.Default.AccountBalance, "Bank"),
        CategoryIconOption("clothing", Icons.Default.Checkroom, "Clothing"),
        CategoryIconOption("beauty", Icons.Default.Brush, "Beauty"),
        CategoryIconOption("default", Icons.Rounded.Category, "Other")
    )

    private val iconMap: Map<String, ImageVector> by lazy {
        mapOf(
            "food" to Icons.Default.Fastfood,
            "fastfood" to Icons.Default.Fastfood,
            "bus" to Icons.Default.DirectionsBus,
            "directionsbus" to Icons.Default.DirectionsBus,
            "movie" to Icons.Default.Movie,
            "movies" to Icons.Default.Movie,
            "coffee" to Icons.Default.LocalCafe,
            "localcafe" to Icons.Default.LocalCafe,
            "tech" to Icons.Default.Computer,
            "computer" to Icons.Default.Computer,
            "subscription" to Icons.Default.Subscriptions,
            "subscriptions" to Icons.Default.Subscriptions,
            "recharge" to Icons.Default.Bolt,
            "bolt" to Icons.Default.Bolt,
            "shopping" to Icons.Default.ShoppingBag,
            "shoppingbag" to Icons.Default.ShoppingBag,
            "health" to Icons.Default.MedicalServices,
            "medicalservices" to Icons.Default.MedicalServices,
            "fuel" to Icons.Default.LocalGasStation,
            "localgasstation" to Icons.Default.LocalGasStation,
            "home" to Icons.Default.Home,
            "education" to Icons.Default.School,
            "school" to Icons.Default.School,
            "fitness" to Icons.Default.FitnessCenter,
            "travel" to Icons.Default.Flight,
            "flight" to Icons.Default.Flight,
            "bills" to Icons.AutoMirrored.Filled.ReceiptLong,
            "receipt" to Icons.AutoMirrored.Filled.ReceiptLong,
            "pets" to Icons.Default.Pets,
            "gift" to Icons.Default.CardGiftcard,
            "gifts" to Icons.Default.CardGiftcard,
            "games" to Icons.Default.SportsEsports,
            "esports" to Icons.Default.SportsEsports,
            "music" to Icons.Default.MusicNote,
            "work" to Icons.Default.Work,
            "savings" to Icons.Default.Savings,
            "utilities" to Icons.Default.Build,
            "build" to Icons.Default.Build,
            "car" to Icons.Default.DirectionsCar,
            "repairs" to Icons.Default.Construction,
            "construction" to Icons.Default.Construction,
            "shopping_cart" to Icons.Default.ShoppingCart,
            "cart" to Icons.Default.ShoppingCart,
            "wallet" to Icons.Default.AccountBalanceWallet,
            "tag" to Icons.Default.LocalOffer,
            "offer" to Icons.Default.LocalOffer,
            "grocery" to Icons.Default.LocalGroceryStore,
            "groceries" to Icons.Default.LocalGroceryStore,
            "snack" to Icons.Default.BakeryDining,
            "snacks" to Icons.Default.BakeryDining,
            "beverage" to Icons.Default.LocalDrink,
            "beverages" to Icons.Default.LocalDrink,
            "drink" to Icons.Default.LocalDrink,
            "restaurant" to Icons.Default.Restaurant,
            "dining" to Icons.Default.Restaurant,
            "taxi" to Icons.Default.LocalTaxi,
            "cab" to Icons.Default.LocalTaxi,
            "phone" to Icons.Default.PhoneAndroid,
            "mobile" to Icons.Default.PhoneAndroid,
            "wifi" to Icons.Default.Wifi,
            "bank" to Icons.Default.AccountBalance,
            "clothing" to Icons.Default.Checkroom,
            "beauty" to Icons.Default.Brush,
            "default" to Icons.Rounded.Category
        )
    }

    private val labelMap: Map<String, String> by lazy {
        options.associate { it.name to it.label }
    }

    fun getCategoryIcon(iconName: String?): ImageVector {
        if (iconName.isNullOrBlank()) return Icons.Rounded.Category
        return iconMap[iconName] ?: iconMap[iconName.trim().lowercase()] ?: Icons.Rounded.Category
    }

    fun getIcon(iconName: String?): ImageVector = getCategoryIcon(iconName)

    fun getLabel(iconName: String?): String {
        if (iconName.isNullOrBlank()) return "Other"
        return labelMap[iconName] ?: labelMap[iconName.trim().lowercase()] ?: iconName
    }
}
