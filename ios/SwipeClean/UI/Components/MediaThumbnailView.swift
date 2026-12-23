import SwiftUI
import Photos

struct MediaThumbnailView: View {
    let item: MediaItem
    let photoSource: PhotoKitSource
    var contentMode: ContentMode = .fill
    var cornerRadius: CGFloat = Radii.thumbnail
    var showVideoBadge: Bool = true
    var targetSize: CGSize = CGSize(width: 360, height: 360)

    @State private var image: UIImage?
    @State private var requestID: PHImageRequestID = PHInvalidImageRequestID
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let p = AppPalette.current(for: colorScheme)
        ZStack(alignment: .bottomTrailing) {
            Rectangle()
                .fill(contentMode == .fit ? Color(hex: 0x0C0C0B) : p.surfaceSubtle)

            if let image {
                Image(uiImage: image)
                    .resizable()
                    .aspectRatio(contentMode: contentMode)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                ProgressView()
                    .tint(Color.white.opacity(0.6))
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }

            if showVideoBadge && item.kind == .video {
                HStack(spacing: 3) {
                    Image(systemName: "play.fill")
                        .font(.system(size: 9))
                    Text(Formatters.formatDuration(item.durationSec))
                        .font(AppFont.caption())
                }
                .foregroundStyle(.white)
                .padding(.horizontal, 6)
                .padding(.vertical, 3)
                .background(Color.black.opacity(0.72), in: RoundedRectangle(cornerRadius: Radii.chip))
                .padding(6)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: cornerRadius))
        .onAppear(perform: load)
        .onChange(of: item.id) { _, _ in
            cancel()
            image = nil
            load()
        }
        .onDisappear(perform: cancel)
    }

    private func load() {
        let phMode: PHImageContentMode = (contentMode == .fit) ? .aspectFit : .aspectFill
        requestID = photoSource.loadImage(
            localIdentifier: item.id,
            targetSize: targetSize,
            contentMode: phMode
        ) { loaded in
            Task { @MainActor in
                self.image = loaded
            }
        }
    }

    private func cancel() {
        photoSource.cancelImageRequest(requestID)
        requestID = PHInvalidImageRequestID
    }
}
