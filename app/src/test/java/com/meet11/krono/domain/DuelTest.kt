package com.meet11.krono.domain

import com.meet11.krono.domain.model.Duel
import com.meet11.krono.domain.model.RatingPoint
import com.meet11.krono.domain.model.SharedContest
import org.junit.Assert.*
import org.junit.Test

class DuelTest {
    @Test fun `contest IDs match across renamed rounds and distinguish identical names`() {
        val mine = listOf(point(1, 3, "Old title", "a"), point(2, 1, "Weekly", "b"))
        val theirs = listOf(point(1, 5, "New title", "a"), point(2, 2, "Weekly", "c"))

        assertEquals(listOf(SharedContest("Old title", 1, 3, 5)), Duel.between(mine, theirs).shared)
    }

    @Test fun `matching falls back to the name when IDs are absent`() {
        val mine = listOf(point(1, 2, "Weekly"), point(2, 1, "Solo"))
        val theirs = listOf(point(1, 3, "Weekly"), point(2, 4, "Other"))

        assertEquals(listOf(SharedContest("Weekly", 1, 2, 3)), Duel.between(mine, theirs).shared)
    }

    @Test fun `missing place on either side excludes the contest`() {
        val mine = listOf(point(1, null, "A"), point(2, 1, "B"))
        val theirs = listOf(point(1, 1, "A"), point(2, null, "B"))

        assertTrue(Duel.between(mine, theirs).shared.isEmpty())
    }

    @Test fun `shared contests are newest first and ties count separately`() {
        val mine = listOf(point(1, 1, "A"), point(3, 2, "C"), point(2, 4, "B"))
        val theirs = listOf(point(1, 2, "A"), point(2, 1, "B"), point(3, 2, "C"))

        val duel = Duel.between(mine, theirs)
        assertEquals(listOf("C", "B", "A"), duel.shared.map { it.name })
        assertTrue(duel.shared.first().tied)
        assertEquals(1, duel.ties)
        assertEquals(1, duel.wins)
        assertEquals(1, duel.losses)
    }

    @Test fun `swapping players reverses wins and losses`() {
        val a = listOf(point(1, 1, "A"), point(2, 2, "B"))
        val b = listOf(point(1, 3, "A"), point(2, 4, "B"))

        val forward = Duel.between(a, b)
        val reverse = Duel.between(b, a)
        assertEquals(2, forward.wins)
        assertEquals(forward.wins, reverse.losses)
        assertEquals(forward.losses, reverse.wins)
    }

    private fun point(time: Long, place: Int?, name: String, id: String? = null) =
        RatingPoint(time, 1500, contestName = name, contestId = id, place = place)
}
