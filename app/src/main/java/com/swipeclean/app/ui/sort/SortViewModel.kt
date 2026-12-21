package com.swipeclean.app.ui.sort

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swipeclean.app.data.ItemState
import com.swipeclean.app.data.MediaItemEntity
import com.swipeclean.app.data.MediaKind
import com.swipeclean.app.data.MediaRepository
import com.swipeclean.app.data.Prefs
import com.swipeclean.app.data.SortOrder
import com.swipeclean.app.data.SwipeDirection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UndoAnimation(
    val itemId: String,
    val fromDirection: SwipeDirection,
)

data class SortUiState(
    val mediaKind: MediaKind = MediaKind.PHOTO,
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val items: List<MediaItemEntity> = emptyList(),
    val canUndo: Boolean = false,
    val showHint: Boolean = false,
    val otherKindRemaining: Int = 0,
    val pendingUndoAnimation: UndoAnimation? = null,
) {
    val currentItem: MediaItemEntity? get() = items.firstOrNull()
    val nextItem: MediaItemEntity? get() = items.getOrNull(1)
    val remainingCount: Int get() = items.size
}

sealed interface SortMessage {
    data class Swiped(val direction: SwipeDirection, val itemName: String) : SortMessage
    data class Undone(val itemName: String, val restoredTo: ItemState) : SortMessage
    data class Error(val text: String) : SortMessage
}

@OptIn(ExperimentalCoroutinesApi::class)
class SortViewModel(
    private val repository: MediaRepository,
    private val prefs: Prefs,
) : ViewModel() {
    private val _mediaKind = MutableStateFlow(prefs.getLastMediaKind())
    private val _sortOrders = MutableStateFlow(
        mapOf(
            MediaKind.PHOTO to prefs.getSortOrder(MediaKind.PHOTO),
            MediaKind.VIDEO to prefs.getSortOrder(MediaKind.VIDEO),
        ),
    )
    private val _skippedOrder = MutableStateFlow<Map<MediaKind, List<String>>>(emptyMap())
    private val _showHint = MutableStateFlow(!prefs.isSortHintDismissed())
    private val _pendingUndo = MutableStateFlow<UndoAnimation?>(null)
    private val _promotedItemId = MutableStateFlow<String?>(null)

    private val _messages = MutableSharedFlow<SortMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<SortMessage> = _messages.asSharedFlow()

    private val activeQuery = combine(_mediaKind, _sortOrders) { kind, orders ->
        kind to (orders[kind] ?: Prefs.defaultSortOrderFor(kind))
    }

    private val orderedItemsFlow = activeQuery.flatMapLatest { (kind, order) ->
        repository.observeUndecided(kind, order)
    }

    val uiState: StateFlow<SortUiState> = combine(
        activeQuery,
        orderedItemsFlow,
        _skippedOrder,
        repository.observeCanUndo(),
        combine(
            _showHint,
            repository.observeHomeOverview(),
            _pendingUndo,
            _promotedItemId,
        ) { hint, overview, undoAnim, promotedId ->
            Triple(hint, overview, undoAnim to promotedId)
        },
    ) { (kind, order), dbItems, skippedMap, canUndo, (hint, overview, undoPair) ->
        val (undoAnim, promotedId) = undoPair
        val skippedIds = skippedMap[kind].orEmpty()
        val baseOrder = if (skippedIds.isEmpty()) {
            dbItems
        } else {
            val rank = skippedIds.withIndex().associate { (idx, id) -> id to idx }
            val normal = dbItems.filter { it.id !in rank }
            val deferred = dbItems.filter { it.id in rank }.sortedBy { rank[it.id] }
            normal + deferred
        }
        val reordered = if (promotedId != null) {
            val promoted = baseOrder.firstOrNull { it.id == promotedId }
            if (promoted != null) {
                listOf(promoted) + baseOrder.filterNot { it.id == promotedId }
            } else {
                baseOrder
            }
        } else {
            baseOrder
        }
        val otherRemaining = when (kind) {
            MediaKind.PHOTO -> overview.videos.undecided
            MediaKind.VIDEO -> overview.photos.undecided
        }
        SortUiState(
            mediaKind = kind,
            sortOrder = order,
            items = reordered,
            canUndo = canUndo,
            showHint = hint,
            otherKindRemaining = otherRemaining,
            pendingUndoAnimation = undoAnim,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SortUiState(
            mediaKind = _mediaKind.value,
            sortOrder = _sortOrders.value[_mediaKind.value] ?: SortOrder.NEWEST_FIRST,
            showHint = _showHint.value,
        ),
    )

    fun selectMediaKind(kind: MediaKind) {
        if (_mediaKind.value == kind) return
        prefs.setLastMediaKind(kind)
        _mediaKind.value = kind
    }

    fun selectSortOrder(order: SortOrder) {
        val kind = _mediaKind.value
        prefs.setSortOrder(kind, order)
        _sortOrders.update { it + (kind to order) }
        // Clear skip/promotion ordering when user changes sort order so new order takes effect immediately.
        _skippedOrder.update { it - kind }
        _promotedItemId.value = null
    }

    fun dismissHint() {
        if (!_showHint.value) return
        prefs.dismissSortHint()
        _showHint.value = false
    }

    fun skipCurrent() {
        val item = uiState.value.currentItem ?: return
        val kind = uiState.value.mediaKind
        if (_promotedItemId.value == item.id) {
            _promotedItemId.value = null
        }
        _skippedOrder.update { map ->
            val updated = map[kind].orEmpty().filterNot { it == item.id } + item.id
            map + (kind to updated)
        }
    }

    fun swipe(item: MediaItemEntity, direction: SwipeDirection) {
        dismissHint()
        if (_promotedItemId.value == item.id) {
            _promotedItemId.value = null
        }
        viewModelScope.launch {
            val result = repository.applyDecision(item, direction)
            result.fold(
                onSuccess = {
                    // Remove from skipped tail if it was previously skipped.
                    _skippedOrder.update { map ->
                        val kind = item.kind
                        val filtered = map[kind].orEmpty().filterNot { it == item.id }
                        if (filtered.isEmpty()) map - kind else map + (kind to filtered)
                    }
                    _messages.tryEmit(SortMessage.Swiped(direction, item.displayName))
                },
                onFailure = { err ->
                    _messages.tryEmit(
                        SortMessage.Error(
                            err.message ?: "Could not update file",
                        ),
                    )
                },
            )
        }
    }

    fun consumeUndoAnimation(itemId: String) {
        if (_pendingUndo.value?.itemId == itemId) {
            _pendingUndo.value = null
        }
    }

    fun undoLast() {
        viewModelScope.launch {
            val outcome = repository.undoLast() ?: return@launch
            if (outcome.error != null) {
                _messages.tryEmit(SortMessage.Error(outcome.error))
            } else {
                val id = outcome.itemId
                val direction = outcome.undoneDirection
                val kind = outcome.itemKind
                if (id != null && direction != null) {
                    _promotedItemId.value = id
                    _pendingUndo.value = UndoAnimation(itemId = id, fromDirection = direction)
                    if (kind != null && _mediaKind.value != kind) {
                        selectMediaKind(kind)
                    }
                }
                _messages.tryEmit(SortMessage.Undone(outcome.itemName, outcome.restoredTo))
            }
        }
    }

    class Factory(
        private val repository: MediaRepository,
        private val prefs: Prefs,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SortViewModel(repository, prefs) as T
        }
    }
}
