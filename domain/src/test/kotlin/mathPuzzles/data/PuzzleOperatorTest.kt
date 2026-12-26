package io.github.fellenex.nfclock.domain.mathPuzzles.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when an operator is added, removed or shown differently. */
class PuzzleOperatorTest {
    @Test
    fun `these are all the operators and their symbols`() {
        assertEquals(mapOf("PLUS" to "+", "TIMES" to "×"), PuzzleOperator.entries.associate { it.name to it.symbol })
    }
}
