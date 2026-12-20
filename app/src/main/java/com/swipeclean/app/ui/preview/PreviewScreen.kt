package com.swipeclean.app.ui.preview

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.swipeclean.app.data.Formatters
import com.swipeclean.app.data.ItemState
import com.swipeclean.app.data.MediaKind
import com.swipeclean.app.ui.components.AppIcons
import com.swipeclean.app.ui.theme.Radii
import com.swipeclean.app.ui.theme.Spacing
import com.swipeclean.app.ui.theme.SwipeCleanTheme

private val PreviewBackdrop = Color(0xFF0A0A09)

@Composable
fun PreviewScreen(
    viewModel: PreviewViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item by viewModel.item.collectAsStateWithLifecycle()
    var dismissDragY by remember { mutableFloatStateOf(0f) }
    var scale by remember { mutableFloatStateOf(1f) }
    var showConfirmDelete by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PreviewBackdrop)
            .pointerInput(scale) {
                if (scale <= 1.01f) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dismissDragY > 180f) {
                                onClose()
                            } else {
                                dismissDragY = 0f
                            }
                        },
                        onDragCancel = { dismissDragY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            val next = dismissDragY + dragAmount
                            if (next >= 0f) {
                                dismissDragY = next
                            }
                        },
                    )
                }
            },
    ) {
        val current = item
        if (current != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = dismissDragY
                        val progress = (dismissDragY / 600f).coerceIn(0f, 0.4f)
                        alpha = 1f - progress
                    },
            ) {
                if (current.kind == MediaKind.VIDEO) {
                    VideoPlayerView(
                        uri = current.uri,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 84.dp),
                    )
                } else {
                    ZoomablePhotoView(
                        uri = current.uri,
                        contentDescription = current.displayName,
                        scale = scale,
                        onScaleChange = { scale = it },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Top bar with close X and metadata
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color(0x990A0A09))
                    .safeDrawingPadding()
                    .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "Close preview",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = current.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = buildList {
                        add(Formatters.formatBytes(current.sizeBytes))
                        val date = Formatters.formatDate(current.dateAddedSec)
                        if (date.isNotBlank()) add(date)
                        if (current.kind == MediaKind.VIDEO && current.durationMs > 0L) {
                            add(Formatters.formatDuration(current.durationMs))
                        }
                    }.joinToString(" · ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
                }
            }

            // Bottom action bar
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xB30A0A09))
                    .safeDrawingPadding()
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                val semantic = SwipeCleanTheme.semantic
                if (current.state == ItemState.TRASHED) {
                    OutlinedButton(
                        onClick = { viewModel.restore(current, onClose) },
                        shape = RoundedCornerShape(Radii.button),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = "Restore",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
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
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = "Delete permanently",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Button(
                        onClick = { viewModel.trash(current, onClose) },
                        shape = RoundedCornerShape(Radii.button),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semantic.trash,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = "Trash",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Button(
                        onClick = { viewModel.keep(current, onClose) },
                        shape = RoundedCornerShape(Radii.button),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semantic.keep,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = "Keep",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            if (showConfirmDelete) {
                AlertDialog(
                    onDismissRequest = { showConfirmDelete = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = {
                        Text(
                            text = "Delete permanently?",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    text = {
                        Text(
                            text = "Permanently delete 1 item (${Formatters.formatBytes(current.sizeBytes)})? This can't be undone.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    dismissButton = {
                        TextButton(onClick = { showConfirmDelete = false }) {
                            Text("Cancel", style = MaterialTheme.typography.labelLarge)
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showConfirmDelete = false
                                viewModel.deletePermanently(current, onClose)
                            },
                            shape = RoundedCornerShape(Radii.button),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SwipeCleanTheme.semantic.trash,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text("Delete permanently", style = MaterialTheme.typography.labelLarge)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ZoomablePhotoView(
    uri: String,
    contentDescription: String,
    scale: Float,
    onScaleChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    val currentScale by rememberUpdatedState(scale)
    val currentOnScaleChange by rememberUpdatedState(onScaleChange)

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (currentScale > 1.05f) {
                            currentOnScaleChange(1f)
                            offsetX = 0f
                            offsetY = 0f
                        } else {
                            currentOnScaleChange(2.5f)
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (currentScale * zoom).coerceIn(1f, 5f)
                    currentOnScaleChange(newScale)
                    if (newScale > 1.01f) {
                        val maxOffset = (newScale - 1f) * 600f
                        offsetX = (offsetX + pan.x).coerceIn(-maxOffset, maxOffset)
                        offsetY = (offsetY + pan.y).coerceIn(-maxOffset, maxOffset)
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(uri)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                },
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayerView(
    uri: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                player.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.release()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = true
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        },
        update = { view ->
            if (view.player !== player) {
                view.player = player
            }
        },
    )
}
