package com.swipeclean.app.ui.bin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.swipeclean.app.data.Formatters
import com.swipeclean.app.data.MediaItemEntity
import com.swipeclean.app.ui.components.AppIcons
import com.swipeclean.app.ui.components.EmptyState
import com.swipeclean.app.ui.components.MediaThumbnail
import com.swipeclean.app.ui.theme.Radii
import com.swipeclean.app.ui.theme.Spacing
import com.swipeclean.app.ui.theme.SwipeCleanTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BinScreen(
    viewModel: BinViewModel,
    onOpenPreview: (MediaItemEntity) -> Unit,
    onGoToSort: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showConfirmDelete by remember { mutableStateOf(false) }

    BackHandler(enabled = state.isSelecting) {
        viewModel.clearSelection()
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header (switches cleanly into selection bar during multi-select)
        if (state.isSelecting) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = viewModel::clearSelection) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "Clear selection",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = "${state.selectedIds.size} selected",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = viewModel::selectAllOrClear) {
                    Text(
                        text = if (state.allSelected) "Clear" else "Select all",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md, vertical = Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recycle Bin",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    val subtitle = if (state.items.isEmpty()) {
                        "No items waiting to be deleted"
                    } else {
                        "${Formatters.itemCountLabel(state.items.size)} · ${Formatters.formatBytes(state.totalBytes)}"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.items.isNotEmpty()) {
                    IconButton(onClick = viewModel::selectAllOrClear) {
                        Icon(
                            imageVector = AppIcons.SelectAll,
                            contentDescription = "Select all",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        if (state.items.isEmpty()) {
            EmptyState(
                icon = AppIcons.Bin,
                title = "Bin is empty",
                subtitle = "Swipe left on photos or videos in Sort to move them here.",
                actionLabel = "Start sorting",
                onAction = onGoToSort,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    horizontal = Spacing.md,
                    vertical = Spacing.xs,
                ),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                items(
                    items = state.items,
                    key = { it.id },
                ) { item ->
                    val selected = item.id in state.selectedIds
                    BinGridCell(
                        item = item,
                        isSelecting = state.isSelecting,
                        isSelected = selected,
                        onClick = {
                            if (state.isSelecting) {
                                viewModel.toggleSelection(item.id)
                            } else {
                                onOpenPreview(item)
                            }
                        },
                        onLongClick = { viewModel.toggleSelection(item.id) },
                    )
                }
            }

            // Bottom action bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val semantic = SwipeCleanTheme.semantic
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    OutlinedButton(
                        onClick = viewModel::restoreTargets,
                        shape = RoundedCornerShape(Radii.button),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = if (state.isSelecting) "Restore (${state.selectedIds.size})" else "Restore all",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }

                    Button(
                        onClick = { showConfirmDelete = true },
                        shape = RoundedCornerShape(Radii.button),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semantic.trash,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = if (state.isSelecting) {
                                "Delete (${state.selectedIds.size})"
                            } else {
                                "Delete permanently"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    if (showConfirmDelete) {
        val count = state.targetItems.size
        val sizeText = Formatters.formatBytes(state.targetBytes)
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Delete permanently?",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = "Permanently delete ${Formatters.itemCountLabel(count)} ($sizeText)? This can't be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDelete = false
                        viewModel.confirmDeleteTargets()
                    },
                    shape = RoundedCornerShape(Radii.button),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SwipeCleanTheme.semantic.trash,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = "Delete permanently",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BinGridCell(
    item: MediaItemEntity,
    isSelecting: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val shape = RoundedCornerShape(Radii.thumbnail)
    val accent = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(shape)
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, accent, shape)
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        MediaThumbnail(
            item = item,
            cornerRadiusDp = Radii.thumbnail.value.toInt(),
            modifier = Modifier.fillMaxSize(),
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(accent.copy(alpha = 0.22f)),
            )
        }

        if (isSelecting) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .background(
                        color = if (isSelected) accent else Color(0x80111110),
                        shape = CircleShape,
                    )
                    .border(
                        width = 1.5.dp,
                        color = Color.White,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}
