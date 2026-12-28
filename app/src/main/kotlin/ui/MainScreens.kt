package io.github.fellenex.nfclock.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.fellenex.nfclock.AppContainer
import io.github.fellenex.nfclock.R
import io.github.fellenex.nfclock.domain.alarms.AlarmConfig
import io.github.fellenex.nfclock.domain.alarms.data.AlarmRefusal
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSchedule
import io.github.fellenex.nfclock.domain.alarms.data.AlarmSet
import io.github.fellenex.nfclock.domain.alarms.data.SilencingStyle
import io.github.fellenex.nfclock.domain.restrictions.data.AlarmRestriction
import kotlinx.coroutines.launch

/** The id that the form uses for an alarm that does not exist yet. */
private const val NEW_SET = 0L

/** The screens of the main window, and moving between them. */
@Composable
fun MainScreens(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = container.engine
    val snackbar = remember { SnackbarHostState() }
    val overview by engine.overview.collectAsStateWithLifecycle(initialValue = null)
    val sets = overview?.sets ?: return
    var editedSetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    var restrictions by remember { mutableStateOf(emptySet<AlarmRestriction>()) }
    LifecycleResumeEffect(sets) {
        // Coming back from Android's settings also resumes, so the card goes away once a problem is fixed.
        restrictions = container.phoneSettingsReader.read().restrictions(sets.map { it.set })
        onPauseOrDispose {}
    }
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val refusalTexts = AlarmRefusal.entries.associateWith { refusalText(it) }

    /** Ignores a second tap while the first is handled, so that it cannot create an alarm twice. */
    fun request(call: suspend () -> AlarmRefusal?, onDone: () -> Unit = {}) {
        if (isBusy) return
        isBusy = true
        scope.launch {
            val refusal = try {
                call()
            } finally {
                isBusy = false
            }
            if (refusal == null) onDone() else snackbar.showSnackbar(refusalTexts.getValue(refusal))
        }
    }

    val editedSet = when (val id = editedSetId) {
        null -> null
        NEW_SET -> newAlarmSet(container.config.domain.alarm)
        else -> sets.find { it.set.id == id }?.set
    }
    if (editedSet == null) {
        HomeScreen(
            sets = sets,
            restrictions = restrictions,
            clockReader = container.clockReader,
            snackbar = snackbar,
            onFix = { context.openSettings(container.phoneSettingsReader.settingsFor(it)) },
            onCreate = { editedSetId = NEW_SET },
            onEdit = { editedSetId = it.id },
            onSetEnabled = { set, enabled -> request({ engine.setEnabled(set.id, enabled) }) },
        )
    } else {
        val isNew = editedSet.id == NEW_SET
        BackHandler { editedSetId = null }
        EditScreen(
            set = editedSet,
            snackbar = snackbar,
            onSave = { set ->
                request({ if (isNew) engine.create(set) else engine.change(set) }) {
                    editedSetId = null
                    val isAllowed = container.phoneSettingsReader.read().notificationsAllowed
                    if (!isAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        // Shows nothing if the user has already refused twice. The warning card stays.
                        askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            },
            onDelete = if (isNew) null else ({ request({ engine.delete(editedSet.id) }) { editedSetId = null } }),
            onCancel = { editedSetId = null },
        )
    }
}

private fun newAlarmSet(config: AlarmConfig) = AlarmSet(
    id = NEW_SET,
    schedule = AlarmSchedule.Classic(config.defaultStart, config.defaultSnoozeMinutes),
    silencing = SilencingStyle.ScreenTap,
    soundIds = listOf(config.bundledSoundId),
)

/** Some phones leave out some of the pages. */
private fun Context.openSettings(page: Intent) = try {
    startActivity(page)
} catch (_: ActivityNotFoundException) {
    startActivity(Intent(Settings.ACTION_SETTINGS))
}

@Composable
private fun refusalText(refusal: AlarmRefusal) = stringResource(
    when (refusal) {
        AlarmRefusal.SET_IS_ACTIVE -> R.string.refused_active
        AlarmRefusal.WOULD_TAKE_OVER -> R.string.refused_take_over
        AlarmRefusal.INVALID_SET -> R.string.refused_invalid
        AlarmRefusal.UNKNOWN_SET -> R.string.refused_deleted
        AlarmRefusal.SESSION_NOT_CURRENT, AlarmRefusal.NOT_ALLOWED -> R.string.refused_other
    },
)
