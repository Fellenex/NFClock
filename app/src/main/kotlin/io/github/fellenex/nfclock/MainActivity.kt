package io.github.fellenex.nfclock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.fellenex.nfclock.ui.HomeScreen
import io.github.fellenex.nfclock.ui.NFClockTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NFClockTheme {
                HomeScreen()
            }
        }
    }
}
