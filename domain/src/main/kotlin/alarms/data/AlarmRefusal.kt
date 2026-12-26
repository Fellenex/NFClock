package io.github.fellenex.nfclock.domain.alarms.data

/** Why a request from the user was turned down. */
enum class AlarmRefusal {
    /** The session the request was for has ended, or another has taken over. */
    SESSION_NOT_CURRENT,

    /** The session is current, but does not allow this. For example, Marathon alarms cannot be snoozed. */
    NOT_ALLOWED,

    /** The alarm set is ringing or snoozed, so it cannot be changed. */
    SET_IS_ACTIVE,

    /** The alarm set would take over from the one that is ringing or snoozed. */
    WOULD_TAKE_OVER,

    /** See [AlarmSet.problems]. */
    INVALID_SET,

    UNKNOWN_SET,
}
