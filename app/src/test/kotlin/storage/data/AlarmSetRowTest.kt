package io.github.fellenex.nfclock.storage.data

import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleLevel
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when its properties are reordered. */
class AlarmSetRowTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = AlarmSetRow(
            id = 1,
            name = "Work",
            enabled = true,
            activeFrom = 2,
            mode = AlarmSetRow.Mode.MARATHON,
            startTime = "07:00",
            endTime = "08:00",
            intervalMinutes = 3,
            days = "MONDAY",
            vibrate = false,
            silencingStyle = AlarmSetRow.Style.MATH_PUZZLE,
            puzzleLevel = PuzzleLevel.HARD,
            tagId = 4,
        )
        val byPosition = AlarmSetRow(
            1,
            "Work",
            true,
            2,
            AlarmSetRow.Mode.MARATHON,
            "07:00",
            "08:00",
            3,
            "MONDAY",
            false,
            AlarmSetRow.Style.MATH_PUZZLE,
            PuzzleLevel.HARD,
            4,
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `the names that are stored stay the same`() {
        assertEquals(listOf("CLASSIC", "MARATHON"), AlarmSetRow.Mode.entries.map { it.name })
        assertEquals(listOf("SCREEN_TAP", "MATH_PUZZLE", "NFC_TAP"), AlarmSetRow.Style.entries.map { it.name })
    }
}
