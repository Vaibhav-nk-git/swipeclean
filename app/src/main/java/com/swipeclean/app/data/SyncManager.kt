package com.swipeclean.app.data

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Watches MediaStore image and video URIs and triggers a debounced sync whenever
 * files are added, modified, trashed, restored, or deleted externally.
 */
class SyncManager(
    context: Context,
    private val repository: MediaRepository,
    private val scope: CoroutineScope,
) {
    private val resolver = context.contentResolver
    private var registered = false
    private var debounceJob: Job? = null

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            scheduleSync()
        }
    }

    fun start() {
        if (registered) return
        registered = true
        resolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            observer,
        )
        resolver.registerContentObserver(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            true,
            observer,
        )
        triggerSyncNow()
    }

    fun stop() {
        if (!registered) return
        registered = false
        debounceJob?.cancel()
        resolver.unregisterContentObserver(observer)
    }

    fun triggerSyncNow() {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            repository.syncWithMediaStore()
        }
    }

    private fun scheduleSync() {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(500L)
            repository.syncWithMediaStore()
        }
    }
}
