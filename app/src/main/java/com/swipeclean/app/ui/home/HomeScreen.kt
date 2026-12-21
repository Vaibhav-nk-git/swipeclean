package com.swipeclean.app.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.swipeclean.app.data.BinSummary
import com.swipeclean.app.data.Formatters
import com.swipeclean.app.data.KindStats
import com.swipeclean.app.data.MediaKind
import com.swipeclean.app.ui.components.AppIcons
import com.swipeclean.app.ui.theme.Radii
import com.swipeclean.app.ui.theme.Spacing
import com.swipeclean.app.ui.theme.SwipeCleanTheme

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    hasPartialVisualAccess: Boolean,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onShowTour: () -> Unit,
    onAllowFullAccess: () -> Unit,
    onOpenSort: (MediaKind) -> Unit,
    onOpenBin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.md, vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        // Calm header with tour & theme toggle actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.xs, bottom = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
            ) {
                Text(
                    text = "SwipeClean",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Swipe right to keep, left to move to the bin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onShowTour) {
                Icon(
                    imageVector = AppIcons.Help,
                    contentDescription = "Show app tour",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(onClick = onToggleTheme) {
                Icon(
                    imageVector = if (isDarkTheme) AppIcons.Sun else AppIcons.Moon,
                    contentDescription = if (isDarkTheme) "Switch to light mode" else "Switch to dark mode",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        if (hasPartialVisualAccess) {
            PartialAccessBanner(onAllowFullAccess = onAllowFullAccess)
        }

        MediaCategoryCard(
            title = "Photos",
            icon = AppIcons.Photo,
            stats = overview.photos,
            emptyLabel = "No photos found",
            onClick = { onOpenSort(MediaKind.PHOTO) },
        )

        MediaCategoryCard(
            title = "Videos",
            icon = AppIcons.Video,
            stats = overview.videos,
            emptyLabel = "No videos found",
            onClick = { onOpenSort(MediaKind.VIDEO) },
        )

        BinSummaryCard(
            bin = overview.bin,
            onOpenBin = onOpenBin,
        )

        Spacer(modifier = Modifier.height(Spacing.sm))
    }
}

@Composable
private fun PartialAccessBanner(
    onAllowFullAccess: () -> Unit,
) {
    val semantic = SwipeCleanTheme.semantic
    Surface(
        shape = RoundedCornerShape(Radii.card),
        color = semantic.warningSoft,
        border = BorderStroke(1.dp, semantic.warning.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.AlertCircle,
                contentDescription = null,
                tint = semantic.warning,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Limited access enabled",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Only selected photos are visible.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onAllowFullAccess) {
                Text(
                    text = "Allow full access",
                    style = MaterialTheme.typography.labelLarge,
                    color = semantic.warning,
                )
            }
        }
    }
}

@Composable
private fun MediaCategoryCard(
    title: String,
    icon: ImageVector,
    stats: KindStats,
    emptyLabel: String,
    onClick: () -> Unit,
) {
    val semantic = SwipeCleanTheme.semantic
    val animatedProgress by animateFloatAsState(
        targetValue = stats.progress,
        animationSpec = tween(durationMillis = 320),
        label = "${title}_progress",
    )

    val subtitle = when {
        stats.total == 0 -> emptyLabel
        stats.undecided == 0 -> "All caught up"
        else -> "${stats.undecided} left to sort"
    }

    Surface(
        shape = RoundedCornerShape(Radii.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radii.card))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md + 4.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = semantic.accentSoft,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(Spacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            if (stats.total > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = semantic.surfaceSubtle,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                    Text(
                        text = "${stats.sorted} of ${stats.total} sorted",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BinSummaryCard(
    bin: BinSummary,
    onOpenBin: () -> Unit,
) {
    val summaryText = if (bin.count == 0) {
        "Bin is empty"
    } else {
        "${bin.count} in the bin · ${Formatters.formatBytes(bin.totalBytes)} can be freed"
    }
    val helperText = if (bin.count == 0) {
        "Items you swipe left appear here before permanent deletion."
    } else {
        "Open the bin to restore items or delete them permanently."
    }

    Surface(
        shape = RoundedCornerShape(Radii.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md + 4.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (bin.count > 0) {
                                SwipeCleanTheme.semantic.trashSoft
                            } else {
                                SwipeCleanTheme.semantic.surfaceSubtle
                            },
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.Bin,
                        contentDescription = null,
                        tint = if (bin.count > 0) {
                            SwipeCleanTheme.semantic.trash
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(Spacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = helperText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = onOpenBin,
                shape = RoundedCornerShape(Radii.button),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Text(
                    text = "Open bin",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
