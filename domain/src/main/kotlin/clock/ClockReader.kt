package io.github.fellenex.nfclock.domain.clock

/** Reads the phone's clocks. */
fun interface ClockReader {
    fun read(): PhoneClock
}
