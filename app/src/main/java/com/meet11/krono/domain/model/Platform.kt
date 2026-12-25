package com.meet11.krono.domain.model


enum class Platform(
    val id: String,
    val displayName: String,
    val shortCode: String,
    val profileUrlPrefix: String? = null
) {
    CODEFORCES("codeforces", "Codeforces", "CF", "https://codeforces.com/profile/"),
    LEETCODE("leetcode", "LeetCode", "LC", "https://leetcode.com/u/"),
    CODECHEF("codechef", "CodeChef", "CC", "https://www.codechef.com/users/"),
    ATCODER("atcoder", "AtCoder", "AC", "https://atcoder.jp/users/"),
    GEEKSFORGEEKS("geeksforgeeks", "GeeksforGeeks", "GFG"),
    HACKERRANK("hackerrank", "HackerRank", "HR"),
    TOPCODER("topcoder", "TopCoder", "TC"),
    CODINGNINJAS("codingninjas", "CodingNinjas", "CN");

    fun profileUrl(handle: String): String? = profileUrlPrefix?.let { it + handle }

    companion object {
        /** Platforms whose user profiles Krono can fetch. */
        val trackable = listOf(CODEFORCES, LEETCODE, CODECHEF, ATCODER)

        /** Platforms Krono pulls contest schedules from. */
        val contestSources = listOf(CODEFORCES, LEETCODE, CODECHEF, ATCODER)

        fun fromId(id: String): Platform {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CODEFORCES
        }
    }
}
