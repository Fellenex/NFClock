package io.github.fellenex.nfclock.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.fellenex.nfclock.R
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSchedule
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.time.temporal.WeekFields

/**
 * The form for creating or changing a Classic alarm.
 *
 * @param set what the form starts with
 * @param onDelete null for a new alarm
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditScreen(
    set: AlarmSet,
    snackbar: SnackbarHostState,
    onSave: (AlarmSet) -> Unit,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit,
) {
    val time = rememberTimePickerState(
        set.schedule.start.hour,
        set.schedule.start.minute,
        DateFormat.is24HourFormat(LocalContext.current),
    )
    var name by rememberSaveable { mutableStateOf(set.name) }
    var days by rememberSaveable { mutableStateOf(set.days.toList()) }
    var vibrate by rememberSaveable { mutableStateOf(set.vibrate) }
    var isAskingToDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (onDelete == null) R.string.new_alarm else R.string.edit_alarm)) },
                navigationIcon = { TextButton(onCancel) { Text(stringResource(R.string.cancel)) } },
                actions = {
                    if (onDelete != null) {
                        TextButton({ isAskingToDelete = true }) { Text(stringResource(R.string.delete_alarm)) }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Button(
                onClick = {
                    val start = LocalTime.of(time.hour, time.minute)
                    onSave(
                        set.copy(
                            schedule = AlarmSchedule.Classic(start, set.schedule.intervalMinutes),
                            name = name.trim(),
                            days = days.toSet(),
                            vibrate = vibrate,
                        ),
                    )
                },
                Modifier.navigationBarsPadding().imePadding().fillMaxWidth().padding(16.dp),
            ) {
                Text(stringResource(R.string.save_alarm), Modifier.padding(8.dp))
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TimePicker(time, Modifier.align(Alignment.CenterHorizontally))
            OutlinedTextField(
                name,
                { name = it },
                Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.name)) },
                singleLine = true,
            )
            Text(stringResource(R.string.days), style = MaterialTheme.typography.titleMedium)
            DayChips(days) { days = it }
            Text(
                stringResource(if (days.isEmpty()) R.string.no_days_hint else R.string.days_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                Modifier.fillMaxWidth().toggleable(vibrate, role = Role.Switch) { vibrate = it }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.vibrate), Modifier.weight(1f))
                Switch(vibrate, onCheckedChange = null)
            }
        }
    }

    if (isAskingToDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { isAskingToDelete = false },
            title = { Text(stringResource(R.string.delete_question)) },
            confirmButton = {
                TextButton({
                    isAskingToDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.delete_alarm)) }
            },
            dismissButton = { TextButton({ isAskingToDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayChips(selected: List<DayOfWeek>, onChange: (List<DayOfWeek>) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (0L..6L).map { firstDay.plus(it) }.forEach { day ->
            FilterChip(
                selected = day in selected,
                onClick = { onChange(if (day in selected) selected - day else selected + day) },
                label = { Text(day.getDisplayName(TextStyle.SHORT_STANDALONE, locale)) },
            )
        }
    }
}
