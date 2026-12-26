package io.github.fellenex.nfclock.domain.mathPuzzles.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when a level is added, removed or renamed. */
class PuzzleLevelTest {
    @Test
    fun `these are all the levels, easiest first`() {
        assertEquals(listOf("EASY", "MEDIUM", "HARD"), PuzzleLevel.entries.map { it.toString() })
    }
}
