package com.swipeclean.app.ui.preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swipeclean.app.data.MediaItemEntity
import com.swipeclean.app.data.MediaOps
import com.swipeclean.app.data.MediaRepository
import com.swipeclean.app.data.SwipeDirection
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PreviewViewModel(
    itemId: String,
    private val repository: MediaRepository,
    private val mediaOps: MediaOps,
) : ViewModel() {
    val item: StateFlow<MediaItemEntity?> = repository.observeItem(itemId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun keep(current: MediaItemEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.applyDecision(current, SwipeDirection.RIGHT)
            onDone()
        }
    }

    fun trash(current: MediaItemEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.applyDecision(current, SwipeDirection.LEFT)
            onDone()
        }
    }

    fun restore(current: MediaItemEntity, onDone: () -> Unit) {
        mediaOps.startRestore(listOf(current))
        onDone()
    }

    fun deletePermanently(current: MediaItemEntity, onDone: () -> Unit) {
        mediaOps.startDelete(listOf(current))
        onDone()
    }

    class Factory(
        private val itemId: String,
        private val repository: MediaRepository,
        private val mediaOps: MediaOps,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PreviewViewModel(itemId, repository, mediaOps) as T
        }
    }
}
