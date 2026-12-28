package io.github.fellenex.nfclock.domain.restrictions.data

/** Something in the phone's settings that would stop alarms from working. The home screen warns about each one. */
enum class AlarmRestriction {
    NOTIFICATIONS_OFF,

    /** The notifications for ringing alarms are off or silent, so the ringing screen cannot open. */
    RINGING_NOTIFICATIONS_SILENT,
    EXACT_ALARMS_OFF,
    FULL_SCREEN_ALERTS_OFF,
    BATTERY_USE_RESTRICTED,
    DO_NOT_DISTURB_SILENCES_ALARMS,
}
