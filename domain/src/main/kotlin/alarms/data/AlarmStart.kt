package io.github.fellenex.nfclock.domain.alarms.data

import java.time.Instant
import java.time.LocalDate

/** One start of an alarm set: the date it belongs to, and the moment it begins. */
data class AlarmStart(val date: LocalDate, val at: Instant)
