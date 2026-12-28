package io.github.fellenex.nfclock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.fellenex.nfclock.ringing.RingingActivity
import io.github.fellenex.nfclock.ui.MainScreens
import io.github.fellenex.nfclock.ui.NFClockTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The app's main window. While an alarm is in progress, it shows the ringing screen instead. */
class MainActivity : ComponentActivity() {
    private val container get() = (application as NFClockApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                container.engine.overview.map { it.activeSession != null }.distinctUntilChanged().collect { isActive ->
                    if (isActive) startActivity(Intent(this@MainActivity, RingingActivity::class.java))
                }
            }
        }
        setContent {
            NFClockTheme {
                MainScreens(container)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        container.scope.launch { container.engine.reconcile() }
    }
}
