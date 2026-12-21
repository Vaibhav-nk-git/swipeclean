import SwiftUI

struct OperationProgressView: View {
    let progress: OperationProgress
    let onDone: () -> Void

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let p = AppPalette.current(for: colorScheme)
        let isDelete = progress.kind == .delete
        let accent: Color = {
            if progress.isRunning { return isDelete ? p.trash : p.accent }
            if progress.errorMessage != nil { return p.warning }
            if progress.isCancelled { return p.textSecondary }
            return p.keep
        }()
        let accentSoft: Color = {
            if progress.isRunning { return isDelete ? p.trashSoft : p.accentSoft }
            if progress.errorMessage != nil { return p.warningSoft }
            if progress.isCancelled { return p.surfaceSubtle }
            return p.keepSoft
        }()

        ZStack {
            p.background.ignoresSafeArea()

            VStack(spacing: Spacing.lg) {
                ZStack {
                    Circle()
                        .fill(accentSoft)
                        .frame(width: 64, height: 64)
                    Image(systemName: iconName)
                        .font(.system(size: 26))
                        .foregroundStyle(accent)
                }

                if progress.isRunning {
                    VStack(spacing: Spacing.xs) {
                        Text(isDelete ? "Confirm in Photos prompt…" : "Restoring…")
                            .font(AppFont.title())
                            .foregroundStyle(p.textPrimary)
                        Text(
                            isDelete
                                ? "\(Formatters.itemCountLabel(progress.total)) will move to Recently Deleted."
                                : "\(progress.done) / \(progress.total)"
                        )
                        .font(AppFont.body())
                        .foregroundStyle(p.textSecondary)
                        .multilineTextAlignment(.center)
                    }

                    ProgressView()
                        .tint(accent)
                        .scaleEffect(1.2)
                        .padding(.top, Spacing.xs)
                } else {
                    VStack(spacing: Spacing.xs) {
                        Text(summaryTitle)
                            .font(AppFont.title())
                            .foregroundStyle(p.textPrimary)
                            .multilineTextAlignment(.center)
                        Text(summaryDetail)
                            .font(AppFont.body())
                            .foregroundStyle(p.textSecondary)
                            .multilineTextAlignment(.center)
                    }

                    Button(action: onDone) {
                        Text("Done")
                            .font(AppFont.label())
                            .foregroundStyle(p.onAccent)
                            .frame(maxWidth: .infinity)
                            .frame(height: 50)
                            .background(p.accent, in: RoundedRectangle(cornerRadius: Radii.button))
                    }
                    .padding(.top, Spacing.sm)
                }
            }
            .padding(.horizontal, Spacing.lg)
        }
    }

    private var iconName: String {
        if !progress.isRunning {
            if progress.errorMessage != nil { return "exclamationmark.circle" }
            if progress.isCancelled { return "xmark" }
            return "checkmark"
        }
        return progress.kind == .delete ? "trash" : "arrow.uturn.backward"
    }

    private var summaryTitle: String {
        if progress.isCancelled {
            return "Cancelled"
        }
        if progress.errorMessage != nil {
            return "Couldn't finish"
        }
        if progress.kind == .delete {
            return "Deleted \(Formatters.itemCountLabel(progress.done))"
        }
        return "Restored \(Formatters.itemCountLabel(progress.done))"
    }

    private var summaryDetail: String {
        if let err = progress.errorMessage { return err }
        if progress.isCancelled { return "Nothing was deleted from Photos." }
        if progress.kind == .delete {
            return "Moved to Recently Deleted · freed \(Formatters.formatBytes(progress.bytesProcessed))"
        }
        return "\(Formatters.formatBytes(progress.bytesProcessed)) moved back to Sort."
    }
}
