package io.github.fellenex.nfclock.domain.data

data class MathProblem(val left: Int, val operator: Operator, val right: Int) {
    val answer: Int
        get() = when (operator) {
            Operator.PLUS -> left + right
            Operator.TIMES -> left * right
        }

    enum class Operator(val symbol: String) { PLUS("+"), TIMES("×") }

    override fun toString() = "$left ${operator.symbol} $right"
}
