package com.meet11.krono.domain.model

import java.time.LocalDate

/**
 * Combines solves logged by hand with solves counted from judges.
 *
 * Both can describe the same solve: logged right away, then reported by the judge a refresh later. So a day is
 * worth the larger of the two, never their sum; [logByHand] makes sure a solve the judges can't see still counts.
 */
fun combinePractice(manual: Map<String, Int>, auto: Collection<Map<String, Int>>): Map<LocalDate, Int> {
    val counted = HashMap<String, Int>()
    auto.forEach { source -> source.forEach { (day, n) -> counted[day] = (counted[day] ?: 0) + n } }
    val out = HashMap<LocalDate, Int>()
    for (key in manual.keys + counted.keys) {
        val date = runCatching { LocalDate.parse(key) }.getOrNull() ?: continue
        val total = maxOf(manual[key] ?: 0, counted[key] ?: 0)
        if (total > 0) out[date] = total
    }
    return out
}

/** A day's hand-logged number after one more solve: one above what the user sees now, wherever that came from. */
fun logByHand(manual: Int, counted: Int): Int = maxOf(manual, counted) + 1

/** Consecutive active days ending today, or yesterday as a grace window before today's first solve. */
fun currentStreak(history: Map<LocalDate, Int>, today: LocalDate): Int {
    var day = if ((history[today] ?: 0) > 0) today else today.minusDays(1)
    var streak = 0
    while ((history[day] ?: 0) > 0) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}

fun longestStreak(history: Map<LocalDate, Int>): Int {
    var best = 0
    for (day in history.keys) {
        if ((history[day] ?: 0) <= 0 || (history[day.minusDays(1)] ?: 0) > 0) continue
        var d = day
        var n = 0
        while ((history[d] ?: 0) > 0) { n++; d = d.plusDays(1) }
        best = maxOf(best, n)
    }
    return best
}
