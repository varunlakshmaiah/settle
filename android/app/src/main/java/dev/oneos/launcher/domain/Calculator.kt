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
        val input = text.lowercase().replace("sqrt", "√").replace("pi", "π")
            .replace('×', '*').replace('÷', '/').replace('−', '-').replace(",", "").filterNot(Char::isWhitespace)
        // Nobody types a sum this long, and one pasted deep in brackets would overflow the stack.
        if (input.length > 200 || input.none { it in "+-*/^%√" } || input.none { it.isDigit() || it == 'π' }) return null
        if (input.any { !(it.isDigit() || it in "+-*/^%.()√π") }) return null
        val parser = Parser(input)
        return try {
            parser.expression().takeIf { parser.atEnd() && parser.usedOperator && size(it) <= 100 }?.let { show(it, 12) }
        } catch (e: ArithmeticException) {
            null // division by zero, or a power too large to be worth showing
        } catch (e: NumberFormatException) {
            null
        }
    }

    /** How many digits it takes to write [value] out, on whichever side of the point is longer. */
    private fun size(value: BigDecimal): Int = maxOf(value.precision() - value.scale(), value.scale() - value.precision())

    /**
     * [value] with at least [digits] digits. Its whole part is never rounded: a rounded whole number
     * looks exact and is wrong.
     */
    internal fun show(value: BigDecimal, digits: Int): String =
        value.round(MathContext(maxOf(digits, value.precision() - value.scale() + 2))).stripTrailingZeros()
            .let { if (it.scale() < 0) it.setScale(0) else it }.toPlainString()

    /** A small recursive-descent parser: sums of products of powers of signed numbers and brackets. */
    private class Parser(private val s: String) {
        private var i = 0
        var usedOperator = false

        /** Where the last per cent stands, to tell one by itself from one in a product. */
        private var lone = -1..-1

        fun atEnd() = i == s.length

        private fun take(c: Char): Boolean = (i < s.length && s[i] == c).also { if (it) i++ }

        fun expression(): BigDecimal {
            var left = term()
            while (true) {
                val sign = if (take('+')) 1 else if (take('-')) -1 else return left
                val from = i
                val right = term()
                // "1000*12+18%" adds eighteen per cent of what is before it, as a till does.
                val added = if (lone == from..i) left.multiply(right) else right
                left = if (sign > 0) left + added else left - added
                usedOperator = true
            }
        }

        private fun term(): BigDecimal {
            var left = power()
            while (true) {
                left = when {
                    take('*') -> left * power()
                    take('/') -> left.divide(power(), MathContext.DECIMAL128)
                    else -> return left
                }
                usedOperator = true
            }
        }

        private fun power(): BigDecimal {
            val base = unary()
            if (!take('^')) return base
            usedOperator = true
            // Exactly: a plain conversion wraps round, and 2^4294967296 would come out as 1.
            val exponent = power().intValueExact()
            if (exponent !in -64..64 || maxOf(base.precision(), size(base)) > 200) throw ArithmeticException("too large")
            return if (exponent >= 0) base.pow(exponent) else BigDecimal.ONE.divide(base.pow(-exponent), MathContext.DECIMAL128)
        }

        private fun unary(): BigDecimal = when {
            take('-') -> unary().negate()
            take('+') -> unary()
            else -> percent()
        }

        // "20%" is 0.2, so "240*15%" is 36.
        private fun percent(): BigDecimal {
            val from = i
            val value = atom()
            if (!take('%')) return value
            usedOperator = true
            lone = from..i
            return value.divide(BigDecimal(100), MathContext.DECIMAL64)
        }

        private fun atom(): BigDecimal {
            if (take('π')) return BigDecimal(Math.PI.toString())
            if (take('√')) {
                usedOperator = true
                // Java's exact square root came with Android 13.
                val root = Math.sqrt(atom().toDouble())
                if (!root.isFinite()) throw ArithmeticException("not a number")
                return BigDecimal(root.toString())
            }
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
