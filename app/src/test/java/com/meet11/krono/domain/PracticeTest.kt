package com.meet11.krono.domain

import com.meet11.krono.domain.model.combinePractice
import com.meet11.krono.domain.model.currentStreak
import com.meet11.krono.domain.model.logByHand
import com.meet11.krono.domain.model.longestStreak
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PracticeTest {
    private val today = LocalDate.of(2026, 1, 5)
    private val yesterday = today.minusDays(1)

    @Test fun `a solve logged by hand and then reported by the judge counts once`() {
        val logged = logByHand(manual = 0, counted = 0)
        assertEquals(mapOf(today to 1), combinePractice(mapOf("2026-01-05" to logged), emptyList()))
        assertEquals(mapOf(today to 1), combinePractice(mapOf("2026-01-05" to logged), listOf(mapOf("2026-01-05" to 1))))
    }

    @Test fun `logging a solve always adds one to what is shown`() {
        val auto = mapOf("2026-01-05" to 3)
        val first = logByHand(manual = 0, counted = 3)
        assertEquals(mapOf(today to 4), combinePractice(mapOf("2026-01-05" to first), listOf(auto)))
        val second = logByHand(manual = first, counted = 3)
        assertEquals(mapOf(today to 5), combinePractice(mapOf("2026-01-05" to second), listOf(auto)))
    }

    @Test fun `the larger count wins each day`() {
        val manual = mapOf("2026-01-04" to 5, "2026-01-05" to 2)
        val auto = mapOf("2026-01-04" to 3, "2026-01-05" to 4)

        assertEquals(mapOf(yesterday to 5, today to 4), combinePractice(manual, listOf(auto)))
    }

    @Test fun `automatic sources add together before comparison with manual counts`() {
        val manual = mapOf("2026-01-05" to 4)
        val sources = listOf(mapOf("2026-01-05" to 2), mapOf("2026-01-05" to 3))

        assertEquals(mapOf(today to 5), combinePractice(manual, sources))
    }

    @Test fun `invalid dates are ignored in both inputs`() {
        val manual = mapOf("garbage" to 3, "2026-01-04" to 1)
        val auto = mapOf("2026-02-30" to 2, "2026-01-05" to 4)

        assertEquals(mapOf(yesterday to 1, today to 4), combinePractice(manual, listOf(auto)))
    }

    @Test fun `current streak allows only today as a grace day`() {
        val history = mapOf(yesterday to 2, yesterday.minusDays(1) to 1)
        assertEquals(2, currentStreak(history, today))
        assertEquals(3, currentStreak(history + (today to 1), today))
        assertEquals(0, currentStreak(history, today.plusDays(1)))
    }

    @Test fun `longest streak counts consecutive active days across gaps`() {
        val history = mapOf(
            today to 1, yesterday to 2, today.minusDays(2) to 0,
            today.minusDays(3) to 4, today.minusDays(4) to 1, today.minusDays(5) to 1,
            today.minusDays(7) to 1
        )
        assertEquals(3, longestStreak(history))
    }

    @Test fun `empty history has no streak`() {
        assertEquals(0, longestStreak(emptyMap()))
        assertEquals(0, currentStreak(emptyMap(), today))
    }
}
