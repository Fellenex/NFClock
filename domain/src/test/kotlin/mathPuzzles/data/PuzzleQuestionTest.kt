package io.github.fellenex.nfclock.domain.mathPuzzles.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** Working out a question and showing it. */
class PuzzleQuestionTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = PuzzleQuestion(
            left = 1,
            operator = PuzzleOperator.PLUS,
            right = 2,
        )
        val byPosition = PuzzleQuestion(
            1,
            PuzzleOperator.PLUS,
            2,
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `questions are worked out and shown correctly`() {
        val question = PuzzleQuestion(17, PuzzleOperator.TIMES, 6)
        assertEquals(102, question.answer)
        assertEquals("17 × 6", question.toString())
        assertEquals(85, PuzzleQuestion(47, PuzzleOperator.PLUS, 38).answer)
    }
}
