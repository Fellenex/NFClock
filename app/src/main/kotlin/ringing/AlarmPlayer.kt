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
import io.github.fellenex.nfclock.domain.alarms.AlarmConfig
import io.github.fellenex.nfclock.domain.alarms.data.RingingAlarm
import io.github.fellenex.nfclock.sounds.SoundRepository

/** Plays an alarm's sound and vibrates. */
class AlarmPlayer(
    private val context: Context,
    private val audioManager: AudioManager,
    private val vibrator: Vibrator,
    private val sounds: SoundRepository,
    private val alarmConfig: AlarmConfig,
    private val ringingConfig: RingingConfig,
) {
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
        val volume = alarm.volume(inCall, alarmConfig)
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
        val session = audioManager.generateAudioSessionId()
        val sound = MediaPlayer.create(context, sounds.bundledSound(), null, alarmAudio, session)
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
        val waitOnOff = longArrayOf(0, ringingConfig.vibrateFor.toMillis(), ringingConfig.vibrationPause.toMillis())
        val repeated = VibrationEffect.createWaveform(waitOnOff, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val alarm = VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM)
            vibrator.vibrate(repeated, alarm)
        } else {
            // Android 13 replaced this with the call above, which older versions do not have.
            @Suppress("DEPRECATION")
            vibrator.vibrate(repeated, alarmAudio)
        }
    }
}
