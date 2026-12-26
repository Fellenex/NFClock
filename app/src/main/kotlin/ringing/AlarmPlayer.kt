package io.github.fellenex.nfclock.ringing

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import io.github.fellenex.nfclock.R
import io.github.fellenex.nfclock.domain.alarms.AlarmConfig
import io.github.fellenex.nfclock.domain.alarms.data.RingingAlarm

/** Plays an alarm's sound and vibrates. */
class AlarmPlayer(private val context: Context, private val config: AlarmConfig) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private val alarmAudio = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /** Asks other apps to pause. The alarm carries on even if one of them takes over the sound. */
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(alarmAudio)
        .setOnAudioFocusChangeListener {}
        .build()
    private var player: MediaPlayer? = null
    private var playing: RingingAlarm? = null
    private var isVibrating = false

    /** Starts the sound if it is not playing, and adjusts to a phone call starting or ending. Call it every second. */
    fun keepPlaying(alarm: RingingAlarm) {
        if (playing?.session != alarm.session || playing?.alarmNumber != alarm.alarmNumber) stopSound()
        playing = alarm
        val inCall = audioManager.mode == AudioManager.MODE_IN_CALL ||
            audioManager.mode == AudioManager.MODE_IN_COMMUNICATION
        if (player == null) player = startSound()
        val volume = alarm.volume(inCall, config)
        player?.setVolume(volume, volume)

        val shouldVibrate = alarm.shouldVibrate(inCall)
        if (shouldVibrate && !isVibrating) startVibrating()
        if (!shouldVibrate && isVibrating) vibrator.cancel()
        isVibrating = shouldVibrate
    }

    fun stop() {
        stopSound()
        vibrator.cancel()
        isVibrating = false
        audioManager.abandonAudioFocusRequest(focus)
    }

    /** Null if it failed. The next second tries again. */
    private fun startSound(): MediaPlayer? {
        audioManager.requestAudioFocus(focus)
        val sound = MediaPlayer.create(context, R.raw.bundled_alarm, alarmAudio, audioManager.generateAudioSessionId())
        sound?.apply {
            isLooping = true
            setOnErrorListener { _, _, _ ->
                stopSound()
                true
            }
            start()
        }
        return sound
    }

    private fun stopSound() {
        player?.release()
        player = null
    }

    private fun startVibrating() {
        val halfSecondOnAndOff = VibrationEffect.createWaveform(longArrayOf(0, 500, 500), 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val alarm = VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM)
            vibrator.vibrate(halfSecondOnAndOff, alarm)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(halfSecondOnAndOff, alarmAudio)
        }
    }
}
