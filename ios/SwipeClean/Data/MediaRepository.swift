import Foundation
import Photos
import SwiftUI

enum OperationKind {
    case delete
    case restore
}

struct OperationProgress: Equatable {
    let kind: OperationKind
    var done: Int
    let total: Int
    var bytesProcessed: Int64
    var errorMessage: String?
    var isRunning: Bool
    var isCancelled: Bool

    var fraction: Double {
        guard total > 0 else { return 1 }
        return min(max(Double(done) / Double(total), 0), 1)
    }
}

struct UndoAnimationState: Equatable {
    let itemId: String
    let fromDirection: SwipeDirection
}

@MainActor
final class MediaRepository: NSObject, ObservableObject, PHPhotoLibraryChangeObserver {
    @Published var authorizationStatus: PHAuthorizationStatus = .notDetermined
    @Published var items: [MediaItem] = []
    @Published var actionLog: [ActionLogEntry] = []
    @Published var selectedKind: MediaKind
    @Published var photoSortOrder: SortOrder
    @Published var videoSortOrder: SortOrder
    @Published var showSortHint: Bool
    @Published var themeMode: ThemeMode
    @Published var showTour: Bool
    @Published var operationProgress: OperationProgress?
    @Published var pendingUndoAnimation: UndoAnimationState?
    @Published var isScanning: Bool = false
    @Published var errorMessage: String?

    private var nextLogId: Int64 = 1
    private var skippedOrder: [MediaKind: [String]] = [:]
    private var promotedItemId: String?
    private var isObserving = false
    private var isSyncing = false
    private var needsResync = false
    private var enrichedIds = Set<String>()

    let prefs = Prefs()
    let store = LocalStore()
    let photoSource = PhotoKitSource()

    override init() {
        self.selectedKind = prefs.lastMediaKind
        self.photoSortOrder = prefs.sortOrder(for: .photo)
        self.videoSortOrder = prefs.sortOrder(for: .video)
        self.showSortHint = !prefs.isSortHintDismissed
        self.themeMode = prefs.themeMode
        self.showTour = !prefs.isTourCompleted
        super.init()
        self.authorizationStatus = photoSource.authorizationStatus()
    }

    var isAuthorized: Bool {
        authorizationStatus == .authorized || authorizationStatus == .limited
    }

    var hasLimitedAccess: Bool {
        authorizationStatus == .limited
    }

    var isDarkMode: Bool {
        themeMode == .dark
    }

    var activeSortOrder: SortOrder {
        selectedKind == .photo ? photoSortOrder : videoSortOrder
    }

    var canUndo: Bool {
        !actionLog.isEmpty
    }

    var overview: HomeOverview {
        var photoTotal = 0, photoSorted = 0, photoUndecided = 0
        var videoTotal = 0, videoSorted = 0, videoUndecided = 0
        var binCount = 0
        var binBytes: Int64 = 0

        for item in items {
            switch item.kind {
            case .photo:
                photoTotal += 1
                if item.state == .undecided { photoUndecided += 1 } else { photoSorted += 1 }
            case .video:
                videoTotal += 1
                if item.state == .undecided { videoUndecided += 1 } else { videoSorted += 1 }
            }
            if item.state == .trashed {
                binCount += 1
                binBytes += item.sizeBytes
            }
        }

        return HomeOverview(
            photos: KindStats(kind: .photo, total: photoTotal, sorted: photoSorted, undecided: photoUndecided),
            videos: KindStats(kind: .video, total: videoTotal, sorted: videoSorted, undecided: videoUndecided),
            bin: BinSummary(count: binCount, totalBytes: binBytes)
        )
    }

    var trashedItems: [MediaItem] {
        items
            .filter { $0.state == .trashed }
            .sorted { $0.updatedAtMs > $1.updatedAtMs }
    }

    var activeQueue: [MediaItem] {
        let filtered = items.filter { $0.kind == selectedKind && $0.state == .undecided }
        let sorted = DecisionEngine.sortItems(filtered, by: activeSortOrder)
        let skipped = skippedOrder[selectedKind] ?? []

        let withSkipped: [MediaItem]
        if skipped.isEmpty {
            withSkipped = sorted
        } else {
            let rank = Dictionary(uniqueKeysWithValues: skipped.enumerated().map { ($1, $0) })
            let normal = sorted.filter { rank[$0.id] == nil }
            let deferred = sorted.filter { rank[$0.id] != nil }.sorted { (rank[$0.id] ?? 0) < (rank[$1.id] ?? 0) }
            withSkipped = normal + deferred
        }

        if let promotedId = promotedItemId,
           let promoted = withSkipped.first(where: { $0.id == promotedId }) {
            return [promoted] + withSkipped.filter { $0.id != promotedId }
        }
        return withSkipped
    }

    func otherKindRemaining() -> Int {
        switch selectedKind {
        case .photo: return overview.videos.undecided
        case .video: return overview.photos.undecided
        }
    }

    func startIfAuthorized() async {
        let snapshot = await store.load()
        self.items = snapshot.items
        self.actionLog = snapshot.actionLog
        self.nextLogId = snapshot.nextLogId

        refreshAuthorizationStatus()
        if isAuthorized {
            beginObservingIfNeeded()
            await syncWithPhotoLibrary()
        }
    }

    func refreshAuthorizationStatus() {
        authorizationStatus = photoSource.authorizationStatus()
        if isAuthorized {
            beginObservingIfNeeded()
        }
    }

    func requestAccess() async {
        let status = await photoSource.requestAuthorization()
        authorizationStatus = status
        if isAuthorized {
            beginObservingIfNeeded()
            await syncWithPhotoLibrary()
        }
    }

    func syncWithPhotoLibrary() async {
        guard isAuthorized else { return }
        if isSyncing {
            needsResync = true
            return
        }
        isSyncing = true
        if items.isEmpty { isScanning = true }

        defer {
            isSyncing = false
            isScanning = false
            if needsResync {
                needsResync = false
                Task { await self.syncWithPhotoLibrary() }
            }
        }

        let scanned = await Task.detached(priority: .userInitiated) { [photoSource] in
            photoSource.scanAll()
        }.value

        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let diff = SyncDiff.compute(scanned: scanned, existing: items, nowMs: nowMs)
        if !diff.isEmpty {
            var byId = Dictionary(uniqueKeysWithValues: items.map { ($0.id, $0) })
            for inserted in diff.toInsert { byId[inserted.id] = inserted }
            for updated in diff.toUpdate {
                // Keep previously enriched filename/size when fast scan only provides placeholder metadata.
                var merged = updated
                if let prev = byId[updated.id], enrichedIds.contains(prev.id) {
                    merged.displayName = prev.displayName
                    merged.sizeBytes = prev.sizeBytes
                }
                byId[merged.id] = merged
            }
            for deletedId in diff.toDeleteIds {
                byId.removeValue(forKey: deletedId)
                enrichedIds.remove(deletedId)
            }

            items = Array(byId.values)
            if !diff.toDeleteIds.isEmpty {
                let deletedSet = Set(diff.toDeleteIds)
                actionLog.removeAll { deletedSet.contains($0.itemId) }
            }
            await persist()
        }
    }

    /// Lazily fetches real filename & file size for visible cards without blocking initial library load.
    func enrichMetadataIfNeeded(for itemId: String) {
        guard !enrichedIds.contains(itemId) else { return }
        enrichedIds.insert(itemId)
        Task.detached(priority: .utility) { [weak self, photoSource] in
            let meta = photoSource.fetchMetadata(localIdentifier: itemId)
            await MainActor.run {
                guard let self,
                      let index = self.items.firstIndex(where: { $0.id == itemId }) else { return }
                var changed = false
                if let name = meta.name, self.items[index].displayName != name {
                    self.items[index].displayName = name
                    changed = true
                }
                if let bytes = meta.sizeBytes, bytes > 0, self.items[index].sizeBytes != bytes {
                    self.items[index].sizeBytes = bytes
                    changed = true
                }
                if changed {
                    Task { await self.persist() }
                }
            }
        }
    }

    func toggleTheme() {
        let next: ThemeMode = (themeMode == .dark) ? .light : .dark
        themeMode = next
        prefs.themeMode = next
    }

    func finishTour() {
        prefs.isTourCompleted = true
        showTour = false
    }

    func openTour() {
        showTour = true
    }

    func selectMediaKind(_ kind: MediaKind) {
        guard selectedKind != kind else { return }
        selectedKind = kind
        prefs.lastMediaKind = kind
    }

    func selectSortOrder(_ order: SortOrder) {
        if selectedKind == .photo {
            photoSortOrder = order
        } else {
            videoSortOrder = order
        }
        prefs.setSortOrder(order, for: selectedKind)
        skippedOrder[selectedKind] = nil
        promotedItemId = nil
    }

    func dismissSortHint() {
        guard showSortHint else { return }
        showSortHint = false
        prefs.isSortHintDismissed = true
    }

    func skipCurrent() {
        guard let current = activeQueue.first else { return }
        if promotedItemId == current.id { promotedItemId = nil }
        var tail = (skippedOrder[selectedKind] ?? []).filter { $0 != current.id }
        tail.append(current.id)
        skippedOrder[selectedKind] = tail
    }

    /// Swipe right keeps, swipe left moves straight into SwipeClean's in-app Bin (instant, zero pop-ups).
    func swipe(item: MediaItem, direction: SwipeDirection) {
        dismissSortHint()
        if promotedItemId == item.id { promotedItemId = nil }

        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let decision = DecisionEngine.decide(item: item, direction: direction, nextLogId: nextLogId, nowMs: nowMs)
        nextLogId += 1

        if let index = items.firstIndex(where: { $0.id == item.id }) {
            items[index] = decision.updatedItem
        }
        actionLog.insert(decision.logEntry, at: 0)
        if var tail = skippedOrder[item.kind] {
            tail.removeAll { $0 == item.id }
            skippedOrder[item.kind] = tail.isEmpty ? nil : tail
        }

        Task { await persist() }
    }

    func undoLast() {
        guard !actionLog.isEmpty else { return }
        let byId = Dictionary(uniqueKeysWithValues: items.map { ($0.id, $0) })
        guard let plan = UndoLogic.planUndo(logStackDescending: actionLog, itemsById: byId) else { return }

        if let index = items.firstIndex(where: { $0.id == plan.item.id }) {
            items[index].state = plan.targetState
            items[index].updatedAtMs = Int64(Date().timeIntervalSince1970 * 1000)
        }
        actionLog.removeAll { $0.logId == plan.logEntry.logId }

        if let direction = plan.undoneDirection {
            promotedItemId = plan.item.id
            pendingUndoAnimation = UndoAnimationState(itemId: plan.item.id, fromDirection: direction)
            if selectedKind != plan.item.kind {
                selectMediaKind(plan.item.kind)
            }
        }

        Task { await persist() }
    }

    func consumeUndoAnimation(itemId: String) {
        if pendingUndoAnimation?.itemId == itemId {
            pendingUndoAnimation = nil
        }
    }

    func restoreItems(_ targets: [MediaItem]) {
        guard !targets.isEmpty else { return }
        let totalBytes = targets.reduce(Int64(0)) { $0 + $1.sizeBytes }
        let targetIds = Set(targets.map(\.id))
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)

        operationProgress = OperationProgress(
            kind: .restore,
            done: 0,
            total: targets.count,
            bytesProcessed: 0,
            errorMessage: nil,
            isRunning: true,
            isCancelled: false
        )

        for i in items.indices where targetIds.contains(items[i].id) {
            items[i].state = .undecided
            items[i].updatedAtMs = nowMs
        }
        actionLog.removeAll { targetIds.contains($0.itemId) }

        operationProgress = OperationProgress(
            kind: .restore,
            done: targets.count,
            total: targets.count,
            bytesProcessed: totalBytes,
            errorMessage: nil,
            isRunning: false,
            isCancelled: false
        )

        Task { await persist() }
    }

    /// Deletes binned items from the Photo Library via PhotoKit.
    /// iOS displays one system confirmation dialog and moves the deleted items to Recently Deleted.
    func deletePermanently(_ targets: [MediaItem]) {
        guard !targets.isEmpty else { return }
        let ids = targets.map(\.id)
        let idSet = Set(ids)
        let totalBytes = targets.reduce(Int64(0)) { $0 + $1.sizeBytes }

        operationProgress = OperationProgress(
            kind: .delete,
            done: 0,
            total: targets.count,
            bytesProcessed: 0,
            errorMessage: nil,
            isRunning: true,
            isCancelled: false
        )

        Task {
            do {
                try await photoSource.deleteAssets(localIdentifiers: ids)
                items.removeAll { idSet.contains($0.id) }
                actionLog.removeAll { idSet.contains($0.itemId) }
                await persist()
                operationProgress = OperationProgress(
                    kind: .delete,
                    done: targets.count,
                    total: targets.count,
                    bytesProcessed: totalBytes,
                    errorMessage: nil,
                    isRunning: false,
                    isCancelled: false
                )
            } catch {
                let nsError = error as NSError
                let cancelled = nsError.code == PHPhotosError.userCancelled.rawValue
                operationProgress = OperationProgress(
                    kind: .delete,
                    done: 0,
                    total: targets.count,
                    bytesProcessed: 0,
                    errorMessage: cancelled ? nil : error.localizedDescription,
                    isRunning: false,
                    isCancelled: cancelled
                )
            }
        }
    }

    func dismissOperation() {
        if operationProgress?.isRunning == true { return }
        operationProgress = nil
    }

    func item(for id: String) -> MediaItem? {
        items.first { $0.id == id }
    }

    private func persist() async {
        let snapshot = StoreSnapshot(items: items, actionLog: actionLog, nextLogId: nextLogId)
        await store.save(snapshot)
    }

    private func beginObservingIfNeeded() {
        guard !isObserving else { return }
        isObserving = true
        PHPhotoLibrary.shared().register(self)
    }

    nonisolated func photoLibraryDidChange(_ changeInstance: PHChange) {
        Task { @MainActor in
            await self.syncWithPhotoLibrary()
        }
    }

    deinit {
        if isObserving {
            PHPhotoLibrary.shared().unregisterChangeObserver(self)
        }
    }
}
