package com.swipeclean.app.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads all non-pending images and videos from MediaStore (including trashed items on API 30+).
 */
class MediaStoreSource(context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    suspend fun scanAll(): List<ScannedMedia> = withContext(Dispatchers.IO) {
        val images = queryCollection(
            collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            kind = MediaKind.PHOTO,
        )
        val videos = queryCollection(
            collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            kind = MediaKind.VIDEO,
        )
        images + videos
    }

    private fun queryCollection(collection: Uri, kind: MediaKind): List<ScannedMedia> {
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.DATE_ADDED)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            add(MediaStore.MediaColumns.WIDTH)
            add(MediaStore.MediaColumns.HEIGHT)
            add(MediaStore.MediaColumns.IS_TRASHED)
            add(MediaStore.MediaColumns.IS_PENDING)
            if (kind == MediaKind.VIDEO) {
                add(MediaStore.Video.VideoColumns.DURATION)
            }
        }.toTypedArray()

        val queryArgs = Bundle().apply {
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)
            putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_EXCLUDE)
            putString(
                ContentResolver.QUERY_ARG_SQL_SORT_ORDER,
                "${MediaStore.MediaColumns.DATE_ADDED} DESC",
            )
        }

        val items = mutableListOf<ScannedMedia>()
        resolver.query(collection, projection, queryArgs, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val dateAddedIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            val dateModIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            val widthIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.WIDTH)
            val heightIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.HEIGHT)
            val trashedIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.IS_TRASHED)
            val pendingIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.IS_PENDING)
            val durationIdx = if (kind == MediaKind.VIDEO) {
                cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
            } else {
                -1
            }

            while (cursor.moveToNext()) {
                if (cursor.getInt(pendingIdx) != 0) continue
                val id = cursor.getLong(idIdx)
                val size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                val defaultMime = if (kind == MediaKind.VIDEO) "video/*" else "image/*"
                val defaultName = if (kind == MediaKind.VIDEO) "video_$id" else "photo_$id"
                val contentUri = ContentUris.withAppendedId(collection, id)
                val duration = if (durationIdx >= 0 && !cursor.isNull(durationIdx)) {
                    cursor.getLong(durationIdx).coerceAtLeast(0L)
                } else {
                    0L
                }

                items.add(
                    ScannedMedia(
                        mediaStoreId = id,
                        uri = contentUri.toString(),
                        displayName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: defaultName,
                        mimeType = cursor.getString(mimeIdx)?.takeIf { it.isNotBlank() } ?: defaultMime,
                        kind = kind,
                        sizeBytes = size,
                        dateAddedSec = cursor.getLong(dateAddedIdx),
                        dateModifiedSec = cursor.getLong(dateModIdx),
                        durationMs = duration,
                        width = if (!cursor.isNull(widthIdx)) cursor.getInt(widthIdx) else 0,
                        height = if (!cursor.isNull(heightIdx)) cursor.getInt(heightIdx) else 0,
                        isTrashed = cursor.getInt(trashedIdx) != 0,
                    ),
                )
            }
        }
        return items
    }
}
