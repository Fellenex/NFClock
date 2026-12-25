package io.github.fellenex.nfclock.locktest

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.provider.Settings

/** Checks the phone is ready, starts a test and lists finished runs. */
class MainActivity : Activity() {

    private var askedForNotifications = false

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        render()
    }

    private fun render(notice: String? = null) {
        val results = Results(this)
        setContentView(
            screen {
                text("NFC Lock Test", 28f)
                if (notice != null) text(notice, 22f)

                if (NfcAdapter.getDefaultAdapter(this@MainActivity) == null) {
                    text("This phone has no NFC, so it cannot read any tag.", 18f)
                }

                val problems = problems()
                if (problems.isEmpty()) {
                    text("Ready. Pick a method, then lock the phone straight away.", 18f)
                    ReadMethod.entries.forEach { method ->
                        button("Test: ${method.label}") {
                            scheduleTestAlarm(this@MainActivity, method)
                            render("LOCK THE PHONE NOW. The test screen appears in $ALARM_DELAY_SECONDS seconds.")
                        }
                    }
                } else {
                    text("Fix these first:", 18f)
                    problems.forEach { (label, fix) -> button(label, fix) }
                }

                text("\nResults", 22f)
                text(results.text.ifEmpty { "None yet" }, 14f, selectable = true)
                if (results.text.isNotEmpty()) {
                    button("Clear results") {
                        results.clear()
                        render()
                    }
                }
            },
        )
    }

    private fun problems(): List<Pair<String, () -> Unit>> = buildList {
        val nfc = NfcAdapter.getDefaultAdapter(this@MainActivity)
        val notifications = getSystemService(NotificationManager::class.java)
        val app = Uri.parse("package:$packageName")

        // No early exit without NFC: the alarm and lock screen parts can still be tried.
        if (nfc != null && !nfc.isEnabled) {
            add("Turn on NFC" to { open(Intent(Settings.ACTION_NFC_SETTINGS)) })
        }
        if (!getSystemService(KeyguardManager::class.java).isDeviceSecure) {
            add("Set a PIN, pattern or password" to { open(Intent(Settings.ACTION_SECURITY_SETTINGS)) })
        }
        if (!notifications.areNotificationsEnabled()) {
            add("Allow notifications" to { askForNotifications() })
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            !notifications.canUseFullScreenIntent()
        ) {
            add("Allow full-screen alerts" to {
                open(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, app))
            })
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        ) {
            add("Allow alarms" to { open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app)) })
        }
    }

    // Android stops showing the prompt once it has been refused, so a second tap opens settings.
    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedForNotifications) {
            askedForNotifications = true
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        } else {
            open(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
        }
    }

    private fun open(intent: Intent) = startActivity(intent)
}
