package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain.data.MathProblem
import io.github.fellenex.nfclock.domain.data.PuzzleConfig
import io.github.fellenex.nfclock.domain.data.PuzzleConfig.ProblemType
import io.github.fellenex.nfclock.domain.data.PuzzleLevel
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MathPuzzleTest {
    private val random = Random(1)

    @Test
    fun `three right answers solve it`() {
        var puzzle = MathPuzzle.start(PuzzleLevel.EASY, random = random)
        repeat(3) {
            assertFalse(puzzle.isSolved)
            puzzle = puzzle.answer(puzzle.current.answer, random)
        }
        assertTrue(puzzle.isSolved)
    }

    @Test
    fun `a wrong answer gives a new problem and keeps progress`() {
        val first = MathPuzzle.start(PuzzleLevel.MEDIUM, random = random)
        val second = first.answer(first.current.answer, random)
        val afterMistake = second.answer(second.current.answer + 1, random)
        assertEquals(1, afterMistake.solved)
        assertNotEquals(second.current, afterMistake.current)
    }

    @Test
    fun `each level has its own kind of problem`() {
        fun problems(level: PuzzleLevel) = List(500) { MathPuzzle.start(level, random = random).current }

        problems(PuzzleLevel.EASY).forEach {
            assertEquals(MathProblem.Operator.PLUS, it.operator)
            assertTrue(it.left in 1..9 && it.right in 1..9, "$it")
        }
        problems(PuzzleLevel.MEDIUM).forEach {
            assertEquals(MathProblem.Operator.PLUS, it.operator)
            assertTrue(it.left in 10..99 && it.right in 10..99, "$it")
        }
        problems(PuzzleLevel.HARD).forEach { assertEquals(MathProblem.Operator.TIMES, it.operator) }
    }

    @Test
    fun `the config sets how many problems there are and their numbers`() {
        val config = PuzzleConfig(problemCount = 1, easy = ProblemType(MathProblem.Operator.TIMES, left = 5..5, right = 1..2))
        repeat(20) {
            val puzzle = MathPuzzle.start(PuzzleLevel.EASY, config, random)
            assertTrue(puzzle.current.toString() in setOf("5 × 1", "5 × 2"), "${puzzle.current}")
            val afterMistake = puzzle.answer(0, random)
            assertNotEquals(puzzle.current, afterMistake.current)
            assertTrue(afterMistake.answer(afterMistake.current.answer, random).isSolved)
        }
    }

    @Test
    fun `a config that could never work is refused`() {
        fun type(left: IntRange, right: IntRange) = ProblemType(MathProblem.Operator.PLUS, left, right)

        assertFailsWith<IllegalArgumentException> { PuzzleConfig(problemCount = 0) }
        assertFailsWith<IllegalArgumentException> { type(2..2, 3..3) }
        assertFailsWith<IllegalArgumentException> { type(0..5, 1..5) }
        assertFailsWith<IllegalArgumentException> { type(IntRange.EMPTY, 1..5) }
    }

    @Test
    fun `problems are worked out and shown correctly`() {
        val problem = MathProblem(17, MathProblem.Operator.TIMES, 6)
        assertEquals(102, problem.answer)
        assertEquals("17 × 6", problem.toString())
        assertEquals(85, MathProblem(47, MathProblem.Operator.PLUS, 38).answer)
    }
}
