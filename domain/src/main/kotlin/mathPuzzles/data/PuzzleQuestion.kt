package io.github.fellenex.nfclock.domain.mathPuzzles.data

/** One sum for the user to answer, such as `47 + 38`. */
data class PuzzleQuestion(val left: Int, val operator: Operator, val right: Int) {
    val answer: Int
        get() = when (operator) {
            Operator.PLUS -> left + right
            Operator.TIMES -> left * right
        }

    /** What to do with the two numbers. */
    enum class Operator(val symbol: String) { PLUS("+"), TIMES("×") }

    override fun toString() = "$left ${operator.symbol} $right"
}
