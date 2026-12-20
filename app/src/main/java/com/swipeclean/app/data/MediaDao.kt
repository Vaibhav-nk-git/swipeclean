package com.swipeclean.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class KindCountRow(
    val kind: MediaKind,
    val total: Int,
    val sorted: Int,
    val undecided: Int,
)

data class BinSummaryRow(
    val count: Int,
    val totalBytes: Long,
)

@Dao
interface MediaDao {
    @Query(
        """
        SELECT kind,
               COUNT(*) AS total,
               SUM(CASE WHEN state != 'UNDECIDED' THEN 1 ELSE 0 END) AS sorted,
               SUM(CASE WHEN state = 'UNDECIDED' THEN 1 ELSE 0 END) AS undecided
        FROM media_items
        GROUP BY kind
        """,
    )
    fun observeKindCounts(): Flow<List<KindCountRow>>

    @Query(
        """
        SELECT COUNT(*) AS count,
               COALESCE(SUM(sizeBytes), 0) AS totalBytes
        FROM media_items
        WHERE state = 'TRASHED'
        """,
    )
    fun observeBinSummary(): Flow<BinSummaryRow>

    @Query(
        """
        SELECT * FROM media_items
        WHERE kind = :kind AND state = 'UNDECIDED'
        ORDER BY
            CASE WHEN :order = 'NEWEST_FIRST' THEN dateAddedSec END DESC,
            CASE WHEN :order = 'OLDEST_FIRST' THEN dateAddedSec END ASC,
            CASE WHEN :order = 'LARGEST_FIRST' THEN sizeBytes END DESC,
            mediaStoreId DESC
        """,
    )
    fun observeUndecided(kind: MediaKind, order: SortOrder): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE state = 'TRASHED' ORDER BY updatedAtMs DESC")
    fun observeTrashed(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    fun observeItem(id: String): Flow<MediaItemEntity?>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getItem(id: String): MediaItemEntity?

    @Query("SELECT * FROM media_items")
    suspend fun getAllItems(): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE id IN (:ids)")
    suspend fun getItemsByIds(ids: List<String>): List<MediaItemEntity>

    @Query("SELECT * FROM action_log ORDER BY logId DESC LIMIT :limit")
    suspend fun getTopActionLogs(limit: Int = 50): List<ActionLogEntity>

    @Query("SELECT COUNT(*) FROM action_log")
    fun observeActionLogCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<MediaItemEntity>)

    @Update
    suspend fun updateItems(items: List<MediaItemEntity>)

    @Query("DELETE FROM media_items WHERE id IN (:ids)")
    suspend fun deleteItemsByIds(ids: List<String>)

    @Query("DELETE FROM action_log WHERE itemId IN (:ids)")
    suspend fun deleteLogsByItemIds(ids: List<String>)

    @Query("DELETE FROM action_log WHERE logId = :logId")
    suspend fun deleteLogById(logId: Long)

    @Insert
    suspend fun insertLog(entry: ActionLogEntity): Long

    @Query(
        """
        UPDATE media_items
        SET state = :state, isTrashedInMediaStore = :isTrashed, updatedAtMs = :nowMs
        WHERE id = :itemId
        """,
    )
    suspend fun updateItemState(
        itemId: String,
        state: ItemState,
        isTrashed: Boolean,
        nowMs: Long,
    )

    @Transaction
    suspend fun applyDecisionTransaction(
        itemId: String,
        newState: ItemState,
        isTrashedInMediaStore: Boolean,
        logEntry: ActionLogEntity,
        nowMs: Long,
    ): Long {
        updateItemState(
            itemId = itemId,
            state = newState,
            isTrashed = isTrashedInMediaStore,
            nowMs = nowMs,
        )
        return insertLog(logEntry)
    }

    @Transaction
    suspend fun applyUndoTransaction(
        logId: Long,
        itemId: String,
        targetState: ItemState,
        isTrashedInMediaStore: Boolean,
        nowMs: Long,
    ) {
        updateItemState(
            itemId = itemId,
            state = targetState,
            isTrashed = isTrashedInMediaStore,
            nowMs = nowMs,
        )
        deleteLogById(logId)
    }

    @Transaction
    suspend fun applySyncDiff(diff: SyncDiffResult) {
        if (diff.toInsert.isNotEmpty()) {
            diff.toInsert.chunked(500).forEach { insertItems(it) }
        }
        if (diff.toUpdate.isNotEmpty()) {
            diff.toUpdate.chunked(500).forEach { updateItems(it) }
        }
        if (diff.toDeleteIds.isNotEmpty()) {
            diff.toDeleteIds.chunked(500).forEach {
                deleteItemsByIds(it)
                deleteLogsByItemIds(it)
            }
        }
    }

    @Transaction
    suspend fun markItemsDeleted(ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(500).forEach {
            deleteItemsByIds(it)
            deleteLogsByItemIds(it)
        }
    }

    @Transaction
    suspend fun markItemRestored(id: String, nowMs: Long) {
        updateItemState(
            itemId = id,
            state = ItemState.UNDECIDED,
            isTrashed = false,
            nowMs = nowMs,
        )
        deleteLogsByItemIds(listOf(id))
    }
}
