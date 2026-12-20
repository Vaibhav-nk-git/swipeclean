package com.swipeclean.app.data

import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaOpsLoopTest {
    private data class FakeFile(val id: Int, val size: Long)

    @Test
    fun reportsProgressAfterEveryItem() = runTest {
        val items = listOf(
            FakeFile(1, 100L),
            FakeFile(2, 200L),
            FakeFile(3, 300L),
        )
        val updates = mutableListOf<OperationProgress<FakeFile>>()

        val finalState = runItemOperation(
            items = items,
            sizeOf = { it.size },
            kind = OperationKind.DELETE,
            executeOne = { Result.success(Unit) },
            onProgress = { updates.add(it) },
        )

        // Initial (0/3) + after item 1 + after item 2 + after item 3
        assertEquals(listOf(0, 1, 2, 3), updates.map { it.done })
        assertEquals(listOf(0L, 100L, 300L, 600L), updates.map { it.bytesProcessed })
        assertTrue(updates.dropLast(1).all { it.isRunning })
        assertFalse(finalState.isRunning)
        assertFalse(finalState.isCancelled)
        assertEquals(0, finalState.failures)
        assertEquals(600L, finalState.bytesProcessed)
    }

    @Test
    fun continuesPastFailuresAndTracksThem() = runTest {
        val items = listOf(
            FakeFile(1, 100L),
            FakeFile(2, 250L),
            FakeFile(3, 400L),
        )
        val attempted = mutableListOf<Int>()

        val finalState = runItemOperation(
            items = items,
            sizeOf = { it.size },
            kind = OperationKind.DELETE,
            executeOne = { item ->
                attempted.add(item.id)
                if (item.id == 2) {
                    Result.failure(SecurityException("Permission denied"))
                } else {
                    Result.success(Unit)
                }
            },
            onProgress = {},
        )

        assertEquals(listOf(1, 2, 3), attempted)
        assertEquals(3, finalState.done)
        assertEquals(2, finalState.succeededCount)
        assertEquals(1, finalState.failures)
        assertEquals(500L, finalState.bytesProcessed)
        assertEquals(2, finalState.failedItems.first().item.id)
        assertEquals("Permission denied", finalState.failedItems.first().error)
    }

    @Test
    fun honoursCancellationBetweenItems() = runTest {
        val items = (1..10).map { FakeFile(it, 100L) }
        val executed = mutableListOf<Int>()
        val updates = mutableListOf<OperationProgress<FakeFile>>()

        val job = launch {
            runItemOperation(
                items = items,
                sizeOf = { it.size },
                kind = OperationKind.DELETE,
                executeOne = { item ->
                    executed.add(item.id)
                    if (item.id == 3) {
                        cancel()
                    }
                    Result.success(Unit)
                },
                onProgress = { updates.add(it) },
            )
        }
        job.join()

        assertEquals(listOf(1, 2, 3), executed)
        val last = updates.last()
        assertFalse(last.isRunning)
        assertTrue(last.isCancelled)
        assertEquals(3, last.done)
        assertEquals(300L, last.bytesProcessed)
    }

    @Test
    fun emptyListCompletesImmediately() = runTest {
        val finalState = runItemOperation<FakeFile>(
            items = emptyList(),
            sizeOf = { it.size },
            kind = OperationKind.RESTORE,
            executeOne = { Result.success(Unit) },
            onProgress = {},
        )

        assertEquals(0, finalState.done)
        assertEquals(0, finalState.total)
        assertFalse(finalState.isRunning)
        assertFalse(finalState.isCancelled)
    }
}
