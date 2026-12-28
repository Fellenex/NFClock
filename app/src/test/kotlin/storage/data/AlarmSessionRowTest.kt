package io.github.fellenex.nfclock.storage.data

import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when its properties are reordered. */
class AlarmSessionRowTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = AlarmSessionRow(
            alarmSetId = 1,
            date = "2027-03-03",
            scheduledStart = 2,
            state = AlarmSession.State.SNOOZED,
            firstAlarmAt = 3,
            alarmNumber = 4,
            alarmDueAt = 5,
            snoozedUntil = 6,
            endedAt = 7,
            clockOffset = 8,
            bootCount = 9,
        )
        val byPosition = AlarmSessionRow(
            1,
            "2027-03-03",
            2,
            AlarmSession.State.SNOOZED,
            3,
            4,
            5,
            6,
            7,
            8,
            9,
        )
        assertEquals(byName, byPosition)
    }
}
