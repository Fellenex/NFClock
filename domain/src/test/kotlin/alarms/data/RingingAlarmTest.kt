package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain.alarms.AlarmConfig
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** How loudly an alarm rings, and whether it vibrates. */
class RingingAlarmTest {
    private val alarm = RingingAlarm(
        session = AlarmSession.Key(1, Instant.EPOCH),
        alarmNumber = 2,
        name = "Work",
        soundId = 3,
        vibrate = true,
        checkAt = Instant.EPOCH.plusSeconds(60),
    )

    @Test
    fun `the constructor takes its values in the expected order`() {
        val byPosition =
            RingingAlarm(AlarmSession.Key(1, Instant.EPOCH), 2, "Work", 3, true, Instant.EPOCH.plusSeconds(60))
        assertEquals(alarm, byPosition)
    }

    @Test
    fun `it is quiet only during a call`() {
        val config = AlarmConfig(volumeDuringCall = 0.25f)
        assertEquals(1f, alarm.volume(inCall = false, config))
        assertEquals(0.25f, alarm.volume(inCall = true, config))
    }

    @Test
    fun `it always vibrates during a call`() {
        val still = alarm.copy(vibrate = false)
        assertTrue(alarm.shouldVibrate(inCall = false))
        assertTrue(alarm.shouldVibrate(inCall = true))
        assertFalse(still.shouldVibrate(inCall = false))
        assertTrue(still.shouldVibrate(inCall = true))
    }
}
