package io.github.fellenex.nfclock.domain.mathPuzzles

import io.github.fellenex.nfclock.domain.mathPuzzles.PuzzleConfig.QuestionType
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleLevel
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleQuestion
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The questions each level gives, and the values that are refused. */
class PuzzleConfigTest {
    private val random = Random(1)

    @Test
    fun `a new math puzzle alarm starts on medium`() {
        assertEquals(PuzzleLevel.MEDIUM, PuzzleConfig().defaultLevel)
    }

    @Test
    fun `each level has its own kind of question`() {
        fun questions(level: PuzzleLevel) = List(500) { PuzzleConfig().typeFor(level).newQuestion(random) }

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
    fun `a config that could never work is refused`() {
        fun type(left: IntRange, right: IntRange) = QuestionType(PuzzleQuestion.Operator.PLUS, left, right)

        assertFailsWith<IllegalArgumentException> { PuzzleConfig(questionCount = 0) }
        assertFailsWith<IllegalArgumentException> { type(2..2, 3..3) }
        assertFailsWith<IllegalArgumentException> { type(0..5, 1..5) }
        assertFailsWith<IllegalArgumentException> { type(IntRange.EMPTY, 1..5) }
    }
}
