import Foundation

public struct ScannedAsset: Equatable, Sendable {
    public let id: String
    public let displayName: String
    public let kind: MediaKind
    public let sizeBytes: Int64
    public let dateAddedSec: TimeInterval
    public let durationSec: TimeInterval
    public let pixelWidth: Int
    public let pixelHeight: Int

    public init(
        id: String,
        displayName: String,
        kind: MediaKind,
        sizeBytes: Int64,
        dateAddedSec: TimeInterval,
        durationSec: TimeInterval = 0,
        pixelWidth: Int = 0,
        pixelHeight: Int = 0
    ) {
        self.id = id
        self.displayName = displayName
        self.kind = kind
        self.sizeBytes = sizeBytes
        self.dateAddedSec = dateAddedSec
        self.durationSec = durationSec
        self.pixelWidth = pixelWidth
        self.pixelHeight = pixelHeight
    }
}

public struct SyncDiffResult: Equatable, Sendable {
    public let toInsert: [MediaItem]
    public let toUpdate: [MediaItem]
    public let toDeleteIds: [String]

    public var isEmpty: Bool {
        toInsert.isEmpty && toUpdate.isEmpty && toDeleteIds.isEmpty
    }
}

/// Pure reconciliation between a fresh PhotoKit scan and locally persisted SwipeClean state.
/// - New assets become `.undecided`.
/// - Existing assets preserve their `.undecided` / `.kept` / `.trashed` state.
/// - Assets deleted outside SwipeClean are removed.
public enum SyncDiff {
    public static func compute(
        scanned: [ScannedAsset],
        existing: [MediaItem],
        nowMs: Int64
    ) -> SyncDiffResult {
        var existingById: [String: MediaItem] = [:]
        existingById.reserveCapacity(existing.count)
        for item in existing { existingById[item.id] = item }

        var scannedIds = Set<String>()
        scannedIds.reserveCapacity(scanned.count)

        var toInsert: [MediaItem] = []
        var toUpdate: [MediaItem] = []

        for asset in scanned {
            scannedIds.insert(asset.id)
            if let prev = existingById[asset.id] {
                let changed =
                    prev.displayName != asset.displayName ||
                    prev.kind != asset.kind ||
                    (asset.sizeBytes > 0 && prev.sizeBytes != asset.sizeBytes) ||
                    prev.dateAddedSec != asset.dateAddedSec ||
                    prev.durationSec != asset.durationSec ||
                    prev.pixelWidth != asset.pixelWidth ||
                    prev.pixelHeight != asset.pixelHeight
                if changed {
                    toUpdate.append(
                        MediaItem(
                            id: prev.id,
                            displayName: asset.displayName,
                            kind: asset.kind,
                            sizeBytes: asset.sizeBytes > 0 ? asset.sizeBytes : prev.sizeBytes,
                            dateAddedSec: asset.dateAddedSec,
                            durationSec: asset.durationSec,
                            pixelWidth: asset.pixelWidth,
                            pixelHeight: asset.pixelHeight,
                            state: prev.state,
                            updatedAtMs: nowMs
                        )
                    )
                }
            } else {
                toInsert.append(
                    MediaItem(
                        id: asset.id,
                        displayName: asset.displayName,
                        kind: asset.kind,
                        sizeBytes: asset.sizeBytes,
                        dateAddedSec: asset.dateAddedSec,
                        durationSec: asset.durationSec,
                        pixelWidth: asset.pixelWidth,
                        pixelHeight: asset.pixelHeight,
                        state: .undecided,
                        updatedAtMs: nowMs
                    )
                )
            }
        }

        let toDeleteIds = existing
            .filter { !scannedIds.contains($0.id) }
            .map(\.id)

        return SyncDiffResult(toInsert: toInsert, toUpdate: toUpdate, toDeleteIds: toDeleteIds)
    }
}
