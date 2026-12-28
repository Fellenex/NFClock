package io.github.fellenex.nfclock

import io.github.fellenex.nfclock.domain.DomainConfig
import io.github.fellenex.nfclock.ringing.RingingConfig

/** Every value that can be tuned in the app. [domain] has the ones that the rules use. */
data class AppConfig(
    val domain: DomainConfig = DomainConfig(),
    val ringing: RingingConfig = RingingConfig(),
) {
    init {
        require(ringing.stayAwakeFor > domain.alarm.checkEvery) {
            "The phone must stay awake until the next check keeps it awake for longer"
        }
    }
}
