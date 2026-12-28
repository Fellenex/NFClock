package io.github.fellenex.nfclock.domain.restrictions.data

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
    fun restrictions(sets: List<AlarmSet>): Set<AlarmRestriction> = buildSet {
        if (sets.none { it.enabled }) return@buildSet
        if (!notificationsAllowed) {
            add(AlarmRestriction.NOTIFICATIONS_OFF)
        } else if (!ringingNotificationsAlert) {
            add(AlarmRestriction.RINGING_NOTIFICATIONS_SILENT)
        }
        if (!exactAlarmsAllowed) add(AlarmRestriction.EXACT_ALARMS_OFF)
        if (!fullScreenAlertsAllowed) add(AlarmRestriction.FULL_SCREEN_ALERTS_OFF)
        if (batteryUseRestricted) add(AlarmRestriction.BATTERY_USE_RESTRICTED)
        if (doNotDisturbSilencesAlarms) add(AlarmRestriction.DO_NOT_DISTURB_SILENCES_ALARMS)
    }
}
