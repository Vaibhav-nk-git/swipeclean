package com.swipeclean.app.data

/**
 * Raw media snapshot read from MediaStore. Pure data class so SyncDiff is testable without Android.
 */
data class ScannedMedia(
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
    val isTrashed: Boolean,
) {
    val id: String
        get() = MediaItemEntity.keyFor(kind, mediaStoreId)
}

data class SyncDiffResult(
    val toInsert: List<MediaItemEntity>,
    val toUpdate: List<MediaItemEntity>,
    val toDeleteIds: List<String>,
) {
    val isEmpty: Boolean
        get() = toInsert.isEmpty() && toUpdate.isEmpty() && toDeleteIds.isEmpty()
}

/**
 * Pure diff engine reconciling a fresh MediaStore scan against cached Room rows.
 * - New files become UNDECIDED (or TRASHED if already trashed in MediaStore).
 * - Existing rows keep their state, except external trash/restore changes are reconciled.
 * - Missing files (deleted externally) are queued for removal.
 */
object SyncDiff {
    fun compute(
        scanned: List<ScannedMedia>,
        existing: List<MediaItemEntity>,
        nowMs: Long,
    ): SyncDiffResult {
        val existingById = existing.associateBy { it.id }
        val scannedById = scanned.associateBy { it.id }

        val toInsert = mutableListOf<MediaItemEntity>()
        val toUpdate = mutableListOf<MediaItemEntity>()

        for ((id, media) in scannedById) {
            val prev = existingById[id]
            if (prev == null) {
                toInsert.add(
                    MediaItemEntity(
                        id = id,
                        mediaStoreId = media.mediaStoreId,
                        uri = media.uri,
                        displayName = media.displayName,
                        mimeType = media.mimeType,
                        kind = media.kind,
                        sizeBytes = media.sizeBytes,
                        dateAddedSec = media.dateAddedSec,
                        dateModifiedSec = media.dateModifiedSec,
                        durationMs = media.durationMs,
                        width = media.width,
                        height = media.height,
                        state = if (media.isTrashed) ItemState.TRASHED else ItemState.UNDECIDED,
                        isTrashedInMediaStore = media.isTrashed,
                        updatedAtMs = nowMs,
                    ),
                )
            } else {
                val reconciledState = when {
                    media.isTrashed && prev.state != ItemState.TRASHED -> ItemState.TRASHED
                    !media.isTrashed && prev.state == ItemState.TRASHED -> ItemState.UNDECIDED
                    else -> prev.state
                }
                val changed = prev.uri != media.uri ||
                    prev.displayName != media.displayName ||
                    prev.mimeType != media.mimeType ||
                    prev.sizeBytes != media.sizeBytes ||
                    prev.dateAddedSec != media.dateAddedSec ||
                    prev.dateModifiedSec != media.dateModifiedSec ||
                    prev.durationMs != media.durationMs ||
                    prev.width != media.width ||
                    prev.height != media.height ||
                    prev.isTrashedInMediaStore != media.isTrashed ||
                    prev.state != reconciledState

                if (changed) {
                    toUpdate.add(
                        prev.copy(
                            uri = media.uri,
                            displayName = media.displayName,
                            mimeType = media.mimeType,
                            sizeBytes = media.sizeBytes,
                            dateAddedSec = media.dateAddedSec,
                            dateModifiedSec = media.dateModifiedSec,
                            durationMs = media.durationMs,
                            width = media.width,
                            height = media.height,
                            state = reconciledState,
                            isTrashedInMediaStore = media.isTrashed,
                            updatedAtMs = nowMs,
                        ),
                    )
                }
            }
        }

        val toDeleteIds = existing
            .filter { it.id !in scannedById }
            .map { it.id }

        return SyncDiffResult(
            toInsert = toInsert,
            toUpdate = toUpdate,
            toDeleteIds = toDeleteIds,
        )
    }
}
