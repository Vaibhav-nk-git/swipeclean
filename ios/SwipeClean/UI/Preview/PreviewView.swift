import SwiftUI
import AVKit

struct PreviewView: View {
    let item: MediaItem
    @ObservedObject var repository: MediaRepository
    let onClose: () -> Void

    @State private var scale: CGFloat = 1
    @State private var lastScale: CGFloat = 1
    @State private var offset: CGSize = .zero
    @State private var lastOffset: CGSize = .zero
    @State private var dismissOffsetY: CGFloat = 0
    @State private var showConfirmDelete = false
    @State private var player: AVPlayer?

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let p = AppPalette.current(for: colorScheme)

        ZStack {
            Color(hex: 0x0A0A09).ignoresSafeArea()

            // Media viewer
            Group {
                if item.kind == .video {
                    if let player {
                        VideoPlayer(player: player)
                            .padding(.vertical, 72)
                    } else {
                        MediaThumbnailView(
                            item: item,
                            photoSource: repository.photoSource,
                            contentMode: .fit,
                            cornerRadius: 0,
                            showVideoBadge: false,
                            targetSize: CGSize(width: 1400, height: 1400)
                        )
                    }
                } else {
                    MediaThumbnailView(
                        item: item,
                        photoSource: repository.photoSource,
                        contentMode: .fit,
                        cornerRadius: 0,
                        showVideoBadge: false,
                        targetSize: CGSize(width: 1800, height: 1800)
                    )
                    .scaleEffect(scale)
                    .offset(offset)
                    .gesture(
                        MagnificationGesture()
                            .onChanged { value in
                                scale = min(max(lastScale * value, 1), 5)
                            }
                            .onEnded { _ in
                                lastScale = scale
                                if scale <= 1.01 {
                                    withAnimation(.easeOut(duration: 0.2)) {
                                        scale = 1
                                        lastScale = 1
                                        offset = .zero
                                        lastOffset = .zero
                                    }
                                }
                            }
                    )
                    .simultaneousGesture(
                        DragGesture()
                            .onChanged { value in
                                guard scale > 1.01 else { return }
                                offset = CGSize(
                                    width: lastOffset.width + value.translation.width,
                                    height: lastOffset.height + value.translation.height
                                )
                            }
                            .onEnded { _ in
                                guard scale > 1.01 else { return }
                                lastOffset = offset
                            }
                    )
                    .onTapGesture(count: 2) {
                        withAnimation(.easeOut(duration: 0.2)) {
                            if scale > 1.05 {
                                scale = 1; lastScale = 1
                                offset = .zero; lastOffset = .zero
                            } else {
                                scale = 2.5; lastScale = 2.5
                            }
                        }
                    }
                }
            }
            .offset(y: dismissOffsetY)
            .opacity(1 - min(max(Double(dismissOffsetY / 600), 0), 0.4))
            .gesture(
                DragGesture()
                    .onChanged { value in
                        guard scale <= 1.01 else { return }
                        if value.translation.height > 0 {
                            dismissOffsetY = value.translation.height
                        }
                    }
                    .onEnded { value in
                        guard scale <= 1.01 else { return }
                        if value.translation.height > 150 {
                            onClose()
                        } else {
                            withAnimation(.easeOut(duration: 0.2)) { dismissOffsetY = 0 }
                        }
                    }
            )

            // Top bar
            VStack {
                HStack(spacing: Spacing.xs) {
                    Button(action: onClose) {
                        Image(systemName: "xmark")
                            .font(.system(size: 18, weight: .medium))
                            .foregroundStyle(.white)
                            .frame(width: 44, height: 44)
                    }
                    .accessibilityLabel("Close preview")

                    VStack(alignment: .leading, spacing: 2) {
                        Text(item.displayName)
                            .font(AppFont.title())
                            .foregroundStyle(.white)
                            .lineLimit(1)
                        let meta: [String] = {
                            var parts = [Formatters.formatBytes(item.sizeBytes)]
                            let date = Formatters.formatDate(item.dateAddedSec)
                            if !date.isEmpty { parts.append(date) }
                            if item.kind == .video && item.durationSec > 0 {
                                parts.append(Formatters.formatDuration(item.durationSec))
                            }
                            return parts
                        }()
                        Text(meta.joined(separator: " · "))
                            .font(AppFont.caption())
                            .foregroundStyle(Color.white.opacity(0.78))
                            .lineLimit(1)
                    }
                    Spacer()
                }
                .padding(.horizontal, Spacing.xs)
                .padding(.vertical, Spacing.xs)
                .background(Color.black.opacity(0.6))
                Spacer()
            }

            // Bottom actions
            VStack {
                Spacer()
                HStack(spacing: Spacing.sm) {
                    if item.state == .trashed {
                        Button {
                            repository.restoreItems([item])
                            onClose()
                        } label: {
                            Text("Restore")
                                .font(AppFont.label())
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity)
                                .frame(height: 48)
                                .overlay(
                                    RoundedRectangle(cornerRadius: Radii.button)
                                        .stroke(Color.white.opacity(0.35), lineWidth: 1)
                                )
                        }

                        Button {
                            showConfirmDelete = true
                        } label: {
                            Text("Delete permanently")
                                .font(AppFont.label())
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity)
                                .frame(height: 48)
                                .background(p.trash, in: RoundedRectangle(cornerRadius: Radii.button))
                        }
                    } else {
                        Button {
                            repository.swipe(item: item, direction: .left)
                            onClose()
                        } label: {
                            Text("Delete")
                                .font(AppFont.label())
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity)
                                .frame(height: 48)
                                .background(p.trash, in: RoundedRectangle(cornerRadius: Radii.button))
                        }

                        Button {
                            repository.swipe(item: item, direction: .right)
                            onClose()
                        } label: {
                            Text("Keep")
                                .font(AppFont.label())
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity)
                                .frame(height: 48)
                                .background(p.keep, in: RoundedRectangle(cornerRadius: Radii.button))
                        }
                    }
                }
                .padding(.horizontal, Spacing.md)
                .padding(.vertical, Spacing.sm)
                .background(Color.black.opacity(0.7))
            }
        }
        .task(id: item.id) {
            guard item.kind == .video else { return }
            if let playerItem = await repository.photoSource.loadAVPlayerItem(localIdentifier: item.id) {
                let avPlayer = AVPlayer(playerItem: playerItem)
                self.player = avPlayer
                avPlayer.play()
            }
        }
        .onDisappear {
            player?.pause()
            player = nil
        }
        .alert("Delete permanently?", isPresented: $showConfirmDelete) {
            Button("Cancel", role: .cancel) {}
            Button("Delete permanently", role: .destructive) {
                repository.deletePermanently([item])
                onClose()
            }
        } message: {
            Text("Delete 1 item (\(Formatters.formatBytes(item.sizeBytes))) from Photos? It will move to iOS Recently Deleted.")
        }
    }
}
