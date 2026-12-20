package com.swipeclean.app.ui.nav

import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable
    data object Home : Route

    @Serializable
    data object Sort : Route

    @Serializable
    data object Bin : Route

    @Serializable
    data class Preview(val itemId: String) : Route
}
