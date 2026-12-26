package io.github.fellenex.nfclock.domain.mathPuzzles.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** Working out a question and showing it. */
class PuzzleQuestionTest {
    @Test
    fun `questions are worked out and shown correctly`() {
        val question = PuzzleQuestion(17, PuzzleQuestion.Operator.TIMES, 6)
        assertEquals(102, question.answer)
        assertEquals("17 × 6", question.toString())
        assertEquals(85, PuzzleQuestion(47, PuzzleQuestion.Operator.PLUS, 38).answer)
    }
}
