package com.dasun.calculator

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

/**
 * Run with the green arrow in Android Studio, or `./gradlew test`.
 * Keys: digits, '.', '+', '−', '×', '÷', '=' equals, 'C' clear, '<' delete.
 */
class CalculatorLogicTest {

    private fun press(keys: String): CalcState {
        var state = CalcState()
        for (k in keys) {
            val action = when (k) {
                in '0'..'9' -> CalcAction.Digit(k - '0')
                '.' -> CalcAction.Decimal
                '=' -> CalcAction.Equals
                'C' -> CalcAction.Clear
                '<' -> CalcAction.Delete
                '+', '−', '×', '÷' -> CalcAction.Operator(k)
                else -> error("Unknown key $k")
            }
            state = CalculatorLogic.reduce(state, action)
        }
        return state
    }

    private fun check(keys: String, expectedExpression: String, expectedResult: String) {
        val s = press(keys)
        assertEquals("expression for '$keys'", expectedExpression, s.expression)
        assertEquals("result for '$keys'", expectedResult, s.result)
    }

    @Test fun decimalsAreExact() = check("0.1+0.2=", "0.1+0.2", "0.3")
    @Test fun multiplicationBeforeAddition() = check("2+3×4=", "2+3×4", "14")
    @Test fun repeatingDecimal() = check("10÷3=", "10÷3", "3.333333333333333")
    @Test fun divideByZeroShowsError() = check("5÷0=", "5÷0", "Can't divide by 0")
    @Test fun noErrorPreviewWhileTyping() = check("5÷0", "5÷0", "")
    @Test fun noLeadingZeros() = check("007", "7", "")
    @Test fun onlyOneDecimalPoint() = check("1..5", "1.5", "")
    @Test fun leadingDecimalGetsZero() = check(".5+1", "0.5+1", "1.5")
    @Test fun operatorIsReplaced() = check("5+×3=", "5×3", "15")
    @Test fun negativeAfterTimes() = check("5×−3=", "5×−3", "-15")
    @Test fun leadingMinus() = check("−5+2=", "−5+2", "-3")
    @Test fun plusOnEmptyIgnored() = check("+", "", "")
    @Test fun continueFromAnswer() = check("9+1=+5", "10+5", "15")
    @Test fun digitAfterAnswerStartsFresh() = check("9+1=7", "7", "")
    @Test fun continueFromNegativeAnswer() = check("1−3=×2=", "−2×2", "-4")
    @Test fun trailingOperatorIgnoredOnEquals() = check("12+=", "12", "12")
    @Test fun trailingDotIgnoredOnEquals() = check("5.=", "5", "5")
    @Test fun deleteRemovesLastChar() = check("123<", "12", "")
    @Test fun deleteAfterAnswerClears() = check("1+2=<", "", "")
    @Test fun noTrailingZerosWhenContinuing() = check("1.50×2=+1", "3+1", "4")
    @Test fun hugeNumbersUseScientific() =
        check("99999999×99999999×99999=", "99999999×99999999×99999", "9.999899800002001E+20")
    @Test fun clearResetsEverything() = check("2×3C", "", "")

    @Test
    fun scientificPowerAndSqrt() {
        val resPower = Evaluator.evaluate("2^3")
        assertEquals(EvalResult.Value(BigDecimal("8")), resPower)

        val resSqrt = Evaluator.evaluate("sqrt(16)")
        assertEquals(EvalResult.Value(BigDecimal("4")), resSqrt)
    }

    @Test
    fun scientificPercentage() {
        val resPct = Evaluator.evaluate("50*10%")
        assertEquals(EvalResult.Value(BigDecimal("5")), resPct)
    }

    @Test
    fun calculationHistoryTracked() {
        val s1 = press("2+3=")
        assertEquals(1, s1.history.size)
        assertEquals("2+3", s1.history[0].expression)
        assertEquals("5", s1.history[0].result)
    }
}
