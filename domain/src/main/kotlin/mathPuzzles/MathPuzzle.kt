package io.github.fellenex.nfclock.domain.mathPuzzles

import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleLevel
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleQuestion
import kotlin.random.Random

/**
 * The puzzle that silences an alarm. Its questions are answered one at a time.
 * A wrong answer replaces the current question and keeps progress.
 */
data class MathPuzzle(
    val level: PuzzleLevel,
    val config: PuzzleConfig,
    val current: PuzzleQuestion,
    val solved: Int = 0,
) {
    /** A new puzzle, showing its first question. */
    constructor(level: PuzzleLevel, config: PuzzleConfig = PuzzleConfig(), random: Random = Random) :
        this(level, config, config.typeFor(level).newQuestion(random))

    val isSolved get() = solved == config.questionCount

    fun answer(value: Int, random: Random = Random): MathPuzzle {
        check(!isSolved) { "The puzzle is already solved" }
        val solvedNow = if (value == current.answer) solved + 1 else solved
        return copy(current = nextQuestion(random), solved = solvedNow)
    }

    private fun nextQuestion(random: Random): PuzzleQuestion =
        generateSequence { config.typeFor(level).newQuestion(random) }.first { it.answer != current.answer }
}
