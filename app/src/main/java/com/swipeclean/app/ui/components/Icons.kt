package com.swipeclean.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Cohesive single-weight outlined icon set (1.8dp stroke, rounded caps/joins).
 * Avoids pulling in material-icons-extended.
 */
object AppIcons {
    private val Stroke = SolidColor(Color.Black)
    private const val StrokeWidth = 1.8f

    val Home: ImageVector by lazy {
        ImageVector.Builder("Home", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.5f, 10.5f)
                lineTo(12f, 3.5f)
                lineTo(20.5f, 10.5f)
                moveTo(5.5f, 9.5f)
                verticalLineTo(19.5f)
                curveTo(5.5f, 20.05f, 5.95f, 20.5f, 6.5f, 20.5f)
                horizontalLineTo(17.5f)
                curveTo(18.05f, 20.5f, 18.5f, 20.05f, 18.5f, 19.5f)
                verticalLineTo(9.5f)
                moveTo(9.75f, 20.5f)
                verticalLineTo(14.75f)
                curveTo(9.75f, 14.34f, 10.09f, 14f, 10.5f, 14f)
                horizontalLineTo(13.5f)
                curveTo(13.91f, 14f, 14.25f, 14.34f, 14.25f, 14.75f)
                verticalLineTo(20.5f)
            }
        }.build()
    }

    val SortDeck: ImageVector by lazy {
        ImageVector.Builder("SortDeck", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Back peeking card
                moveTo(7f, 6.5f)
                verticalLineTo(5f)
                curveTo(7f, 4.17f, 7.67f, 3.5f, 8.5f, 3.5f)
                horizontalLineTo(18f)
                curveTo(18.83f, 3.5f, 19.5f, 4.17f, 19.5f, 5f)
                verticalLineTo(16f)
                curveTo(19.5f, 16.83f, 18.83f, 17.5f, 18f, 17.5f)
                horizontalLineTo(16.5f)
                // Front card
                moveTo(6f, 6.5f)
                horizontalLineTo(15f)
                curveTo(15.83f, 6.5f, 16.5f, 7.17f, 16.5f, 8f)
                verticalLineTo(19f)
                curveTo(16.5f, 19.83f, 15.83f, 20.5f, 15f, 20.5f)
                horizontalLineTo(6f)
                curveTo(5.17f, 20.5f, 4.5f, 19.83f, 4.5f, 19f)
                verticalLineTo(8f)
                curveTo(4.5f, 7.17f, 5.17f, 6.5f, 6f, 6.5f)
                close()
            }
        }.build()
    }

    val Bin: ImageVector by lazy {
        ImageVector.Builder("Bin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 6.5f)
                horizontalLineTo(20f)
                moveTo(9f, 6.5f)
                verticalLineTo(4.75f)
                curveTo(9f, 4.06f, 9.56f, 3.5f, 10.25f, 3.5f)
                horizontalLineTo(13.75f)
                curveTo(14.44f, 3.5f, 15f, 4.06f, 15f, 4.75f)
                verticalLineTo(6.5f)
                moveTo(6.25f, 6.5f)
                lineTo(7.1f, 19.1f)
                curveTo(7.17f, 19.89f, 7.83f, 20.5f, 8.6f, 20.5f)
                horizontalLineTo(15.4f)
                curveTo(16.17f, 20.5f, 16.83f, 19.89f, 16.9f, 19.1f)
                lineTo(17.75f, 6.5f)
                moveTo(10f, 10.5f)
                verticalLineTo(16.5f)
                moveTo(14f, 10.5f)
                verticalLineTo(16.5f)
            }
        }.build()
    }

    val Check: ImageVector by lazy {
        ImageVector.Builder("Check", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 12.5f)
                lineTo(9.5f, 17.5f)
                lineTo(19.5f, 7f)
            }
        }.build()
    }

    val Close: ImageVector by lazy {
        ImageVector.Builder("Close", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }.build()
    }

    val Back: ImageVector by lazy {
        ImageVector.Builder("Back", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15f, 5.5f)
                lineTo(8.5f, 12f)
                lineTo(15f, 18.5f)
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder("ChevronRight", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9.5f, 6f)
                lineTo(15.5f, 12f)
                lineTo(9.5f, 18f)
            }
        }.build()
    }

    val Undo: ImageVector by lazy {
        ImageVector.Builder("Undo", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8f, 7f)
                lineTo(4f, 11f)
                lineTo(8f, 15f)
                moveTo(4.5f, 11f)
                horizontalLineTo(14.5f)
                curveTo(17.54f, 11f, 20f, 13.46f, 20f, 16.5f)
                verticalLineTo(17.5f)
            }
        }.build()
    }

    val Restore: ImageVector by lazy {
        ImageVector.Builder("Restore", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 12f)
                curveTo(4f, 7.58f, 7.58f, 4f, 12f, 4f)
                curveTo(15.3f, 4f, 18.14f, 6.0f, 19.36f, 8.85f)
                moveTo(19.5f, 4.5f)
                verticalLineTo(9f)
                horizontalLineTo(15f)
                moveTo(20f, 12f)
                curveTo(20f, 16.42f, 16.42f, 20f, 12f, 20f)
                curveTo(8.7f, 20f, 5.86f, 18.0f, 4.64f, 15.15f)
            }
        }.build()
    }

    val Skip: ImageVector by lazy {
        ImageVector.Builder("Skip", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 7f)
                lineTo(10.5f, 12f)
                lineTo(5f, 17f)
                moveTo(12.5f, 7f)
                lineTo(18f, 12f)
                lineTo(12.5f, 17f)
            }
        }.build()
    }

    val Photo: ImageVector by lazy {
        ImageVector.Builder("Photo", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 4f)
                horizontalLineTo(18.5f)
                curveTo(19.6f, 4f, 20.5f, 4.9f, 20.5f, 6f)
                verticalLineTo(18f)
                curveTo(20.5f, 19.1f, 19.6f, 20f, 18.5f, 20f)
                horizontalLineTo(5.5f)
                curveTo(4.4f, 20f, 3.5f, 19.1f, 3.5f, 18f)
                verticalLineTo(6f)
                curveTo(3.5f, 4.9f, 4.4f, 4f, 5.5f, 4f)
                close()
                moveTo(4f, 16.5f)
                lineTo(9f, 11.5f)
                lineTo(13.5f, 16f)
                lineTo(16.5f, 13f)
                lineTo(20f, 16.5f)
            }
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
            ) {
                moveTo(9.5f, 8.5f)
                arcToRelative(1.25f, 1.25f, 0f, isMoreThanHalf = true, isPositiveArc = false, -2.5f, 0f)
                arcToRelative(1.25f, 1.25f, 0f, isMoreThanHalf = true, isPositiveArc = false, 2.5f, 0f)
                close()
            }
        }.build()
    }

    val Video: ImageVector by lazy {
        ImageVector.Builder("Video", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 5f)
                horizontalLineTo(18.5f)
                curveTo(19.6f, 5f, 20.5f, 5.9f, 20.5f, 7f)
                verticalLineTo(17f)
                curveTo(20.5f, 18.1f, 19.6f, 19f, 18.5f, 19f)
                horizontalLineTo(5.5f)
                curveTo(4.4f, 19f, 3.5f, 18.1f, 3.5f, 17f)
                verticalLineTo(7f)
                curveTo(3.5f, 5.9f, 4.4f, 5f, 5.5f, 5f)
                close()
                moveTo(10f, 9f)
                lineTo(15.5f, 12f)
                lineTo(10f, 15f)
                close()
            }
        }.build()
    }

    val PlayFilled: ImageVector by lazy {
        ImageVector.Builder("PlayFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(8f, 6.2f)
                curveTo(8f, 5.38f, 8.9f, 4.88f, 9.6f, 5.31f)
                lineTo(18.4f, 10.61f)
                curveTo(19.07f, 11.02f, 19.07f, 11.98f, 18.4f, 12.39f)
                lineTo(9.6f, 17.69f)
                curveTo(8.9f, 18.12f, 8f, 17.62f, 8f, 16.8f)
                close()
            }
        }.build()
    }

    val SortOrder: ImageVector by lazy {
        ImageVector.Builder("SortOrder", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                moveTo(7f, 12f)
                horizontalLineTo(17f)
                moveTo(10f, 17f)
                horizontalLineTo(14f)
            }
        }.build()
    }

    val SelectAll: ImageVector by lazy {
        ImageVector.Builder("SelectAll", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 4f)
                horizontalLineTo(19f)
                curveTo(19.55f, 4f, 20f, 4.45f, 20f, 5f)
                verticalLineTo(19f)
                curveTo(20f, 19.55f, 19.55f, 20f, 19f, 20f)
                horizontalLineTo(5f)
                curveTo(4.45f, 20f, 4f, 19.55f, 4f, 19f)
                verticalLineTo(5f)
                curveTo(4f, 4.45f, 4.45f, 4f, 5f, 4f)
                close()
                moveTo(8f, 12.2f)
                lineTo(10.8f, 15f)
                lineTo(16.2f, 9.2f)
            }
        }.build()
    }

    val ShieldCheck: ImageVector by lazy {
        ImageVector.Builder("ShieldCheck", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                lineTo(5f, 6f)
                verticalLineTo(11.5f)
                curveTo(5f, 16.0f, 8.0f, 19.7f, 12f, 21f)
                curveTo(16.0f, 19.7f, 19f, 16.0f, 19f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(9f, 12.2f)
                lineTo(11.2f, 14.4f)
                lineTo(15.5f, 9.8f)
            }
        }.build()
    }

    val AlertCircle: ImageVector by lazy {
        ImageVector.Builder("AlertCircle", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3.5f)
                arcToRelative(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 17f)
                arcToRelative(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, -17f)
                close()
                moveTo(12f, 8f)
                verticalLineTo(12.5f)
                moveTo(12f, 15.8f)
                verticalLineTo(16f)
            }
        }.build()
    }

    val Sun: ImageVector by lazy {
        ImageVector.Builder("Sun", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 8f)
                arcToRelative(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 8f)
                arcToRelative(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, -8f)
                close()
                moveTo(12f, 2.75f)
                verticalLineTo(4.75f)
                moveTo(12f, 19.25f)
                verticalLineTo(21.25f)
                moveTo(2.75f, 12f)
                horizontalLineTo(4.75f)
                moveTo(19.25f, 12f)
                horizontalLineTo(21.25f)
                moveTo(5.46f, 5.46f)
                lineTo(6.88f, 6.88f)
                moveTo(17.12f, 17.12f)
                lineTo(18.54f, 18.54f)
                moveTo(18.54f, 5.46f)
                lineTo(17.12f, 6.88f)
                moveTo(6.88f, 17.12f)
                lineTo(5.46f, 18.54f)
            }
        }.build()
    }

    val Moon: ImageVector by lazy {
        ImageVector.Builder("Moon", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20.2f, 14.4f)
                arcToRelative(8.2f, 8.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, -10.6f, -10.6f)
                arcToRelative(6.4f, 6.4f, 0f, isMoreThanHalf = false, isPositiveArc = false, 10.6f, 10.6f)
                close()
            }
        }.build()
    }

    val Help: ImageVector by lazy {
        ImageVector.Builder("Help", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3.5f)
                arcToRelative(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, 17f)
                arcToRelative(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 0f, -17f)
                close()
                moveTo(9.4f, 9.6f)
                curveTo(9.6f, 8.25f, 10.65f, 7.5f, 12f, 7.5f)
                curveTo(13.45f, 7.5f, 14.6f, 8.4f, 14.6f, 9.75f)
                curveTo(14.6f, 11.2f, 13.1f, 11.65f, 12.25f, 12.35f)
                curveTo(11.95f, 12.6f, 11.85f, 12.95f, 11.85f, 13.45f)
                moveTo(12f, 16.3f)
                verticalLineTo(16.45f)
            }
        }.build()
    }

    val ChevronDown: ImageVector by lazy {
        ImageVector.Builder("ChevronDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Stroke,
                strokeLineWidth = StrokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 9.5f)
                lineTo(12f, 15f)
                lineTo(17.5f, 9.5f)
            }
        }.build()
    }
}
