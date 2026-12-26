package io.github.fellenex.nfclock.ringing

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fellenex.nfclock.R
import io.github.fellenex.nfclock.domain.clock.ClockReader
import io.github.fellenex.nfclock.ui.rememberCurrentClock
import java.util.Date

/** Shows the time, which alarm is ringing and how to silence it. */
@Composable
fun RingingScreen(name: String, clockReader: ClockReader, onSilence: () -> Unit) {
    val clock by rememberCurrentClock(clockReader)
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    DateFormat.getTimeFormat(LocalContext.current).format(Date.from(clock.now)),
                    style = MaterialTheme.typography.displayLarge,
                )
                Text(
                    name.ifEmpty { stringResource(R.string.alarm) },
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.how_to_silence), style = MaterialTheme.typography.bodyLarge)
                Button(onSilence, Modifier.fillMaxWidth().heightIn(min = 120.dp)) {
                    Text(stringResource(R.string.stop_alarm), style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
    }
}
