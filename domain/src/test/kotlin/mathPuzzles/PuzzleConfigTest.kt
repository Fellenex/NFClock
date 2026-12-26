package io.github.fellenex.nfclock.domain.mathPuzzles

import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleLevel
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleOperator
import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleQuestionType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The questions each level gives, and the values that are refused. */
class PuzzleConfigTest {
    private val random = Random(1)

    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = PuzzleConfig(
            questionCount = 1,
            defaultLevel = PuzzleLevel.HARD,
            easy = PuzzleQuestionType(PuzzleOperator.PLUS, left = 1..2, right = 1..2),
            medium = PuzzleQuestionType(PuzzleOperator.PLUS, left = 1..3, right = 1..3),
            hard = PuzzleQuestionType(PuzzleOperator.PLUS, left = 1..4, right = 1..4),
        )
        val byPosition = PuzzleConfig(
            1,
            PuzzleLevel.HARD,
            PuzzleQuestionType(PuzzleOperator.PLUS, left = 1..2, right = 1..2),
            PuzzleQuestionType(PuzzleOperator.PLUS, left = 1..3, right = 1..3),
            PuzzleQuestionType(PuzzleOperator.PLUS, left = 1..4, right = 1..4),
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `a new math puzzle alarm starts on medium`() {
        assertEquals(PuzzleLevel.MEDIUM, PuzzleConfig().defaultLevel)
    }

    @Test
    fun `each level has its own kind of question`() {
        fun questions(level: PuzzleLevel) = List(500) { PuzzleConfig().typeFor(level).newQuestion(random) }

        questions(PuzzleLevel.EASY).forEach {
            assertEquals(PuzzleOperator.PLUS, it.operator)
            assertTrue(it.left in 1..9 && it.right in 1..9, "$it")
        }
        questions(PuzzleLevel.MEDIUM).forEach {
            assertEquals(PuzzleOperator.PLUS, it.operator)
            assertTrue(it.left in 10..99 && it.right in 10..99, "$it")
        }
        questions(PuzzleLevel.HARD).forEach { assertEquals(PuzzleOperator.TIMES, it.operator) }
    }

    @Test
    fun `a puzzle without questions is refused`() {
        assertFailsWith<IllegalArgumentException> { PuzzleConfig(questionCount = 0) }
    }
}
