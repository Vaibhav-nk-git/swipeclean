import XCTest
@testable import SwipeCleanCore

final class SwipeCleanCoreTests: XCTestCase {
    private func asset(
        _ id: String,
        kind: MediaKind = .photo,
        size: Int64 = 1000,
        date: TimeInterval = 100
    ) -> ScannedAsset {
        ScannedAsset(
            id: id,
            displayName: "\(id).jpg",
            kind: kind,
            sizeBytes: size,
            dateAddedSec: date
        )
    }

    private func item(
        _ id: String,
        kind: MediaKind = .photo,
        state: ItemState = .undecided,
        size: Int64 = 1000,
        date: TimeInterval = 100
    ) -> MediaItem {
        MediaItem(
            id: id,
            displayName: "\(id).jpg",
            kind: kind,
            sizeBytes: size,
            dateAddedSec: date,
            state: state
        )
    }

    func testSyncDiffInsertsPreservesAndDeletes() {
        let diff = SyncDiff.compute(
            scanned: [
                asset("new1"),
                asset("kept1", size: 2048),
            ],
            existing: [
                item("kept1", state: .kept, size: 1000),
                item("gone1", state: .trashed),
            ],
            nowMs: 500
        )

        XCTAssertEqual(diff.toInsert.map(\.id), ["new1"])
        XCTAssertEqual(diff.toInsert.first?.state, .undecided)
        XCTAssertEqual(diff.toUpdate.count, 1)
        XCTAssertEqual(diff.toUpdate.first?.state, .kept)
        XCTAssertEqual(diff.toUpdate.first?.sizeBytes, 2048)
        XCTAssertEqual(diff.toDeleteIds, ["gone1"])
    }

    func testSwipeDecisionsAndUnlimitedUndo() {
        let a = item("a")
        let b = item("b")
        let d1 = DecisionEngine.decide(item: a, direction: .right, nextLogId: 1, nowMs: 100)
        let d2 = DecisionEngine.decide(item: b, direction: .left, nextLogId: 2, nowMs: 200)

        XCTAssertEqual(d1.updatedItem.state, .kept)
        XCTAssertEqual(d2.updatedItem.state, .trashed)

        let items = [a.id: d1.updatedItem, b.id: d2.updatedItem]
        let firstUndo = UndoLogic.planUndo(logStackDescending: [d2.logEntry, d1.logEntry], itemsById: items)
        XCTAssertEqual(firstUndo?.item.id, "b")
        XCTAssertEqual(firstUndo?.targetState, .undecided)
        XCTAssertEqual(firstUndo?.undoneDirection, .left)

        let secondUndo = UndoLogic.planUndo(logStackDescending: [d1.logEntry], itemsById: items)
        XCTAssertEqual(secondUndo?.item.id, "a")
        XCTAssertEqual(secondUndo?.targetState, .undecided)
        XCTAssertEqual(secondUndo?.undoneDirection, .right)

        XCTAssertNil(UndoLogic.planUndo(logStackDescending: [], itemsById: items))
    }

    func testUndoSkipsDeletedItems() {
        let valid = item("b", state: .kept)
        let staleLog = ActionLogEntry(logId: 2, itemId: "deleted", previousState: .undecided, newState: .trashed, timestampMs: 200)
        let validLog = ActionLogEntry(logId: 1, itemId: "b", previousState: .undecided, newState: .kept, timestampMs: 100)
        let plan = UndoLogic.planUndo(logStackDescending: [staleLog, validLog], itemsById: ["b": valid])
        XCTAssertEqual(plan?.item.id, "b")
    }

    func testResolveSwipeDirectionNeverInvertsFastSwipes() {
        XCTAssertEqual(DecisionEngine.resolveSwipeDirection(displacementX: 60, velocityX: 1600, cardWidth: 360), .right)
        XCTAssertEqual(DecisionEngine.resolveSwipeDirection(displacementX: -60, velocityX: -1600, cardWidth: 360), .left)
        XCTAssertNil(DecisionEngine.resolveSwipeDirection(displacementX: 60, velocityX: -1800, cardWidth: 360))
        XCTAssertNil(DecisionEngine.resolveSwipeDirection(displacementX: -60, velocityX: 1800, cardWidth: 360))
        XCTAssertEqual(DecisionEngine.resolveSwipeDirection(displacementX: 120, velocityX: -1200, cardWidth: 360), .right)
        XCTAssertEqual(DecisionEngine.resolveSwipeDirection(displacementX: -120, velocityX: 1200, cardWidth: 360), .left)
    }

    func testSortingOrders() {
        let list = [
            item("1", size: 300, date: 10),
            item("2", size: 100, date: 30),
            item("3", size: 500, date: 20),
        ]
        XCTAssertEqual(DecisionEngine.sortItems(list, by: .newestFirst).map(\.id), ["2", "3", "1"])
        XCTAssertEqual(DecisionEngine.sortItems(list, by: .oldestFirst).map(\.id), ["1", "3", "2"])
        XCTAssertEqual(DecisionEngine.sortItems(list, by: .largestFirst).map(\.id), ["3", "1", "2"])
    }

    func testFormatters() {
        XCTAssertEqual(Formatters.formatBytes(0), "0 B")
        XCTAssertEqual(Formatters.formatBytes(4096), "4 KB")
        XCTAssertEqual(Formatters.formatBytes(1_572_864), "1.5 MB")
        XCTAssertEqual(Formatters.formatBytes(2_147_483_648), "2.00 GB")
        XCTAssertEqual(Formatters.formatDuration(7), "0:07")
        XCTAssertEqual(Formatters.formatDuration(83), "1:23")
        XCTAssertEqual(Formatters.formatDuration(3849), "1:04:09")
        XCTAssertEqual(Formatters.itemCountLabel(1), "1 item")
        XCTAssertEqual(Formatters.itemCountLabel(5), "5 items")
    }
}
