import SwiftUI

struct TourView: View {
    let onFinish: () -> Void

    @State private var step = 0
    @Environment(\.colorScheme) private var colorScheme
    private let totalSteps = 3

    var body: some View {
        let p = AppPalette.current(for: colorScheme)

        ZStack {
            p.background.ignoresSafeArea()

            VStack(spacing: 0) {
                // Top bar
                HStack {
                    Text("\(step + 1) of \(totalSteps)")
                        .font(AppFont.label())
                        .foregroundStyle(p.textSecondary)
                    Spacer()
                    Button("Skip", action: onFinish)
                        .font(AppFont.label())
                        .foregroundStyle(p.textSecondary)
                }
                .padding(.horizontal, Spacing.lg)
                .padding(.top, Spacing.md)

                Spacer()

                Group {
                    switch step {
                    case 0: TourOverviewStep(palette: p)
                    case 1: TourSwipeStep(palette: p)
                    default: TourBinStep(palette: p)
                    }
                }
                .padding(.horizontal, Spacing.lg)
                .transition(.opacity)
                .animation(.easeInOut(duration: 0.2), value: step)

                Spacer()

                // Dots indicator
                HStack(spacing: Spacing.xs) {
                    ForEach(0..<totalSteps, id: \.self) { index in
                        Capsule()
                            .fill(index == step ? p.accent : p.outline)
                            .frame(width: index == step ? 22 : 6, height: 6)
                            .animation(.easeInOut(duration: 0.2), value: step)
                    }
                }
                .padding(.bottom, Spacing.md)

                // Navigation buttons
                HStack(spacing: Spacing.sm) {
                    if step > 0 {
                        Button {
                            step -= 1
                        } label: {
                            Text("Back")
                                .font(AppFont.label())
                                .foregroundStyle(p.textPrimary)
                                .frame(maxWidth: .infinity)
                                .frame(height: 50)
                                .overlay(
                                    RoundedRectangle(cornerRadius: Radii.button)
                                        .stroke(p.outline, lineWidth: 1)
                                )
                        }
                    }

                    Button {
                        if step < totalSteps - 1 {
                            step += 1
                        } else {
                            onFinish()
                        }
                    } label: {
                        Text(step < totalSteps - 1 ? "Next" : "Get started")
                            .font(AppFont.label())
                            .foregroundStyle(p.onAccent)
                            .frame(maxWidth: .infinity)
                            .frame(height: 50)
                            .background(p.accent, in: RoundedRectangle(cornerRadius: Radii.button))
                    }
                    .layoutPriority(1)
                }
                .padding(.horizontal, Spacing.lg)
                .padding(.bottom, Spacing.lg)
            }
        }
    }
}

private struct TourOverviewStep: View {
    let palette: AppPalette

    var body: some View {
        VStack(spacing: Spacing.md) {
            ZStack {
                Circle()
                    .fill(palette.accentSoft)
                    .frame(width: 64, height: 64)
                Image(systemName: "house")
                    .font(.system(size: 26))
                    .foregroundStyle(palette.accent)
            }

            VStack(spacing: Spacing.xs) {
                Text("How SwipeClean works")
                    .font(AppFont.headline())
                    .foregroundStyle(palette.textPrimary)
                    .multilineTextAlignment(.center)
                Text("Three simple tabs keep everything easy to follow.")
                    .font(AppFont.body())
                    .foregroundStyle(palette.textSecondary)
                    .multilineTextAlignment(.center)
            }

            VStack(spacing: Spacing.sm) {
                TourInfoRow(
                    palette: palette,
                    icon: "house",
                    title: "Home",
                    description: "See how many photos and videos are left to sort, plus space waiting in the bin."
                )
                TourInfoRow(
                    palette: palette,
                    icon: "rectangle.stack",
                    title: "Sort",
                    description: "Review one photo or video at a time. Switch between Photos and Videos at the top."
                )
                TourInfoRow(
                    palette: palette,
                    icon: "trash",
                    title: "Bin",
                    description: "The only place items are deleted from Photos. Restore mistakes anytime."
                )
            }
            .padding(.top, Spacing.xs)
        }
    }
}

private struct TourSwipeStep: View {
    let palette: AppPalette

    var body: some View {
        VStack(spacing: Spacing.md) {
            HStack(spacing: Spacing.md) {
                TourStamp(label: "DELETE", color: palette.trash, background: palette.trashSoft, angle: -8)
                TourStamp(label: "KEEP", color: palette.keep, background: palette.keepSoft, angle: 8)
            }
            .padding(.vertical, Spacing.xs)

            VStack(spacing: Spacing.xs) {
                Text("Swipe to sort")
                    .font(AppFont.headline())
                    .foregroundStyle(palette.textPrimary)
                    .multilineTextAlignment(.center)
                Text("Every swipe has a matching button right under the card.")
                    .font(AppFont.body())
                    .foregroundStyle(palette.textSecondary)
                    .multilineTextAlignment(.center)
            }

            VStack(spacing: Spacing.sm) {
                TourInfoRow(
                    palette: palette,
                    icon: "checkmark",
                    iconColor: palette.keep,
                    iconBackground: palette.keepSoft,
                    title: "Swipe right · Keep",
                    description: "Marks the item kept so it won't show up again."
                )
                TourInfoRow(
                    palette: palette,
                    icon: "trash",
                    iconColor: palette.trash,
                    iconBackground: palette.trashSoft,
                    title: "Swipe left · Delete",
                    description: "Moves it straight to SwipeClean's Bin. Nothing is deleted from Photos yet."
                )
                TourInfoRow(
                    palette: palette,
                    icon: "arrow.uturn.backward",
                    title: "Skip, Preview & Undo",
                    description: "Tap any card to zoom or play videos. Skip saves it for later. Undo reverses your last swipe."
                )
            }
            .padding(.top, Spacing.xs)
        }
    }
}

private struct TourBinStep: View {
    let palette: AppPalette

    var body: some View {
        VStack(spacing: Spacing.md) {
            ZStack {
                Circle()
                    .fill(palette.trashSoft)
                    .frame(width: 64, height: 64)
                Image(systemName: "checkmark.shield")
                    .font(.system(size: 26))
                    .foregroundStyle(palette.trash)
            }

            VStack(spacing: Spacing.xs) {
                Text("Safe permanent deleting")
                    .font(AppFont.headline())
                    .foregroundStyle(palette.textPrimary)
                    .multilineTextAlignment(.center)
                Text("Nothing leaves Photos until you confirm in the Bin.")
                    .font(AppFont.body())
                    .foregroundStyle(palette.textSecondary)
                    .multilineTextAlignment(.center)
            }

            VStack(spacing: Spacing.sm) {
                TourInfoRow(
                    palette: palette,
                    icon: "checkmark.square",
                    title: "Multi-select",
                    description: "Long-press any item in the Bin to pick specific files, or tap Select all."
                )
                TourInfoRow(
                    palette: palette,
                    icon: "arrow.counterclockwise",
                    title: "Restore anytime",
                    description: "Changed your mind? Restore selected items or everything back to Sort."
                )
                TourInfoRow(
                    palette: palette,
                    icon: "trash",
                    iconColor: palette.trash,
                    iconBackground: palette.trashSoft,
                    title: "One iOS confirmation",
                    description: "Confirm once in the iOS Photos prompt to move items to Recently Deleted."
                )
            }
            .padding(.top, Spacing.xs)
        }
    }
}

private struct TourStamp: View {
    let label: String
    let color: Color
    let background: Color
    let angle: Double

    var body: some View {
        Text(label)
            .font(AppFont.stamp(size: 18))
            .tracking(1.6)
            .foregroundStyle(color)
            .padding(.horizontal, Spacing.md)
            .padding(.vertical, Spacing.xs)
            .background(background, in: RoundedRectangle(cornerRadius: Radii.chip))
            .overlay(
                RoundedRectangle(cornerRadius: Radii.chip)
                    .stroke(color, lineWidth: 2)
            )
            .rotationEffect(.degrees(angle))
    }
}

private struct TourInfoRow: View {
    let palette: AppPalette
    let icon: String
    var iconColor: Color?
    var iconBackground: Color?
    let title: String
    let description: String

    var body: some View {
        HStack(alignment: .top, spacing: Spacing.sm) {
            ZStack {
                Circle()
                    .fill(iconBackground ?? palette.accentSoft)
                    .frame(width: 38, height: 38)
                Image(systemName: icon)
                    .font(.system(size: 16))
                    .foregroundStyle(iconColor ?? palette.accent)
            }
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(AppFont.title())
                    .foregroundStyle(palette.textPrimary)
                Text(description)
                    .font(AppFont.caption())
                    .foregroundStyle(palette.textSecondary)
            }
            Spacer(minLength: 0)
        }
        .padding(Spacing.md)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: Radii.card))
        .overlay(
            RoundedRectangle(cornerRadius: Radii.card)
                .stroke(palette.outline, lineWidth: 1)
        )
    }
}
