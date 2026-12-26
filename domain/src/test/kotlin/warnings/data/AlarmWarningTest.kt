package io.github.fellenex.nfclock.domain.warnings.data

import io.github.fellenex.nfclock.domain.warnings.data.AlarmWarning.BATTERY_USE_RESTRICTED
import io.github.fellenex.nfclock.domain.warnings.data.AlarmWarning.DO_NOT_DISTURB_SILENCES_ALARMS
import io.github.fellenex.nfclock.domain.warnings.data.AlarmWarning.EXACT_ALARMS_OFF
import io.github.fellenex.nfclock.domain.warnings.data.AlarmWarning.FULL_SCREEN_ALERTS_OFF
import io.github.fellenex.nfclock.domain.warnings.data.AlarmWarning.NOTIFICATIONS_OFF
import io.github.fellenex.nfclock.domain.warnings.data.AlarmWarning.RINGING_NOTIFICATIONS_SILENT
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when a warning is added, removed or reordered. */
class AlarmWarningTest {
    @Test
    fun `the warnings are the expected ones`() {
        val expected = listOf(
            NOTIFICATIONS_OFF,
            RINGING_NOTIFICATIONS_SILENT,
            EXACT_ALARMS_OFF,
            FULL_SCREEN_ALERTS_OFF,
            BATTERY_USE_RESTRICTED,
            DO_NOT_DISTURB_SILENCES_ALARMS,
        )
        assertEquals(expected, AlarmWarning.entries.toList())
    }
}
