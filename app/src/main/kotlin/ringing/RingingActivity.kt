package io.github.fellenex.nfclock.ringing

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.fellenex.nfclock.NFClockApplication
import io.github.fellenex.nfclock.ui.NFClockTheme
import io.github.fellenex.nfclock.ui.RingingScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The screen that appears over the lock screen while an alarm rings. It closes itself when the session ends. */
class RingingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        enableEdgeToEdge()
        // Leaving does not stop the alarm, and coming back must not need a new screen.
        onBackPressedDispatcher.addCallback(this) { moveTaskToBack(true) }

        val container = (application as NFClockApplication).container
        lifecycleScope.launch {
            container.engine.overview.first { it.activeSession == null }
            finishAndRemoveTask()
        }
        setContent {
            val overview by container.engine.overview.collectAsStateWithLifecycle(initialValue = null)
            val session = overview?.activeSession
            NFClockTheme {
                if (session != null) {
                    RingingScreen(
                        name = overview?.activeSet?.name.orEmpty(),
                        clockReader = container.clockReader,
                        onSilence = { container.scope.launch { container.engine.silence(session.key) } },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val container = (application as NFClockApplication).container
        container.scope.launch { container.engine.reconcile() }
    }

    private fun showOverLockScreen() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
    }
}
