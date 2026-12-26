package io.github.fellenex.nfclock.domain.data

import io.github.fellenex.nfclock.domain.data.MathProblem.Operator

data class PuzzleConfig(
    /** How many right answers solve a puzzle. */
    val problemCount: Int = 3,
    /** What a new math puzzle alarm starts with. */
    val defaultLevel: PuzzleLevel = PuzzleLevel.MEDIUM,
    val easy: ProblemType = ProblemType(Operator.PLUS, left = 2..9, right = 2..9),
    val medium: ProblemType = ProblemType(Operator.PLUS, left = 11..89, right = 11..89),
    val hard: ProblemType = ProblemType(Operator.TIMES, left = 12..19, right = 3..9),
) {
    init {
        require(problemCount >= 1) { "A puzzle needs at least one problem" }
    }

    fun typeFor(level: PuzzleLevel): ProblemType = when (level) {
        PuzzleLevel.EASY -> easy
        PuzzleLevel.MEDIUM -> medium
        PuzzleLevel.HARD -> hard
    }

    data class ProblemType(val operator: Operator, val left: IntRange, val right: IntRange) {
        init {
            require(!left.isEmpty() && !right.isEmpty()) { "A range is empty" }
            require(left.first >= 1 && right.first >= 1) { "Numbers must be at least 1" }
            // Otherwise a wrong answer could not be replaced by a problem with a different answer.
            require(left.first < left.last || right.first < right.last) { "Every problem would be the same" }
        }
    }
}
