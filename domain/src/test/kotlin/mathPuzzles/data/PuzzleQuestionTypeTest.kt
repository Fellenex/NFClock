package io.github.fellenex.nfclock.domain.mathPuzzles.data

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The questions a type creates, and the number ranges that are refused. */
class PuzzleQuestionTypeTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = PuzzleQuestionType(
            operator = PuzzleOperator.PLUS,
            left = 1..2,
            right = 3..4,
        )
        val byPosition = PuzzleQuestionType(
            PuzzleOperator.PLUS,
            1..2,
            3..4,
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `questions use the operator and every number in the ranges`() {
        val random = Random(1)
        val type = PuzzleQuestionType(PuzzleOperator.TIMES, left = 5..6, right = 1..2)
        val questions = List(100) { type.newQuestion(random).toString() }
        assertEquals(setOf("5 × 1", "5 × 2", "6 × 1", "6 × 2"), questions.toSet())
    }

    @ParameterizedTest
    @MethodSource("refusedRanges")
    fun `ranges that could never work are refused`(left: IntRange, right: IntRange) {
        assertFailsWith<IllegalArgumentException> { PuzzleQuestionType(PuzzleOperator.PLUS, left = left, right = right) }
    }

    private companion object {
        /** The numbers that can come up on the left, and on the right. */
        @JvmStatic
        fun refusedRanges() = listOf(
            argumentSet("only one possible question", 2..2, 3..3),
            argumentSet("zero on the left", 0..5, 1..5),
            argumentSet("zero on the right", 1..5, 0..5),
            argumentSet("nothing on the left", IntRange.EMPTY, 1..5),
            argumentSet("nothing on the right", 1..5, IntRange.EMPTY),
        )
    }
}
