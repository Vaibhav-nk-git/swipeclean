package com.swipeclean.app.data

import android.content.Context
import androidx.core.content.edit

enum class ThemeMode {
    DARK,
    LIGHT,
}

class Prefs(context: Context) {
    private val prefs = context.getSharedPreferences("swipeclean_prefs", Context.MODE_PRIVATE)

    fun getThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.DARK.name) }
            .getOrDefault(ThemeMode.DARK)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
    }

    fun isTourCompleted(): Boolean {
        return prefs.getBoolean(KEY_TOUR_COMPLETED, false)
    }

    fun setTourCompleted(completed: Boolean = true) {
        prefs.edit { putBoolean(KEY_TOUR_COMPLETED, completed) }
    }

    fun getLastMediaKind(): MediaKind {
        val raw = prefs.getString(KEY_LAST_MEDIA_KIND, MediaKind.PHOTO.name)
        return runCatching { MediaKind.valueOf(raw ?: MediaKind.PHOTO.name) }
            .getOrDefault(MediaKind.PHOTO)
    }

    fun setLastMediaKind(kind: MediaKind) {
        prefs.edit { putString(KEY_LAST_MEDIA_KIND, kind.name) }
    }

    fun getSortOrder(kind: MediaKind): SortOrder {
        val default = defaultSortOrderFor(kind)
        val key = sortOrderKey(kind)
        val raw = prefs.getString(key, default.name)
        return runCatching { SortOrder.valueOf(raw ?: default.name) }
            .getOrDefault(default)
    }

    fun setSortOrder(kind: MediaKind, order: SortOrder) {
        prefs.edit { putString(sortOrderKey(kind), order.name) }
    }

    fun isSortHintDismissed(): Boolean {
        return prefs.getBoolean(KEY_SORT_HINT_DISMISSED, false)
    }

    fun dismissSortHint() {
        prefs.edit { putBoolean(KEY_SORT_HINT_DISMISSED, true) }
    }

    private fun sortOrderKey(kind: MediaKind): String {
        return when (kind) {
            MediaKind.PHOTO -> KEY_PHOTO_SORT_ORDER
            MediaKind.VIDEO -> KEY_VIDEO_SORT_ORDER
        }
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_TOUR_COMPLETED = "tour_completed"
        private const val KEY_LAST_MEDIA_KIND = "last_media_kind"
        private const val KEY_PHOTO_SORT_ORDER = "photo_sort_order"
        private const val KEY_VIDEO_SORT_ORDER = "video_sort_order"
        private const val KEY_SORT_HINT_DISMISSED = "sort_hint_dismissed"

        fun defaultSortOrderFor(kind: MediaKind): SortOrder {
            return when (kind) {
                MediaKind.PHOTO -> SortOrder.NEWEST_FIRST
                MediaKind.VIDEO -> SortOrder.LARGEST_FIRST
            }
        }
    }
}
