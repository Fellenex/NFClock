package io.github.fellenex.nfclock.domain.alarms.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** Notices when a style is added, removed or renamed. */
class SilencingStyleTest {
    @Test
    fun `these are all the styles`() {
        val styles = SilencingStyle::class.java.permittedSubclasses.map { it.simpleName }
        assertEquals(setOf("ScreenTap", "MathPuzzle", "NfcTap"), styles.toSet())
    }
}
