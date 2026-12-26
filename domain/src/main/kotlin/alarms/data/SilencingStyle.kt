package io.github.fellenex.nfclock.domain.alarms.data

import io.github.fellenex.nfclock.domain.mathPuzzles.data.PuzzleLevel

/** What the user has to do to silence an alarm. */
sealed interface SilencingStyle {
    /** Tap a button. */
    data object ScreenTap : SilencingStyle

    /** Solve a math puzzle. */
    data class MathPuzzle(val level: PuzzleLevel) : SilencingStyle

    /** Tap the phone on a registered tag. */
    data class NfcTap(val tagId: Long) : SilencingStyle
}
