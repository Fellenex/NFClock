package io.github.fellenex.nfclock.alarms

import io.github.fellenex.nfclock.domain.alarms.AlarmRepository
import io.github.fellenex.nfclock.domain.alarms.data.AlarmState
import io.github.fellenex.nfclock.storage.AlarmDao
import io.github.fellenex.nfclock.storage.data.AlarmTables

/** Keeps alarms in the database. */
class AlarmRepositoryImpl(private val dao: AlarmDao) : AlarmRepository {
    override suspend fun load(): AlarmState = dao.load().toState()

    override suspend fun save(state: AlarmState) = dao.replaceWith(AlarmTables(state))
}
