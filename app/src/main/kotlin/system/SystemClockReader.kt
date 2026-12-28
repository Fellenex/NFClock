package io.github.fellenex.nfclock.system

import android.content.ContentResolver
import android.os.SystemClock
import android.provider.Settings
import io.github.fellenex.nfclock.domain.clock.ClockReader
import io.github.fellenex.nfclock.domain.clock.PhoneClock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** Reads the clocks of this phone. */
class SystemClockReader(private val contentResolver: ContentResolver) : ClockReader {
    override fun read() = PhoneClock(
        now = Instant.ofEpochMilli(System.currentTimeMillis()),
        sinceBoot = Duration.ofMillis(SystemClock.elapsedRealtime()),
        bootCount = Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, 0),
        zone = ZoneId.systemDefault(),
    )
}
