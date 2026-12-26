package io.github.fellenex.nfclock.storage.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when its properties are reordered. */
class AlarmSetSoundRowTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = AlarmSetSoundRow(
            alarmSetId = 1,
            position = 2,
            soundId = 3,
        )
        val byPosition = AlarmSetSoundRow(
            1,
            2,
            3,
        )
        assertEquals(byName, byPosition)
    }
}
