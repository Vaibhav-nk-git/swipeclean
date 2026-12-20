package com.swipeclean.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun formatsBytesCleanly() {
        assertEquals("0 B", Formatters.formatBytes(0L))
        assertEquals("512 B", Formatters.formatBytes(512L))
        assertEquals("4 KB", Formatters.formatBytes(4 * 1024L))
        assertEquals("1.5 MB", Formatters.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("2.00 GB", Formatters.formatBytes(2L * 1024 * 1024 * 1024))
    }

    @Test
    fun formatsDurationCleanly() {
        assertEquals("0:07", Formatters.formatDuration(7_000L))
        assertEquals("1:23", Formatters.formatDuration(83_000L))
        assertEquals("1:04:09", Formatters.formatDuration(3_849_000L))
    }

    @Test
    fun formatsItemCountLabel() {
        assertEquals("1 item", Formatters.itemCountLabel(1))
        assertEquals("0 items", Formatters.itemCountLabel(0))
        assertEquals("12 items", Formatters.itemCountLabel(12))
    }
}
