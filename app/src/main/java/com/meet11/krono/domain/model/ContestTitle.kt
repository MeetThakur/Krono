package com.meet11.krono.domain.model

/** A contest name split for a scoreboard: the part to shout, and the bracketed detail that belongs in small print. */
data class ContestTitle(val main: String, val note: String?)

private val TrailingBracket = Regex("""^(.+?)\s*[(（](.+)[)）]\s*$""")

fun contestTitle(name: String): ContestTitle {
    val match = TrailingBracket.matchEntire(name.trim()) ?: return ContestTitle(name.trim(), null)
    val (main, note) = match.destructured
    // "Round 1 (Div. 1) and Round 2 (Div. 2)" isn't one bracket at the end; leave names like that whole.
    if (closesEarly(note)) return ContestTitle(name.trim(), null)
    return ContestTitle(main.trim(), note.trim())
}

/** True when the bracket that opened before [note] is closed inside it, so [note] spans more than one bracket. */
private fun closesEarly(note: String): Boolean {
    var depth = 1
    for (ch in note) {
        if (ch == '(' || ch == '（') depth++
        if (ch == ')' || ch == '）') depth--
        if (depth == 0) return true
    }
    return false
}
