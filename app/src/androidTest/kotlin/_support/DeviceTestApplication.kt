package io.github.fellenex.nfclock._support

import io.github.fellenex.nfclock.AppConfig
import io.github.fellenex.nfclock.NFClockApplication
import io.github.fellenex.nfclock.domain.DomainConfig
import io.github.fellenex.nfclock.domain.alarms.AlarmConfig
import java.time.Duration

/** The app with shorter times, so that device tests need not wait for the real ones. */
class DeviceTestApplication : NFClockApplication() {
    override val config = AppConfig(
        DomainConfig(
            alarm = AlarmConfig(
                // Long enough for a slow emulator to open the ringing screen and press its button.
                ringFor = Duration.ofSeconds(15),
                checkEvery = Duration.ofSeconds(5),
            ),
        ),
    )
}
