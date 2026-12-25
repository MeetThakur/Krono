package com.meet11.krono.domain

import com.meet11.krono.data.remote.ProfileFetcher
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class SolvesPerDayTest {
    @Test fun `repeated accepts count once on the earliest day regardless of order`() {
        val first = Instant.parse("2026-01-01T12:00:00Z").epochSecond
        val later = Instant.parse("2026-01-02T12:00:00Z").epochSecond
        val accepted = listOf("two-sum" to later, "two-sum" to first, "palindrome" to first)

        assertEquals(mapOf("2026-01-01" to 2), ProfileFetcher.solvesPerDay(accepted, ZoneId.of("UTC")))
    }

    @Test fun `local midnight changes the day of a solve`() {
        val time = Instant.parse("2026-01-01T20:00:00Z").epochSecond
        val accepted = listOf("two-sum" to time)

        assertEquals(mapOf("2026-01-01" to 1), ProfileFetcher.solvesPerDay(accepted, ZoneId.of("UTC")))
        assertEquals(mapOf("2026-01-02" to 1), ProfileFetcher.solvesPerDay(accepted, ZoneId.of("Asia/Kolkata")))
    }
}
