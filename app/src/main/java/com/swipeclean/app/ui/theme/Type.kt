package com.swipeclean.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.swipeclean.app.R

// Bundled offline font pairing: Plus Jakarta Sans for display/headings, Inter for crisp UI text.
val DisplayFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

val BodyFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

// Exactly 5 clear text styles for a calm, legible hierarchy.
val SwipeCleanHeadline = TextStyle(
    fontFamily = DisplayFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 34.sp,
    letterSpacing = (-0.6).sp,
    fontFeatureSettings = "tnum",
)

val SwipeCleanTitle = TextStyle(
    fontFamily = DisplayFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    letterSpacing = (-0.3).sp,
    fontFeatureSettings = "tnum",
)

val SwipeCleanBody = TextStyle(
    fontFamily = BodyFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
    letterSpacing = (-0.1).sp,
)

val SwipeCleanLabel = TextStyle(
    fontFamily = BodyFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = "tnum",
)

val SwipeCleanCaption = TextStyle(
    fontFamily = BodyFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.1.sp,
    fontFeatureSettings = "tnum",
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
