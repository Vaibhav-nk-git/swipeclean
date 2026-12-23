import SwiftUI

struct SortView: View {
    @ObservedObject var repository: MediaRepository
    let onOpenPreview: (MediaItem) -> Void
    let onOpenBin: () -> Void

    @State private var dragX: CGFloat = 0
    @State private var dragY: CGFloat = 0
    @State private var isAnimatingDecision = false
    @State private var lastDeckWidth: CGFloat = 360

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let p = AppPalette.current(for: colorScheme)
        let queue = repository.activeQueue
        let current = queue.first
        let next = queue.count > 1 ? queue[1] : nil

        VStack(spacing: 0) {
            SortHeader(
                palette: p,
                selectedKind: repository.selectedKind,
                remainingCount: queue.count,
                sortOrder: repository.activeSortOrder,
                canUndo: repository.canUndo,
                onSelectKind: { repository.selectMediaKind($0) },
                onSelectOrder: { repository.selectSortOrder($0) },
                onUndo: { repository.undoLast() }
            )
            .padding(.horizontal, Spacing.md)

            if repository.showSortHint && current != nil {
                HStack {
                    Text("Swipe right to keep, left to delete")
                        .font(AppFont.label())
                        .foregroundStyle(p.accent)
                    Spacer()
                    Button {
                        withAnimation(.easeOut(duration: 0.2)) {
                            repository.dismissSortHint()
                        }
                    } label: {
                        Image(systemName: "xmark")
                            .font(.system(size: 13, weight: .medium))
                            .foregroundStyle(p.accent)
                            .frame(width: 28, height: 28)
                    }
                    .accessibilityLabel("Dismiss hint")
                }
                .padding(.leading, Spacing.md)
                .padding(.trailing, Spacing.xs)
                .padding(.vertical, 6)
                .background(p.accentSoft, in: RoundedRectangle(cornerRadius: Radii.button))
                .padding(.horizontal, Spacing.md)
                .padding(.top, Spacing.xs)
            }

            if let current {
                GeometryReader { geo in
                    let width = max(geo.size.width, 1)
                    let progress = min(max(Double(dragX / (width * 0.45)), -1), 1)
                    let peekScale = 0.94 + 0.06 * abs(progress)
                    let peekOffsetY = 14 * (1 - abs(progress))

                    ZStack {
                        if let next {
                            SwipeDeckCard(
                                item: next,
                                photoSource: repository.photoSource,
                                palette: p,
                                overlayProgress: 0
                            )
                            .scaleEffect(peekScale)
                            .offset(y: peekOffsetY)
                            .opacity(0.72 + 0.28 * abs(progress))
                            .id(next.id)
                        }

                        // Gesture attached to an untransformed outer container so translation/rotation
                        // never distorts drag coordinates or inverts fast-swipe velocity.
                        ZStack {
                            SwipeDeckCard(
                                item: current,
                                photoSource: repository.photoSource,
                                palette: p,
                                overlayProgress: progress
                            )
                            .offset(x: dragX, y: dragY)
                            .rotationEffect(.degrees(Double(dragX / width) * 14))
                        }
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .contentShape(Rectangle())
                        .id(current.id)
                        .onTapGesture {
                            if !isAnimatingDecision { onOpenPreview(current) }
                        }
                        .gesture(
                            DragGesture(minimumDistance: 6, coordinateSpace: .local)
                                .onChanged { value in
                                    guard !isAnimatingDecision else { return }
                                    dragX = value.translation.width
                                    dragY = value.translation.height * 0.2
                                }
                                .onEnded { value in
                                    guard !isAnimatingDecision else { return }
                                    let vx = Double(value.velocity.width)
                                    let dx = Double(value.translation.width)
                                    let direction = DecisionEngine.resolveSwipeDirection(
                                        displacementX: dx,
                                        velocityX: vx,
                                        cardWidth: Double(width),
                                        minFlickVelocity: 520
                                    )
                                    switch direction {
                                    case .right:
                                        commitSwipe(current, direction: .right, targetX: width * 1.3)
                                    case .left:
                                        commitSwipe(current, direction: .left, targetX: -width * 1.3)
                                    case nil:
                                        withAnimation(.spring(response: 0.28, dampingFraction: 0.78)) {
                                            dragX = 0
                                            dragY = 0
                                        }
                                    }
                                }
                        )
                    }
                    .onAppear {
                        lastDeckWidth = width
                        repository.enrichMetadataIfNeeded(for: current.id)
                        if let next { repository.enrichMetadataIfNeeded(for: next.id) }
                    }
                    .onChange(of: width) { _, newWidth in lastDeckWidth = newWidth }
                    .onChange(of: repository.pendingUndoAnimation) { _, anim in
                        playUndoIfMatching(currentId: current.id, anim: anim, width: width)
                    }
                    .onChange(of: current.id) { _, newId in
                        repository.enrichMetadataIfNeeded(for: newId)
                        if let next { repository.enrichMetadataIfNeeded(for: next.id) }
                        playUndoIfMatching(currentId: newId, anim: repository.pendingUndoAnimation, width: width)
                    }
                }
                .padding(.horizontal, Spacing.md)
                .padding(.vertical, Spacing.sm)

                // Trash / Skip / Keep buttons
                HStack(spacing: Spacing.lg) {
                    DeckCircleButton(
                        systemImage: "trash",
                        size: 64,
                        iconSize: 23,
                        background: p.trashSoft,
                        foreground: p.trash,
                        border: p.trash.opacity(0.22),
                        label: "Delete item"
                    ) {
                        commitSwipe(current, direction: .left, targetX: -lastDeckWidth * 1.3)
                    }

                    DeckCircleButton(
                        systemImage: "forward.end",
                        size: 50,
                        iconSize: 18,
                        background: p.surface,
                        foreground: p.textSecondary,
                        border: p.outline,
                        label: "Skip item"
                    ) {
                        repository.skipCurrent()
                    }

                    DeckCircleButton(
                        systemImage: "checkmark",
                        size: 64,
                        iconSize: 24,
                        background: p.keepSoft,
                        foreground: p.keep,
                        border: p.keep.opacity(0.22),
                        label: "Keep item"
                    ) {
                        commitSwipe(current, direction: .right, targetX: lastDeckWidth * 1.3)
                    }
                }
                .padding(.top, Spacing.xs)
                .padding(.bottom, Spacing.md)
            } else if repository.isScanning {
                VStack(spacing: Spacing.md) {
                    ProgressView()
                        .tint(p.accent)
                        .scaleEffect(1.2)
                    Text("Scanning your library…")
                        .font(AppFont.body())
                        .foregroundStyle(p.textSecondary)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                let otherLabel = repository.selectedKind == .photo ? "videos" : "photos"
                let otherCount = repository.otherKindRemaining()
                let subtitle = otherCount > 0
                    ? "You still have \(otherCount) \(otherLabel) left to sort."
                    : "Review your recycle bin whenever you're ready to free up space."

                EmptyStateView(
                    systemImage: "checkmark",
                    title: "All caught up",
                    subtitle: subtitle,
                    actionLabel: "Open bin",
                    onAction: onOpenBin
                )
            }
        }
        .background(p.background.ignoresSafeArea())
    }

    private func commitSwipe(_ item: MediaItem, direction: SwipeDirection, targetX: CGFloat) {
        guard !isAnimatingDecision else { return }
        isAnimatingDecision = true
        withAnimation(.easeOut(duration: 0.15)) {
            dragX = targetX
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) {
            repository.swipe(item: item, direction: direction)
            dragX = 0
            dragY = 0
            isAnimatingDecision = false
        }
    }

    /// Plays the exact reverse of the original swipe animation when Undo brings a card back.
    private func playUndoIfMatching(currentId: String, anim: UndoAnimationState?, width: CGFloat) {
        guard let anim, anim.itemId == currentId else { return }
        isAnimatingDecision = true
        let startX: CGFloat = (anim.fromDirection == .right) ? width * 1.3 : -width * 1.3
        dragX = startX
        dragY = 0
        withAnimation(.easeOut(duration: 0.22)) {
            dragX = 0
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.23) {
            isAnimatingDecision = false
            repository.consumeUndoAnimation(itemId: currentId)
        }
    }
}

private struct SortHeader: View {
    let palette: AppPalette
    let selectedKind: MediaKind
    let remainingCount: Int
    let sortOrder: SortOrder
    let canUndo: Bool
    let onSelectKind: (MediaKind) -> Void
    let onSelectOrder: (SortOrder) -> Void
    let onUndo: () -> Void

    var body: some View {
        VStack(spacing: Spacing.xs) {
            HStack {
                HStack(spacing: 3) {
                    SegmentButton(
                        title: "Photos",
                        selected: selectedKind == .photo,
                        palette: palette
                    ) { onSelectKind(.photo) }

                    SegmentButton(
                        title: "Videos",
                        selected: selectedKind == .video,
                        palette: palette
                    ) { onSelectKind(.video) }
                }
                .padding(3)
                .background(palette.surfaceSubtle, in: RoundedRectangle(cornerRadius: Radii.button))

                Spacer()

                Button(action: onUndo) {
                    Image(systemName: "arrow.uturn.backward")
                        .font(.system(size: 19))
                        .foregroundStyle(canUndo ? palette.textPrimary : palette.textSecondary.opacity(0.35))
                        .frame(width: 40, height: 40)
                }
                .disabled(!canUndo)
                .accessibilityLabel("Undo last swipe")
            }

            HStack {
                let noun: String = {
                    if selectedKind == .photo { return remainingCount == 1 ? "photo" : "photos" }
                    return remainingCount == 1 ? "video" : "videos"
                }()
                Text(remainingCount == 0 ? "All caught up" : "\(remainingCount) \(noun) left")
                    .font(AppFont.label())
                    .foregroundStyle(palette.textSecondary)

                Spacer()

                Menu {
                    ForEach(SortOrder.allCases, id: \.self) { order in
                        Button {
                            onSelectOrder(order)
                        } label: {
                            HStack {
                                Text(order.label)
                                if order == sortOrder {
                                    Image(systemName: "checkmark")
                                }
                            }
                        }
                    }
                } label: {
                    HStack(spacing: 6) {
                        Image(systemName: "line.3.horizontal.decrease")
                            .font(.system(size: 12))
                            .foregroundStyle(palette.textSecondary)
                        Text(sortOrder.label)
                            .font(AppFont.caption())
                            .foregroundStyle(palette.textPrimary)
                        Image(systemName: "chevron.down")
                            .font(.system(size: 10))
                            .foregroundStyle(palette.textSecondary)
                    }
                    .padding(.horizontal, Spacing.sm)
                    .padding(.vertical, 6)
                    .background(palette.surface, in: RoundedRectangle(cornerRadius: Radii.chip))
                    .overlay(
                        RoundedRectangle(cornerRadius: Radii.chip)
                            .stroke(palette.outline, lineWidth: 1)
                    )
                }
            }
        }
        .padding(.top, Spacing.sm)
        .padding(.bottom, Spacing.xs)
    }
}

private struct SegmentButton: View {
    let title: String
    let selected: Bool
    let palette: AppPalette
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(AppFont.label())
                .foregroundStyle(selected ? palette.textPrimary : palette.textSecondary)
                .padding(.horizontal, Spacing.md)
                .padding(.vertical, 7)
                .background(
                    selected ? palette.surface : Color.clear,
                    in: RoundedRectangle(cornerRadius: Radii.chip + 1)
                )
        }
        .buttonStyle(.plain)
    }
}

private struct SwipeDeckCard: View {
    let item: MediaItem
    let photoSource: PhotoKitSource
    let palette: AppPalette
    let overlayProgress: Double

    var body: some View {
        ZStack {
            // Full uncropped image/video frame inside a calm dark rounded canvas
            MediaThumbnailView(
                item: item,
                photoSource: photoSource,
                contentMode: .fit,
                cornerRadius: Radii.deckCard,
                showVideoBadge: false,
                targetSize: CGSize(width: 1200, height: 1200)
            )

            if item.kind == .video {
                Circle()
                    .fill(Color.black.opacity(0.55))
                    .frame(width: 60, height: 60)
                    .overlay(
                        Image(systemName: "play.fill")
                            .font(.system(size: 22))
                            .foregroundStyle(.white)
                            .offset(x: 2)
                    )
            }

            // Soft bottom scrim for metadata legibility
            VStack {
                Spacer()
                LinearGradient(
                    colors: [.clear, Color.black.opacity(0.82)],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .frame(height: 140)
            }
            .allowsHitTesting(false)

            VStack(alignment: .leading, spacing: 2) {
                Spacer()
                Text(item.displayName)
                    .font(AppFont.title())
                    .foregroundStyle(.white)
                    .lineLimit(1)
                    .truncationMode(.tail)

                let meta: [String] = {
                    var parts: [String] = [Formatters.formatBytes(item.sizeBytes)]
                    let date = Formatters.formatDate(item.dateAddedSec)
                    if !date.isEmpty { parts.append(date) }
                    if item.kind == .video && item.durationSec > 0 {
                        parts.append(Formatters.formatDuration(item.durationSec))
                    }
                    return parts
                }()
                Text(meta.joined(separator: " · "))
                    .font(AppFont.caption())
                    .foregroundStyle(Color.white.opacity(0.85))
                    .lineLimit(1)
            }
            .padding(Spacing.md + 4)
            .frame(maxWidth: .infinity, alignment: .leading)
            .allowsHitTesting(false)

            // Popping KEEP / DELETE stamps
            if overlayProgress > 0.04 {
                let strength = min(max(overlayProgress, 0), 1)
                let popAlpha = min(strength * 1.5, 1)
                let popScale = 0.85 + 0.15 * popAlpha
                ZStack(alignment: .topLeading) {
                    palette.keep.opacity(0.22 * strength)
                    StampPill(label: "KEEP", color: palette.keep, angle: -10)
                        .opacity(popAlpha)
                        .scaleEffect(popScale)
                        .padding(Spacing.lg)
                }
                .allowsHitTesting(false)
            } else if overlayProgress < -0.04 {
                let strength = min(max(-overlayProgress, 0), 1)
                let popAlpha = min(strength * 1.5, 1)
                let popScale = 0.85 + 0.15 * popAlpha
                ZStack(alignment: .topTrailing) {
                    palette.trash.opacity(0.22 * strength)
                    StampPill(label: "DELETE", color: palette.trash, angle: 10)
                        .opacity(popAlpha)
                        .scaleEffect(popScale)
                        .padding(Spacing.lg)
                }
                .allowsHitTesting(false)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: Radii.deckCard))
        .overlay(
            RoundedRectangle(cornerRadius: Radii.deckCard)
                .stroke(palette.outline, lineWidth: 1)
        )
    }
}

private struct StampPill: View {
    let label: String
    let color: Color
    let angle: Double

    var body: some View {
        Text(label)
            .font(AppFont.stamp(size: 24))
            .tracking(2)
            .foregroundStyle(color)
            .padding(.horizontal, Spacing.md)
            .padding(.vertical, Spacing.xs)
            .background(Color.black.opacity(0.72), in: RoundedRectangle(cornerRadius: Radii.chip))
            .overlay(
                RoundedRectangle(cornerRadius: Radii.chip)
                    .stroke(color, lineWidth: 2.5)
            )
            .rotationEffect(.degrees(angle))
    }
}

private struct DeckCircleButton: View {
    let systemImage: String
    let size: CGFloat
    let iconSize: CGFloat
    let background: Color
    let foreground: Color
    let border: Color
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            ZStack {
                Circle()
                    .fill(background)
                    .frame(width: size, height: size)
                    .overlay(Circle().stroke(border, lineWidth: 1))
                Image(systemName: systemImage)
                    .font(.system(size: iconSize, weight: .regular))
                    .foregroundStyle(foreground)
            }
        }
        .accessibilityLabel(label)
    }
}
