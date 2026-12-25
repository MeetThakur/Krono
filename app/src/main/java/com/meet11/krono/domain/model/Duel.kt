package com.meet11.krono.domain.model

data class SharedContest(
    val name: String,
    val timestamp: Long,
    val myPlace: Int,
    val theirPlace: Int
) {
    val iWon: Boolean get() = myPlace < theirPlace
    val tied: Boolean get() = myPlace == theirPlace
}

/** Head-to-head record over the contests two people both entered. */
data class Duel(val shared: List<SharedContest>) {
    val wins: Int = shared.count { it.iWon }
    val losses: Int = shared.count { !it.iWon && !it.tied }
    val ties: Int = shared.size - wins - losses

    companion object {
        /** Newest first. Contests without a published place for both sides can't be judged and are left out. */
        fun between(mine: List<RatingPoint>, theirs: List<RatingPoint>): Duel {
            val theirsByKey = theirs.filter { it.place != null }.associateBy { it.key() }
            val shared = mine.mapNotNull { m ->
                val key = m.key() ?: return@mapNotNull null
                val myPlace = m.place ?: return@mapNotNull null
                val t = theirsByKey[key] ?: return@mapNotNull null
                SharedContest(m.contestName ?: key, m.timestamp, myPlace, t.place!!)
            }
            return Duel(shared.sortedByDescending { it.timestamp })
        }

        private fun RatingPoint.key(): String? = contestId ?: contestName
    }
}
