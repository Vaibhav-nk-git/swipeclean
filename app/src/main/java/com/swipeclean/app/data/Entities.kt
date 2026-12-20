package com.swipeclean.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MediaKind {
    PHOTO,
    VIDEO,
}

enum class ItemState {
    UNDECIDED,
    KEPT,
    TRASHED,
}

enum class SortOrder {
    NEWEST_FIRST,
    OLDEST_FIRST,
    LARGEST_FIRST,
}

@Entity(
    tableName = "media_items",
    indices = [
        Index(value = ["kind", "state"]),
        Index(value = ["state"]),
    ],
)
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val mediaStoreId: Long,
    val uri: String,
    val displayName: String,
    val mimeType: String,
    val kind: MediaKind,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val state: ItemState,
    val isTrashedInMediaStore: Boolean,
    val updatedAtMs: Long,
) {
    companion object {
        fun keyFor(kind: MediaKind, mediaStoreId: Long): String = "${kind.name}:$mediaStoreId"
    }
}

@Entity(
    tableName = "action_log",
    indices = [
        Index(value = ["itemId"]),
    ],
)
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val logId: Long = 0,
    val itemId: String,
    val previousState: ItemState,
    val newState: ItemState,
    val timestampMs: Long,
)

data class KindStats(
    val kind: MediaKind,
    val total: Int,
    val sorted: Int,
    val undecided: Int,
) {
    val progress: Float
        get() = if (total <= 0) 0f else (sorted.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

data class BinSummary(
    val count: Int,
    val totalBytes: Long,
)
