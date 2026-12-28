package io.github.fellenex.nfclock

import android.app.Application

/** Holds the classes that last as long as the app does. */
open class NFClockApplication : Application() {
    /** Device tests replace this with shorter times. */
    protected open val config = AppConfig()

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, config)
    }
}
