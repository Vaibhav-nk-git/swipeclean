package com.swipeclean.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object Spacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}

object Radii {
    val chip = 8.dp
    val button = 12.dp
    val thumbnail = 12.dp
    val card = 16.dp
    val deckCard = 20.dp
    val sheet = 24.dp
}

val SwipeCleanShapes = Shapes(
    extraSmall = RoundedCornerShape(Radii.chip),
    small = RoundedCornerShape(Radii.chip),
    medium = RoundedCornerShape(Radii.button),
    large = RoundedCornerShape(Radii.card),
    extraLarge = RoundedCornerShape(Radii.sheet),
)
