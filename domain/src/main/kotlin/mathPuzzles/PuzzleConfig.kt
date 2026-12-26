package io.github.fellenex.nfclock.domain.mathPuzzles

import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleLevel
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleOperator
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleQuestionType

/** How many questions a math puzzle has, and how hard each level is. */
data class PuzzleConfig(
    /** How many right answers solve a puzzle. */
    val questionCount: Int = 3,
    /** What a new math puzzle alarm starts with. */
    val defaultLevel: PuzzleLevel = PuzzleLevel.MEDIUM,
    val easy: PuzzleQuestionType = PuzzleQuestionType(PuzzleOperator.PLUS, left = 2..9, right = 2..9),
    val medium: PuzzleQuestionType = PuzzleQuestionType(PuzzleOperator.PLUS, left = 11..89, right = 11..89),
    val hard: PuzzleQuestionType = PuzzleQuestionType(PuzzleOperator.TIMES, left = 12..19, right = 3..9),
) {
    init {
        require(questionCount >= 1) { "A puzzle needs at least one question" }
    }

    fun typeFor(level: PuzzleLevel): PuzzleQuestionType = when (level) {
        PuzzleLevel.EASY -> easy
        PuzzleLevel.MEDIUM -> medium
        PuzzleLevel.HARD -> hard
    }
}
