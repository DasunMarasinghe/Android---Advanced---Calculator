package com.dasun.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Result of evaluating an expression: either a number or a user-facing error message. */
sealed interface EvalResult {
    data class Value(val number: BigDecimal) : EvalResult
    data class Error(val message: String) : EvalResult
}

/**
 * Evaluates calculator expressions such as "12.5×3−4÷2" without using eval().
 *
 * Uses BigDecimal so that 0.1 + 0.2 gives exactly 0.3 (Double would give 0.30000000000000004).
 * Grammar (normal maths precedence, × and ÷ before + and −):
 *   expression := term (('+' | '-') term)*
 *   term       := factor (('*' | '/') factor)*
 *   factor     := ('+' | '-') factor | number
 *   number     := digits ['.' [digits]] | '.' digits
 */
object Evaluator {

    /** 16 significant digits, like most phone calculators. */
    private val mathContext = MathContext(16, RoundingMode.HALF_EVEN)

    /** Results longer than this are shown in scientific notation, e.g. 1.234E+20. */
    private const val MAX_PLAIN_LENGTH = 16

    fun evaluate(expression: String): EvalResult {
        val normalized = expression
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .filterNot { it.isWhitespace() }
        if (normalized.isEmpty()) return EvalResult.Error("Invalid expression")

        return try {
            val parser = Parser(normalized)
            val value = parser.parseExpression()
            if (!parser.atEnd()) throw InvalidExpression()
            EvalResult.Value(value.round(mathContext))
        } catch (e: DivideByZero) {
            EvalResult.Error("Can't divide by 0")
        } catch (e: InvalidExpression) {
            EvalResult.Error("Invalid expression")
        } catch (e: ArithmeticException) {
            EvalResult.Error("Number too large")
        }
    }

    /** Formats a number for display: no trailing zeros, scientific notation only when very long. */
    fun format(number: BigDecimal): String {
        val rounded = number.round(mathContext)
        if (rounded.signum() == 0) return "0"
        val stripped = rounded.stripTrailingZeros()
        val plain = stripped.toPlainString()
        val digitsOnly = plain.count { it.isDigit() }
        return if (digitsOnly <= MAX_PLAIN_LENGTH) plain else stripped.toString()
    }

    private class DivideByZero : Exception()
    private class InvalidExpression : Exception()

    private class Parser(private val input: String) {
        private var pos = 0

        fun atEnd() = pos >= input.length

        private fun peek(): Char? = input.getOrNull(pos)

        fun parseExpression(): BigDecimal {
            var value = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; value = value.add(parseTerm(), mathContext) }
                    '-' -> { pos++; value = value.subtract(parseTerm(), mathContext) }
                    else -> return value
                }
            }
        }

        private fun parseTerm(): BigDecimal {
            var value = parseFactor()
            while (true) {
                when (peek()) {
                    '*' -> { pos++; value = value.multiply(parseFactor(), mathContext) }
                    '/' -> {
                        pos++
                        val divisor = parseFactor()
                        if (divisor.signum() == 0) throw DivideByZero()
                        value = value.divide(divisor, mathContext)
                    }
                    else -> return value
                }
            }
        }

        private fun parseFactor(): BigDecimal = when (peek()) {
            '-' -> { pos++; parseFactor().negate() }
            '+' -> { pos++; parseFactor() }
            else -> parseNumber()
        }

        private fun parseNumber(): BigDecimal {
            val start = pos
            var seenDot = false
            while (true) {
                val c = peek() ?: break
                when {
                    c.isDigit() -> pos++
                    c == '.' && !seenDot -> { seenDot = true; pos++ }
                    else -> break
                }
            }
            var text = input.substring(start, pos)
            if (text.isEmpty() || text == ".") throw InvalidExpression()
            if (text.endsWith('.')) text = text.dropLast(1) // allow "5." to mean 5
            if (text.startsWith('.')) text = "0$text"        // allow ".5" to mean 0.5
            return BigDecimal(text)
        }
    }
}
