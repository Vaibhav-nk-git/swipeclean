package com.swipeclean.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Exactly 5 clear text styles for a calm, legible hierarchy.
val SwipeCleanHeadline = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 28.sp,
    lineHeight = 34.sp,
    letterSpacing = (-0.5).sp,
)

val SwipeCleanTitle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    letterSpacing = (-0.2).sp,
)

val SwipeCleanBody = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.sp,
)

val SwipeCleanLabel = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.1.sp,
)

val SwipeCleanCaption = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.2.sp,
)

val SwipeCleanTypography = Typography(
    displayLarge = SwipeCleanHeadline,
    displayMedium = SwipeCleanHeadline,
    displaySmall = SwipeCleanHeadline,
    headlineLarge = SwipeCleanHeadline,
    headlineMedium = SwipeCleanHeadline,
    headlineSmall = SwipeCleanTitle,
    titleLarge = SwipeCleanTitle,
    titleMedium = SwipeCleanTitle,
    titleSmall = SwipeCleanLabel,
    bodyLarge = SwipeCleanBody,
    bodyMedium = SwipeCleanBody,
    bodySmall = SwipeCleanCaption,
    labelLarge = SwipeCleanLabel,
    labelMedium = SwipeCleanLabel,
    labelSmall = SwipeCleanCaption,
)
