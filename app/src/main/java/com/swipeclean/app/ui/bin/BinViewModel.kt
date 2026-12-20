package com.swipeclean.app.ui.bin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swipeclean.app.data.MediaItemEntity
import com.swipeclean.app.data.MediaOps
import com.swipeclean.app.data.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class BinUiState(
    val items: List<MediaItemEntity> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
) {
    val isSelecting: Boolean get() = selectedIds.isNotEmpty()
    val totalBytes: Long get() = items.sumOf { it.sizeBytes }
    val targetItems: List<MediaItemEntity>
        get() = if (selectedIds.isEmpty()) items else items.filter { it.id in selectedIds }
    val targetBytes: Long get() = targetItems.sumOf { it.sizeBytes }
    val allSelected: Boolean get() = items.isNotEmpty() && selectedIds.size == items.size
}

class BinViewModel(
    repository: MediaRepository,
    private val mediaOps: MediaOps,
) : ViewModel() {
    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<BinUiState> = combine(
        repository.observeTrashed(),
        _selectedIds,
    ) { items, selected ->
        val validIds = items.map { it.id }.toSet()
        BinUiState(
            items = items,
            selectedIds = selected.intersect(validIds),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BinUiState(),
    )

    fun toggleSelection(id: String) {
        _selectedIds.update { current ->
            if (id in current) current - id else current + id
        }
    }

    fun selectAllOrClear() {
        val currentState = uiState.value
        _selectedIds.value = if (currentState.allSelected) {
            emptySet()
        } else {
            currentState.items.map { it.id }.toSet()
        }
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun confirmDeleteTargets() {
        val targets = uiState.value.targetItems
        if (targets.isEmpty()) return
        _selectedIds.value = emptySet()
        mediaOps.startDelete(targets)
    }

    fun restoreTargets() {
        val targets = uiState.value.targetItems
        if (targets.isEmpty()) return
        _selectedIds.value = emptySet()
        mediaOps.startRestore(targets)
    }

    class Factory(
        private val repository: MediaRepository,
        private val mediaOps: MediaOps,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BinViewModel(repository, mediaOps) as T
        }
    }
}
