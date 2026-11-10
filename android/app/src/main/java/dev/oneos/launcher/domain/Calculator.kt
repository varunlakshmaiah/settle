package dev.oneos.launcher.domain

import java.math.BigDecimal
import java.math.MathContext

/** Works out typed sums such as "12*7" or "(3 + 4.5) / 2". Pure Kotlin, nothing leaves the phone. */
object Calculator {

    /**
     * The answer to [text] as it should be shown, or null when [text] is not a sum. A lone number is
     * not a sum, so typing "42" stays an ordinary search.
     */
    fun evaluate(text: String): String? {
        val input = text.replace('×', '*').replace('÷', '/').replace('−', '-').replace(",", "").filterNot(Char::isWhitespace)
        if (input.isEmpty() || input.none { it in "+-*/^%" } || input.none(Char::isDigit)) return null
        if (input.any { !(it.isDigit() || it in "+-*/^%.()") }) return null
        val parser = Parser(input)
        val value = try {
            parser.expression().takeIf { parser.atEnd() && parser.usedOperator }
        } catch (e: ArithmeticException) {
            null // division by zero, or a power too large to be worth showing
        } catch (e: NumberFormatException) {
            null
        } ?: return null
        return value.round(MathContext(12)).stripTrailingZeros().let {
            if (it.scale() < 0) it.setScale(0) else it
        }.toPlainString()
    }

    /** A small recursive-descent parser: sums of products of powers of signed numbers and brackets. */
    private class Parser(private val s: String) {
        private var i = 0
        var usedOperator = false

        fun atEnd() = i == s.length

        private fun take(c: Char): Boolean = (i < s.length && s[i] == c).also { if (it) i++ }

        fun expression(): BigDecimal {
            var left = term()
            while (true) {
                left = when {
                    take('+') -> left + term()
                    take('-') -> left - term()
                    else -> return left
                }
                usedOperator = true
            }
        }

        private fun term(): BigDecimal {
            var left = power()
            while (true) {
                left = when {
                    take('*') -> left * power()
                    take('/') -> left.divide(power(), MathContext.DECIMAL64)
                    else -> return left
                }
                usedOperator = true
            }
        }

        private fun power(): BigDecimal {
            val base = unary()
            if (!take('^')) return base
            usedOperator = true
            val exponent = power().toBigIntegerExact().toInt()
            if (exponent !in -64..64) throw ArithmeticException("too large")
            return if (exponent >= 0) base.pow(exponent) else BigDecimal.ONE.divide(base.pow(-exponent), MathContext.DECIMAL64)
        }

        private fun unary(): BigDecimal = when {
            take('-') -> unary().negate()
            take('+') -> unary()
            else -> percent()
        }

        // "20%" is 0.2, so "240*15%" is 36.
        private fun percent(): BigDecimal {
            val value = atom()
            if (!take('%')) return value
            usedOperator = true
            return value.divide(BigDecimal(100), MathContext.DECIMAL64)
        }

        private fun atom(): BigDecimal {
            if (take('(')) {
                val inner = expression()
                if (!take(')')) throw NumberFormatException("missing bracket")
                return inner
            }
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            if (start == i) throw NumberFormatException("number expected")
            return BigDecimal(s.substring(start, i))
        }
    }
}
