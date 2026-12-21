import Foundation
import Photos
import UIKit
import AVFoundation

/// PhotoKit bridge for scanning assets, loading full uncropped images/videos, and deleting assets.
///
/// Note on iOS privacy sandboxing: Apple requires one system confirmation dialog when
/// calling `PHPhotoLibrary.performChanges` with `PHAssetChangeRequest.deleteAssets`.
/// Deleted assets move to iOS's Recently Deleted album for 30 days.
/// Swiping left into SwipeClean's in-app Bin and Undo remain 100% instant with zero pop-ups.
final class PhotoKitSource {
    let imageManager = PHCachingImageManager()

    func authorizationStatus() -> PHAuthorizationStatus {
        PHPhotoLibrary.authorizationStatus(for: .readWrite)
    }

    func requestAuthorization() async -> PHAuthorizationStatus {
        await PHPhotoLibrary.requestAuthorization(for: .readWrite)
    }

    func scanAll() -> [ScannedAsset] {
        let options = PHFetchOptions()
        options.sortDescriptors = [NSSortDescriptor(key: "creationDate", ascending: false)]
        options.predicate = NSPredicate(
            format: "mediaType == %d OR mediaType == %d",
            PHAssetMediaType.image.rawValue,
            PHAssetMediaType.video.rawValue
        )

        let result = PHAsset.fetchAssets(with: options)
        var scanned: [ScannedAsset] = []
        scanned.reserveCapacity(result.count)

        result.enumerateObjects { asset, _, _ in
            let kind: MediaKind = (asset.mediaType == .video) ? .video : .photo
            let resources = PHAssetResource.assetResources(for: asset)
            let primary = resources.first {
                $0.type == .photo || $0.type == .video || $0.type == .fullSizePhoto || $0.type == .fullSizeVideo
            } ?? resources.first

            let fileSize: Int64 = (primary?.value(forKey: "fileSize") as? CLong).map { Int64($0) }
                ?? (primary?.value(forKey: "fileSize") as? NSNumber)?.int64Value
                ?? 0

            let name = primary?.originalFilename
                ?? (kind == .video ? "video_\(asset.localIdentifier.prefix(8)).mov" : "photo_\(asset.localIdentifier.prefix(8)).jpg")

            scanned.append(
                ScannedAsset(
                    id: asset.localIdentifier,
                    displayName: name,
                    kind: kind,
                    sizeBytes: max(fileSize, 0),
                    dateAddedSec: asset.creationDate?.timeIntervalSince1970 ?? 0,
                    durationSec: kind == .video ? asset.duration : 0,
                    pixelWidth: asset.pixelWidth,
                    pixelHeight: asset.pixelHeight
                )
            )
        }
        return scanned
    }

    func fetchAsset(localIdentifier: String) -> PHAsset? {
        let result = PHAsset.fetchAssets(withLocalIdentifiers: [localIdentifier], options: nil)
        return result.firstObject
    }

    func loadImage(
        localIdentifier: String,
        targetSize: CGSize,
        contentMode: PHImageContentMode = .aspectFit,
        completion: @escaping @Sendable (UIImage?) -> Void
    ) -> PHImageRequestID {
        guard let asset = fetchAsset(localIdentifier: localIdentifier) else {
            completion(nil)
            return PHInvalidImageRequestID
        }
        let options = PHImageRequestOptions()
        options.deliveryMode = .opportunistic
        options.resizeMode = .fast
        options.isNetworkAccessAllowed = true
        return imageManager.requestImage(
            for: asset,
            targetSize: targetSize,
            contentMode: contentMode,
            options: options
        ) { image, _ in
            completion(image)
        }
    }

    func cancelImageRequest(_ requestID: PHImageRequestID) {
        if requestID != PHInvalidImageRequestID {
            imageManager.cancelImageRequest(requestID)
        }
    }

    func loadAVPlayerItem(localIdentifier: String) async -> AVPlayerItem? {
        guard let asset = fetchAsset(localIdentifier: localIdentifier) else { return nil }
        return await withCheckedContinuation { continuation in
            let options = PHVideoRequestOptions()
            options.deliveryMode = .automatic
            options.isNetworkAccessAllowed = true
            imageManager.requestPlayerItem(forVideo: asset, options: options) { playerItem, _ in
                continuation.resume(returning: playerItem)
            }
        }
    }

    func deleteAssets(localIdentifiers: [String]) async throws {
        let fetchResult = PHAsset.fetchAssets(withLocalIdentifiers: localIdentifiers, options: nil)
        guard fetchResult.count > 0 else { return }
        try await PHPhotoLibrary.shared().performChanges {
            PHAssetChangeRequest.deleteAssets(fetchResult)
        }
    }
}
