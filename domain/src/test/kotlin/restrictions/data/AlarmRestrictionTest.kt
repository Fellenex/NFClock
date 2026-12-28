package io.github.fellenex.nfclock.domain.restrictions.data

import io.github.fellenex.nfclock.domain.restrictions.data.AlarmRestriction.BATTERY_USE_RESTRICTED
import io.github.fellenex.nfclock.domain.restrictions.data.AlarmRestriction.DO_NOT_DISTURB_SILENCES_ALARMS
import io.github.fellenex.nfclock.domain.restrictions.data.AlarmRestriction.EXACT_ALARMS_OFF
import io.github.fellenex.nfclock.domain.restrictions.data.AlarmRestriction.FULL_SCREEN_ALERTS_OFF
import io.github.fellenex.nfclock.domain.restrictions.data.AlarmRestriction.NOTIFICATIONS_OFF
import io.github.fellenex.nfclock.domain.restrictions.data.AlarmRestriction.RINGING_NOTIFICATIONS_SILENT
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when a restriction is added, removed or reordered. */
class AlarmRestrictionTest {
    @Test
    fun `the restrictions are the expected ones`() {
        val expected = listOf(
            NOTIFICATIONS_OFF,
            RINGING_NOTIFICATIONS_SILENT,
            EXACT_ALARMS_OFF,
            FULL_SCREEN_ALERTS_OFF,
            BATTERY_USE_RESTRICTED,
            DO_NOT_DISTURB_SILENCES_ALARMS,
        )
        assertEquals(expected, AlarmRestriction.entries.toList())
    }
}
