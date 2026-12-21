import Foundation

public enum SwipeDirection: String, Codable, Sendable {
    case left
    case right
}

public struct DecisionResult: Equatable, Sendable {
    public let updatedItem: MediaItem
    public let logEntry: ActionLogEntry
}

public struct UndoPlan: Equatable, Sendable {
    public let logEntry: ActionLogEntry
    public let item: MediaItem
    public let targetState: ItemState
    public let undoneDirection: SwipeDirection?
}

/// Pure swipe decision, ordering, and fast-swipe direction resolution rules.
public enum DecisionEngine {
    public static func decide(
        item: MediaItem,
        direction: SwipeDirection,
        nextLogId: Int64,
        nowMs: Int64
    ) -> DecisionResult {
        let newState: ItemState = (direction == .right) ? .kept : .trashed
        var updated = item
        updated.state = newState
        updated.updatedAtMs = nowMs

        let log = ActionLogEntry(
            logId: nextLogId,
            itemId: item.id,
            previousState: item.state,
            newState: newState,
            timestampMs: nowMs
        )
        return DecisionResult(updatedItem: updated, logEntry: log)
    }

    public static func sortItems(_ items: [MediaItem], by order: SortOrder) -> [MediaItem] {
        switch order {
        case .newestFirst:
            return items.sorted {
                if $0.dateAddedSec != $1.dateAddedSec { return $0.dateAddedSec > $1.dateAddedSec }
                return $0.id > $1.id
            }
        case .oldestFirst:
            return items.sorted {
                if $0.dateAddedSec != $1.dateAddedSec { return $0.dateAddedSec < $1.dateAddedSec }
                return $0.id < $1.id
            }
        case .largestFirst:
            return items.sorted {
                if $0.sizeBytes != $1.sizeBytes { return $0.sizeBytes > $1.sizeBytes }
                if $0.dateAddedSec != $1.dateAddedSec { return $0.dateAddedSec > $1.dateAddedSec }
                return $0.id > $1.id
            }
        }
    }

    /// Resolves swipe direction from untransformed horizontal displacement and velocity.
    /// Fast flicks only commit when displacement and velocity agree in the same direction,
    /// preventing fast swipes from ever triggering the opposite action.
    public static func resolveSwipeDirection(
        displacementX: Double,
        velocityX: Double,
        cardWidth: Double,
        minFlickVelocity: Double = 520.0
    ) -> SwipeDirection? {
        guard cardWidth > 0 else { return nil }
        let distanceThreshold = cardWidth * 0.28
        let minFlickDisplacement = cardWidth * 0.08
        if displacementX >= distanceThreshold { return .right }
        if displacementX <= -distanceThreshold { return .left }
        if velocityX >= minFlickVelocity && displacementX >= minFlickDisplacement { return .right }
        if velocityX <= -minFlickVelocity && displacementX <= -minFlickDisplacement { return .left }
        return nil
    }
}

public enum UndoLogic {
    public static func planUndo(
        logStackDescending: [ActionLogEntry],
        itemsById: [String: MediaItem]
    ) -> UndoPlan? {
        for entry in logStackDescending {
            guard let item = itemsById[entry.itemId] else { continue }
            let direction: SwipeDirection? = switch entry.newState {
            case .kept: .right
            case .trashed: .left
            case .undecided: nil
            }
            return UndoPlan(
                logEntry: entry,
                item: item,
                targetState: entry.previousState,
                undoneDirection: direction
            )
        }
        return nil
    }
}
