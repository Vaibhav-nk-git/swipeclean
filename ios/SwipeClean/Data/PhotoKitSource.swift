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

    /// Fast initial scan using ONLY public PHAsset metadata (no per-asset IPC / resource lookup).
    /// Returns in tens of milliseconds even on 20,000+ item libraries so photos appear immediately.
    func scanAll() -> [ScannedAsset] {
        var scanned: [ScannedAsset] = []

        func appendAssets(of type: PHAssetMediaType, kind: MediaKind) {
            let options = PHFetchOptions()
            options.sortDescriptors = [NSSortDescriptor(key: "creationDate", ascending: false)]
            options.includeAssetSourceTypes = [.typeUserLibrary, .typeCloudShared, .typeiTunesSynced]
            let result = PHAsset.fetchAssets(with: type, options: options)
            scanned.reserveCapacity(scanned.count + result.count)

            result.enumerateObjects { asset, _, _ in
                let shortId = asset.localIdentifier
                    .split(separator: "/")
                    .first
                    .map { String($0.prefix(8)) } ?? "media"
                let name = kind == .video ? "Video_\(shortId)" : "Photo_\(shortId)"
                let estimatedBytes = Self.estimateSizeBytes(for: asset, kind: kind)

                scanned.append(
                    ScannedAsset(
                        id: asset.localIdentifier,
                        displayName: name,
                        kind: kind,
                        sizeBytes: estimatedBytes,
                        dateAddedSec: asset.creationDate?.timeIntervalSince1970 ?? 0,
                        durationSec: kind == .video ? asset.duration : 0,
                        pixelWidth: asset.pixelWidth,
                        pixelHeight: asset.pixelHeight
                    )
                )
            }
        }

        appendAssets(of: .image, kind: .photo)
        appendAssets(of: .video, kind: .video)
        return scanned
    }

    /// Optional background metadata lookup for real filename & file size on a single asset.
    /// Guards selector lookup before reading `fileSize` so it can never throw on newer iOS versions.
    func fetchMetadata(localIdentifier: String) -> (name: String?, sizeBytes: Int64?) {
        guard let asset = fetchAsset(localIdentifier: localIdentifier) else { return (nil, nil) }
        let resources = PHAssetResource.assetResources(for: asset)
        let primary = resources.first {
            $0.type == .photo || $0.type == .video || $0.type == .fullSizePhoto || $0.type == .fullSizeVideo
        } ?? resources.first

        guard let resource = primary else { return (nil, nil) }

        let filename = resource.originalFilename.isEmpty ? nil : resource.originalFilename
        var bytes: Int64?
        let selector = NSSelectorFromString("fileSize")
        if resource.responds(to: selector) {
            if let num = resource.value(forKey: "fileSize") as? NSNumber {
                bytes = max(num.int64Value, 0)
            }
        }
        return (filename, bytes)
    }

    private static func estimateSizeBytes(for asset: PHAsset, kind: MediaKind) -> Int64 {
        if kind == .video {
            // Rough conservative fallback (~1.8 MB/sec for typical 1080p H.264/HEVC) until exact size loads.
            return max(Int64(asset.duration * 1_800_000.0), 0)
        }
        let pixels = Int64(asset.pixelWidth) * Int64(asset.pixelHeight)
        if pixels > 0 {
            // Typical compressed JPEG/HEIC density (~0.25 bytes per pixel).
            return max(pixels / 4, 0)
        }
        return 0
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
