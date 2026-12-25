package com.meet11.krono.domain

import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.Platform.*
import com.meet11.krono.domain.model.TierHue
import com.meet11.krono.domain.model.Tiers
import org.junit.Assert.*
import org.junit.Test

class TiersTest {
    @Test fun `Codeforces changes rank at the exact rating`() {
        checkThreshold(CODEFORCES, 1600, "Specialist", "Expert")
        checkThreshold(CODEFORCES, 1900, "Expert", "Candidate Master")
        checkThreshold(CODEFORCES, 3000, "International Grandmaster", "Legendary Grandmaster")
        assertFalse(Tiers.isLegendary(CODEFORCES, 2999))
        assertTrue(Tiers.isLegendary(CODEFORCES, 3000))
    }

    @Test fun `AtCoder changes color every 400 points`() {
        val colors = listOf("Gray", "Brown", "Green", "Cyan", "Blue", "Yellow", "Orange", "Red")
        colors.zipWithNext().forEachIndexed { index, (below, at) ->
            checkThreshold(ATCODER, (index + 1) * 400, below, at)
        }
    }

    @Test fun `CodeChef awards stars at each cutoff`() {
        listOf(1400, 1600, 1800, 2000, 2200, 2500).forEachIndexed { index, cutoff ->
            checkThreshold(CODECHEF, cutoff, "${index + 1} star", "${index + 2} star")
        }
    }

    @Test fun `missing and zero ratings have no tier or hue`() {
        for (platform in listOf(CODEFORCES, ATCODER, CODECHEF)) {
            for (rating in listOf(null, 0)) {
                assertNull(Tiers.of(platform, rating))
                assertEquals(TierHue.NONE, Tiers.hue(platform, rating))
            }
        }
    }

    @Test fun `top tiers have no successor`() {
        assertNull(Tiers.next(CODEFORCES, 3000))
        assertNull(Tiers.next(ATCODER, 2800))
        assertNull(Tiers.next(CODECHEF, 2500))
    }

    @Test fun `LeetCode has no rating ladder`() {
        assertTrue(Tiers.ladder(LEETCODE).isEmpty())
        assertNull(Tiers.of(LEETCODE, 2000))
        assertNull(Tiers.next(LEETCODE, 2000))
        assertEquals(TierHue.AMBER, Tiers.hue(LEETCODE, 2000))
    }

    private fun checkThreshold(platform: Platform, cutoff: Int, below: String, at: String) {
        assertEquals(below, Tiers.of(platform, cutoff - 1)?.name)
        assertEquals(at, Tiers.of(platform, cutoff)?.name)
        assertEquals(at, Tiers.next(platform, cutoff - 1)?.name)
    }
}
