package com.meet11.krono.domain.model

/** The colour families judges award. Actual shades live in the theme; the domain only knows the family. */
enum class TierHue {
    NONE, GRAY, BROWN, GREEN, CYAN, BLUE, VIOLET, YELLOW, ORANGE, RED,
    /** LeetCode's own colour: its ratings are public but its tiers aren't. */
    AMBER
}

/** One rung of a platform's ladder: everything from [min] up to the next rung. */
data class Tier(val name: String, val min: Int, val hue: TierHue)

/**
 * The published rating ladders. A competitive programmer's handle is coloured by these on every judge,
 * so the app uses them as its colour system instead of inventing one.
 */
object Tiers {
    private val codeforces = listOf(
        Tier("Newbie", 0, TierHue.GRAY),
        Tier("Pupil", 1200, TierHue.GREEN),
        Tier("Specialist", 1400, TierHue.CYAN),
        Tier("Expert", 1600, TierHue.BLUE),
        Tier("Candidate Master", 1900, TierHue.VIOLET),
        Tier("Master", 2100, TierHue.ORANGE),
        Tier("International Master", 2300, TierHue.ORANGE),
        Tier("Grandmaster", 2400, TierHue.RED),
        Tier("International Grandmaster", 2600, TierHue.RED),
        Tier("Legendary Grandmaster", 3000, TierHue.RED)
    )
    private val atcoder = listOf(
        Tier("Gray", 0, TierHue.GRAY),
        Tier("Brown", 400, TierHue.BROWN),
        Tier("Green", 800, TierHue.GREEN),
        Tier("Cyan", 1200, TierHue.CYAN),
        Tier("Blue", 1600, TierHue.BLUE),
        Tier("Yellow", 2000, TierHue.YELLOW),
        Tier("Orange", 2400, TierHue.ORANGE),
        Tier("Red", 2800, TierHue.RED)
    )
    private val codechef = listOf(
        Tier("1 star", 0, TierHue.GRAY),
        Tier("2 star", 1400, TierHue.GREEN),
        Tier("3 star", 1600, TierHue.BLUE),
        Tier("4 star", 1800, TierHue.VIOLET),
        Tier("5 star", 2000, TierHue.YELLOW),
        Tier("6 star", 2200, TierHue.ORANGE),
        Tier("7 star", 2500, TierHue.RED)
    )

    /** Empty for LeetCode: Knight and Guardian are percentile badges, so there is no honest fixed threshold. */
    fun ladder(platform: Platform): List<Tier> = when (platform) {
        Platform.CODEFORCES -> codeforces
        Platform.ATCODER -> atcoder
        Platform.CODECHEF -> codechef
        else -> emptyList()
    }

    fun of(platform: Platform, rating: Int?): Tier? {
        if (rating == null || rating <= 0) return null
        return ladder(platform).lastOrNull { rating >= it.min }
    }

    fun next(platform: Platform, rating: Int?): Tier? {
        if (rating == null || rating <= 0) return null
        return ladder(platform).firstOrNull { it.min > rating }
    }

    fun hue(platform: Platform, rating: Int?): TierHue = when {
        platform == Platform.LEETCODE && (rating ?: 0) > 0 -> TierHue.AMBER
        else -> of(platform, rating)?.hue ?: TierHue.NONE
    }

    /** Codeforces draws a legendary grandmaster's first letter in the text colour, the rest in red. */
    fun isLegendary(platform: Platform, rating: Int?): Boolean =
        platform == Platform.CODEFORCES && (rating ?: 0) >= 3000
}
