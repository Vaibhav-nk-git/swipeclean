package com.swipeclean.app.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        if (safe < 1024L) return "$safe B"
        val kb = safe / 1024.0
        if (kb < 1024.0) return String.format(Locale.getDefault(), "%.0f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) {
            return if (mb >= 100.0) {
                String.format(Locale.getDefault(), "%.0f MB", mb)
            } else {
                String.format(Locale.getDefault(), "%.1f MB", mb)
            }
        }
        val gb = mb / 1024.0
        return String.format(Locale.getDefault(), "%.2f GB", gb)
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
        }
    }

    fun formatDate(
        epochSeconds: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowEpochSeconds: Long = Instant.now().epochSecond,
    ): String {
        if (epochSeconds <= 0L) return ""
        val date = Instant.ofEpochSecond(epochSeconds).atZone(zoneId).toLocalDate()
        val now = Instant.ofEpochSecond(nowEpochSeconds).atZone(zoneId).toLocalDate()
        val pattern = if (date.year == now.year) "MMM d" else "MMM d, yyyy"
        return date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }

    fun itemCountLabel(count: Int, singular: String = "item", plural: String = "${singular}s"): String {
        return if (count == 1) "1 $singular" else "$count $plural"
    }
}
