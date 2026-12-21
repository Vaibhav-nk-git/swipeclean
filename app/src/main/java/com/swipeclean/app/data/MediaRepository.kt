package com.swipeclean.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class HomeOverview(
    val photos: KindStats,
    val videos: KindStats,
    val bin: BinSummary,
)

data class UndoOutcome(
    val itemId: String? = null,
    val itemKind: MediaKind? = null,
    val itemName: String,
    val restoredTo: ItemState,
    val undoneDirection: SwipeDirection? = null,
    val error: String? = null,
)

class MediaRepository(
    private val dao: MediaDao,
    private val mediaStoreSource: MediaStoreSource,
    private val mediaOps: MediaOps,
) {
    private val syncMutex = Mutex()

    fun observeHomeOverview(): Flow<HomeOverview> {
        return combine(
            dao.observeKindCounts(),
            dao.observeBinSummary(),
        ) { rows, binRow ->
            val byKind = rows.associateBy { it.kind }
            val photoRow = byKind[MediaKind.PHOTO]
            val videoRow = byKind[MediaKind.VIDEO]
            HomeOverview(
                photos = KindStats(
                    kind = MediaKind.PHOTO,
                    total = photoRow?.total ?: 0,
                    sorted = photoRow?.sorted ?: 0,
                    undecided = photoRow?.undecided ?: 0,
                ),
                videos = KindStats(
                    kind = MediaKind.VIDEO,
                    total = videoRow?.total ?: 0,
                    sorted = videoRow?.sorted ?: 0,
                    undecided = videoRow?.undecided ?: 0,
                ),
                bin = BinSummary(
                    count = binRow.count,
                    totalBytes = binRow.totalBytes,
                ),
            )
        }
    }

    fun observeBinCount(): Flow<Int> = dao.observeBinSummary().map { it.count }

    fun observeUndecided(kind: MediaKind, order: SortOrder): Flow<List<MediaItemEntity>> {
        return dao.observeUndecided(kind, order)
    }

    fun observeTrashed(): Flow<List<MediaItemEntity>> = dao.observeTrashed()

    fun observeItem(id: String): Flow<MediaItemEntity?> = dao.observeItem(id)

    fun observeCanUndo(): Flow<Boolean> = dao.observeActionLogCount().map { it > 0 }

    suspend fun syncWithMediaStore(): Result<Unit> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val scanned = mediaStoreSource.scanAll()
                val existing = dao.getAllItems()
                val diff = SyncDiff.compute(scanned, existing, System.currentTimeMillis())
                if (!diff.isEmpty) {
                    dao.applySyncDiff(diff)
                }
            }
        }
    }

    suspend fun applyDecision(
        item: MediaItemEntity,
        direction: SwipeDirection,
    ): Result<DecisionResult> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val decision = DecisionEngine.decide(item, direction, now)

        if (decision.requiresMediaStoreTrash) {
            val trashResult = mediaOps.trashDirect(item.uri)
            if (trashResult.isFailure) {
                return@withContext Result.failure(
                    trashResult.exceptionOrNull() ?: IllegalStateException("Could not trash item"),
                )
            }
        }

        dao.applyDecisionTransaction(
            itemId = item.id,
            newState = decision.updatedItem.state,
            isTrashedInMediaStore = decision.updatedItem.isTrashedInMediaStore,
            logEntry = decision.logEntry,
            nowMs = now,
        )
        Result.success(decision)
    }

    suspend fun undoLast(): UndoOutcome? = withContext(Dispatchers.IO) {
        val logs = dao.getTopActionLogs(limit = 50)
        if (logs.isEmpty()) return@withContext null

        val items = dao.getItemsByIds(logs.map { it.itemId }).associateBy { it.id }
        val plan = UndoLogic.planUndo(logs, items) ?: return@withContext null

        if (plan.requiresMediaStoreRestore) {
            val restoreResult = mediaOps.restoreDirect(plan.item.uri)
            if (restoreResult.isFailure) {
                return@withContext UndoOutcome(
                    itemName = plan.item.displayName,
                    restoredTo = plan.item.state,
                    error = restoreResult.exceptionOrNull()?.message ?: "Could not restore file",
                )
            }
        } else if (plan.requiresMediaStoreTrash) {
            val trashResult = mediaOps.trashDirect(plan.item.uri)
            if (trashResult.isFailure) {
                return@withContext UndoOutcome(
                    itemName = plan.item.displayName,
                    restoredTo = plan.item.state,
                    error = trashResult.exceptionOrNull()?.message ?: "Could not move file back to bin",
                )
            }
        }

        val isTrashedAfter = plan.targetState == ItemState.TRASHED
        dao.applyUndoTransaction(
            logId = plan.logEntry.logId,
            itemId = plan.item.id,
            targetState = plan.targetState,
            isTrashedInMediaStore = isTrashedAfter,
            nowMs = System.currentTimeMillis(),
        )
        val undoneDirection = when (plan.logEntry.newState) {
            ItemState.KEPT -> SwipeDirection.RIGHT
            ItemState.TRASHED -> SwipeDirection.LEFT
            ItemState.UNDECIDED -> null
        }
        UndoOutcome(
            itemId = plan.item.id,
            itemKind = plan.item.kind,
            itemName = plan.item.displayName,
            restoredTo = plan.targetState,
            undoneDirection = undoneDirection,
        )
    }
}
