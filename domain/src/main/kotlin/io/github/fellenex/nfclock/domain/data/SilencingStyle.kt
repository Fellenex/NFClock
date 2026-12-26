package io.github.fellenex.nfclock.domain.data

sealed interface SilencingStyle {
    data object ScreenTap : SilencingStyle
    data class MathPuzzle(val level: PuzzleLevel) : SilencingStyle
    data class NfcTap(val tagId: Long) : SilencingStyle
}
