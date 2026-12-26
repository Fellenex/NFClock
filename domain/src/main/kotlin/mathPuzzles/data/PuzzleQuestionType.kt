package io.github.fellenex.nfclock.domain.mathPuzzles.data

import kotlin.random.Random

/** The kind of question a level gives: what to do, and which numbers can come up on each side. */
data class PuzzleQuestionType(val operator: PuzzleOperator, val left: IntRange, val right: IntRange) {
    init {
        require(!left.isEmpty() && !right.isEmpty()) { "A range is empty" }
        require(left.first >= 1 && right.first >= 1) { "Numbers must be at least 1" }
        // Otherwise a wrong answer could not be replaced by a question with a different answer.
        require(left.first < left.last || right.first < right.last) { "Every question would be the same" }
    }

    fun newQuestion(random: Random = Random) =
        PuzzleQuestion(left.random(random), operator, right.random(random))
}
