package io.github.fellenex.nfclock.sounds

import android.net.Uri
import androidx.core.net.toUri
import io.github.fellenex.nfclock.R

/** Finds the sounds that alarms can play. For now, that is only the one that comes with the app. */
class SoundRepository(private val packageName: String) {
    fun bundledSound(): Uri = "android.resource://$packageName/${R.raw.bundled_alarm}".toUri()
}
