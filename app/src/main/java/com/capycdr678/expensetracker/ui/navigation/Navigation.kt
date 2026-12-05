package com.capycdr678.expensetracker.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute : NavKey

@Serializable
data object ConfigRoute : NavKey

@Serializable
data object AnalyticsRoute : NavKey
