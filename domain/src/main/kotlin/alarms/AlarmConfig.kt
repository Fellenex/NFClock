package io.github.fellenex.nfclock.domain.alarms

import java.time.Duration
import java.time.LocalTime

/** The values that alarms, [AlarmRules] and [AlarmEngine] work with. */
data class AlarmConfig(
    /** How long the last alarm of a session rings if nobody responds. */
    val ringFor: Duration = Duration.ofMinutes(10),
    /** How long before its start a set can be skipped. */
    val skipWindow: Duration = Duration.ofHours(4),
    /** What a new Classic alarm starts with. */
    val defaultSnoozeMinutes: Int = 10,
    /** While ringing, how often to check that it still is, in case the app has crashed. */
    val checkEvery: Duration = Duration.ofMinutes(1),
    /** Clock differences smaller than this are drift, not a change. */
    val clockTolerance: Duration = Duration.ofSeconds(2),
    /**
     * Two starts on the same date are the same run if they are no further apart than this. Flying across
     * the date line repeats a date with its starts almost a day apart. Ordinary travel does not.
     */
    val sameStartWithin: Duration = Duration.ofHours(12),
    /** How long finished sessions are kept, to know which starts have been dealt with. */
    val keepSessionsFor: Duration = Duration.ofDays(14),
    /** How loudly an alarm plays during a phone call, from 0 to 1. */
    val volumeDuringCall: Float = 0.1f,
    /** The sound that comes with the app. */
    val bundledSoundId: Long = 1,
    /** When a new alarm rings, until the user picks a time. */
    val defaultStart: LocalTime = LocalTime.of(7, 0),
) {
    init {
        require(checkEvery > Duration.ZERO) { "The next check must be in the future" }
        // AlarmSet.latestStart looks back a week. A session removed sooner would let its alarm ring again.
        require(keepSessionsFor > Duration.ofDays(8)) { "Sessions must be kept for more than 8 days" }
    }
}
