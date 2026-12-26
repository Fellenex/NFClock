package io.github.fellenex.nfclock.domain.data

import java.time.Duration

/**
 * Values that can be tuned without changing the rules. The released app uses the defaults.
 * Tests and debug builds can pass in others, such as shorter times to save waiting on a phone.
 */
data class AlarmConfig(
    /** How long the last alarm of a session rings if nobody responds. */
    val ringFor: Duration = Duration.ofMinutes(10),
    /** How long before its start a set can be skipped. */
    val skipWindow: Duration = Duration.ofHours(4),
    /** What a new Classic alarm starts with. */
    val defaultSnoozeMinutes: Int = 10,
    val puzzle: PuzzleConfig = PuzzleConfig(),
)
