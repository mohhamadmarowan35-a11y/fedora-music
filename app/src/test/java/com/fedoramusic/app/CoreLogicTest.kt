package com.fedoramusic.app

import com.fedoramusic.app.core.Format
import com.fedoramusic.app.core.LrcParser
import com.fedoramusic.app.core.QueueLogic
import org.junit.Assert.assertEquals
import org.junit.Test

class CoreLogicTest {

    @Test
    fun lrcParserParsesTimestamps() {
        val lines = LrcParser.parse(
            "[00:01.50]First line\n[01:02.345]Second line\nplain line\n[00:10.00]Middle",
        )
        assertEquals(4, lines.size)
        assertEquals(0L, lines[0].timeMs)
        assertEquals(1_500L, lines[1].timeMs)
        assertEquals("First line", lines[1].text)
        assertEquals(10_000L, lines[2].timeMs)
        assertEquals(62_345L, lines[3].timeMs)
    }

    @Test
    fun lrcActiveIndexTracksPosition() {
        val lines = LrcParser.parse("[00:00.00]A\n[00:05.00]B\n[00:10.00]C")
        assertEquals(0, LrcParser.activeIndex(lines, 0))
        assertEquals(0, LrcParser.activeIndex(lines, 4_999))
        assertEquals(1, LrcParser.activeIndex(lines, 5_000))
        assertEquals(2, LrcParser.activeIndex(lines, 99_000))
        assertEquals(-1, LrcParser.activeIndex(emptyList(), 100))
    }

    @Test
    fun queueMoveAndRemove() {
        assertEquals(listOf("b", "c", "a"), QueueLogic.move(listOf("a", "b", "c"), 0, 2))
        assertEquals(listOf("a", "b", "c"), QueueLogic.move(listOf("a", "b", "c"), 5, 0))
        assertEquals(listOf("a", "c"), QueueLogic.removeAt(listOf("a", "b", "c"), 1))
        assertEquals(listOf("a"), QueueLogic.removeAt(listOf("a"), 3))
    }

    @Test
    fun formatDurationAndBytes() {
        assertEquals("0:00", Format.duration(0))
        assertEquals("3:05", Format.duration(185_000))
        assertEquals("1:02:03", Format.duration(3_723_000))
        assertEquals("512 B", Format.bytes(512))
        assertEquals("1.5 KB", Format.bytes(1536))
        assertEquals("2.0 MB", Format.bytes(2 * 1024 * 1024))
    }
}
