package io.github.fellenex.nfclock.domain.mathPuzzles

import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleLevel
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleOperator
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleQuestion
import kotlin.random.Random

/** How many questions a math puzzle has, and how hard each level is. */
data class PuzzleConfig(
    /** How many right answers solve a puzzle. */
    val questionCount: Int = 3,
    /** What a new math puzzle alarm starts with. */
    val defaultLevel: PuzzleLevel = PuzzleLevel.MEDIUM,
    val easy: QuestionType = QuestionType(PuzzleOperator.PLUS, left = 2..9, right = 2..9),
    val medium: QuestionType = QuestionType(PuzzleOperator.PLUS, left = 11..89, right = 11..89),
    val hard: QuestionType = QuestionType(PuzzleOperator.TIMES, left = 12..19, right = 3..9),
) {
    init {
        require(questionCount >= 1) { "A puzzle needs at least one question" }
    }

    fun typeFor(level: PuzzleLevel): QuestionType = when (level) {
        PuzzleLevel.EASY -> easy
        PuzzleLevel.MEDIUM -> medium
        PuzzleLevel.HARD -> hard
    }

    /** The kind of question a level gives: what to do, and which numbers can come up on each side. */
    data class QuestionType(val operator: PuzzleOperator, val left: IntRange, val right: IntRange) {
        init {
            require(!left.isEmpty() && !right.isEmpty()) { "A range is empty" }
            require(left.first >= 1 && right.first >= 1) { "Numbers must be at least 1" }
            // Otherwise a wrong answer could not be replaced by a question with a different answer.
            require(left.first < left.last || right.first < right.last) { "Every question would be the same" }
        }

        fun newQuestion(random: Random = Random) =
            PuzzleQuestion(left.random(random), operator, right.random(random))
    }
}
