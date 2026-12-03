package com.dasun.calculator

import java.math.BigDecimal

data class HistoryItem(
    val expression: String,
    val result: String
)

/** Everything the screen needs to draw itself. */
data class CalcState(
    val appMode: AppMode = AppMode.STANDARD,

    // Standard & Scientific Calculator State
    val expression: String = "",
    val result: String = "",
    val isError: Boolean = false,
    val justEvaluated: Boolean = false,
    val lastValue: BigDecimal? = null,
    val history: List<HistoryItem> = emptyList(),

    // ICT Base Converter State
    val baseInput: String = "0",
    val selectedBase: BaseSystem = BaseSystem.DEC,
    val baseResult: BaseConversionResult = IctLogic.convertBase("0", BaseSystem.DEC),

    // ICT Data Storage State
    val storageInput: String = "1",
    val selectedStorageUnit: StorageUnit = StorageUnit.MB,
    val storageResult: StorageConversionResult = IctLogic.convertStorage("1", StorageUnit.MB)
)

/** Every button press is one of these. */
sealed interface CalcAction {
    data class SwitchMode(val mode: AppMode) : CalcAction

    // Standard & Scientific Actions
    data class Digit(val digit: Int) : CalcAction
    data class Operator(val symbol: Char) : CalcAction
    data class TextSymbol(val text: String) : CalcAction
    data object Decimal : CalcAction
    data object Clear : CalcAction
    data object Delete : CalcAction
    data object Equals : CalcAction
    data class UseHistoryItem(val item: HistoryItem) : CalcAction
    data object ClearHistory : CalcAction

    // Base Converter Actions
    data class SelectBase(val base: BaseSystem) : CalcAction
    data class BaseDigit(val char: Char) : CalcAction
    data object BaseClear : CalcAction
    data object BaseDelete : CalcAction

    // Storage Converter Actions
    data class SelectStorageUnit(val unit: StorageUnit) : CalcAction
    data class StorageDigit(val digit: Int) : CalcAction
    data object StorageDecimal : CalcAction
    data object StorageClear : CalcAction
    data object StorageDelete : CalcAction
}

object CalculatorLogic {

    const val PLUS = '+'
    const val MINUS = '−'
    const val TIMES = '×'
    const val DIVIDE = '÷'
    val OPERATORS = setOf(PLUS, MINUS, TIMES, DIVIDE)

    private const val MAX_LENGTH = 100

    fun reduce(state: CalcState, action: CalcAction): CalcState = when (action) {
        is CalcAction.SwitchMode -> state.copy(appMode = action.mode)

        // Standard & Scientific Mode Actions
        is CalcAction.Digit -> state.withPreview(onDigit(state, action.digit))
        is CalcAction.Operator -> state.withPreview(onOperator(state, action.symbol))
        is CalcAction.TextSymbol -> state.withPreview(onTextSymbol(state, action.text))
        CalcAction.Decimal -> state.withPreview(onDecimal(state))
        CalcAction.Delete -> state.withPreview(onDelete(state))
        CalcAction.Clear -> state.copy(expression = "", result = "", isError = false, justEvaluated = false, lastValue = null)
        CalcAction.Equals -> onEquals(state)
        is CalcAction.UseHistoryItem -> state.copy(
            expression = action.item.expression,
            result = action.item.result,
            justEvaluated = true
        )
        CalcAction.ClearHistory -> state.copy(history = emptyList())

        // Base Converter Actions
        is CalcAction.SelectBase -> {
            val newRes = IctLogic.convertBase(state.baseInput, action.base)
            state.copy(selectedBase = action.base, baseResult = newRes)
        }
        is CalcAction.BaseDigit -> {
            val char = action.char.uppercaseChar()
            if (!IctLogic.isValidDigitForBase(char, state.selectedBase)) state
            else {
                val newRaw = if (state.baseInput == "0") char.toString() else state.baseInput + char
                val newRes = IctLogic.convertBase(newRaw, state.selectedBase)
                state.copy(baseInput = newRaw, baseResult = newRes)
            }
        }
        CalcAction.BaseClear -> {
            state.copy(baseInput = "0", baseResult = IctLogic.convertBase("0", state.selectedBase))
        }
        CalcAction.BaseDelete -> {
            val newRaw = if (state.baseInput.length <= 1) "0" else state.baseInput.dropLast(1)
            val newRes = IctLogic.convertBase(newRaw, state.selectedBase)
            state.copy(baseInput = newRaw, baseResult = newRes)
        }

        // Storage Converter Actions
        is CalcAction.SelectStorageUnit -> {
            val newRes = IctLogic.convertStorage(state.storageInput, action.unit)
            state.copy(selectedStorageUnit = action.unit, storageResult = newRes)
        }
        is CalcAction.StorageDigit -> {
            val newRaw = if (state.storageInput == "0") action.digit.toString() else state.storageInput + action.digit
            val newRes = IctLogic.convertStorage(newRaw, state.selectedStorageUnit)
            state.copy(storageInput = newRaw, storageResult = newRes)
        }
        CalcAction.StorageDecimal -> {
            if ("." in state.storageInput) state
            else {
                val newRaw = if (state.storageInput.isEmpty()) "0." else "${state.storageInput}."
                val newRes = IctLogic.convertStorage(newRaw, state.selectedStorageUnit)
                state.copy(storageInput = newRaw, storageResult = newRes)
            }
        }
        CalcAction.StorageClear -> {
            state.copy(storageInput = "0", storageResult = IctLogic.convertStorage("0", state.selectedStorageUnit))
        }
        CalcAction.StorageDelete -> {
            val newRaw = if (state.storageInput.length <= 1) "0" else state.storageInput.dropLast(1)
            val newRes = IctLogic.convertStorage(newRaw, state.selectedStorageUnit)
            state.copy(storageInput = newRaw, storageResult = newRes)
        }
    }

    // ---- key handlers -------------------------------------------------------------------

    private fun onDigit(state: CalcState, digit: Int): String {
        val base = if (state.justEvaluated) "" else state.expression
        if (base.length >= MAX_LENGTH) return base
        val segment = currentNumber(base)
        return if (segment == "0") base.dropLast(1) + digit
        else base + digit
    }

    private fun onTextSymbol(state: CalcState, text: String): String {
        val base = if (state.justEvaluated) "" else state.expression
        if (base.length >= MAX_LENGTH) return base
        return base + text
    }

    private fun onDecimal(state: CalcState): String {
        val base = if (state.justEvaluated) "" else state.expression
        if (base.length >= MAX_LENGTH) return base
        val segment = currentNumber(base)
        return when {
            '.' in segment -> base
            segment.isEmpty() -> base + "0."
            else -> "$base."
        }
    }

    private fun onOperator(state: CalcState, op: Char): String {
        val base = when {
            state.justEvaluated && !state.isError && state.lastValue != null ->
                state.lastValue.stripTrailingZeros().toPlainString().replace('-', MINUS)
            state.justEvaluated -> ""
            else -> state.expression
        }
        if (base.length >= MAX_LENGTH) return base

        if (base.isEmpty()) return if (op == MINUS) MINUS.toString() else ""

        val last = base.last()
        if (last !in OPERATORS) return base + op

        if (op == MINUS && (last == TIMES || last == DIVIDE)) return base + op

        var trimmed = base.dropLast(1)
        if (trimmed.isNotEmpty() && trimmed.last() in OPERATORS) trimmed = trimmed.dropLast(1)
        return if (trimmed.isEmpty()) (if (op == MINUS) MINUS.toString() else "") else trimmed + op
    }

    private fun onDelete(state: CalcState): String =
        if (state.justEvaluated) "" else state.expression.dropLast(1)

    private fun onEquals(state: CalcState): CalcState {
        val expression = trimTrailingOperators(state.expression)
        if (expression.isEmpty()) return state
        return when (val r = Evaluator.evaluate(expression)) {
            is EvalResult.Value -> {
                val formattedRes = Evaluator.format(r.number)
                val newItem = HistoryItem(expression, formattedRes)
                val newHistory = (listOf(newItem) + state.history).take(20)
                state.copy(
                    expression = expression,
                    result = formattedRes,
                    justEvaluated = true,
                    lastValue = r.number,
                    isError = false,
                    history = newHistory
                )
            }
            is EvalResult.Error -> state.copy(
                expression = expression,
                result = r.message,
                isError = true,
                justEvaluated = true,
            )
        }
    }

    private fun CalcState.withPreview(expression: String): CalcState {
        val evaluable = trimTrailingOperators(expression)
        val hasOperation = evaluable.drop(1).any { it in OPERATORS || it in "()^√" }
        val preview = if (hasOperation) {
            (Evaluator.evaluate(evaluable) as? EvalResult.Value)?.let { Evaluator.format(it.number) } ?: ""
        } else ""
        return copy(expression = expression, result = preview, isError = false, justEvaluated = false)
    }

    private fun currentNumber(expression: String): String =
        expression.takeLastWhile { it !in OPERATORS }

    private fun trimTrailingOperators(expression: String): String =
        expression.trimEnd { it in OPERATORS || it == '.' }
}
