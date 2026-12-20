package com.swipeclean.app

import android.content.Context
import com.swipeclean.app.data.MediaOps
import com.swipeclean.app.data.MediaRepository
import com.swipeclean.app.data.MediaStoreSource
import com.swipeclean.app.data.Prefs
import com.swipeclean.app.data.SwipeCleanDatabase
import com.swipeclean.app.data.SyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Manual dependency container owned by SwipeCleanApp. No Hilt.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: SwipeCleanDatabase = SwipeCleanDatabase.build(appContext)
    val prefs: Prefs = Prefs(appContext)
    val mediaStoreSource: MediaStoreSource = MediaStoreSource(appContext)
    val mediaOps: MediaOps = MediaOps(appContext, database.mediaDao(), appScope)
    val repository: MediaRepository = MediaRepository(
        dao = database.mediaDao(),
        mediaStoreSource = mediaStoreSource,
        mediaOps = mediaOps,
    )
    val syncManager: SyncManager = SyncManager(
        context = appContext,
        repository = repository,
        scope = appScope,
    )
}
