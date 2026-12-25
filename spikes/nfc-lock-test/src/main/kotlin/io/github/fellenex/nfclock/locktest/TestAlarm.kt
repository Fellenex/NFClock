package io.github.fellenex.nfclock.locktest

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

const val LOG_TAG = "NfcLockTest"
const val ALARM_DELAY_SECONDS = 15

private const val EXTRA_METHOD = "method"
private const val CHANNEL_ID = "alarm"
const val NOTIFICATION_ID = 1

/** The two ways an app can ask Android for tags while it is on screen. */
enum class ReadMethod(val label: String) {
    READER_MODE("Reader mode"),
    FOREGROUND_DISPATCH("Foreground dispatch"),
}

fun Intent.putReadMethod(method: ReadMethod): Intent = putExtra(EXTRA_METHOD, method.name)

fun Intent.readMethod(): ReadMethod =
    getStringExtra(EXTRA_METHOD)?.let(ReadMethod::valueOf) ?: ReadMethod.READER_MODE

/** Uses the same calls a real alarm would, so the test covers the real path to the screen. */
fun scheduleTestAlarm(context: Context, method: ReadMethod) {
    val fire = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, AlarmReceiver::class.java).putReadMethod(method),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val open = PendingIntent.getActivity(
        context,
        1,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val at = System.currentTimeMillis() + ALARM_DELAY_SECONDS * 1000L
    context.getSystemService(AlarmManager::class.java)
        .setAlarmClock(AlarmManager.AlarmClockInfo(at, open), fire)
    Log.i(LOG_TAG, "Alarm set, ${method.label}, in $ALARM_DELAY_SECONDS s")
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val method = intent.readMethod()
        Log.i(LOG_TAG, "Alarm fired, ${method.label}")

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Test alarm", NotificationManager.IMPORTANCE_HIGH),
        )
        val ringing = PendingIntent.getActivity(
            context,
            2,
            Intent(context, RingingActivity::class.java)
                .putReadMethod(method)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("NFC Lock Test")
                .setContentText("Tap to open the test screen")
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(ringing)
                .setFullScreenIntent(ringing, true)
                .build(),
        )
    }
}

/** Finished test runs, newest first, kept so they can be read after unlocking. */
class Results(context: Context) {
    private val preferences = context.getSharedPreferences("results", Context.MODE_PRIVATE)

    val text: String
        get() = preferences.getString(KEY, "").orEmpty()

    fun add(entry: String) {
        Log.i(LOG_TAG, "RESULT\n$entry")
        preferences.edit().putString(KEY, "$entry\n\n$text".trim()).commit()
    }

    fun clear() = preferences.edit().remove(KEY).apply()

    private companion object {
        const val KEY = "text"
    }
}
