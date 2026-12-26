package io.github.fellenex.nfclock.domain

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MathPuzzleTest {
    private val random = Random(1)

    @Test
    fun `three right answers solve it`() {
        var puzzle = MathPuzzle.start(PuzzleLevel.EASY, random)
        repeat(3) {
            assertFalse(puzzle.isSolved)
            puzzle = puzzle.answer(puzzle.current.answer, random)
        }
        assertTrue(puzzle.isSolved)
    }

    @Test
    fun `a wrong answer gives a new problem and keeps progress`() {
        val first = MathPuzzle.start(PuzzleLevel.MEDIUM, random)
        val second = first.answer(first.current.answer, random)
        val afterMistake = second.answer(second.current.answer + 1, random)
        assertEquals(1, afterMistake.solved)
        assertNotEquals(second.current, afterMistake.current)
    }

    @Test
    fun `each level has its own kind of problem`() {
        fun problems(level: PuzzleLevel) = List(500) { MathPuzzle.start(level, random).current }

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
    fun `problems are worked out and shown correctly`() {
        val problem = MathProblem(17, MathProblem.Operator.TIMES, 6)
        assertEquals(102, problem.answer)
        assertEquals("17 × 6", problem.toString())
        assertEquals(85, MathProblem(47, MathProblem.Operator.PLUS, 38).answer)
    }
}
