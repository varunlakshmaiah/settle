package dev.oneos.launcher.domain

import java.math.BigDecimal
import java.math.MathContext

/** T-22: "5 km in mi", "70 f to c", "2 cups in ml". Pure Kotlin. */
object Units {

    private class Unit(val kind: String, val factor: Double)

    // Each unit's size in its kind's base: metres, kilograms, litres, metres a second, square metres, bytes, seconds.
    private val units: Map<String, Unit> = buildMap {
        fun add(kind: String, factor: Double, vararg names: String) = names.forEach { put(it, Unit(kind, factor)) }
        add("length", 0.001, "mm", "millimetre", "millimeter")
        add("length", 0.01, "cm", "centimetre", "centimeter")
        add("length", 1.0, "m", "metre", "meter")
        add("length", 1000.0, "km", "kilometre", "kilometer")
        add("length", 0.0254, "in", "inch", "inches", "\"")
        add("length", 0.3048, "ft", "foot", "feet", "'")
        add("length", 0.9144, "yd", "yard")
        add("length", 1609.344, "mi", "mile")
        add("length", 1852.0, "nmi", "nautical mile")
        add("mass", 1e-6, "mg", "milligram")
        add("mass", 0.001, "g", "gram", "gm")
        add("mass", 1.0, "kg", "kilo", "kilogram")
        add("mass", 1000.0, "t", "tonne", "ton")
        add("mass", 0.028349523125, "oz", "ounce")
        add("mass", 0.45359237, "lb", "lbs", "pound")
        add("mass", 6.35029318, "st", "stone")
        add("volume", 0.001, "ml", "millilitre", "milliliter")
        add("volume", 0.01, "cl")
        add("volume", 0.1, "dl")
        add("volume", 1.0, "l", "litre", "liter", "ltr")
        add("volume", 0.00492892159375, "tsp", "teaspoon")
        add("volume", 0.01478676478125, "tbsp", "tablespoon")
        add("volume", 0.2365882365, "cup")
        add("volume", 0.0295735295625, "fl oz", "floz")
        add("volume", 0.473176473, "pint", "pt")
        add("volume", 0.946352946, "quart", "qt")
        add("volume", 3.785411784, "gal", "gallon")
        add("speed", 1.0, "m/s")
        add("speed", 1 / 3.6, "km/h", "kmh", "kph")
        add("speed", 0.44704, "mph")
        add("speed", 0.514444, "knot", "kn")
        add("area", 1.0, "m2", "m²", "sq m", "square metre", "square meter")
        add("area", 1e6, "km2", "km²", "sq km")
        add("area", 0.09290304, "ft2", "ft²", "sq ft", "square foot", "square feet")
        add("area", 10000.0, "ha", "hectare")
        add("area", 4046.8564224, "acre")
        add("data", 1.0, "b", "byte")
        add("data", 1e3, "kb", "kilobyte")
        add("data", 1e6, "mb", "megabyte")
        add("data", 1e9, "gb", "gigabyte")
        add("data", 1e12, "tb", "terabyte")
        add("data", 1024.0, "kib")
        add("data", 1048576.0, "mib")
        add("data", 1073741824.0, "gib")
        add("time", 0.001, "ms", "millisecond")
        add("time", 1.0, "s", "sec", "second")
        add("time", 60.0, "min", "minute")
        add("time", 3600.0, "h", "hr", "hour")
        add("time", 86400.0, "day")
        add("time", 604800.0, "week", "wk")
        add("time", 31557600.0, "year", "yr")
    }

    private val temperatures = mapOf(
        "c" to "c", "°c" to "c", "celsius" to "c", "f" to "f", "°f" to "f", "fahrenheit" to "f", "k" to "k", "kelvin" to "k",
    )

    private val pattern = Regex("""(-?\d[\d,]*(?:\.\d+)?) ?(.+?) (?:in|to|into|as) (.+)""")

    fun convert(line: String): String? {
        val m = pattern.matchEntire(line.trim().lowercase()) ?: return null
        val value = m.groupValues[1].replace(",", "").toDouble()
        val from = m.groupValues[2].trim()
        val to = m.groupValues[3].trim()
        val result = temperature(value, from, to) ?: run {
            val a = unit(from) ?: return null
            val b = unit(to) ?: return null
            if (a.kind != b.kind) return null
            value * a.factor / b.factor
        }
        if (!result.isFinite()) return null
        // Six digits, but never fewer than the whole part has: 1234567 m is not 1234570 m.
        val exact = BigDecimal(result)
        return Answers.show(exact.round(MathContext(maxOf(6, exact.precision() - exact.scale())))) + " " + to
    }

    private fun unit(name: String): Unit? = units[name] ?: units[name.removeSuffix("s")] ?: units[name.removeSuffix("es")]

    private fun temperature(value: Double, from: String, to: String): Double? {
        val a = temperatures[from] ?: return null
        val b = temperatures[to] ?: return null
        val celsius = when (a) { "c" -> value; "f" -> (value - 32) * 5 / 9; else -> value - 273.15 }
        return when (b) { "c" -> celsius; "f" -> celsius * 9 / 5 + 32; else -> celsius + 273.15 }
    }
}
