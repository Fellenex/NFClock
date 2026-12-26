package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain.data.PuzzleConfig
import io.github.fellenex.nfclock.domain.data.PuzzleConfig.QuestionType
import io.github.fellenex.nfclock.domain.data.PuzzleLevel
import io.github.fellenex.nfclock.domain.data.PuzzleQuestion
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Solving a puzzle, and the questions each level gives. */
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
    fun `a wrong answer gives a new question and keeps progress`() {
        val first = MathPuzzle.start(PuzzleLevel.MEDIUM, random = random)
        val second = first.answer(first.current.answer, random)
        val afterMistake = second.answer(second.current.answer + 1, random)
        assertEquals(1, afterMistake.solved)
        assertNotEquals(second.current, afterMistake.current)
    }

    @Test
    fun `each level has its own kind of question`() {
        fun questions(level: PuzzleLevel) = List(500) { MathPuzzle.start(level, random = random).current }

        questions(PuzzleLevel.EASY).forEach {
            assertEquals(PuzzleQuestion.Operator.PLUS, it.operator)
            assertTrue(it.left in 1..9 && it.right in 1..9, "$it")
        }
        questions(PuzzleLevel.MEDIUM).forEach {
            assertEquals(PuzzleQuestion.Operator.PLUS, it.operator)
            assertTrue(it.left in 10..99 && it.right in 10..99, "$it")
        }
        questions(PuzzleLevel.HARD).forEach { assertEquals(PuzzleQuestion.Operator.TIMES, it.operator) }
    }

    @Test
    fun `the config sets how many questions there are and their numbers`() {
        val config = PuzzleConfig(questionCount = 1, easy = QuestionType(PuzzleQuestion.Operator.TIMES, left = 5..5, right = 1..2))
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
        fun type(left: IntRange, right: IntRange) = QuestionType(PuzzleQuestion.Operator.PLUS, left, right)

        assertFailsWith<IllegalArgumentException> { PuzzleConfig(questionCount = 0) }
        assertFailsWith<IllegalArgumentException> { type(2..2, 3..3) }
        assertFailsWith<IllegalArgumentException> { type(0..5, 1..5) }
        assertFailsWith<IllegalArgumentException> { type(IntRange.EMPTY, 1..5) }
    }

    @Test
    fun `questions are worked out and shown correctly`() {
        val question = PuzzleQuestion(17, PuzzleQuestion.Operator.TIMES, 6)
        assertEquals(102, question.answer)
        assertEquals("17 × 6", question.toString())
        assertEquals(85, PuzzleQuestion(47, PuzzleQuestion.Operator.PLUS, 38).answer)
    }
}
