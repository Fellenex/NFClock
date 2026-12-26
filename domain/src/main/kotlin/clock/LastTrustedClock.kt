package io.github.fellenex.nfclock.domain.clock

import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** The clock when the rules last ran, unless it was wrong after a restart. */
data class LastTrustedClock(
    val time: Instant,
    val clockOffset: Duration,
    val bootCount: Int,
    val zone: ZoneId,
)
