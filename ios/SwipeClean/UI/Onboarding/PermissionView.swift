import SwiftUI
import Photos

struct PermissionView: View {
    let status: PHAuthorizationStatus
    let onRequestAccess: () -> Void
    let onOpenSettings: () -> Void

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let p = AppPalette.current(for: colorScheme)
        let isDenied = (status == .denied || status == .restricted)

        ZStack {
            p.background.ignoresSafeArea()

            VStack(spacing: Spacing.lg) {
                ZStack {
                    Circle()
                        .fill(p.accentSoft)
                        .frame(width: 72, height: 72)
                    Image(systemName: "checkmark.shield")
                        .font(.system(size: 30, weight: .regular))
                        .foregroundStyle(p.accent)
                }

                VStack(spacing: Spacing.sm) {
                    Text("Allow photo access")
                        .font(AppFont.headline())
                        .foregroundStyle(p.textPrimary)
                        .multilineTextAlignment(.center)

                    Text(
                        isDenied
                            ? "Photo access is turned off. Open Settings to allow SwipeClean to sort your library."
                            : "SwipeClean needs access to your photos and videos so you can swipe right to keep and left to bin them."
                    )
                    .font(AppFont.body())
                    .foregroundStyle(p.textSecondary)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, Spacing.xs)
                }

                Button(action: isDenied ? onOpenSettings : onRequestAccess) {
                    Text(isDenied ? "Open settings" : "Allow access")
                        .font(AppFont.label())
                        .foregroundStyle(p.onAccent)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .background(p.accent, in: RoundedRectangle(cornerRadius: Radii.button))
                }
                .padding(.top, Spacing.sm)
            }
            .padding(.horizontal, Spacing.lg)
        }
    }
}
