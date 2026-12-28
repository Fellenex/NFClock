package io.github.fellenex.nfclock.ui

import android.text.format.DateFormat
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import io.github.fellenex.nfclock.R
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSetStatus
import io.github.fellenex.nfclock.domain.clock.ClockReader
import io.github.fellenex.nfclock.domain.clock.PhoneClock
import io.github.fellenex.nfclock.domain.restrictions.data.AlarmRestriction
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Date

/** The current time, the alarm sets, and anything that would stop them from working. */
@Composable
fun HomeScreen(
    sets: List<AlarmSetStatus>,
    restrictions: Set<AlarmRestriction>,
    clockReader: ClockReader,
    snackbar: SnackbarHostState,
    onFix: (AlarmRestriction) -> Unit,
    onCreate: () -> Unit,
    onEdit: (AlarmSet) -> Unit,
    onSetEnabled: (AlarmSet, Boolean) -> Unit,
) {
    val clock by rememberCurrentClock(clockReader)
    LightStatusBarIcons()
    Scaffold(
        topBar = { ClockHeader(clock) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Button(onCreate, Modifier.navigationBarsPadding().fillMaxWidth().padding(16.dp)) {
                Text(stringResource(R.string.create_alarm), Modifier.padding(8.dp))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (restrictions.isNotEmpty()) WarningCard(restrictions, onFix)
            if (sets.isEmpty()) {
                NoAlarms()
            } else {
                LazyColumn {
                    items(sets, key = { it.set.id }) { status ->
                        AlarmSetRow(status, clock, { onEdit(status.set) }, { onSetEnabled(status.set, it) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockHeader(clock: PhoneClock) {
    val context = LocalContext.current
    val now = Date.from(clock.now)
    Surface(color = MaterialTheme.colorScheme.primaryContainer) {
        Column(
            Modifier.fillMaxWidth().statusBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(DateFormat.getTimeFormat(context).format(now), style = MaterialTheme.typography.displayMedium)
            Text(DateFormat.getLongDateFormat(context).format(now), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** The header is dark in both themes. Other screens keep the theme's own icons. */
@Composable
private fun LightStatusBarIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val before = bars.isAppearanceLightStatusBars
        bars.isAppearanceLightStatusBars = false
        onDispose { bars.isAppearanceLightStatusBars = before }
    }
}

@Composable
private fun NoAlarms() {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.no_alarms), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.no_alarms_hint), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun WarningCard(restrictions: Set<AlarmRestriction>, onFix: (AlarmRestriction) -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.warnings_title), style = MaterialTheme.typography.titleMedium)
            restrictions.forEach { restriction ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(warningText(restriction), Modifier.weight(1f))
                    TextButton({ onFix(restriction) }) { Text(stringResource(R.string.fix)) }
                }
            }
        }
    }
}

@Composable
private fun AlarmSetRow(
    status: AlarmSetStatus,
    clock: PhoneClock,
    onEdit: () -> Unit,
    onSetEnabled: (Boolean) -> Unit,
) {
    val set = status.set
    val start = timeText(set.schedule.start)
    val switchDescription = stringResource(R.string.alarm_switch, start)
    Row(
        Modifier.clickable(onClick = onEdit).padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(start, style = MaterialTheme.typography.headlineMedium)
            if (set.name.isNotEmpty()) Text(set.name, color = MaterialTheme.colorScheme.primary)
            Text(daysText(set), style = MaterialTheme.typography.bodyMedium)
            Text(nextStartText(status, clock), style = MaterialTheme.typography.bodyMedium)
        }
        Switch(set.enabled, onSetEnabled, Modifier.semantics { contentDescription = switchDescription })
    }
}

@Composable
private fun timeText(time: LocalTime): String {
    // On a fixed day, because a day when the clocks change may not have this time.
    val calendar = Calendar.getInstance().apply { set(2000, Calendar.JANUARY, 1, time.hour, time.minute, 0) }
    return DateFormat.getTimeFormat(LocalContext.current).format(calendar.time)
}

@Composable
private fun daysText(set: AlarmSet): String {
    val locale = LocalConfiguration.current.locales[0]
    if (set.days.isEmpty() || set.days.size == 7) return stringResource(R.string.every_day)
    return set.days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT_STANDALONE, locale) }
}

@Composable
private fun nextStartText(status: AlarmSetStatus, clock: PhoneClock): String {
    val next = status.nextStart?.atZone(clock.zone) ?: return stringResource(R.string.alarm_off)
    val locale = LocalConfiguration.current.locales[0]
    return when (status.daysUntilNextStart(clock)) {
        0L -> stringResource(R.string.rings_today)
        1L -> stringResource(R.string.rings_tomorrow)
        in 2L..6L -> stringResource(
            R.string.rings_on,
            next.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale),
        )
        else -> stringResource(
            R.string.rings_on,
            next.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEE d MMMM"), locale)),
        )
    }
}

@Composable
private fun warningText(restriction: AlarmRestriction) = stringResource(
    when (restriction) {
        AlarmRestriction.NOTIFICATIONS_OFF -> R.string.warning_notifications
        AlarmRestriction.RINGING_NOTIFICATIONS_SILENT -> R.string.warning_ringing_notifications
        AlarmRestriction.EXACT_ALARMS_OFF -> R.string.warning_exact_alarms
        AlarmRestriction.FULL_SCREEN_ALERTS_OFF -> R.string.warning_full_screen
        AlarmRestriction.BATTERY_USE_RESTRICTED -> R.string.warning_battery
        AlarmRestriction.DO_NOT_DISTURB_SILENCES_ALARMS -> R.string.warning_do_not_disturb
    },
)
