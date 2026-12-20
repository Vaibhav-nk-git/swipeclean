package com.swipeclean.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swipeclean.app.data.BinSummary
import com.swipeclean.app.data.HomeOverview
import com.swipeclean.app.data.KindStats
import com.swipeclean.app.data.MediaKind
import com.swipeclean.app.data.MediaRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    repository: MediaRepository,
) : ViewModel() {
    val overview: StateFlow<HomeOverview> = repository.observeHomeOverview()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeOverview(
                photos = KindStats(MediaKind.PHOTO, total = 0, sorted = 0, undecided = 0),
                videos = KindStats(MediaKind.VIDEO, total = 0, sorted = 0, undecided = 0),
                bin = BinSummary(count = 0, totalBytes = 0L),
            ),
        )

    class Factory(private val repository: MediaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
