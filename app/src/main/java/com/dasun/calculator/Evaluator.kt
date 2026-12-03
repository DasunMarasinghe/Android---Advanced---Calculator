package com.dasun.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.E
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Result of evaluating an expression: either a number or a user-facing error message. */
sealed interface EvalResult {
    data class Value(val number: BigDecimal) : EvalResult
    data class Error(val message: String) : EvalResult
}

object Evaluator {

    private val mathContext = MathContext(16, RoundingMode.HALF_EVEN)
    private const val MAX_PLAIN_LENGTH = 16

    fun evaluate(expression: String): EvalResult {
        val normalized = expression
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace("π", PI.toString())
            .replace("e", E.toString())
            .replace("√", "sqrt")
            .filterNot { it.isWhitespace() }
        if (normalized.isEmpty()) return EvalResult.Error("Invalid expression")

        return try {
            val parser = Parser(normalized)
            val value = parser.parseExpression()
            if (!parser.atEnd()) throw InvalidExpression()
            EvalResult.Value(value.round(mathContext).stripTrailingZeros())
        } catch (_: DivideByZero) {
            EvalResult.Error("Can't divide by 0")
        } catch (_: InvalidExpression) {
            EvalResult.Error("Invalid expression")
        } catch (_: ArithmeticException) {
            EvalResult.Error("Number too large")
        } catch (_: Exception) {
            EvalResult.Error("Error")
        }
    }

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

        private fun match(str: String): Boolean {
            if (input.startsWith(str, pos)) {
                pos += str.length
                return true
            }
            return false
        }

        fun parseExpression(): BigDecimal {
            var value = parseTerm()
            while (true) {
                when {
                    match("+") -> value = value.add(parseTerm(), mathContext)
                    match("-") -> value = value.subtract(parseTerm(), mathContext)
                    else -> return value
                }
            }
        }

        private fun parseTerm(): BigDecimal {
            var value = parsePower()
            while (true) {
                when {
                    match("*") -> value = value.multiply(parsePower(), mathContext)
                    match("/") -> {
                        val divisor = parsePower()
                        if (divisor.signum() == 0) throw DivideByZero()
                        value = value.divide(divisor, mathContext)
                    }
                    else -> return value
                }
            }
        }

        private fun parsePower(): BigDecimal {
            var value = parseFactor()
            while (match("%")) {
                value = value.divide(BigDecimal(100), mathContext)
            }
            while (match("^")) {
                val exponent = parseFactor()
                val res = value.toDouble().pow(exponent.toDouble())
                if (res.isNaN() || res.isInfinite()) throw InvalidExpression()
                value = BigDecimal(res, mathContext)
            }
            while (match("%")) {
                value = value.divide(BigDecimal(100), mathContext)
            }
            return value
        }

        private fun parseFactor(): BigDecimal {
            if (match("-")) return parseFactor().negate()
            if (match("+")) return parseFactor()

            if (match("(")) {
                val value = parseExpression()
                if (!match(")")) throw InvalidExpression()
                return value
            }

            // Functions
            when {
                match("sin") -> return applyMathFunc(sin(parseFactorInParens().toDouble()))
                match("cos") -> return applyMathFunc(cos(parseFactorInParens().toDouble()))
                match("tan") -> return applyMathFunc(tan(parseFactorInParens().toDouble()))
                match("log") -> return applyMathFunc(log10(parseFactorInParens().toDouble()))
                match("ln") -> return applyMathFunc(ln(parseFactorInParens().toDouble()))
                match("sqrt") -> {
                    val arg = parseFactorInParens().toDouble()
                    if (arg < 0) throw InvalidExpression()
                    return applyMathFunc(sqrt(arg))
                }
            }

            return parseNumber()
        }

        private fun parseFactorInParens(): BigDecimal {
            return if (peek() == '(') {
                match("(")
                val res = parseExpression()
                if (!match(")")) throw InvalidExpression()
                res
            } else {
                parseFactor()
            }
        }

        private fun applyMathFunc(res: Double): BigDecimal {
            if (res.isNaN() || res.isInfinite()) throw InvalidExpression()
            return BigDecimal(res, mathContext)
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
            if (text.endsWith('.')) text = text.dropLast(1)
            if (text.startsWith('.')) text = "0$text"
            return BigDecimal(text)
        }
    }
}
