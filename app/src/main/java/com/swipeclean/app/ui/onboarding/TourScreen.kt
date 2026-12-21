package com.swipeclean.app.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swipeclean.app.ui.components.AppIcons
import com.swipeclean.app.ui.theme.DisplayFontFamily
import com.swipeclean.app.ui.theme.Radii
import com.swipeclean.app.ui.theme.Spacing
import com.swipeclean.app.ui.theme.SwipeCleanTheme

/**
 * Concise 3-step guided tour explaining every screen and control in SwipeClean.
 * Shown once on first entry after granting access, and re-openable from Home's Help button.
 */
@Composable
fun TourScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 3

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        ) {
            // Top bar with Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${step + 1} of $totalSteps",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onFinish) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Step content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "tour_step",
                ) { activeStep ->
                    when (activeStep) {
                        0 -> TourOverviewStep()
                        1 -> TourSwipeStep()
                        else -> TourBinStep()
                    }
                }
            }

            // Page indicator dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(totalSteps) { index ->
                    val active = index == step
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 22.dp else 6.dp)
                            .background(
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }

            // Navigation buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        shape = RoundedCornerShape(Radii.button),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Text(
                            text = "Back",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                Button(
                    onClick = {
                        if (step < totalSteps - 1) {
                            step += 1
                        } else {
                            onFinish()
                        }
                    },
                    shape = RoundedCornerShape(Radii.button),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(if (step > 0) 1.4f else 1f)
                        .height(50.dp),
                ) {
                    Text(
                        text = if (step < totalSteps - 1) "Next" else "Get started",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun TourOverviewStep() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(SwipeCleanTheme.semantic.accentSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Home,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }

        Text(
            text = "How SwipeClean works",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Three simple tabs keep everything easy to follow.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(Spacing.xxs))

        TourInfoRow(
            icon = AppIcons.Home,
            title = "Home",
            description = "See how many photos and videos are left to sort, plus space waiting in the bin.",
        )
        TourInfoRow(
            icon = AppIcons.SortDeck,
            title = "Sort",
            description = "Review one photo or video at a time. Switch between Photos and Videos at the top.",
        )
        TourInfoRow(
            icon = AppIcons.Bin,
            title = "Bin",
            description = "The only place files are permanently deleted. Restore mistakes anytime.",
        )
    }
}

@Composable
private fun TourSwipeStep() {
    val semantic = SwipeCleanTheme.semantic
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        // Visual stamp preview
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = Spacing.xs),
        ) {
            TourStampPill(
                label = "DELETE",
                color = semantic.trash,
                background = semantic.trashSoft,
                rotation = -8f,
            )
            TourStampPill(
                label = "KEEP",
                color = semantic.keep,
                background = semantic.keepSoft,
                rotation = 8f,
            )
        }

        Text(
            text = "Swipe to sort",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Every swipe has a matching button right under the card.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(Spacing.xxs))

        TourInfoRow(
            icon = AppIcons.Check,
            iconTint = semantic.keep,
            iconBg = semantic.keepSoft,
            title = "Swipe right · Keep",
            description = "Marks the item kept so it won't show up again.",
        )
        TourInfoRow(
            icon = AppIcons.Bin,
            iconTint = semantic.trash,
            iconBg = semantic.trashSoft,
            title = "Swipe left · Delete",
            description = "Moves it straight to the Recycle Bin. It is not erased yet.",
        )
        TourInfoRow(
            icon = AppIcons.Undo,
            title = "Skip, Preview & Undo",
            description = "Tap any card to zoom or play videos. Skip saves it for later. Undo is always in the top bar.",
        )
    }
}

@Composable
private fun TourBinStep() {
    val semantic = SwipeCleanTheme.semantic
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(semantic.trashSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.ShieldCheck,
                contentDescription = null,
                tint = semantic.trash,
                modifier = Modifier.size(30.dp),
            )
        }

        Text(
            text = "Safe permanent deleting",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Nothing is deleted forever until you confirm in the Bin.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(Spacing.xxs))

        TourInfoRow(
            icon = AppIcons.SelectAll,
            title = "Multi-select",
            description = "Long-press any item in the Bin to pick specific files, or tap Select all.",
        )
        TourInfoRow(
            icon = AppIcons.Restore,
            title = "Restore anytime",
            description = "Changed your mind? Restore selected items or everything back to Sort.",
        )
        TourInfoRow(
            icon = AppIcons.Bin,
            iconTint = semantic.trash,
            iconBg = semantic.trashSoft,
            title = "One confirmation, live progress",
            description = "Confirm once and watch items delete one by one with no system pop-ups.",
        )
    }
}

@Composable
private fun TourStampPill(
    label: String,
    color: Color,
    background: Color,
    rotation: Float,
) {
    Box(
        modifier = Modifier
            .rotate(rotation)
            .background(background, RoundedCornerShape(Radii.chip))
            .border(2.dp, color, RoundedCornerShape(Radii.chip))
            .padding(horizontal = Spacing.md, vertical = Spacing.xs),
    ) {
        Text(
            text = label,
            color = color,
            fontFamily = DisplayFontFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.6.sp,
        )
    }
}

@Composable
private fun TourInfoRow(
    icon: ImageVector,
    title: String,
    description: String,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconBg: Color = SwipeCleanTheme.semantic.accentSoft,
) {
    Surface(
        shape = RoundedCornerShape(Radii.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(iconBg, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
