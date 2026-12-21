import Foundation

public enum MediaKind: String, Codable, CaseIterable, Sendable {
    case photo
    case video
}

public enum ItemState: String, Codable, Sendable {
    case undecided
    case kept
    case trashed
}

public enum SortOrder: String, Codable, CaseIterable, Sendable {
    case newestFirst
    case oldestFirst
    case largestFirst

    public var label: String {
        switch self {
        case .newestFirst: return "Newest first"
        case .oldestFirst: return "Oldest first"
        case .largestFirst: return "Largest first"
        }
    }

    public static func defaultOrder(for kind: MediaKind) -> SortOrder {
        switch kind {
        case .photo: return .newestFirst
        case .video: return .largestFirst
        }
    }
}

public enum ThemeMode: String, Codable, Sendable {
    case dark
    case light
}

public struct MediaItem: Identifiable, Codable, Equatable, Sendable {
    public let id: String            // PHAsset.localIdentifier
    public var displayName: String
    public var kind: MediaKind
    public var sizeBytes: Int64
    public var dateAddedSec: TimeInterval
    public var durationSec: TimeInterval
    public var pixelWidth: Int
    public var pixelHeight: Int
    public var state: ItemState
    public var updatedAtMs: Int64

    public init(
        id: String,
        displayName: String,
        kind: MediaKind,
        sizeBytes: Int64,
        dateAddedSec: TimeInterval,
        durationSec: TimeInterval = 0,
        pixelWidth: Int = 0,
        pixelHeight: Int = 0,
        state: ItemState = .undecided,
        updatedAtMs: Int64 = 0
    ) {
        self.id = id
        self.displayName = displayName
        self.kind = kind
        self.sizeBytes = sizeBytes
        self.dateAddedSec = dateAddedSec
        self.durationSec = durationSec
        self.pixelWidth = pixelWidth
        self.pixelHeight = pixelHeight
        self.state = state
        self.updatedAtMs = updatedAtMs
    }
}

public struct ActionLogEntry: Identifiable, Codable, Equatable, Sendable {
    public let logId: Int64
    public let itemId: String
    public let previousState: ItemState
    public let newState: ItemState
    public let timestampMs: Int64

    public var id: Int64 { logId }

    public init(
        logId: Int64,
        itemId: String,
        previousState: ItemState,
        newState: ItemState,
        timestampMs: Int64
    ) {
        self.logId = logId
        self.itemId = itemId
        self.previousState = previousState
        self.newState = newState
        self.timestampMs = timestampMs
    }
}

public struct KindStats: Equatable, Sendable {
    public let kind: MediaKind
    public let total: Int
    public let sorted: Int
    public let undecided: Int

    public var progress: Double {
        guard total > 0 else { return 0 }
        return min(max(Double(sorted) / Double(total), 0), 1)
    }

    public init(kind: MediaKind, total: Int, sorted: Int, undecided: Int) {
        self.kind = kind
        self.total = total
        self.sorted = sorted
        self.undecided = undecided
    }
}

public struct BinSummary: Equatable, Sendable {
    public let count: Int
    public let totalBytes: Int64

    public init(count: Int, totalBytes: Int64) {
        self.count = count
        self.totalBytes = totalBytes
    }
}

public struct HomeOverview: Equatable, Sendable {
    public let photos: KindStats
    public let videos: KindStats
    public let bin: BinSummary

    public static let empty = HomeOverview(
        photos: KindStats(kind: .photo, total: 0, sorted: 0, undecided: 0),
        videos: KindStats(kind: .video, total: 0, sorted: 0, undecided: 0),
        bin: BinSummary(count: 0, totalBytes: 0)
    )

    public init(photos: KindStats, videos: KindStats, bin: BinSummary) {
        self.photos = photos
        self.videos = videos
        self.bin = bin
    }
}
