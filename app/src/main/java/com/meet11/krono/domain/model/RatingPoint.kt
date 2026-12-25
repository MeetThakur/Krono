package com.meet11.krono.domain.model

/** One rated contest: the rating after it, and the finishing place when the judge publishes it. */
data class RatingPoint(
    val timestamp: Long,
    val rating: Int,
    val contestName: String? = null,
    /** Judge-side id, stable across users, used to match the same contest in two histories. */
    val contestId: String? = null,
    val place: Int? = null
)

/** Rating change of the point at [index], or null for the first contest (there's nothing to compare with). */
fun List<RatingPoint>.changeAt(index: Int): Int? =
    if (index <= 0 || index > lastIndex) null else this[index].rating - this[index - 1].rating

val List<RatingPoint>.lastChange: Int? get() = changeAt(lastIndex)
