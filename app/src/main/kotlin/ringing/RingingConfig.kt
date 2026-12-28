package io.github.fellenex.nfclock.ringing

import java.time.Duration

/** The values that starting and carrying on ringing work with. */
data class RingingConfig(
    /** How long the phone is kept awake for [RingingService] to start. */
    val startWithin: Duration = Duration.ofSeconds(10),
    /** How long the phone is kept awake while ringing. Every check starts it again. */
    val stayAwakeFor: Duration = Duration.ofMinutes(5),
    /** How often to notice a phone call, Do Not Disturb, or a sound that has stopped. */
    val updateEvery: Duration = Duration.ofSeconds(1),
    /** How long each vibration lasts. */
    val vibrateFor: Duration = Duration.ofMillis(500),
    /** How long to wait between vibrations. */
    val vibrationPause: Duration = Duration.ofMillis(500),
) {
    init {
        require(updateEvery > Duration.ZERO) { "Updates without a pause would never end" }
    }
}
