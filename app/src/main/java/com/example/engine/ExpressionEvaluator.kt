package com.example.engine

import com.example.model.AngleUnit
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

object ExpressionEvaluator {

    private data class CacheKey(
        val cleanedExpr: String,
        val angleUnit: AngleUnit,
        val lastAnswer: Double
    )

    private val evalCache = object : LinkedHashMap<CacheKey, Result<Double>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, Result<Double>>?): Boolean {
            return size > 48
        }
    }

    fun evaluate(
        rawExpression: String,
        angleUnit: AngleUnit = AngleUnit.DEG,
        variables: Map<String, Double> = emptyMap(),
        lastAnswer: Double = 0.0
    ): Result<Double> {
        val cleaned = normalizeExpression(rawExpression)
        if (cleaned.isBlank()) {
            return Result.failure(IllegalArgumentException("Expression is empty"))
        }
        val canCache = variables.isEmpty()
        val cacheKey = if (canCache) CacheKey(cleaned, angleUnit, lastAnswer) else null
        if (cacheKey != null) {
            synchronized(evalCache) {
                evalCache[cacheKey]?.let { return it }
            }
        }

        val computed = runCatching {
            val tokens = tokenize(cleaned)
            val parser = Parser(tokens, angleUnit, variables, lastAnswer)
            val value = parser.parseExpression()
            if (!parser.isAtEnd()) {
                throw IllegalArgumentException("Unexpected token near '${parser.peekText()}'")
            }
            if (value.isNaN() || value.isInfinite()) {
                throw ArithmeticException("Undefined or infinite result")
            }
            // Snap floating point noise near zero (e.g. sin(180°) = 1.22e-16 -> 0.0)
            if (abs(value) < 1e-13) 0.0 else value
        }

        if (cacheKey != null) {
            synchronized(evalCache) {
                evalCache[cacheKey] = computed
            }
        }
        return computed
    }

    fun formatNumber(
        value: Double,
        precision: Int = 6,
        useThousandSeparators: Boolean = true
    ): String {
        if (value.isNaN()) return "Undefined"
        if (value.isInfinite()) return if (value > 0) "∞" else "−∞"
        val cleanVal = if (abs(value) < 1e-13) 0.0 else value
        if (cleanVal == 0.0) return "0"

        if (abs(cleanVal) >= 1e12 || abs(cleanVal) < 1e-7) {
            val expPattern = "0." + "#".repeat(precision.coerceIn(2, 8)) + "E0"
            return DecimalFormat(expPattern, DecimalFormatSymbols(Locale.US)).format(cleanVal)
        }

        val bd = BigDecimal.valueOf(cleanVal)
            .setScale(precision.coerceIn(0, 10), RoundingMode.HALF_UP)
            .stripTrailingZeros()

        val plain = bd.toPlainString()
        if (!useThousandSeparators) return plain

        val parts = plain.split(".")
        val intPart = parts[0]
        val isNeg = intPart.startsWith("-")
        val digits = if (isNeg) intPart.substring(1) else intPart
        val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
        val signedInt = if (isNeg) "-$grouped" else grouped
        return if (parts.size > 1) "$signedInt.${parts[1]}" else signedInt
    }

    private fun normalizeExpression(input: String): String {
        return input
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("–", "-")
            .replace("π", "pi")
            .replace("√", "sqrt")
            .replace(",", "")
            .trim()
    }

    private sealed interface Token {
        data class Number(val value: Double) : Token
        data class Identifier(val name: String) : Token
        data class Operator(val symbol: Char) : Token
        data object LParen : Token
        data object RParen : Token
        data object Factorial : Token
    }

    private fun tokenize(input: String): List<Token> {
        val raw = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var hasDot = ch == '.'
                    i++
                    while (i < input.length) {
                        val c = input[i]
                        if (c.isDigit()) {
                            i++
                        } else if (c == '.' && !hasDot) {
                            hasDot = true
                            i++
                        } else if ((c == 'E' || c == 'e') && i + 1 < input.length &&
                            (input[i + 1].isDigit() || input[i + 1] == '+' || input[i + 1] == '-')
                        ) {
                            i++
                            if (i < input.length && (input[i] == '+' || input[i] == '-')) i++
                        } else {
                            break
                        }
                    }
                    val numStr = input.substring(start, i)
                    val parsed = numStr.toDoubleOrNull()
                        ?: throw IllegalArgumentException("Invalid number '$numStr'")
                    raw.add(Token.Number(parsed))
                }
                ch.isLetter() || ch == '_' -> {
                    val start = i
                    i++
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) {
                        i++
                    }
                    raw.add(Token.Identifier(input.substring(start, i)))
                }
                ch == '(' -> {
                    raw.add(Token.LParen)
                    i++
                }
                ch == ')' -> {
                    raw.add(Token.RParen)
                    i++
                }
                ch == '!' -> {
                    raw.add(Token.Factorial)
                    i++
                }
                ch in setOf('+', '-', '*', '/', '^', '%') -> {
                    raw.add(Token.Operator(ch))
                    i++
                }
                else -> throw IllegalArgumentException("Unexpected character '$ch'")
            }
        }

        // Insert implicit multiplication (e.g., 2pi, 3(4+5), (2)(3), 2sin(30), x(x+1))
        val result = mutableListOf<Token>()
        for (idx in raw.indices) {
            val current = raw[idx]
            if (idx > 0) {
                val prev = raw[idx - 1]
                val prevIsValue = prev is Token.Number ||
                    prev is Token.RParen ||
                    prev is Token.Factorial ||
                    (prev is Token.Identifier && !isFunctionName(prev.name))
                val currStartsValue = current is Token.LParen ||
                    current is Token.Identifier ||
                    current is Token.Number
                if (prevIsValue && currStartsValue) {
                    result.add(Token.Operator('*'))
                }
            }
            result.add(current)
        }
        return result
    }

    private fun isFunctionName(name: String): Boolean {
        return name.lowercase(Locale.US) in setOf(
            "sin", "cos", "tan", "asin", "acos", "atan",
            "sinh", "cosh", "tanh", "ln", "log", "sqrt",
            "cbrt", "abs", "exp", "floor", "ceil"
        )
    }

    private class Parser(
        private val tokens: List<Token>,
        private val angleUnit: AngleUnit,
        private val variables: Map<String, Double>,
        private val lastAnswer: Double
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        fun peekText(): String = tokens.getOrNull(pos)?.toString() ?: "EOF"

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                val op = (peek() as? Token.Operator)?.symbol
                if (op == '+' || op == '-') {
                    consume()
                    val right = parseTerm()
                    left = if (op == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parsePower()
            while (true) {
                val op = (peek() as? Token.Operator)?.symbol
                when (op) {
                    '*' -> {
                        consume()
                        left *= parsePower()
                    }
                    '/' -> {
                        consume()
                        val right = parsePower()
                        if (abs(right) < 1e-15) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                    '%' -> {
                        consume()
                        val next = peek()
                        // Support trailing percentage (e.g. 50% = 0.5) or modulo (10%3)
                        if (next == null || next is Token.RParen || next is Token.Operator) {
                            left /= 100.0
                        } else {
                            val right = parsePower()
                            if (abs(right) < 1e-15) throw ArithmeticException("Division by zero")
                            left %= right
                        }
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            val op = (peek() as? Token.Operator)?.symbol
            if (op == '^') {
                consume()
                val exponent = parsePower() // Right-associative
                return base.pow(exponent)
            }
            return base
        }

        private fun parseUnary(): Double {
            val op = (peek() as? Token.Operator)?.symbol
            if (op == '+') {
                consume()
                return parseUnary()
            }
            if (op == '-') {
                consume()
                return -parseUnary()
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (peek() is Token.Factorial) {
                consume()
                value = factorial(value)
            }
            return value
        }

        private fun parsePrimary(): Double {
            val token = peek() ?: throw IllegalArgumentException("Incomplete expression")
            return when (token) {
                is Token.Number -> {
                    consume()
                    token.value
                }
                is Token.LParen -> {
                    consume()
                    val value = parseExpression()
                    if (peek() is Token.RParen) {
                        consume()
                    }
                    value
                }
                is Token.Identifier -> {
                    consume()
                    val lower = token.name.lowercase(Locale.US)
                    if (isFunctionName(lower)) {
                        val arg = if (peek() is Token.LParen) {
                            consume()
                            val inner = parseExpression()
                            if (peek() is Token.RParen) consume()
                            inner
                        } else {
                            parseUnary()
                        }
                        applyFunction(lower, arg)
                    } else {
                        resolveIdentifier(token.name)
                    }
                }
                else -> throw IllegalArgumentException("Unexpected token: $token")
            }
        }

        private fun resolveIdentifier(name: String): Double {
            variables[name]?.let { return it }
            variables[name.lowercase(Locale.US)]?.let { return it }
            return when (name.lowercase(Locale.US)) {
                "pi" -> PI
                "e" -> kotlin.math.E
                "ans" -> lastAnswer
                else -> throw IllegalArgumentException("Unknown symbol '$name'")
            }
        }

        private fun toRadians(angle: Double): Double =
            if (angleUnit == AngleUnit.DEG) Math.toRadians(angle) else angle

        private fun fromRadians(rad: Double): Double =
            if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad

        private fun applyFunction(fn: String, x: Double): Double {
            return when (fn) {
                "sin" -> sin(toRadians(x))
                "cos" -> cos(toRadians(x))
                "tan" -> {
                    val r = toRadians(x)
                    if (abs(cos(r)) < 1e-12) throw ArithmeticException("tan is undefined here")
                    tan(r)
                }
                "asin" -> {
                    if (x < -1.0 || x > 1.0) throw ArithmeticException("asin domain is [-1, 1]")
                    fromRadians(asin(x))
                }
                "acos" -> {
                    if (x < -1.0 || x > 1.0) throw ArithmeticException("acos domain is [-1, 1]")
                    fromRadians(acos(x))
                }
                "atan" -> fromRadians(atan(x))
                "sinh" -> sinh(x)
                "cosh" -> cosh(x)
                "tanh" -> tanh(x)
                "ln" -> {
                    if (x <= 0.0) throw ArithmeticException("ln requires positive input")
                    ln(x)
                }
                "log" -> {
                    if (x <= 0.0) throw ArithmeticException("log requires positive input")
                    log10(x)
                }
                "sqrt" -> {
                    if (x < 0.0) throw ArithmeticException("sqrt requires non-negative input")
                    sqrt(x)
                }
                "cbrt" -> cbrt(x)
                "abs" -> abs(x)
                "exp" -> exp(x)
                "floor" -> floor(x)
                "ceil" -> ceil(x)
                else -> throw IllegalArgumentException("Unknown function '$fn'")
            }
        }

        private fun factorial(x: Double): Double {
            if (x < 0 || x != floor(x) || x > 170) {
                throw ArithmeticException("Factorial requires integer in [0, 170]")
            }
            var res = 1.0
            for (i in 2..x.toInt()) {
                res *= i
            }
            return res
        }
    }
}
