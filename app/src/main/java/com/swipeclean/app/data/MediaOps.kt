package com.swipeclean.app.data

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class OperationKind {
    DELETE,
    RESTORE,
}

data class FailedItem<T>(
    val item: T,
    val error: String,
)

data class OperationProgress<T>(
    val kind: OperationKind,
    val done: Int,
    val total: Int,
    val bytesProcessed: Long,
    val failures: Int,
    val failedItems: List<FailedItem<T>> = emptyList(),
    val isRunning: Boolean = true,
    val isCancelled: Boolean = false,
) {
    val succeededCount: Int
        get() = (done - failures).coerceAtLeast(0)

    val fraction: Float
        get() = if (total <= 0) 1f else (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

/**
 * Pure, one-item-at-a-time operation loop.
 * - No batching, no chunking.
 * - Reports progress after every item (with optional throttling when desired).
 * - Continues past individual failures and records them.
 * - Honours coroutine cancellation cleanly between items.
 */
suspend fun <T> runItemOperation(
    items: List<T>,
    sizeOf: (T) -> Long,
    kind: OperationKind,
    executeOne: suspend (T) -> Result<Unit>,
    onProgress: (OperationProgress<T>) -> Unit,
    throttleMs: Long = 0L,
    clockMs: () -> Long = System::currentTimeMillis,
): OperationProgress<T> {
    val total = items.size
    var done = 0
    var bytesProcessed = 0L
    val failed = mutableListOf<FailedItem<T>>()
    var lastEmitMs = Long.MIN_VALUE

    fun snapshot(running: Boolean, cancelled: Boolean) = OperationProgress(
        kind = kind,
        done = done,
        total = total,
        bytesProcessed = bytesProcessed,
        failures = failed.size,
        failedItems = failed.toList(),
        isRunning = running,
        isCancelled = cancelled,
    )

    // Initial state
    onProgress(snapshot(running = total > 0, cancelled = false))
    if (total == 0) {
        return snapshot(running = false, cancelled = false)
    }

    for (item in items) {
        try {
            currentCoroutineContext().ensureActive()
        } catch (_: CancellationException) {
            val cancelledState = snapshot(running = false, cancelled = true)
            onProgress(cancelledState)
            return cancelledState
        }

        val outcome = try {
            executeOne(item)
        } catch (ce: CancellationException) {
            val cancelledState = snapshot(running = false, cancelled = true)
            onProgress(cancelledState)
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }

        done += 1
        if (outcome.isSuccess) {
            bytesProcessed += sizeOf(item).coerceAtLeast(0L)
        } else {
            failed.add(
                FailedItem(
                    item = item,
                    error = outcome.exceptionOrNull()?.message ?: "Operation failed",
                ),
            )
        }

        val isLast = done == total
        val now = clockMs()
        if (isLast || throttleMs <= 0L || (now - lastEmitMs) >= throttleMs) {
            lastEmitMs = now
            onProgress(snapshot(running = !isLast, cancelled = false))
        }
    }

    return snapshot(running = false, cancelled = false)
}

fun <T> itemOperationFlow(
    items: List<T>,
    sizeOf: (T) -> Long,
    kind: OperationKind,
    executeOne: suspend (T) -> Result<Unit>,
    throttleMs: Long = 0L,
    clockMs: () -> Long = System::currentTimeMillis,
): Flow<OperationProgress<T>> = flow {
    val total = items.size
    var done = 0
    var bytesProcessed = 0L
    val failed = mutableListOf<FailedItem<T>>()
    var lastEmitMs = Long.MIN_VALUE

    fun snapshot(running: Boolean, cancelled: Boolean) = OperationProgress(
        kind = kind,
        done = done,
        total = total,
        bytesProcessed = bytesProcessed,
        failures = failed.size,
        failedItems = failed.toList(),
        isRunning = running,
        isCancelled = cancelled,
    )

    emit(snapshot(running = total > 0, cancelled = false))
    if (total == 0) return@flow

    for (item in items) {
        try {
            currentCoroutineContext().ensureActive()
        } catch (_: CancellationException) {
            emit(snapshot(running = false, cancelled = true))
            return@flow
        }

        val outcome = try {
            executeOne(item)
        } catch (_: CancellationException) {
            emit(snapshot(running = false, cancelled = true))
            return@flow
        } catch (t: Throwable) {
            Result.failure(t)
        }

        done += 1
        if (outcome.isSuccess) {
            bytesProcessed += sizeOf(item).coerceAtLeast(0L)
        } else {
            failed.add(
                FailedItem(
                    item = item,
                    error = outcome.exceptionOrNull()?.message ?: "Operation failed",
                ),
            )
        }

        val isLast = done == total
        val now = clockMs()
        if (isLast || throttleMs <= 0L || (now - lastEmitMs) >= throttleMs) {
            lastEmitMs = now
            emit(snapshot(running = !isLast, cancelled = false))
        }
    }
}

/**
 * Direct MediaStore trash, restore, and permanent delete operations.
 * Uses MANAGE_EXTERNAL_STORAGE via ContentResolver directly — NEVER uses
 * MediaStore.createTrashRequest, createDeleteRequest, or createWriteRequest.
 */
class MediaOps(
    context: Context,
    private val dao: MediaDao,
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val resolver: ContentResolver = context.contentResolver

    private val _progress = MutableStateFlow<OperationProgress<MediaItemEntity>?>(null)
    val progress: StateFlow<OperationProgress<MediaItemEntity>?> = _progress.asStateFlow()

    private var activeJob: Job? = null

    suspend fun trashDirect(uriString: String): Result<Unit> = withContext(Dispatchers.IO) {
        setTrashed(uriString.toUri(), trashed = true)
    }

    suspend fun restoreDirect(uriString: String): Result<Unit> = withContext(Dispatchers.IO) {
        setTrashed(uriString.toUri(), trashed = false)
    }

    suspend fun deleteDirect(uriString: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val rows = resolver.delete(uriString.toUri(), null, null)
            if (rows <= 0) {
                error("File could not be deleted or no longer exists")
            }
        }
    }

    private fun setTrashed(uri: Uri, trashed: Boolean): Result<Unit> = runCatching {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_TRASHED, if (trashed) 1 else 0)
        }
        val rows = resolver.update(uri, values, null, null)
        if (rows <= 0) {
            error(if (trashed) "Could not move file to bin" else "Could not restore file")
        }
    }

    fun startDelete(items: List<MediaItemEntity>) {
        startOperation(OperationKind.DELETE, items)
    }

    fun startRestore(items: List<MediaItemEntity>) {
        startOperation(OperationKind.RESTORE, items)
    }

    fun retryFailed() {
        val current = _progress.value ?: return
        if (current.isRunning || current.failedItems.isEmpty()) return
        val retryItems = current.failedItems.map { it.item }
        startOperation(current.kind, retryItems)
    }

    fun cancel() {
        activeJob?.cancel()
    }

    fun dismiss() {
        if (_progress.value?.isRunning == true) return
        _progress.value = null
    }

    private fun startOperation(kind: OperationKind, items: List<MediaItemEntity>) {
        if (_progress.value?.isRunning == true || items.isEmpty()) return
        // Throttle UI updates smoothly to ~10/sec only on large queues; small lists update on every item.
        val throttleMs = if (items.size > 40) 90L else 0L

        activeJob = appScope.launch {
            runItemOperation(
                items = items,
                sizeOf = { it.sizeBytes },
                kind = kind,
                throttleMs = throttleMs,
                executeOne = { item ->
                    when (kind) {
                        OperationKind.DELETE -> {
                            deleteDirect(item.uri).onSuccess {
                                dao.markItemsDeleted(listOf(item.id))
                            }
                        }
                        OperationKind.RESTORE -> {
                            restoreDirect(item.uri).onSuccess {
                                dao.markItemRestored(item.id, System.currentTimeMillis())
                            }
                        }
                    }
                },
                onProgress = { snapshot ->
                    _progress.value = snapshot
                },
            )
        }
    }
}
