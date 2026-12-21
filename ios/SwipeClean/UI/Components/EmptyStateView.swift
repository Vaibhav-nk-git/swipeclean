import SwiftUI

struct EmptyStateView: View {
    let systemImage: String
    let title: String
    let subtitle: String
    let actionLabel: String
    let onAction: () -> Void

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let p = AppPalette.current(for: colorScheme)
        VStack(spacing: Spacing.md) {
            ZStack {
                Circle()
                    .fill(p.surfaceSubtle)
                    .frame(width: 64, height: 64)
                Image(systemName: systemImage)
                    .font(.system(size: 26, weight: .regular))
                    .foregroundStyle(p.textSecondary)
            }

            VStack(spacing: Spacing.xs) {
                Text(title)
                    .font(AppFont.title())
                    .foregroundStyle(p.textPrimary)
                    .multilineTextAlignment(.center)
                Text(subtitle)
                    .font(AppFont.body())
                    .foregroundStyle(p.textSecondary)
                    .multilineTextAlignment(.center)
            }

            Button(action: onAction) {
                Text(actionLabel)
                    .font(AppFont.label())
                    .foregroundStyle(p.onAccent)
                    .padding(.horizontal, Spacing.lg)
                    .padding(.vertical, Spacing.sm)
                    .background(p.accent, in: RoundedRectangle(cornerRadius: Radii.button))
            }
            .padding(.top, Spacing.xs)
        }
        .padding(.horizontal, Spacing.xl)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}
