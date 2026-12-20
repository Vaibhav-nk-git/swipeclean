package com.swipeclean.app.ui.sort

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.swipeclean.app.data.Formatters
import com.swipeclean.app.data.MediaItemEntity
import com.swipeclean.app.data.MediaKind
import com.swipeclean.app.data.SortOrder
import com.swipeclean.app.data.SwipeDirection
import com.swipeclean.app.ui.components.AppIcons
import com.swipeclean.app.ui.components.EmptyState
import com.swipeclean.app.ui.theme.Radii
import com.swipeclean.app.ui.theme.Spacing
import com.swipeclean.app.ui.theme.SwipeCleanTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun SortScreen(
    viewModel: SortViewModel,
    onOpenPreview: (MediaItemEntity) -> Unit,
    onOpenBin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var isAnimatingDecision by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            when (message) {
                is SortMessage.Swiped -> {
                    val label = if (message.direction == SwipeDirection.RIGHT) {
                        "Kept"
                    } else {
                        "Moved to bin"
                    }
                    val result = snackbarHostState.showSnackbar(
                        message = label,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoLast()
                    }
                }
                is SortMessage.Undone -> {
                    snackbarHostState.showSnackbar(
                        message = "Undid last swipe",
                        duration = SnackbarDuration.Short,
                    )
                }
                is SortMessage.Error -> {
                    snackbarHostState.showSnackbar(
                        message = message.text,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.md),
        ) {
            SortTopBar(
                selectedKind = state.mediaKind,
                remainingCount = state.remainingCount,
                sortOrder = state.sortOrder,
                canUndo = state.canUndo,
                onSelectKind = viewModel::selectMediaKind,
                onSelectSortOrder = viewModel::selectSortOrder,
                onUndo = viewModel::undoLast,
            )

            AnimatedVisibility(
                visible = state.showHint && state.currentItem != null,
                enter = fadeIn(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                FirstRunHintBanner(
                    onDismiss = viewModel::dismissHint,
                    modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.xs),
                )
            }

            val current = state.currentItem
            if (current == null) {
                val otherLabel = if (state.mediaKind == MediaKind.PHOTO) "videos" else "photos"
                val subtitle = if (state.otherKindRemaining > 0) {
                    "You still have ${state.otherKindRemaining} $otherLabel left to sort."
                } else {
                    "Review your recycle bin whenever you're ready to free up space."
                }
                EmptyState(
                    icon = AppIcons.Check,
                    title = "All caught up",
                    subtitle = subtitle,
                    actionLabel = "Open bin",
                    onAction = onOpenBin,
                    modifier = Modifier.weight(1f),
                )
            } else {
                val cardOffsetX = remember(current.id) { Animatable(0f) }
                val cardOffsetY = remember(current.id) { Animatable(0f) }
                var lastDeckWidthPx by remember { mutableFloatStateOf(1080f) }

                fun commitSwipe(direction: SwipeDirection, targetX: Float) {
                    if (isAnimatingDecision) return
                    isAnimatingDecision = true
                    scope.launch {
                        cardOffsetX.animateTo(
                            targetValue = targetX,
                            animationSpec = tween(durationMillis = 200),
                        )
                        viewModel.swipe(current, direction)
                        isAnimatingDecision = false
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = Spacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    val density = LocalDensity.current
                    val widthPx = with(density) { maxWidth.toPx() }
                    LaunchedEffect(widthPx) { lastDeckWidthPx = widthPx }
                    val dragProgress = (cardOffsetX.value / (widthPx * 0.45f)).coerceIn(-1f, 1f)
                    val peekScale = 0.94f + 0.06f * abs(dragProgress)
                    val peekTranslateY = with(density) {
                        (14.dp.toPx()) * (1f - abs(dragProgress))
                    }

                    // Next card peeking behind
                    state.nextItem?.let { next ->
                        key(next.id) {
                            SwipeMediaCard(
                                item = next,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = peekScale
                                        scaleY = peekScale
                                        translationY = peekTranslateY
                                    }
                                    .alpha(0.72f + 0.28f * abs(dragProgress)),
                                overlayProgress = 0f,
                            )
                        }
                    }

                    // Active draggable card
                    key(current.id) {
                        val thresholdPx = widthPx * 0.30f
                        val velocityThresholdPx = with(density) { 680.dp.toPx() }
                        val flingTargetPx = widthPx * 1.25f

                        SwipeMediaCard(
                            item = current,
                            overlayProgress = dragProgress,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationX = cardOffsetX.value
                                    translationY = cardOffsetY.value
                                    rotationZ = (cardOffsetX.value / widthPx) * 14f
                                }
                                .pointerInput(current.id) {
                                    detectTapGestures(
                                        onTap = { onOpenPreview(current) },
                                    )
                                }
                                .pointerInput(current.id) {
                                    val velocityTracker = VelocityTracker()
                                    detectDragGestures(
                                        onDragStart = {
                                            velocityTracker.resetTracking()
                                        },
                                        onDrag = { change, dragAmount ->
                                            if (isAnimatingDecision) return@detectDragGestures
                                            change.consume()
                                            velocityTracker.addPosition(
                                                change.uptimeMillis,
                                                change.position,
                                            )
                                            scope.launch {
                                                cardOffsetX.snapTo(cardOffsetX.value + dragAmount.x)
                                                cardOffsetY.snapTo(cardOffsetY.value + dragAmount.y * 0.25f)
                                            }
                                        },
                                        onDragEnd = {
                                            if (isAnimatingDecision) return@detectDragGestures
                                            val vx = velocityTracker.calculateVelocity().x
                                            val x = cardOffsetX.value
                                            when {
                                                x > thresholdPx || vx > velocityThresholdPx -> {
                                                    commitSwipe(SwipeDirection.RIGHT, flingTargetPx)
                                                }
                                                x < -thresholdPx || vx < -velocityThresholdPx -> {
                                                    commitSwipe(SwipeDirection.LEFT, -flingTargetPx)
                                                }
                                                else -> {
                                                    scope.launch {
                                                        launch {
                                                            cardOffsetX.animateTo(
                                                                0f,
                                                                spring(
                                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                    stiffness = Spring.StiffnessMedium,
                                                                ),
                                                            )
                                                        }
                                                        launch {
                                                            cardOffsetY.animateTo(
                                                                0f,
                                                                spring(
                                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                                    stiffness = Spring.StiffnessMedium,
                                                                ),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            scope.launch {
                                                cardOffsetX.animateTo(0f)
                                                cardOffsetY.animateTo(0f)
                                            }
                                        },
                                    )
                                },
                        )
                    }
                }

                // Action buttons row under the card (Trash / Skip / Keep)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.xs, bottom = Spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.lg, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val semantic = SwipeCleanTheme.semantic
                    DeckActionButton(
                        icon = AppIcons.Bin,
                        contentDescription = "Trash item",
                        size = 64.dp,
                        iconSize = 26.dp,
                        containerColor = semantic.trashSoft,
                        contentColor = semantic.trash,
                        borderColor = semantic.trash.copy(alpha = 0.22f),
                        onClick = { commitSwipe(SwipeDirection.LEFT, -lastDeckWidthPx * 1.3f) },
                    )
                    DeckActionButton(
                        icon = AppIcons.Skip,
                        contentDescription = "Skip item",
                        size = 50.dp,
                        iconSize = 21.dp,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        borderColor = MaterialTheme.colorScheme.outline,
                        onClick = viewModel::skipCurrent,
                    )
                    DeckActionButton(
                        icon = AppIcons.Check,
                        contentDescription = "Keep item",
                        size = 64.dp,
                        iconSize = 28.dp,
                        containerColor = semantic.keepSoft,
                        contentColor = semantic.keep,
                        borderColor = semantic.keep.copy(alpha = 0.22f),
                        onClick = { commitSwipe(SwipeDirection.RIGHT, lastDeckWidthPx * 1.3f) },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = Spacing.md, vertical = Spacing.xs),
        )
    }
}

@Composable
private fun SortTopBar(
    selectedKind: MediaKind,
    remainingCount: Int,
    sortOrder: SortOrder,
    canUndo: Boolean,
    onSelectKind: (MediaKind) -> Unit,
    onSelectSortOrder: (SortOrder) -> Unit,
    onUndo: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.sm, bottom = Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SegmentedMediaToggle(
                selected = selectedKind,
                onSelect = onSelectKind,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.semantics { contentDescription = "Undo last swipe" },
                ) {
                    Icon(
                        imageVector = AppIcons.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.semantics { contentDescription = "Sort order" },
                    ) {
                        Icon(
                            imageVector = AppIcons.SortOrder,
                            contentDescription = "Sort order",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        SortOrderMenuItem(
                            label = "Newest first",
                            selected = sortOrder == SortOrder.NEWEST_FIRST,
                            onClick = {
                                menuExpanded = false
                                onSelectSortOrder(SortOrder.NEWEST_FIRST)
                            },
                        )
                        SortOrderMenuItem(
                            label = "Oldest first",
                            selected = sortOrder == SortOrder.OLDEST_FIRST,
                            onClick = {
                                menuExpanded = false
                                onSelectSortOrder(SortOrder.OLDEST_FIRST)
                            },
                        )
                        SortOrderMenuItem(
                            label = "Largest first",
                            selected = sortOrder == SortOrder.LARGEST_FIRST,
                            onClick = {
                                menuExpanded = false
                                onSelectSortOrder(SortOrder.LARGEST_FIRST)
                            },
                        )
                    }
                }
            }
        }

        val countText = if (remainingCount == 0) {
            "0 left"
        } else {
            "$remainingCount left · ${sortOrderLabel(sortOrder)}"
        }
        Text(
            text = countText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp),
        )
    }
}

@Composable
private fun SortOrderMenuItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        },
        trailingIcon = if (selected) {
            {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
        onClick = onClick,
    )
}

@Composable
private fun SegmentedMediaToggle(
    selected: MediaKind,
    onSelect: (MediaKind) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(Radii.button),
        color = SwipeCleanTheme.semantic.surfaceSubtle,
        modifier = Modifier.height(40.dp),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SegmentOption(
                label = "Photos",
                selected = selected == MediaKind.PHOTO,
                onClick = { onSelect(MediaKind.PHOTO) },
            )
            SegmentOption(
                label = "Videos",
                selected = selected == MediaKind.VIDEO,
                onClick = { onSelect(MediaKind.VIDEO) },
            )
        }
    }
}

@Composable
private fun SegmentOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(Radii.chip + 1.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        modifier = Modifier
            .clip(RoundedCornerShape(Radii.chip + 1.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = 7.dp),
        )
    }
}

@Composable
private fun FirstRunHintBanner(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(Radii.button),
        color = SwipeCleanTheme.semantic.accentSoft,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.sm + 4.dp, end = Spacing.xxs, top = Spacing.xxs, bottom = Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Swipe right to keep, left to trash",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = AppIcons.Close,
                    contentDescription = "Dismiss hint",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SwipeMediaCard(
    item: MediaItemEntity,
    overlayProgress: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val semantic = SwipeCleanTheme.semantic
    val shape = RoundedCornerShape(Radii.deckCard)

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
        modifier = modifier,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item.uri)
                    .crossfade(140)
                    .build(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            // Center play affordance on videos so tapping to preview feels obvious.
            if (item.kind == MediaKind.VIDEO) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(60.dp)
                        .background(
                            color = Color(0x8C111110),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.PlayFilled,
                        contentDescription = "Tap to play video",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            // Soft scrim at the bottom for metadata legibility
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(semantic.scrimTop, semantic.scrimBottom),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(Spacing.md + 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val metaParts = buildList {
                    add(Formatters.formatBytes(item.sizeBytes))
                    val date = Formatters.formatDate(item.dateAddedSec)
                    if (date.isNotBlank()) add(date)
                    if (item.kind == MediaKind.VIDEO && item.durationMs > 0L) {
                        add(Formatters.formatDuration(item.durationMs))
                    }
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }

            // Subtle drag tint + crisp status icon
            if (overlayProgress > 0.04f) {
                val strength = overlayProgress.coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(semantic.keep.copy(alpha = 0.24f * strength)),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(Spacing.lg)
                            .size(52.dp)
                            .alpha(strength)
                            .background(semantic.keep, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            } else if (overlayProgress < -0.04f) {
                val strength = (-overlayProgress).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(semantic.trash.copy(alpha = 0.24f * strength)),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(Spacing.lg)
                            .size(52.dp)
                            .alpha(strength)
                            .background(semantic.trash, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.Bin,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckActionButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

private fun sortOrderLabel(order: SortOrder): String = when (order) {
    SortOrder.NEWEST_FIRST -> "Newest first"
    SortOrder.OLDEST_FIRST -> "Oldest first"
    SortOrder.LARGEST_FIRST -> "Largest first"
}
