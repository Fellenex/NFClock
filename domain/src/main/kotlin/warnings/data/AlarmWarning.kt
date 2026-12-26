package io.github.fellenex.nfclock.domain.warnings.data

/** Something about the phone that would stop alarms from working. */
enum class AlarmWarning {
    NOTIFICATIONS_OFF,

    /** The notifications for ringing alarms are off or silent, so the ringing screen cannot open. */
    RINGING_NOTIFICATIONS_SILENT,
    EXACT_ALARMS_OFF,
    FULL_SCREEN_ALERTS_OFF,
    BATTERY_USE_RESTRICTED,
    DO_NOT_DISTURB_SILENCES_ALARMS,
}
