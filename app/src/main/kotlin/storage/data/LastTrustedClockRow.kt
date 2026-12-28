package io.github.fellenex.nfclock.storage.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import io.github.fellenex.nfclock.domain.clock.LastTrustedClock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** The [LastTrustedClock]. The table has at most one row. */
@Entity(tableName = "last_trusted_clock")
data class LastTrustedClockRow(
    /** In milliseconds since 1970. */
    @PrimaryKey val time: Long,
    /** In milliseconds. */
    @ColumnInfo(name = "clock_offset") val clockOffset: Long,
    @ColumnInfo(name = "boot_count") val bootCount: Int,
    /** Such as America/Toronto. */
    @ColumnInfo(name = "time_zone") val timeZone: String,
) {
    constructor(clock: LastTrustedClock) : this(
        time = clock.time.toEpochMilli(),
        clockOffset = clock.clockOffset.toMillis(),
        bootCount = clock.bootCount,
        timeZone = clock.zone.id,
    )

    fun toLastTrustedClock() = LastTrustedClock(
        time = Instant.ofEpochMilli(time),
        clockOffset = Duration.ofMillis(clockOffset),
        bootCount = bootCount,
        zone = ZoneId.of(timeZone),
    )
}
