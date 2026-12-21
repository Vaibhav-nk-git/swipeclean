package com.swipeclean.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DecisionEngineTest {
    private fun item(
        id: Long,
        state: ItemState = ItemState.UNDECIDED,
        dateAddedSec: Long = 100L,
        sizeBytes: Long = 1_000L,
    ) = MediaItemEntity(
        id = MediaItemEntity.keyFor(MediaKind.PHOTO, id),
        mediaStoreId = id,
        uri = "content://media/external/images/media/$id",
        displayName = "IMG_$id.jpg",
        mimeType = "image/jpeg",
        kind = MediaKind.PHOTO,
        sizeBytes = sizeBytes,
        dateAddedSec = dateAddedSec,
        dateModifiedSec = dateAddedSec,
        durationMs = 0L,
        width = 1080,
        height = 1920,
        state = state,
        isTrashedInMediaStore = state == ItemState.TRASHED,
        updatedAtMs = 1L,
    )

    @Test
    fun swipeLeftTrashesAndRequiresMediaStoreTrash() {
        val original = item(1)
        val result = DecisionEngine.decide(original, SwipeDirection.LEFT, nowMs = 200L)

        assertEquals(ItemState.TRASHED, result.updatedItem.state)
        assertTrue(result.requiresMediaStoreTrash)
        assertTrue(result.updatedItem.isTrashedInMediaStore)
        assertEquals(ItemState.UNDECIDED, result.logEntry.previousState)
        assertEquals(ItemState.TRASHED, result.logEntry.newState)
        assertEquals(original.id, result.logEntry.itemId)
    }

    @Test
    fun swipeRightKeepsWithoutMediaStoreTrash() {
        val original = item(2)
        val result = DecisionEngine.decide(original, SwipeDirection.RIGHT, nowMs = 200L)

        assertEquals(ItemState.KEPT, result.updatedItem.state)
        assertFalse(result.requiresMediaStoreTrash)
        assertFalse(result.updatedItem.isTrashedInMediaStore)
        assertEquals(ItemState.UNDECIDED, result.logEntry.previousState)
        assertEquals(ItemState.KEPT, result.logEntry.newState)
    }

    @Test
    fun undoAfterSwipeLeftRestoresFromMediaStore() {
        val first = item(1)
        val decision = DecisionEngine.decide(first, SwipeDirection.LEFT, nowMs = 200L)
        val log = decision.logEntry.copy(logId = 10L)

        val plan = UndoLogic.planUndo(
            logStackDescending = listOf(log),
            itemsById = mapOf(decision.updatedItem.id to decision.updatedItem),
        )

        assertNotNull(plan)
        assertEquals(ItemState.UNDECIDED, plan!!.targetState)
        assertTrue(plan.requiresMediaStoreRestore)
        assertFalse(plan.requiresMediaStoreTrash)
    }

    @Test
    fun undoAfterUndoWalksBackThroughActionLog() {
        val a = item(1)
        val b = item(2)
        val d1 = DecisionEngine.decide(a, SwipeDirection.RIGHT, nowMs = 100L)
        val d2 = DecisionEngine.decide(b, SwipeDirection.LEFT, nowMs = 200L)

        val log1 = d1.logEntry.copy(logId = 1L)
        val log2 = d2.logEntry.copy(logId = 2L)
        val items = mapOf(
            d1.updatedItem.id to d1.updatedItem,
            d2.updatedItem.id to d2.updatedItem,
        )

        // First undo reverts item 2 (trashed -> undecided)
        val firstUndo = UndoLogic.planUndo(listOf(log2, log1), items)
        assertNotNull(firstUndo)
        assertEquals(b.id, firstUndo!!.item.id)
        assertTrue(firstUndo.requiresMediaStoreRestore)

        // Second undo (after log2 is popped) reverts item 1 (kept -> undecided)
        val secondUndo = UndoLogic.planUndo(listOf(log1), items)
        assertNotNull(secondUndo)
        assertEquals(a.id, secondUndo!!.item.id)
        assertFalse(secondUndo.requiresMediaStoreRestore)
        assertEquals(ItemState.UNDECIDED, secondUndo.targetState)

        // No more logs
        assertNull(UndoLogic.planUndo(emptyList(), items))
    }

    @Test
    fun undoSkipsEntriesForDeletedItems() {
        val existing = item(2, state = ItemState.KEPT)
        val deletedLog = ActionLogEntity(2L, "PHOTO:999", ItemState.UNDECIDED, ItemState.TRASHED, 200L)
        val validLog = ActionLogEntity(1L, existing.id, ItemState.UNDECIDED, ItemState.KEPT, 100L)

        val plan = UndoLogic.planUndo(
            logStackDescending = listOf(deletedLog, validLog),
            itemsById = mapOf(existing.id to existing),
        )

        assertNotNull(plan)
        assertEquals(existing.id, plan!!.item.id)
    }

    @Test
    fun sortOrdersWorkDeterministically() {
        val i1 = item(1, dateAddedSec = 10L, sizeBytes = 300L)
        val i2 = item(2, dateAddedSec = 30L, sizeBytes = 100L)
        val i3 = item(3, dateAddedSec = 20L, sizeBytes = 500L)
        val all = listOf(i1, i2, i3)

        assertEquals(listOf(2L, 3L, 1L), DecisionEngine.sortItems(all, SortOrder.NEWEST_FIRST).map { it.mediaStoreId })
        assertEquals(listOf(1L, 3L, 2L), DecisionEngine.sortItems(all, SortOrder.OLDEST_FIRST).map { it.mediaStoreId })
        assertEquals(listOf(3L, 1L, 2L), DecisionEngine.sortItems(all, SortOrder.LARGEST_FIRST).map { it.mediaStoreId })
    }

    @Test
    fun resolveSwipeDirectionNeverInvertsFastSwipes() {
        val width = 1000f
        val minVel = 500f

        // Fast right flick with positive displacement keeps
        assertEquals(
            SwipeDirection.RIGHT,
            DecisionEngine.resolveSwipeDirection(displacementX = 140f, velocityX = 1800f, cardWidthPx = width, minFlickVelocityPx = minVel),
        )
        // Fast left flick with negative displacement deletes
        assertEquals(
            SwipeDirection.LEFT,
            DecisionEngine.resolveSwipeDirection(displacementX = -140f, velocityX = -1800f, cardWidthPx = width, minFlickVelocityPx = minVel),
        )
        // Opposing velocity rebound while clearly dragged right still returns null (never LEFT)
        assertNull(
            DecisionEngine.resolveSwipeDirection(displacementX = 140f, velocityX = -2000f, cardWidthPx = width, minFlickVelocityPx = minVel),
        )
        // Opposing velocity rebound while clearly dragged left still returns null (never RIGHT)
        assertNull(
            DecisionEngine.resolveSwipeDirection(displacementX = -140f, velocityX = 2000f, cardWidthPx = width, minFlickVelocityPx = minVel),
        )
        // Past distance threshold always commits in drag direction
        assertEquals(
            SwipeDirection.RIGHT,
            DecisionEngine.resolveSwipeDirection(displacementX = 320f, velocityX = -1500f, cardWidthPx = width, minFlickVelocityPx = minVel),
        )
        assertEquals(
            SwipeDirection.LEFT,
            DecisionEngine.resolveSwipeDirection(displacementX = -320f, velocityX = 1500f, cardWidthPx = width, minFlickVelocityPx = minVel),
        )
    }
}
