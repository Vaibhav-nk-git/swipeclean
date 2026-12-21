import SwiftUI

struct BinView: View {
    @ObservedObject var repository: MediaRepository
    let onOpenPreview: (MediaItem) -> Void
    let onGoToSort: () -> Void

    @State private var selectedIds: Set<String> = []
    @State private var showConfirmDelete = false
    @Environment(\.colorScheme) private var colorScheme

    private let columns = [
        GridItem(.flexible(), spacing: Spacing.xs),
        GridItem(.flexible(), spacing: Spacing.xs),
        GridItem(.flexible(), spacing: Spacing.xs),
    ]

    var body: some View {
        let p = AppPalette.current(for: colorScheme)
        let items = repository.trashedItems
        let validSelected = selectedIds.intersection(Set(items.map(\.id)))
        let isSelecting = !validSelected.isEmpty
        let targetItems = isSelecting ? items.filter { validSelected.contains($0.id) } : items
        let targetBytes = targetItems.reduce(Int64(0)) { $0 + $1.sizeBytes }
        let totalBytes = items.reduce(Int64(0)) { $0 + $1.sizeBytes }
        let allSelected = !items.isEmpty && validSelected.count == items.count

        VStack(spacing: 0) {
            // Header
            if isSelecting {
                HStack {
                    Button {
                        selectedIds.removeAll()
                    } label: {
                        Image(systemName: "xmark")
                            .font(.system(size: 18))
                            .foregroundStyle(p.textPrimary)
                            .frame(width: 40, height: 40)
                    }
                    Text("\(validSelected.count) selected")
                        .font(AppFont.title())
                        .foregroundStyle(p.textPrimary)
                    Spacer()
                    Button(allSelected ? "Clear" : "Select all") {
                        selectedIds = allSelected ? [] : Set(items.map(\.id))
                    }
                    .font(AppFont.label())
                    .foregroundStyle(p.accent)
                }
                .padding(.horizontal, Spacing.md)
                .padding(.vertical, Spacing.sm)
            } else {
                HStack(alignment: .center) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Recycle Bin")
                            .font(AppFont.headline())
                            .foregroundStyle(p.textPrimary)
                        Text(
                            items.isEmpty
                                ? "No items waiting to be deleted"
                                : "\(Formatters.itemCountLabel(items.count)) · \(Formatters.formatBytes(totalBytes))"
                        )
                        .font(AppFont.body())
                        .foregroundStyle(p.textSecondary)
                    }
                    Spacer()
                    if !items.isEmpty {
                        Button {
                            selectedIds = Set(items.map(\.id))
                        } label: {
                            Image(systemName: "checkmark.square")
                                .font(.system(size: 20))
                                .foregroundStyle(p.textSecondary)
                                .frame(width: 40, height: 40)
                        }
                        .accessibilityLabel("Select all")
                    }
                }
                .padding(.horizontal, Spacing.md)
                .padding(.vertical, Spacing.md)
            }

            if items.isEmpty {
                EmptyStateView(
                    systemImage: "trash",
                    title: "Bin is empty",
                    subtitle: "Swipe left on photos or videos in Sort to move them here.",
                    actionLabel: "Start sorting",
                    onAction: onGoToSort
                )
            } else {
                ScrollView {
                    LazyVGrid(columns: columns, spacing: Spacing.xs) {
                        ForEach(items) { item in
                            let selected = validSelected.contains(item.id)
                            BinGridCell(
                                item: item,
                                photoSource: repository.photoSource,
                                palette: p,
                                isSelecting: isSelecting,
                                isSelected: selected
                            )
                            .onTapGesture {
                                if isSelecting {
                                    toggle(item.id)
                                } else {
                                    onOpenPreview(item)
                                }
                            }
                            .onLongPressGesture {
                                toggle(item.id)
                            }
                        }
                    }
                    .padding(.horizontal, Spacing.md)
                    .padding(.vertical, Spacing.xs)
                }

                // Bottom action bar
                HStack(spacing: Spacing.sm) {
                    Button {
                        let targets = targetItems
                        selectedIds.removeAll()
                        repository.restoreItems(targets)
                    } label: {
                        Text(isSelecting ? "Restore (\(validSelected.count))" : "Restore all")
                            .font(AppFont.label())
                            .foregroundStyle(p.textPrimary)
                            .lineLimit(1)
                            .frame(maxWidth: .infinity)
                            .frame(height: 48)
                            .overlay(
                                RoundedRectangle(cornerRadius: Radii.button)
                                    .stroke(p.outline, lineWidth: 1)
                            )
                    }

                    Button {
                        showConfirmDelete = true
                    } label: {
                        Text(isSelecting ? "Delete (\(validSelected.count))" : "Delete permanently")
                            .font(AppFont.label())
                            .foregroundStyle(.white)
                            .lineLimit(1)
                            .frame(maxWidth: .infinity)
                            .frame(height: 48)
                            .background(p.trash, in: RoundedRectangle(cornerRadius: Radii.button))
                    }
                    .layoutPriority(1)
                }
                .padding(.horizontal, Spacing.md)
                .padding(.vertical, Spacing.sm)
                .background(p.surface)
                .overlay(alignment: .top) {
                    Divider().overlay(p.outline)
                }
            }
        }
        .background(p.background.ignoresSafeArea())
        .alert("Delete permanently?", isPresented: $showConfirmDelete) {
            Button("Cancel", role: .cancel) {}
            Button("Delete permanently", role: .destructive) {
                let targets = targetItems
                selectedIds.removeAll()
                repository.deletePermanently(targets)
            }
        } message: {
            Text("Delete \(Formatters.itemCountLabel(targetItems.count)) (\(Formatters.formatBytes(targetBytes))) from Photos? They will move to iOS Recently Deleted.")
        }
    }

    private func toggle(_ id: String) {
        if selectedIds.contains(id) {
            selectedIds.remove(id)
        } else {
            selectedIds.insert(id)
        }
    }
}

private struct BinGridCell: View {
    let item: MediaItem
    let photoSource: PhotoKitSource
    let palette: AppPalette
    let isSelecting: Bool
    let isSelected: Bool

    var body: some View {
        ZStack(alignment: .topTrailing) {
            MediaThumbnailView(
                item: item,
                photoSource: photoSource,
                contentMode: .fill,
                cornerRadius: Radii.thumbnail,
                targetSize: CGSize(width: 300, height: 300)
            )
            .aspectRatio(1, contentMode: .fit)

            if isSelected {
                RoundedRectangle(cornerRadius: Radii.thumbnail)
                    .fill(palette.accent.opacity(0.24))
                    .overlay(
                        RoundedRectangle(cornerRadius: Radii.thumbnail)
                            .stroke(palette.accent, lineWidth: 2)
                    )
            }

            if isSelecting {
                ZStack {
                    Circle()
                        .fill(isSelected ? palette.accent : Color.black.opacity(0.5))
                        .frame(width: 22, height: 22)
                        .overlay(Circle().stroke(.white, lineWidth: 1.5))
                    if isSelected {
                        Image(systemName: "checkmark")
                            .font(.system(size: 11, weight: .bold))
                            .foregroundStyle(.white)
                    }
                }
                .padding(6)
            }
        }
    }
}
