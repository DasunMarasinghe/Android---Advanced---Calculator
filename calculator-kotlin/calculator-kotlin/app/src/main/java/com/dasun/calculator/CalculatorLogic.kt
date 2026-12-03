package com.dasun.calculator

import java.math.BigDecimal

/** Everything the screen needs to draw itself. */
data class CalcState(
    /** What the user has typed, e.g. "12×3+4". Uses the display symbols + − × ÷. */
    val expression: String = "",
    /** Big result line: a live preview while typing, the final answer after "=", or an error. */
    val result: String = "",
    val isError: Boolean = false,
    /** True right after "=" so the next key knows whether to start fresh or continue. */
    val justEvaluated: Boolean = false,
    /** Exact value of the last answer, used when the user continues with an operator. */
    val lastValue: BigDecimal? = null,
)

/** Every button press is one of these. */
sealed interface CalcAction {
    data class Digit(val digit: Int) : CalcAction
    data class Operator(val symbol: Char) : CalcAction
    data object Decimal : CalcAction
    data object Clear : CalcAction
    data object Delete : CalcAction
    data object Equals : CalcAction
}

object CalculatorLogic {

    const val PLUS = '+'
    const val MINUS = '−'
    const val TIMES = '×'
    const val DIVIDE = '÷'
    val OPERATORS = setOf(PLUS, MINUS, TIMES, DIVIDE)

    private const val MAX_LENGTH = 100

    /** Pure function: old state + button press -> new state. Easy to unit test. */
    fun reduce(state: CalcState, action: CalcAction): CalcState = when (action) {
        is CalcAction.Digit -> withPreview(onDigit(state, action.digit))
        is CalcAction.Operator -> withPreview(onOperator(state, action.symbol))
        CalcAction.Decimal -> withPreview(onDecimal(state))
        CalcAction.Delete -> withPreview(onDelete(state))
        CalcAction.Clear -> CalcState()
        CalcAction.Equals -> onEquals(state)
    }

    // ---- key handlers -------------------------------------------------------------------

    private fun onDigit(state: CalcState, digit: Int): String {
        // After "=" or an error, typing a digit starts a new calculation.
        val base = if (state.justEvaluated) "" else state.expression
        if (base.length >= MAX_LENGTH) return base
        val segment = currentNumber(base)
        return if (segment == "0") base.dropLast(1) + digit // no leading zeros like "007"
        else base + digit
    }

    private fun onDecimal(state: CalcState): String {
        val base = if (state.justEvaluated) "" else state.expression
        if (base.length >= MAX_LENGTH) return base
        val segment = currentNumber(base)
        return when {
            '.' in segment -> base          // only one decimal point per number
            segment.isEmpty() -> base + "0."
            else -> "$base."
        }
    }

    private fun onOperator(state: CalcState, op: Char): String {
        // After "=", continue from the answer (e.g. "= 12" then "+" gives "12+").
        val base = when {
            state.justEvaluated && !state.isError && state.lastValue != null ->
                state.lastValue.stripTrailingZeros().toPlainString().replace('-', MINUS)
            state.justEvaluated -> ""
            else -> state.expression
        }
        if (base.length >= MAX_LENGTH) return base

        if (base.isEmpty()) return if (op == MINUS) "$MINUS" else ""

        val last = base.last()
        if (last !in OPERATORS) return base + op

        // Allow a negative number after × or ÷, e.g. "5×−3".
        if (op == MINUS && (last == TIMES || last == DIVIDE)) return base + op

        // Otherwise replace the operator(s) at the end, e.g. "5+" then "×" gives "5×".
        var trimmed = base.dropLast(1)
        if (trimmed.isNotEmpty() && trimmed.last() in OPERATORS) trimmed = trimmed.dropLast(1)
        return if (trimmed.isEmpty()) (if (op == MINUS) "$MINUS" else "") else trimmed + op
    }

    private fun onDelete(state: CalcState): String =
        if (state.justEvaluated) "" else state.expression.dropLast(1)

    private fun onEquals(state: CalcState): CalcState {
        val expression = trimTrailingOperators(state.expression)
        if (expression.isEmpty()) return state
        return when (val r = Evaluator.evaluate(expression)) {
            is EvalResult.Value -> CalcState(
                expression = expression,
                result = Evaluator.format(r.number),
                justEvaluated = true,
                lastValue = r.number,
            )
            is EvalResult.Error -> CalcState(
                expression = expression,
                result = r.message,
                isError = true,
                justEvaluated = true,
            )
        }
    }

    // ---- helpers ------------------------------------------------------------------------

    /** Shows a live answer under the expression while typing (only when there's an operation). */
    private fun withPreview(expression: String): CalcState {
        val evaluable = trimTrailingOperators(expression)
        val hasOperation = evaluable.drop(1).any { it in OPERATORS }
        val preview = if (hasOperation) {
            (Evaluator.evaluate(evaluable) as? EvalResult.Value)?.let { Evaluator.format(it.number) } ?: ""
        } else ""
        return CalcState(expression = expression, result = preview)
    }

    /** The number currently being typed: everything after the last operator. */
    private fun currentNumber(expression: String): String =
        expression.takeLastWhile { it !in OPERATORS }

    /** "12+" -> "12" and "5." -> "5", so unfinished input can still be evaluated. */
    private fun trimTrailingOperators(expression: String): String =
        expression.trimEnd { it in OPERATORS || it == '.' }
}
