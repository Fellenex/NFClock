package io.github.fellenex.nfclock

import android.app.Application

/** Holds the classes that last as long as the app does. */
class NFClockApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
