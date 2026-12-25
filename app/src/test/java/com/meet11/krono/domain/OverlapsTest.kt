package com.meet11.krono.domain

import com.meet11.krono.domain.model.Contest
import com.meet11.krono.domain.model.Overlap
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.findOverlaps
import org.junit.Assert.*
import org.junit.Test

class OverlapsTest {
    @Test fun `back to back contests do not clash`() {
        val first = contest("A", 0, 1000)
        val second = contest("B", 1000, 2000)
        assertTrue(findOverlaps(listOf(first, second)).isEmpty())
    }

    @Test fun `partial overlap has the same duration in both directions`() {
        val first = contest("A", 0, 1500)
        val second = contest("B", 1000, 2000)
        val overlaps = findOverlaps(listOf(second, first))

        assertEquals(Overlap(second, 500), overlaps["A"])
        assertEquals(Overlap(first, 500), overlaps["B"])
    }

    @Test fun `divisions sharing a start only clash with the other platform`() {
        val div1 = contest("A", 0, 2000)
        val div2 = contest("B", 0, 3000)
        val other = contest("C", 0, 1000, Platform.ATCODER)
        val overlaps = findOverlaps(listOf(div1, div2, other))

        assertEquals(Overlap(other, 1000), overlaps["A"])
        assertEquals(Overlap(other, 1000), overlaps["B"])
    }

    @Test fun `six hours counts but one millisecond longer is ignored`() {
        val sixHours = 6 * 60 * 60 * 1000L
        val marathon = contest("A", 0, sixHours + 1)
        val fixed = contest("B", 1, sixHours + 1)
        val short = contest("C", 2, 1002)
        val overlaps = findOverlaps(listOf(marathon, fixed, short))

        assertNull(overlaps["A"])
        assertEquals(Overlap(short, 1000), overlaps["B"])
        assertEquals(Overlap(fixed, 1000), overlaps["C"])
    }

    @Test fun `each contest keeps its longest overlap`() {
        val main = contest("A", 0, 5000)
        val short = contest("B", 1000, 1500)
        val long = contest("C", 2000, 6000)
        val overlaps = findOverlaps(listOf(main, short, long))

        assertEquals(Overlap(long, 3000), overlaps["A"])
        assertEquals(Overlap(main, 500), overlaps["B"])
        assertEquals(Overlap(main, 3000), overlaps["C"])
    }

    private fun contest(id: String, start: Long, end: Long, platform: Platform = Platform.CODEFORCES) =
        Contest(id, platform = platform, name = id, startTime = start, endTime = end)
}
