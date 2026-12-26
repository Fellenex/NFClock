package io.github.fellenex.nfclock.domain.mathPuzzles.data

/** One sum for the user to answer, such as `47 + 38`. */
data class PuzzleQuestion(val left: Int, val operator: PuzzleOperator, val right: Int) {
    val answer: Int
        get() = when (operator) {
            PuzzleOperator.PLUS -> left + right
            PuzzleOperator.TIMES -> left * right
        }

    override fun toString() = "$left ${operator.symbol} $right"
}
