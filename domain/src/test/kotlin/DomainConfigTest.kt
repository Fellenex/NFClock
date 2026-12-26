package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain.alarms.AlarmConfig
import io.github.fellenex.nfclock.domain.mathPuzzles.PuzzleConfig
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when its properties are reordered. */
class DomainConfigTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = DomainConfig(
            alarm = AlarmConfig(defaultSnoozeMinutes = 1),
            puzzle = PuzzleConfig(questionCount = 2),
        )
        val byPosition = DomainConfig(
            AlarmConfig(defaultSnoozeMinutes = 1),
            PuzzleConfig(questionCount = 2),
        )
        assertEquals(byName, byPosition)
    }
}
