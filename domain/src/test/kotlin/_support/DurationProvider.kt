package io.github.fellenex.nfclock.domain._support

import java.time.Duration

val Int.minutes: Duration get() = Duration.ofMinutes(toLong())
val Int.seconds: Duration get() = Duration.ofSeconds(toLong())
val Int.hours: Duration get() = Duration.ofHours(toLong())
