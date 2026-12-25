package com.meet11.krono.domain

import com.meet11.krono.domain.model.ContestTitle
import com.meet11.krono.domain.model.contestTitle
import org.junit.Assert.assertEquals
import org.junit.Test

class ContestTitleTest {
    @Test fun `trailing bracket becomes the note`() {
        assertEquals(ContestTitle("Codeforces Round 1144", "Div. 2"), contestTitle("Codeforces Round 1144 (Div. 2)"))
        assertEquals(
            ContestTitle("AtCoder Goods Programming Contest", "AtCoder Beginner Contest 490"),
            contestTitle("AtCoder Goods Programming Contest (AtCoder Beginner Contest 490)")
        )
    }

    @Test fun `plain names are untouched`() {
        assertEquals(ContestTitle("Good Bye 2026", null), contestTitle("Good Bye 2026"))
        assertEquals(ContestTitle("(Unofficial)", null), contestTitle("(Unofficial)"))
    }

    @Test fun `two separate brackets stay whole`() {
        val name = "Round 5 (Div. 1) and Round 6 (Div. 2)"
        assertEquals(ContestTitle(name, null), contestTitle(name))
    }

    @Test fun `text after the bracket stays whole`() {
        assertEquals(ContestTitle("Round 7 (Div. 2, based on finals) Online", null), contestTitle("Round 7 (Div. 2, based on finals) Online"))
    }
}
