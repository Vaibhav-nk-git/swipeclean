package com.swipeclean.app.ui.sort

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.swipeclean.app.data.DecisionEngine
import com.swipeclean.app.data.Formatters
import com.swipeclean.app.data.MediaItemEntity
import com.swipeclean.app.data.MediaKind
import com.swipeclean.app.data.SortOrder
import com.swipeclean.app.data.SwipeDirection
import com.swipeclean.app.ui.components.AppIcons
import com.swipeclean.app.ui.components.EmptyState
import com.swipeclean.app.ui.theme.DisplayFontFamily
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
            // Only show a snackbar when an actual file error occurs.
            // Keep, delete, and undo actions stay quiet and snappy.
            if (message is SortMessage.Error) {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message.text,
                    duration = SnackbarDuration.Short,
                )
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
            var lastDeckWidthPx by remember { mutableFloatStateOf(1080f) }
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
                val undoAnim = state.pendingUndoAnimation?.takeIf { it.itemId == current.id }
                val cardOffsetX = remember(current.id) {
                    val startX = when (undoAnim?.fromDirection) {
                        SwipeDirection.RIGHT -> lastDeckWidthPx * 1.3f
                        SwipeDirection.LEFT -> -lastDeckWidthPx * 1.3f
                        null -> 0f
                    }
                    Animatable(startX)
                }
                val cardOffsetY = remember(current.id) { Animatable(0f) }

                // Play the exact reverse of the swipe animation when this card returns via Undo.
                LaunchedEffect(current.id, undoAnim) {
                    if (undoAnim != null) {
                        isAnimatingDecision = true
                        val startX = if (undoAnim.fromDirection == SwipeDirection.RIGHT) {
                            lastDeckWidthPx * 1.3f
                        } else {
                            -lastDeckWidthPx * 1.3f
                        }
                        if (abs(cardOffsetX.value) < lastDeckWidthPx * 0.1f) {
                            cardOffsetX.snapTo(startX)
                        }
                        cardOffsetY.snapTo(0f)
                        cardOffsetX.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(
                                durationMillis = 220,
                                easing = FastOutSlowInEasing,
                            ),
                        )
                        isAnimatingDecision = false
                        viewModel.consumeUndoAnimation(current.id)
                    }
                }

                fun commitSwipe(direction: SwipeDirection, targetX: Float) {
                    if (isAnimatingDecision) return
                    isAnimatingDecision = true
                    scope.launch {
                        cardOffsetX.animateTo(
                            targetValue = targetX,
                            animationSpec = tween(durationMillis = 150),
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

                    // Active draggable card.
                    // Gestures run on an untransformed parent Box so card translation/rotation
                    // can never distort pointer coordinates or invert fast-swipe velocity.
                    key(current.id) {
                        val velocityThresholdPx = with(density) { 520.dp.toPx() }
                        val flingTargetPx = widthPx * 1.3f

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(current.id) {
                                    detectTapGestures(
                                        onTap = { onOpenPreview(current) },
                                    )
                                }
                                .pointerInput(current.id) {
                                    var dragX = 0f
                                    var dragY = 0f
                                    val samples = ArrayDeque<Pair<Long, Float>>()

                                    detectDragGestures(
                                        onDragStart = {
                                            dragX = cardOffsetX.value
                                            dragY = cardOffsetY.value
                                            samples.clear()
                                        },
                                        onDrag = { change, dragAmount ->
                                            if (isAnimatingDecision) return@detectDragGestures
                                            change.consume()
                                            dragX += dragAmount.x
                                            dragY += dragAmount.y * 0.2f

                                            val now = change.uptimeMillis
                                            samples.addLast(now to dragX)
                                            while (samples.size > 1 && now - samples.first().first > 120L) {
                                                samples.removeFirst()
                                            }

                                            scope.launch {
                                                cardOffsetX.snapTo(dragX)
                                                cardOffsetY.snapTo(dragY)
                                            }
                                        },
                                        onDragEnd = {
                                            if (isAnimatingDecision) return@detectDragGestures
                                            val vx = if (samples.size >= 2) {
                                                val first = samples.first()
                                                val last = samples.last()
                                                val dtSec = (last.first - first.first) / 1000f
                                                if (dtSec > 0.008f) (last.second - first.second) / dtSec else 0f
                                            } else {
                                                0f
                                            }
                                            samples.clear()

                                            val direction = DecisionEngine.resolveSwipeDirection(
                                                displacementX = dragX,
                                                velocityX = vx,
                                                cardWidthPx = widthPx,
                                                minFlickVelocityPx = velocityThresholdPx,
                                            )
                                            when (direction) {
                                                SwipeDirection.RIGHT -> commitSwipe(SwipeDirection.RIGHT, flingTargetPx)
                                                SwipeDirection.LEFT -> commitSwipe(SwipeDirection.LEFT, -flingTargetPx)
                                                null -> {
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
                                            samples.clear()
                                            scope.launch {
                                                cardOffsetX.animateTo(0f)
                                                cardOffsetY.animateTo(0f)
                                            }
                                        },
                                    )
                                },
                        ) {
                            SwipeMediaCard(
                                item = current,
                                overlayProgress = dragProgress,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = cardOffsetX.value
                                        translationY = cardOffsetY.value
                                        rotationZ = (cardOffsetX.value / widthPx) * 14f
                                    },
                            )
                        }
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
        }

        // Second row: clear remaining counter on the left, labeled sort dropdown pill on the right.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val noun = if (selectedKind == MediaKind.PHOTO) {
                if (remainingCount == 1) "photo" else "photos"
            } else {
                if (remainingCount == 1) "video" else "videos"
            }
            Text(
                text = if (remainingCount == 0) "All caught up" else "$remainingCount $noun left",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp),
            )

            Box {
                Surface(
                    shape = RoundedCornerShape(Radii.chip),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radii.chip))
                        .clickable { menuExpanded = true }
                        .semantics { contentDescription = "Change sort order" },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.SortOrder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = sortOrderLabel(sortOrder),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = AppIcons.ChevronDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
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
        color = Color(0xFF0C0C0B),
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
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center,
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

            // Subtle drag tint + crisp KEEP / DELETE stamp words popping on the moving photo
            if (overlayProgress > 0.04f) {
                val strength = overlayProgress.coerceIn(0f, 1f)
                val popAlpha = (strength * 1.5f).coerceIn(0f, 1f)
                val popScale = 0.85f + 0.15f * popAlpha
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(semantic.keep.copy(alpha = 0.22f * strength)),
                ) {
                    SwipeStamp(
                        label = "KEEP",
                        accent = semantic.keep,
                        rotation = -10f,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(Spacing.lg)
                            .graphicsLayer {
                                alpha = popAlpha
                                scaleX = popScale
                                scaleY = popScale
                            },
                    )
                }
            } else if (overlayProgress < -0.04f) {
                val strength = (-overlayProgress).coerceIn(0f, 1f)
                val popAlpha = (strength * 1.5f).coerceIn(0f, 1f)
                val popScale = 0.85f + 0.15f * popAlpha
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(semantic.trash.copy(alpha = 0.22f * strength)),
                ) {
                    SwipeStamp(
                        label = "DELETE",
                        accent = semantic.trash,
                        rotation = 10f,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(Spacing.lg)
                            .graphicsLayer {
                                alpha = popAlpha
                                scaleX = popScale
                                scaleY = popScale
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeStamp(
    label: String,
    accent: Color,
    rotation: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .rotate(rotation)
            .background(Color(0xB80E0E0D), RoundedCornerShape(Radii.chip))
            .border(2.5.dp, accent, RoundedCornerShape(Radii.chip))
            .padding(horizontal = Spacing.md, vertical = Spacing.xs),
    ) {
        Text(
            text = label,
            color = accent,
            fontFamily = DisplayFontFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp,
        )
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
