package io.github.fellenex.nfclock

import io.github.fellenex.nfclock.domain.DomainConfig
import io.github.fellenex.nfclock.domain.alarms.AlarmConfig
import io.github.fellenex.nfclock.ringing.RingingConfig
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Notices when its properties are reordered, and the values that are refused. */
class AppConfigTest {
    private val domain = DomainConfig(alarm = AlarmConfig(checkEvery = Duration.ofSeconds(2)))
    private val ringing = RingingConfig(stayAwakeFor = Duration.ofSeconds(3))

    @Test
    fun `the constructor takes its values in the expected order`() {
        assertEquals(AppConfig(domain = domain, ringing = ringing), AppConfig(domain, ringing))
    }

    @Test
    fun `the phone may not fall asleep before the next check`() {
        assertFailsWith<IllegalArgumentException> {
            AppConfig(domain, ringing.copy(stayAwakeFor = Duration.ofSeconds(2)))
        }
    }
}
