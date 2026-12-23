import SwiftUI

struct HomeView: View {
    @ObservedObject var repository: MediaRepository
    let onOpenSort: (MediaKind) -> Void
    let onOpenBin: () -> Void
    let onOpenSettings: () -> Void

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let p = AppPalette.current(for: colorScheme)
        let overview = repository.overview

        ScrollView {
            VStack(spacing: Spacing.md) {
                // Header with Tour (?) and Dark/Light toggle
                HStack(alignment: .center, spacing: Spacing.xs) {
                    VStack(alignment: .leading, spacing: Spacing.xxs) {
                        Text("SwipeClean")
                            .font(AppFont.headline())
                            .foregroundStyle(p.textPrimary)
                        Text("Swipe right to keep, left to move to the bin.")
                            .font(AppFont.body())
                            .foregroundStyle(p.textSecondary)
                    }
                    Spacer()

                    Button {
                        repository.openTour()
                    } label: {
                        Image(systemName: "questionmark.circle")
                            .font(.system(size: 20))
                            .foregroundStyle(p.textSecondary)
                            .frame(width: 40, height: 40)
                    }
                    .accessibilityLabel("Show app tour")

                    Button {
                        repository.toggleTheme()
                    } label: {
                        Image(systemName: repository.isDarkMode ? "sun.max" : "moon")
                            .font(.system(size: 20))
                            .foregroundStyle(p.textSecondary)
                            .frame(width: 40, height: 40)
                    }
                    .accessibilityLabel(repository.isDarkMode ? "Switch to light mode" : "Switch to dark mode")
                }
                .padding(.top, Spacing.xs)

                if repository.hasLimitedAccess {
                    LimitedAccessBanner(palette: p, onAllowFullAccess: onOpenSettings)
                }

                CategoryCard(
                    palette: p,
                    title: "Photos",
                    systemImage: "photo",
                    stats: overview.photos,
                    emptyLabel: repository.isScanning ? "Scanning library…" : "No photos found"
                ) {
                    onOpenSort(.photo)
                }

                CategoryCard(
                    palette: p,
                    title: "Videos",
                    systemImage: "video",
                    stats: overview.videos,
                    emptyLabel: repository.isScanning ? "Scanning library…" : "No videos found"
                ) {
                    onOpenSort(.video)
                }

                BinSummaryCard(palette: p, bin: overview.bin, onOpenBin: onOpenBin)
            }
            .padding(.horizontal, Spacing.md)
            .padding(.vertical, Spacing.lg)
        }
        .refreshable {
            await repository.syncWithPhotoLibrary()
        }
        .background(p.background.ignoresSafeArea())
    }
}

private struct LimitedAccessBanner: View {
    let palette: AppPalette
    let onAllowFullAccess: () -> Void

    var body: some View {
        HStack(spacing: Spacing.sm) {
            Image(systemName: "exclamationmark.circle")
                .font(.system(size: 18))
                .foregroundStyle(palette.warning)

            VStack(alignment: .leading, spacing: 2) {
                Text("Limited access enabled")
                    .font(AppFont.label())
                    .foregroundStyle(palette.textPrimary)
                Text("Only selected photos are visible.")
                    .font(AppFont.caption())
                    .foregroundStyle(palette.textSecondary)
            }
            Spacer()
            Button("Allow full access", action: onAllowFullAccess)
                .font(AppFont.label())
                .foregroundStyle(palette.warning)
        }
        .padding(.horizontal, Spacing.md)
        .padding(.vertical, Spacing.sm)
        .background(palette.warningSoft, in: RoundedRectangle(cornerRadius: Radii.card))
        .overlay(
            RoundedRectangle(cornerRadius: Radii.card)
                .stroke(palette.warning.opacity(0.25), lineWidth: 1)
        )
    }
}

private struct CategoryCard: View {
    let palette: AppPalette
    let title: String
    let systemImage: String
    let stats: KindStats
    let emptyLabel: String
    let action: () -> Void

    var body: some View {
        let subtitle: String = {
            if stats.total == 0 { return emptyLabel }
            if stats.undecided == 0 { return "All caught up" }
            return "\(stats.undecided) left to sort"
        }()

        Button(action: action) {
            VStack(alignment: .leading, spacing: Spacing.sm) {
                HStack(spacing: Spacing.sm) {
                    ZStack {
                        Circle()
                            .fill(palette.accentSoft)
                            .frame(width: 44, height: 44)
                        Image(systemName: systemImage)
                            .font(.system(size: 19))
                            .foregroundStyle(palette.accent)
                    }
                    VStack(alignment: .leading, spacing: 2) {
                        Text(title)
                            .font(AppFont.title())
                            .foregroundStyle(palette.textPrimary)
                        Text(subtitle)
                            .font(AppFont.body())
                            .foregroundStyle(palette.textSecondary)
                    }
                    Spacer()
                    Image(systemName: "chevron.right")
                        .font(.system(size: 14, weight: .medium))
                        .foregroundStyle(palette.textSecondary)
                }

                if stats.total > 0 {
                    VStack(alignment: .leading, spacing: 6) {
                        GeometryReader { geo in
                            ZStack(alignment: .leading) {
                                Capsule()
                                    .fill(palette.surfaceSubtle)
                                    .frame(height: 4)
                                Capsule()
                                    .fill(palette.accent)
                                    .frame(width: geo.size.width * stats.progress, height: 4)
                                    .animation(.easeOut(duration: 0.3), value: stats.progress)
                            }
                        }
                        .frame(height: 4)

                        Text("\(stats.sorted) of \(stats.total) sorted")
                            .font(AppFont.caption())
                            .foregroundStyle(palette.textSecondary)
                    }
                }
            }
            .padding(Spacing.md + 4)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(palette.surface, in: RoundedRectangle(cornerRadius: Radii.card))
            .overlay(
                RoundedRectangle(cornerRadius: Radii.card)
                    .stroke(palette.outline, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
    }
}

private struct BinSummaryCard: View {
    let palette: AppPalette
    let bin: BinSummary
    let onOpenBin: () -> Void

    var body: some View {
        let title = bin.count == 0
            ? "Bin is empty"
            : "\(bin.count) in the bin · \(Formatters.formatBytes(bin.totalBytes)) can be freed"
        let helper = bin.count == 0
            ? "Items you swipe left appear here before deletion."
            : "Open the bin to restore items or delete them permanently."

        VStack(alignment: .leading, spacing: Spacing.sm) {
            HStack(spacing: Spacing.sm) {
                ZStack {
                    Circle()
                        .fill(bin.count > 0 ? palette.trashSoft : palette.surfaceSubtle)
                        .frame(width: 40, height: 40)
                    Image(systemName: "trash")
                        .font(.system(size: 17))
                        .foregroundStyle(bin.count > 0 ? palette.trash : palette.textSecondary)
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(AppFont.title())
                        .foregroundStyle(palette.textPrimary)
                    Text(helper)
                        .font(AppFont.caption())
                        .foregroundStyle(palette.textSecondary)
                }
                Spacer(minLength: 0)
            }

            Button(action: onOpenBin) {
                Text("Open bin")
                    .font(AppFont.label())
                    .foregroundStyle(palette.onAccent)
                    .frame(maxWidth: .infinity)
                    .frame(height: 46)
                    .background(palette.accent, in: RoundedRectangle(cornerRadius: Radii.button))
            }
        }
        .padding(Spacing.md + 4)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: Radii.card))
        .overlay(
            RoundedRectangle(cornerRadius: Radii.card)
                .stroke(palette.outline, lineWidth: 1)
        )
    }
}
