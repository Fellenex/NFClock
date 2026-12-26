package io.github.fellenex.nfclock.domain.clock

import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** What the phone's clocks say at one moment. */
data class PhoneClock(
    val now: Instant,
    val sinceBoot: Duration,
    /** Goes up by one each time the phone starts. */
    val bootCount: Int,
    val zone: ZoneId,
) {
    /** Changes only when the clock is changed, because [now] and [sinceBoot] otherwise advance together. */
    val offset: Duration get() = Duration.between(Instant.EPOCH, now) - sinceBoot
}
