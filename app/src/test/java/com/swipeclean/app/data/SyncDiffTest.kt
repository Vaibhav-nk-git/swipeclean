package com.swipeclean.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncDiffTest {
    private fun scanned(
        id: Long,
        kind: MediaKind = MediaKind.PHOTO,
        name: String = "IMG_$id.jpg",
        size: Long = 1_000L,
        isTrashed: Boolean = false,
    ) = ScannedMedia(
        mediaStoreId = id,
        uri = "content://media/external/${if (kind == MediaKind.PHOTO) "images" else "video"}/media/$id",
        displayName = name,
        mimeType = if (kind == MediaKind.PHOTO) "image/jpeg" else "video/mp4",
        kind = kind,
        sizeBytes = size,
        dateAddedSec = 100L + id,
        dateModifiedSec = 100L + id,
        durationMs = if (kind == MediaKind.VIDEO) 12_000L else 0L,
        width = 1080,
        height = 1920,
        isTrashed = isTrashed,
    )

    private fun entity(
        id: Long,
        kind: MediaKind = MediaKind.PHOTO,
        state: ItemState = ItemState.UNDECIDED,
        name: String = "IMG_$id.jpg",
        size: Long = 1_000L,
        isTrashed: Boolean = false,
    ) = MediaItemEntity(
        id = MediaItemEntity.keyFor(kind, id),
        mediaStoreId = id,
        uri = "content://media/external/${if (kind == MediaKind.PHOTO) "images" else "video"}/media/$id",
        displayName = name,
        mimeType = if (kind == MediaKind.PHOTO) "image/jpeg" else "video/mp4",
        kind = kind,
        sizeBytes = size,
        dateAddedSec = 100L + id,
        dateModifiedSec = 100L + id,
        durationMs = if (kind == MediaKind.VIDEO) 12_000L else 0L,
        width = 1080,
        height = 1920,
        state = state,
        isTrashedInMediaStore = isTrashed,
        updatedAtMs = 1L,
    )

    @Test
    fun newFilesBecomeUndecidedAndExternallyTrashedBecomeTrashed() {
        val diff = SyncDiff.compute(
            scanned = listOf(scanned(1), scanned(2, isTrashed = true)),
            existing = emptyList(),
            nowMs = 500L,
        )

        assertEquals(2, diff.toInsert.size)
        assertEquals(ItemState.UNDECIDED, diff.toInsert[0].state)
        assertEquals(ItemState.TRASHED, diff.toInsert[1].state)
        assertTrue(diff.toUpdate.isEmpty())
        assertTrue(diff.toDeleteIds.isEmpty())
    }

    @Test
    fun existingRowsPreserveStateAndUnchangedRowsAreSkipped() {
        val diff = SyncDiff.compute(
            scanned = listOf(scanned(1), scanned(2)),
            existing = listOf(
                entity(1, state = ItemState.KEPT),
                entity(2, state = ItemState.UNDECIDED),
            ),
            nowMs = 500L,
        )

        assertTrue(diff.isEmpty)
    }

    @Test
    fun metadataChangeUpdatesRowWhileKeepingState() {
        val diff = SyncDiff.compute(
            scanned = listOf(scanned(1, name = "renamed.jpg", size = 2_048L)),
            existing = listOf(entity(1, state = ItemState.KEPT, name = "IMG_1.jpg", size = 1_000L)),
            nowMs = 500L,
        )

        assertEquals(1, diff.toUpdate.size)
        val updated = diff.toUpdate.first()
        assertEquals(ItemState.KEPT, updated.state)
        assertEquals("renamed.jpg", updated.displayName)
        assertEquals(2_048L, updated.sizeBytes)
    }

    @Test
    fun externalTrashAndRestoreReconcileState() {
        val diff = SyncDiff.compute(
            scanned = listOf(
                scanned(1, isTrashed = true),
                scanned(2, isTrashed = false),
            ),
            existing = listOf(
                entity(1, state = ItemState.KEPT, isTrashed = false),
                entity(2, state = ItemState.TRASHED, isTrashed = true),
            ),
            nowMs = 999L,
        )

        assertEquals(2, diff.toUpdate.size)
        val byId = diff.toUpdate.associateBy { it.mediaStoreId }
        assertEquals(ItemState.TRASHED, byId[1]?.state)
        assertTrue(byId[1]?.isTrashedInMediaStore == true)
        assertEquals(ItemState.UNDECIDED, byId[2]?.state)
        assertTrue(byId[2]?.isTrashedInMediaStore == false)
    }

    @Test
    fun missingFilesAreDeleted() {
        val diff = SyncDiff.compute(
            scanned = listOf(scanned(1)),
            existing = listOf(entity(1), entity(2), entity(3)),
            nowMs = 500L,
        )

        assertEquals(listOf("PHOTO:2", "PHOTO:3"), diff.toDeleteIds)
    }

    @Test
    fun photoAndVideoWithSameMediaStoreIdDoNotCollide() {
        val diff = SyncDiff.compute(
            scanned = listOf(
                scanned(42, kind = MediaKind.PHOTO),
                scanned(42, kind = MediaKind.VIDEO),
            ),
            existing = emptyList(),
            nowMs = 500L,
        )

        assertEquals(2, diff.toInsert.size)
        assertEquals(setOf("PHOTO:42", "VIDEO:42"), diff.toInsert.map { it.id }.toSet())
    }
}
