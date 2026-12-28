package io.github.fellenex.nfclock._support

import androidx.test.core.app.ApplicationProvider
import io.github.fellenex.nfclock.NFClockApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

/** Leaves no alarm behind for the next test. */
class AlarmCleanup : ExternalResource() {
    val container = ApplicationProvider.getApplicationContext<NFClockApplication>().container

    override fun before() = deleteAlarms()

    override fun after() = deleteAlarms()

    private fun deleteAlarms() = runBlocking {
        container.engine.reconcile()
        container.engine.overview.first().activeSession?.let { container.engine.silence(it.key) }
        container.engine.overview.first().sets.forEach { container.engine.delete(it.set.id) }
    }
}
