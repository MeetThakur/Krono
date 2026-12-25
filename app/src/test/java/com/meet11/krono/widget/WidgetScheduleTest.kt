package com.meet11.krono.widget

import com.meet11.krono.domain.model.Contest
import com.meet11.krono.domain.model.Platform
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetScheduleTest {
    private val hour = 3_600_000L
    private val zone = ZoneId.of("UTC")
    private val now = Instant.parse("2026-01-05T12:00:00Z").toEpochMilli()

    private fun contest(id: String, start: Long, hours: Long) =
        Contest(id = id, externalId = id, platform = Platform.CODEFORCES, name = id, startTime = start, endTime = start + hours * hour)

    @Test fun `running contests come first and week-long ones last`() {
        val shown = widgetContests(
            listOf(
                contest("later", now + 5 * hour, 2), contest("over", now - 5 * hour, 2), contest("week", now - 24 * hour, 24 * 7),
                contest("next", now + hour, 2), contest("live", now - hour, 2)
            ), now
        )
        assertEquals(listOf("live", "next", "later", "week"), shown.map { it.id })
    }

    @Test fun `redraws at the next start, end or midnight`() {
        assertEquals(now + hour, nextChange(listOf(contest("next", now + hour, 2)), now, zone))
        assertEquals(now + hour + 1, nextChange(listOf(contest("live", now - hour, 2), contest("next", now + 3 * hour, 2)), now, zone))
        assertEquals(now + 12 * hour, nextChange(listOf(contest("tomorrow", now + 20 * hour, 2)), now, zone))
        assertEquals(now + 12 * hour, nextChange(emptyList(), now, zone))
    }
}
