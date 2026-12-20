package com.swipeclean.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.swipeclean.app.data.Formatters
import com.swipeclean.app.data.MediaItemEntity
import com.swipeclean.app.data.OperationKind
import com.swipeclean.app.data.OperationProgress
import com.swipeclean.app.ui.theme.Radii
import com.swipeclean.app.ui.theme.Spacing
import com.swipeclean.app.ui.theme.SwipeCleanTheme

/**
 * Full-screen live progress screen for one-by-one permanent delete and restore.
 * Keeps the screen awake while running and survives navigation/configuration changes
 * because progress is driven by the application-scoped MediaOps coroutine.
 */
@Composable
fun OperationProgressScreen(
    progress: OperationProgress<MediaItemEntity>,
    onCancel: () -> Unit,
    onRetryFailed: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    DisposableEffect(progress.isRunning) {
        val previous = view.keepScreenOn
        if (progress.isRunning) {
            view.keepScreenOn = true
        }
        onDispose {
            view.keepScreenOn = previous
        }
    }

    val isDelete = progress.kind == OperationKind.DELETE
    val semantic = SwipeCleanTheme.semantic
    val accentColor = when {
        progress.isRunning && isDelete -> semantic.trash
        progress.isRunning && !isDelete -> MaterialTheme.colorScheme.primary
        progress.failures > 0 -> semantic.warning
        else -> semantic.keep
    }
    val accentSoft = when {
        progress.isRunning && isDelete -> semantic.trashSoft
        progress.isRunning && !isDelete -> semantic.accentSoft
        progress.failures > 0 -> semantic.warningSoft
        else -> semantic.keepSoft
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(color = accentSoft, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when {
                        !progress.isRunning && progress.failures > 0 -> AppIcons.AlertCircle
                        !progress.isRunning -> AppIcons.Check
                        isDelete -> AppIcons.Bin
                        else -> AppIcons.Restore
                    },
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp),
                )
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            if (progress.isRunning) {
                val verb = if (isDelete) "Deleting…" else "Restoring…"
                Text(
                    text = "$verb ${progress.done} / ${progress.total}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
                val bytesLabel = if (isDelete) {
                    "${Formatters.formatBytes(progress.bytesProcessed)} freed so far"
                } else {
                    "${Formatters.formatBytes(progress.bytesProcessed)} restored so far"
                }
                Text(
                    text = bytesLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (progress.failures > 0) {
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = "${Formatters.itemCountLabel(progress.failures, "failure", "failures")}",
                        style = MaterialTheme.typography.labelLarge,
                        color = semantic.warning,
                    )
                }

                Spacer(modifier = Modifier.height(Spacing.lg))

                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accentColor,
                    trackColor = semantic.surfaceSubtle,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )

                Spacer(modifier = Modifier.height(Spacing.xl))

                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(Radii.button),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            } else {
                val succeeded = progress.succeededCount
                val titleText = when {
                    progress.isCancelled && isDelete ->
                        "Stopped · deleted ${Formatters.itemCountLabel(succeeded)}"
                    progress.isCancelled ->
                        "Stopped · restored ${Formatters.itemCountLabel(succeeded)}"
                    isDelete ->
                        "Deleted ${Formatters.itemCountLabel(succeeded)}"
                    else ->
                        "Restored ${Formatters.itemCountLabel(succeeded)}"
                }
                val summaryDetail = if (isDelete) {
                    "Freed ${Formatters.formatBytes(progress.bytesProcessed)}"
                } else {
                    "${Formatters.formatBytes(progress.bytesProcessed)} moved back to sort"
                }

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = summaryDetail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (progress.failures > 0) {
                    Spacer(modifier = Modifier.height(Spacing.lg))
                    Surface(
                        shape = RoundedCornerShape(Radii.card),
                        color = semantic.warningSoft,
                        border = BorderStroke(1.dp, semantic.warning.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.md),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                        ) {
                            Text(
                                text = "${Formatters.itemCountLabel(progress.failures, "item", "items")} failed",
                                style = MaterialTheme.typography.labelLarge,
                                color = semantic.warning,
                            )
                            progress.failedItems.take(3).forEach { failed ->
                                Text(
                                    text = "${failed.item.displayName}: ${failed.error}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                            if (progress.failures > 3) {
                                Text(
                                    text = "And ${progress.failures - 3} more",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Spacing.xl))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (progress.failures > 0) {
                        OutlinedButton(
                            onClick = onRetryFailed,
                            shape = RoundedCornerShape(Radii.button),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text(
                                text = "Retry failed",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Spacer(modifier = Modifier.width(0.dp))
                    }
                    Button(
                        onClick = onDone,
                        shape = RoundedCornerShape(Radii.button),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
