package com.meet11.krono.domain.model

data class Overlap(val with: Contest, val millis: Long)

/**
 * For every contest, the one it clashes with most. Long-running contests (over [MAX_CLASH_MS]) are practice
 * marathons you dip into, not fixed appointments, so they never count as a clash.
 */
fun findOverlaps(contests: List<Contest>): Map<String, Overlap> {
    val fixed = contests.filter { it.durationMillis in 1..MAX_CLASH_MS }.sortedBy { it.startTime }
    val result = HashMap<String, Overlap>()
    fun offer(a: Contest, b: Contest, ms: Long) {
        if ((result[a.id]?.millis ?: 0L) < ms) result[a.id] = Overlap(b, ms)
    }
    for (i in fixed.indices) {
        val a = fixed[i]
        for (j in i + 1..fixed.lastIndex) {
            val b = fixed[j]
            if (b.startTime >= a.effectiveEndTime) break
            // Div. 1 and Div. 2 of the same round share a slot by design; you can only enter one.
            if (a.platform == b.platform && a.startTime == b.startTime) continue
            val ms = minOf(a.effectiveEndTime, b.effectiveEndTime) - b.startTime
            offer(a, b, ms)
            offer(b, a, ms)
        }
    }
    return result
}

private const val MAX_CLASH_MS = 6L * 60 * 60 * 1000
