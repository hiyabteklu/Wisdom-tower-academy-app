package com.wisdomtower.academy.ui.study.voice

/**
 * Rewrites short technical names so the voices say them as letters: "DC" or "D.C." becomes "dee-see".
 * Only what is SPOKEN changes. The text on screen stays as the lesson wrote it.
 */
object Speakable {
    private val letters = mapOf(
        'A' to "ay", 'B' to "bee", 'C' to "see", 'D' to "dee", 'E' to "ee", 'F' to "eff", 'G' to "jee",
        'J' to "jay", 'K' to "kay", 'L' to "ell", 'M' to "em", 'N' to "en", 'P' to "pee", 'R' to "ar",
        'S' to "ess", 'T' to "tee", 'V' to "vee", 'W' to "double-you"
    )

    // only listed names, so ordinary words written in capitals are left alone
    private val names = listOf(
        "DC", "AC", "CE", "CB", "CC", "CS", "CG", "CD", "BJT", "FET", "JFET", "IC", "LC", "RC", "RL",
        "DB", "BW", "GBW", "KVL", "KCL", "PNP", "NPN", "SR"
    )
    private val word = Regex("(?<![A-Za-z0-9])(" + names.sortedByDescending { it.length }.joinToString("|") + ")(?=s?(?![A-Za-z0-9]))")
    private val dotted = Regex("(?<![A-Za-z0-9.])([AaDd])\\.([Cc])(\\.(?=\\s*[a-z0-9,]))?")

    private fun spell(name: String) = name.map { letters[it] ?: it.toString() }.joinToString("-")

    fun clean(text: String): String {
        // "D.C." would otherwise be cut into two sentences with a pause between them
        val joined = dotted.replace(text) { (it.groupValues[1] + it.groupValues[2]).uppercase() }
        return word.replace(joined) { spell(it.value) }
            .replace("A\u03b2", "A beta ")
            .replace("\u03b2", " beta ")
            .replace(Regex("\\bAf\\b"), "A eff")
            .replace(Regex(" {2,}"), " ")
            .trim()
    }
}
