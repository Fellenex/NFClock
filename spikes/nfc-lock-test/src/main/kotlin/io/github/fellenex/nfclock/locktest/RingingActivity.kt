package io.github.fellenex.nfclock.locktest

import android.app.Activity
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Color
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.WindowManager
import android.widget.TextView
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Stands in for the ringing screen and records whether tags are read before and after unlocking. */
class RingingActivity : Activity() {

    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }
    private val nfc: NfcAdapter? by lazy { NfcAdapter.getDefaultAdapter(this) }
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var method: ReadMethod
    private lateinit var status: TextView
    private lateinit var events: TextView

    private var shownAt = 0L
    private var startedLocked = false
    private var wasLocked = false
    private var firstReadLocked: String? = null
    private var firstReadUnlocked: String? = null
    private var unlockedAfter: String? = null
    private var tagDetails: String? = null
    private var saved = false

    private val watchLock = object : Runnable {
        override fun run() {
            val locked = keyguard.isKeyguardLocked
            if (wasLocked && !locked) {
                unlockedAfter = unlockedAfter ?: elapsed()
                log("Phone unlocked")
            } else if (!wasLocked && locked) {
                log("Phone locked")
            }
            wasLocked = locked
            showStatus()
            handler.postDelayed(this, 200)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()

        method = intent.readMethod()
        shownAt = SystemClock.elapsedRealtime()
        startedLocked = keyguard.isKeyguardLocked
        wasLocked = startedLocked

        setContentView(
            screen {
                status = text("", 28f)
                text(
                    "1. While this says LOCKED, hold the tag against the back of the phone " +
                        "for 10 seconds. Move it around slowly.\n" +
                        "2. Press Unlock and unlock the phone.\n" +
                        "3. Hold the tag there again.\n" +
                        "4. Press Finish.",
                    18f,
                )
                button("Unlock") { unlock() }
                button("Finish") { finish() }
                events = text("", 14f)
            },
        )
        log("Screen shown, ${method.label}, ${if (startedLocked) "locked" else "NOT locked"}")
        showStatus()
    }

    override fun onResume() {
        super.onResume()
        log("Resumed")
        startReading()
        handler.post(watchLock)
    }

    override fun onPause() {
        log("Paused")
        handler.removeCallbacks(watchLock)
        stopReading()
        super.onPause()
    }

    override fun onDestroy() {
        if (isFinishing) saveResult()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
        if (tag != null) onTag(tag)
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun startReading() {
        val adapter = nfc ?: return log("This phone has no NFC")
        if (!adapter.isEnabled) return log("NFC is switched off")
        when (method) {
            ReadMethod.READER_MODE -> adapter.enableReaderMode(
                this,
                { tag -> runOnUiThread { onTag(tag) } },
                NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or
                    NfcAdapter.FLAG_READER_NFC_V,
                null,
            )
            ReadMethod.FOREGROUND_DISPATCH -> adapter.enableForegroundDispatch(
                this,
                PendingIntent.getActivity(
                    this,
                    3,
                    Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag(),
                ),
                null,
                null,
            )
        }
    }

    private fun stopReading() {
        val adapter = nfc ?: return
        when (method) {
            ReadMethod.READER_MODE -> adapter.disableReaderMode(this)
            ReadMethod.FOREGROUND_DISPATCH -> adapter.disableForegroundDispatch(this)
        }
    }

    // Android adds the tag to this intent, so it has to be mutable.
    private fun mutableFlag() =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0

    private fun onTag(tag: Tag) {
        val locked = keyguard.isKeyguardLocked
        if (locked) {
            firstReadLocked = firstReadLocked ?: elapsed()
        } else {
            firstReadUnlocked = firstReadUnlocked ?: elapsed()
        }
        tagDetails = describe(tag)
        log("TAG READ while ${if (locked) "LOCKED" else "unlocked"}: $tagDetails")
        showStatus()
    }

    // The tag's ID is left out on purpose, in case someone tests with a bank or access card.
    private fun describe(tag: Tag): String {
        val types = tag.techList.joinToString { it.substringAfterLast('.') }
        val writable = Ndef.get(tag)?.isWritable ?: (NdefFormatable.get(tag) != null)
        return "$types, ${if (writable) "writable" else "not writable"}"
    }

    private fun unlock() {
        log("Unlock pressed")
        keyguard.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = log("Unlock succeeded")
                override fun onDismissCancelled() = log("Unlock cancelled")
                override fun onDismissError() = log("Unlock not needed or not possible")
            },
        )
    }

    private fun showStatus() {
        val locked = keyguard.isKeyguardLocked
        status.text = buildString {
            append(if (locked) "LOCKED" else "UNLOCKED")
            append("\nRead while locked: ${firstReadLocked ?: "no"}")
            append("\nRead while unlocked: ${firstReadUnlocked ?: "no"}")
        }
        status.setTextColor(if (locked) Color.rgb(255, 170, 60) else Color.rgb(90, 200, 120))
    }

    private fun saveResult() {
        if (saved) return
        saved = true
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        Results(this).add(
            """
            ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))}
            ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, ${method.label}
            Secure lock set: ${yesNo(keyguard.isDeviceSecure)}
            Started locked: ${yesNo(startedLocked)}
            Read while locked: ${firstReadLocked ?: "no"}
            Unlocked after: ${unlockedAfter ?: "not unlocked"}
            Read while unlocked: ${firstReadUnlocked ?: "no"}
            Tag: ${tagDetails ?: "none read"}
            """.trimIndent(),
        )
    }

    private fun log(message: String) {
        val line = "${elapsed()}  $message"
        Log.i(LOG_TAG, line)
        events.text = "$line\n${events.text}"
    }

    private fun elapsed() =
        String.format(Locale.ROOT, "%.1f s", (SystemClock.elapsedRealtime() - shownAt) / 1000.0)

    private fun yesNo(value: Boolean) = if (value) "yes" else "no"
}
