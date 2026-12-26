package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain.data.MathProblem
import io.github.fellenex.nfclock.domain.data.PuzzleConfig
import io.github.fellenex.nfclock.domain.data.PuzzleLevel
import kotlin.random.Random

/** Problems are answered one at a time. A wrong answer replaces the current problem and keeps progress. */
data class MathPuzzle(
    val level: PuzzleLevel,
    val config: PuzzleConfig,
    val current: MathProblem,
    val solved: Int = 0,
) {
    val isSolved get() = solved == config.problemCount

    fun answer(value: Int, random: Random = Random): MathPuzzle {
        check(!isSolved) { "The puzzle is already solved" }
        val solvedNow = if (value == current.answer) solved + 1 else solved
        return copy(current = nextProblem(random), solved = solvedNow)
    }

    private fun nextProblem(random: Random): MathProblem =
        generateSequence { problem(level, config, random) }.first { it.answer != current.answer }

    companion object {
        fun start(level: PuzzleLevel, config: PuzzleConfig = PuzzleConfig(), random: Random = Random) =
            MathPuzzle(level, config, problem(level, config, random))

        private fun problem(level: PuzzleLevel, config: PuzzleConfig, random: Random): MathProblem {
            val type = config.typeFor(level)
            return MathProblem(type.left.random(random), type.operator, type.right.random(random))
        }
    }
}
