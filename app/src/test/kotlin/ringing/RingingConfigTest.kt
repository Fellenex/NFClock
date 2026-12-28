package io.github.fellenex.nfclock.ringing

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Notices when its properties are reordered, and the values that are refused. */
class RingingConfigTest {
    @Test
    fun `the constructor takes its values in the expected order`() {
        val byName = RingingConfig(
            startWithin = Duration.ofSeconds(1),
            stayAwakeFor = Duration.ofSeconds(2),
            updateEvery = Duration.ofSeconds(3),
            vibrateFor = Duration.ofSeconds(4),
            vibrationPause = Duration.ofSeconds(5),
        )
        val byPosition = RingingConfig(
            Duration.ofSeconds(1),
            Duration.ofSeconds(2),
            Duration.ofSeconds(3),
            Duration.ofSeconds(4),
            Duration.ofSeconds(5),
        )
        assertEquals(byName, byPosition)
    }

    @Test
    fun `updates without a pause are refused`() {
        assertFailsWith<IllegalArgumentException> { RingingConfig(updateEvery = Duration.ZERO) }
    }
}
