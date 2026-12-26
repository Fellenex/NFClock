package io.github.fellenex.nfclock.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import androidx.core.net.toUri
import io.github.fellenex.nfclock.R

/** The kinds of notification, which the user can set up separately in Android's settings. */
class NotificationChannels(private val context: Context) {
    /** Silent, because RingingService plays the sound. */
    val ringing = "ringing"

    /** Plays the alarm sound itself, for when RingingService cannot start. */
    val ringingWithSound = "ringing_with_sound"
    val missed = "missed"

    fun create() {
        val alarmAudio = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        val sound = "android.resource://${context.packageName}/${R.raw.bundled_alarm}".toUri()
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                channel(ringing, R.string.channel_ringing, NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(null, null)
                },
                channel(ringingWithSound, R.string.channel_ringing_with_sound, NotificationManager.IMPORTANCE_HIGH)
                    .apply {
                        setSound(sound, alarmAudio)
                        enableVibration(true)
                    },
                channel(missed, R.string.channel_missed, NotificationManager.IMPORTANCE_DEFAULT),
            ),
        )
    }

    private fun channel(id: String, name: Int, importance: Int) =
        NotificationChannel(id, context.getString(name), importance)
}
