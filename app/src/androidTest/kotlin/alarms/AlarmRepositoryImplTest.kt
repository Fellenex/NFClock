package io.github.fellenex.nfclock.alarms

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSchedule
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSession
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.domain.alarms.data.AlarmState
import io.github.fellenex.nfclock.domain.alarms.data.SilencingStyle
import io.github.fellenex.nfclock.domain.clock.LastTrustedClock
import io.github.fellenex.nfclock.storage.AlarmDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** Alarms in a real database, which is kept in memory. */
@RunWith(AndroidJUnit4::class)
class AlarmRepositoryImplTest {
    private val database = Room
        .inMemoryDatabaseBuilder<AlarmDatabase>(ApplicationProvider.getApplicationContext<Context>())
        .setDriver(AndroidSQLiteDriver())
        .build()
    private val repository = AlarmRepositoryImpl(database.alarmDao())
    private val set = AlarmSet(
        id = 1,
        schedule = AlarmSchedule.Classic(LocalTime.of(7, 0), 10),
        silencing = SilencingStyle.ScreenTap,
        soundIds = listOf(2, 1),
    )
    private val session =
        AlarmSession(1, LocalDate.of(2027, 3, 3), Instant.ofEpochMilli(1), AlarmSession.State.SILENCED)
    private val state = AlarmState(
        listOf(set, set.copy(id = 2)),
        listOf(session),
        LastTrustedClock(Instant.ofEpochMilli(1), Duration.ofMillis(2), 3, ZoneOffset.UTC),
    )

    @After
    fun close() = database.close()

    @Test
    fun startsEmpty() = runBlocking {
        assertEquals(AlarmState(), repository.load())
    }

    @Test
    fun loadsWhatWasSavedLast() = runBlocking {
        repository.save(state)
        assertEquals(state, repository.load())
        val later = state.copy(sets = listOf(set), lastTrustedClock = state.lastTrustedClock?.copy(bootCount = 4))
        repository.save(later)
        assertEquals(later, repository.load())
    }

    @Test
    fun aFailedSaveChangesNothing() = runBlocking {
        repository.save(state)
        // Two sets cannot have the same id.
        val failure = runCatching { repository.save(state.copy(sets = listOf(set, set))) }
        assertTrue(failure.isFailure)
        assertEquals(state, repository.load())
    }
}
