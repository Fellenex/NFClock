package io.github.fellenex.nfclock.domain

import io.github.fellenex.nfclock.domain.alarms.AlarmConfig
import io.github.fellenex.nfclock.domain.mathPuzzles.PuzzleConfig

/**
 * Every value that can be tuned without changing the rules. The released app uses the defaults.
 * Tests and debug builds can pass in others, such as shorter times to save waiting on a phone.
 */
data class DomainConfig(
    val alarm: AlarmConfig = AlarmConfig(),
    val puzzle: PuzzleConfig = PuzzleConfig(),
)
