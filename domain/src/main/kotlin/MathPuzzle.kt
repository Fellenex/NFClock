package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain.data.PuzzleConfig
import io.github.fellenex.nfclock.domain.data.PuzzleLevel
import io.github.fellenex.nfclock.domain.data.PuzzleQuestion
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
    val isSolved get() = solved == config.questionCount

    fun answer(value: Int, random: Random = Random): MathPuzzle {
        check(!isSolved) { "The puzzle is already solved" }
        val solvedNow = if (value == current.answer) solved + 1 else solved
        return copy(current = nextQuestion(random), solved = solvedNow)
    }

    private fun nextQuestion(random: Random): PuzzleQuestion =
        generateSequence { question(level, config, random) }.first { it.answer != current.answer }

    companion object {
        fun start(level: PuzzleLevel, config: PuzzleConfig = PuzzleConfig(), random: Random = Random) =
            MathPuzzle(level, config, question(level, config, random))

        private fun question(level: PuzzleLevel, config: PuzzleConfig, random: Random): PuzzleQuestion {
            val type = config.typeFor(level)
            return PuzzleQuestion(type.left.random(random), type.operator, type.right.random(random))
        }
    }
}
