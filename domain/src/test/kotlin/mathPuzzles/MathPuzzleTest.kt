package io.github.fellenex.nfclock.domain.mathPuzzles

import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleLevel
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleOperator
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleQuestion
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleQuestionType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Solving a puzzle. */
class MathPuzzleTest {
    private val random = Random(1)

    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = MathPuzzle(
            level = PuzzleLevel.HARD,
            config = PuzzleConfig(questionCount = 5),
            current = PuzzleQuestion(1, PuzzleOperator.PLUS, 2),
            solved = 4,
        )
        val byPosition = MathPuzzle(
            PuzzleLevel.HARD,
            PuzzleConfig(questionCount = 5),
            PuzzleQuestion(1, PuzzleOperator.PLUS, 2),
            4,
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `three right answers solve it`() {
        var puzzle = MathPuzzle(PuzzleLevel.EASY, random = random)
        repeat(3) {
            assertFalse(puzzle.isSolved)
            puzzle = puzzle.answer(puzzle.current.answer, random)
        }
        assertTrue(puzzle.isSolved)
    }

    @Test
    fun `a wrong answer gives a new question and keeps progress`() {
        val first = MathPuzzle(PuzzleLevel.MEDIUM, random = random)
        val second = first.answer(first.current.answer, random)
        val afterMistake = second.answer(second.current.answer + 1, random)
        assertEquals(1, afterMistake.solved)
        assertNotEquals(second.current, afterMistake.current)
    }

    @Test
    fun `the config sets how many questions there are and their numbers`() {
        val config = PuzzleConfig(questionCount = 1, easy = PuzzleQuestionType(PuzzleOperator.TIMES, left = 5..5, right = 1..2))
        repeat(20) {
            val puzzle = MathPuzzle(PuzzleLevel.EASY, config, random)
            assertTrue(puzzle.current.toString() in setOf("5 × 1", "5 × 2"), "${puzzle.current}")
            val afterMistake = puzzle.answer(0, random)
            assertNotEquals(puzzle.current, afterMistake.current)
            assertTrue(afterMistake.answer(afterMistake.current.answer, random).isSolved)
        }
    }

    @Test
    fun `a solved puzzle takes no more answers`() {
        val config = PuzzleConfig(questionCount = 1)
        val puzzle = MathPuzzle(PuzzleLevel.EASY, config, random)
        val solved = puzzle.answer(puzzle.current.answer, random)
        assertFailsWith<IllegalStateException> { solved.answer(0, random) }
    }
}
