package com.swipeclean.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light palette — warm alabaster neutral + calm slate teal accent + semantic keep/trash
val LightBackground = Color(0xFFF6F5F2)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceSubtle = Color(0xFFECEAE4)
val LightOutline = Color(0xFFE0DDD6)
val LightTextPrimary = Color(0xFF191816)
val LightTextSecondary = Color(0xFF635F58)
val LightAccent = Color(0xFF2B5B6C)
val LightAccentSoft = Color(0xFFE4EEF1)
val LightOnAccent = Color(0xFFFFFFFF)
val LightKeep = Color(0xFF25754A)
val LightKeepSoft = Color(0xFFE2F1E8)
val LightTrash = Color(0xFFB9382C)
val LightTrashSoft = Color(0xFFF9E5E3)
val LightWarning = Color(0xFF8C581D)
val LightWarningSoft = Color(0xFFF8EFE2)

// Dark palette — matte charcoal neutral + softened slate teal accent + semantic keep/trash
val DarkBackground = Color(0xFF10100F)
val DarkSurface = Color(0xFF191917)
val DarkSurfaceSubtle = Color(0xFF252421)
val DarkOutline = Color(0xFF312F2B)
val DarkTextPrimary = Color(0xFFF2F0EC)
val DarkTextSecondary = Color(0xFFA39E96)
val DarkAccent = Color(0xFF7FB7C8)
val DarkAccentSoft = Color(0xFF1B2C32)
val DarkOnAccent = Color(0xFF0D1E24)
val DarkKeep = Color(0xFF5EC289)
val DarkKeepSoft = Color(0xFF182B20)
val DarkTrash = Color(0xFFEE7467)
val DarkTrashSoft = Color(0xFF311B19)
val DarkWarning = Color(0xFFE2AD6B)
val DarkWarningSoft = Color(0xFF2D2418)

@Immutable
data class SemanticColors(
    val keep: Color,
    val keepSoft: Color,
    val trash: Color,
    val trashSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val accentSoft: Color,
    val surfaceSubtle: Color,
    val scrimTop: Color,
    val scrimBottom: Color,
)

val LightSemanticColors = SemanticColors(
    keep = LightKeep,
    keepSoft = LightKeepSoft,
    trash = LightTrash,
    trashSoft = LightTrashSoft,
    warning = LightWarning,
    warningSoft = LightWarningSoft,
    accentSoft = LightAccentSoft,
    surfaceSubtle = LightSurfaceSubtle,
    scrimTop = Color.Transparent,
    scrimBottom = Color(0xCC111110),
)

val DarkSemanticColors = SemanticColors(
    keep = DarkKeep,
    keepSoft = DarkKeepSoft,
    trash = DarkTrash,
    trashSoft = DarkTrashSoft,
    warning = DarkWarning,
    warningSoft = DarkWarningSoft,
    accentSoft = DarkAccentSoft,
    surfaceSubtle = DarkSurfaceSubtle,
    scrimTop = Color.Transparent,
    scrimBottom = Color(0xD90A0A09),
)
