package io.github.fellenex.nfclock.domain.warnings.data

import io.github.fellenex.nfclock.domain._support.classic
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.ArgumentSet
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which warnings the user sees. The constructor needs no test of its own, because each setting is tested by name. */
class PhoneSettingsTest {
    private val sets = listOf(classic(1, "07:00").copy(enabled = false), classic(2, "08:00"))

    @ParameterizedTest
    @MethodSource("settings")
    fun `each problem has its own warning`(settings: PhoneSettings, expected: Set<AlarmWarning>) {
        assertEquals(expected, settings.warnings(sets))
    }

    @Test
    fun `there are no warnings until a set is on`() {
        assertEquals(emptySet(), allWrong.warnings(emptyList()))
        assertEquals(emptySet(), allWrong.warnings(sets.take(1)))
    }

    companion object {
        private val allRight = PhoneSettings(
            notificationsAllowed = true,
            ringingNotificationsAlert = true,
            exactAlarmsAllowed = true,
            fullScreenAlertsAllowed = true,
            batteryUseRestricted = false,
            doNotDisturbSilencesAlarms = false,
        )
        private val allWrong = PhoneSettings(
            notificationsAllowed = false,
            ringingNotificationsAlert = false,
            exactAlarmsAllowed = false,
            fullScreenAlertsAllowed = false,
            batteryUseRestricted = true,
            doNotDisturbSilencesAlarms = true,
        )

        @JvmStatic
        fun settings(): List<ArgumentSet> = listOf(
            argumentSet("all right", allRight, emptySet<AlarmWarning>()),
            argumentSet(
                "notifications off",
                allRight.copy(notificationsAllowed = false),
                setOf(AlarmWarning.NOTIFICATIONS_OFF),
            ),
            argumentSet(
                "ringing notifications silent",
                allRight.copy(ringingNotificationsAlert = false),
                setOf(AlarmWarning.RINGING_NOTIFICATIONS_SILENT),
            ),
            argumentSet(
                "exact alarms off",
                allRight.copy(exactAlarmsAllowed = false),
                setOf(AlarmWarning.EXACT_ALARMS_OFF),
            ),
            argumentSet(
                "full-screen alerts off",
                allRight.copy(fullScreenAlertsAllowed = false),
                setOf(AlarmWarning.FULL_SCREEN_ALERTS_OFF),
            ),
            argumentSet(
                "battery use restricted",
                allRight.copy(batteryUseRestricted = true),
                setOf(AlarmWarning.BATTERY_USE_RESTRICTED),
            ),
            argumentSet(
                "Do Not Disturb silences alarms",
                allRight.copy(doNotDisturbSilencesAlarms = true),
                setOf(AlarmWarning.DO_NOT_DISTURB_SILENCES_ALARMS),
            ),
            argumentSet(
                "all wrong, where notifications being off also covers the silent ones",
                allWrong,
                AlarmWarning.entries.toSet() - AlarmWarning.RINGING_NOTIFICATIONS_SILENT,
            ),
        )
    }
}
