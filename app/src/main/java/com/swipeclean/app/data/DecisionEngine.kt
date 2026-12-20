package com.swipeclean.app.data

enum class SwipeDirection {
    LEFT,
    RIGHT,
}

data class DecisionResult(
    val updatedItem: MediaItemEntity,
    val logEntry: ActionLogEntity,
    val requiresMediaStoreTrash: Boolean,
)

data class UndoPlan(
    val logEntry: ActionLogEntity,
    val item: MediaItemEntity,
    val targetState: ItemState,
    val requiresMediaStoreRestore: Boolean,
    val requiresMediaStoreTrash: Boolean,
)

/**
 * Pure swipe decision rules: right keeps, left sends directly to the Recycle Bin.
 */
object DecisionEngine {
    fun decide(
        item: MediaItemEntity,
        direction: SwipeDirection,
        nowMs: Long,
    ): DecisionResult {
        val newState = when (direction) {
            SwipeDirection.RIGHT -> ItemState.KEPT
            SwipeDirection.LEFT -> ItemState.TRASHED
        }
        val requiresTrash = direction == SwipeDirection.LEFT
        val updated = item.copy(
            state = newState,
            isTrashedInMediaStore = if (requiresTrash) true else item.isTrashedInMediaStore,
            updatedAtMs = nowMs,
        )
        val log = ActionLogEntity(
            itemId = item.id,
            previousState = item.state,
            newState = newState,
            timestampMs = nowMs,
        )
        return DecisionResult(
            updatedItem = updated,
            logEntry = log,
            requiresMediaStoreTrash = requiresTrash,
        )
    }

    fun sortItems(items: List<MediaItemEntity>, order: SortOrder): List<MediaItemEntity> {
        return when (order) {
            SortOrder.NEWEST_FIRST -> items.sortedWith(
                compareByDescending<MediaItemEntity> { it.dateAddedSec }
                    .thenByDescending { it.mediaStoreId },
            )
            SortOrder.OLDEST_FIRST -> items.sortedWith(
                compareBy<MediaItemEntity> { it.dateAddedSec }
                    .thenBy { it.mediaStoreId },
            )
            SortOrder.LARGEST_FIRST -> items.sortedWith(
                compareByDescending<MediaItemEntity> { it.sizeBytes }
                    .thenByDescending { it.dateAddedSec },
            )
        }
    }
}

/**
 * Pure unlimited-undo planner backed by action_log ordered newest-first.
 */
object UndoLogic {
    fun planUndo(
        logStackDescending: List<ActionLogEntity>,
        itemsById: Map<String, MediaItemEntity>,
    ): UndoPlan? {
        for (entry in logStackDescending) {
            val item = itemsById[entry.itemId] ?: continue
            return UndoPlan(
                logEntry = entry,
                item = item,
                targetState = entry.previousState,
                requiresMediaStoreRestore = entry.newState == ItemState.TRASHED && entry.previousState != ItemState.TRASHED,
                requiresMediaStoreTrash = entry.newState != ItemState.TRASHED && entry.previousState == ItemState.TRASHED,
            )
        }
        return null
    }
}
