package com.hacknyang.pvm.policy

/** assets/THIRD-PARTY.txt taken apart for the screen: the [list] of parts, then name and words of each licence. */
class LicenseText(val list: String, val licenses: List<Pair<String, String>>) {
    companion object {
        private val RULE = Regex("(?m)^={20,}\\R")
        private val COLUMN = Regex("(?<=\\S) {2,}(?=\\S)")

        /** Sections are "rule, name, rule, words". The columns of the list become lines: a phone is too narrow for them. */
        fun parse(text: String): LicenseText {
            val parts = text.split(RULE)
            val list = parts.first().lines().joinToString("\n") { it.trim().replace(COLUMN, "\n") }.trim()
            return LicenseText(list, parts.drop(1).chunked(2).filter { it.size == 2 }.map { (name, words) -> name.trim() to words.trim() })
        }
    }
}
