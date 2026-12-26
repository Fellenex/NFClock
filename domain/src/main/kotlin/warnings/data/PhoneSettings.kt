package io.github.fellenex.nfclock.domain.warnings.data

import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet

/** The phone's settings that alarms depend on. */
data class PhoneSettings(
    val notificationsAllowed: Boolean,
    val ringingNotificationsAlert: Boolean,
    val exactAlarmsAllowed: Boolean,
    val fullScreenAlertsAllowed: Boolean,
    val batteryUseRestricted: Boolean,
    val doNotDisturbSilencesAlarms: Boolean,
) {
    /** Empty while no alarm set is on, because nothing depends on the settings yet. */
    fun warnings(sets: List<AlarmSet>): Set<AlarmWarning> = buildSet {
        if (sets.none { it.enabled }) return@buildSet
        if (!notificationsAllowed) {
            add(AlarmWarning.NOTIFICATIONS_OFF)
        } else if (!ringingNotificationsAlert) {
            add(AlarmWarning.RINGING_NOTIFICATIONS_SILENT)
        }
        if (!exactAlarmsAllowed) add(AlarmWarning.EXACT_ALARMS_OFF)
        if (!fullScreenAlertsAllowed) add(AlarmWarning.FULL_SCREEN_ALERTS_OFF)
        if (batteryUseRestricted) add(AlarmWarning.BATTERY_USE_RESTRICTED)
        if (doNotDisturbSilencesAlarms) add(AlarmWarning.DO_NOT_DISTURB_SILENCES_ALARMS)
    }
}
