package io.github.fellenex.nfclock.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.fellenex.nfclock.domain.clock.ClockReader
import io.github.fellenex.nfclock.domain.clock.PhoneClock
import kotlinx.coroutines.delay

/** The time to show, which changes as each minute begins. */
@Composable
fun rememberCurrentClock(clockReader: ClockReader): State<PhoneClock> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(clockReader.read(), clockReader, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = clockReader.read()
                delay(60_000 - value.now.toEpochMilli() % 60_000)
            }
        }
    }
}
