package io.github.fellenex.nfclock.domain

import kotlin.random.Random

enum class PuzzleLevel { EASY, MEDIUM, HARD }

data class MathProblem(val left: Int, val operator: Operator, val right: Int) {
    val answer: Int
        get() = when (operator) {
            Operator.PLUS -> left + right
            Operator.TIMES -> left * right
        }

    enum class Operator(val symbol: String) { PLUS("+"), TIMES("×") }

    override fun toString() = "$left ${operator.symbol} $right"
}

/** Problems are answered one at a time. A wrong answer replaces the current problem and keeps progress. */
data class MathPuzzle(val level: PuzzleLevel, val current: MathProblem, val solved: Int = 0) {
    val isSolved get() = solved == PROBLEM_COUNT

    fun answer(value: Int, random: Random = Random): MathPuzzle {
        check(!isSolved) { "The puzzle is already solved" }
        val solvedNow = if (value == current.answer) solved + 1 else solved
        return copy(current = nextProblem(level, current, random), solved = solvedNow)
    }

    companion object {
        const val PROBLEM_COUNT = 3

        fun start(level: PuzzleLevel, random: Random = Random) = MathPuzzle(level, problem(level, random))

        private fun nextProblem(level: PuzzleLevel, previous: MathProblem, random: Random): MathProblem =
            generateSequence { problem(level, random) }.first { it.answer != previous.answer }

        private fun problem(level: PuzzleLevel, random: Random) = when (level) {
            PuzzleLevel.EASY -> MathProblem(random.nextInt(2, 10), MathProblem.Operator.PLUS, random.nextInt(2, 10))
            PuzzleLevel.MEDIUM -> MathProblem(random.nextInt(11, 90), MathProblem.Operator.PLUS, random.nextInt(11, 90))
            PuzzleLevel.HARD -> MathProblem(random.nextInt(12, 20), MathProblem.Operator.TIMES, random.nextInt(3, 10))
        }
    }
}
