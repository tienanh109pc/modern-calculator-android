package dev.expressive.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Evaluates calculator expressions with exact decimal arithmetic.
 *
 * Grammar (standard precedence, left associative):
 *   expr    := term (('+' | '-') term)*
 *   term    := unary (('*' | '/') unary | <implicit ×> unary)*
 *   unary   := ('-' | '+') unary | postfix
 *   postfix := primary '%'*
 *   primary := number | '(' expr ')'
 *
 * Accepts both ASCII operators and the display symbols × ÷ −.
 * Implicit multiplication applies to "2(3)", "(2)(3)", "(2)3" and "50%2".
 */
object Evaluator {

    enum class ErrorKind { DIVIDE_BY_ZERO, SYNTAX, OVERFLOW }

    sealed interface Result {
        data class Value(val value: BigDecimal) : Result
        data class Error(val kind: ErrorKind) : Result
    }

    private val MC: MathContext = MathContext.DECIMAL128
    private const val MAX_SCALE_MAGNITUDE = 9_999

    private class EvalException(val kind: ErrorKind) : RuntimeException()

    private sealed interface Token {
        data class Num(val value: BigDecimal) : Token
        data class Op(val c: Char) : Token
        data object LParen : Token
        data object RParen : Token
        data object Percent : Token
    }

    /**
     * @param autoClose when true, unmatched '(' are closed at the end (used for live preview
     *                  and for "=", mirroring the stock Android calculator).
     */
    fun evaluate(expression: String, autoClose: Boolean = true): Result = try {
        val tokens = tokenize(expression).toMutableList()
        if (tokens.isEmpty()) throw EvalException(ErrorKind.SYNTAX)
        if (autoClose) {
            val open = tokens.count { it == Token.LParen } - tokens.count { it == Token.RParen }
            repeat(open.coerceAtLeast(0)) { tokens += Token.RParen }
        }
        val parser = Parser(tokens)
        val value = parser.parseExpression()
        if (!parser.atEnd()) throw EvalException(ErrorKind.SYNTAX)
        checkRange(value)
        Result.Value(value)
    } catch (e: EvalException) {
        Result.Error(e.kind)
    } catch (e: ArithmeticException) {
        Result.Error(ErrorKind.OVERFLOW)
    }

    private fun checkRange(v: BigDecimal) {
        if (v.signum() == 0) return
        val exponent = v.precision() - v.scale() - 1
        if (exponent > MAX_SCALE_MAGNITUDE || exponent < -MAX_SCALE_MAGNITUDE) {
            throw EvalException(ErrorKind.OVERFLOW)
        }
    }

    private fun tokenize(s: String): List<Token> {
        val out = ArrayList<Token>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c.isWhitespace() || c == ',' -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    var dots = 0
                    while (i < s.length && (s[i].isDigit() || s[i] == '.')) {
                        if (s[i] == '.') dots++
                        i++
                    }
                    // Optional exponent: E, e followed by optional sign and digits
                    if (i < s.length && (s[i] == 'E' || s[i] == 'e')) {
                        var j = i + 1
                        if (j < s.length && (s[j] == '+' || s[j] == '-' || s[j] == '−')) j++
                        val digitsStart = j
                        while (j < s.length && s[j].isDigit()) j++
                        if (j > digitsStart) i = j else throw EvalException(ErrorKind.SYNTAX)
                    }
                    val text = s.substring(start, i).replace('−', '-')
                    if (dots > 1) throw EvalException(ErrorKind.SYNTAX)
                    // "5." and ".5" are accepted while typing; a lone "." is not.
                    val normalized = text.replace(".E", "E").replace(".e", "e")
                        .let { if (it.endsWith(".")) it.dropLast(1) else it }
                        .let { if (it.startsWith(".")) "0$it" else it }
                    out += Token.Num(
                        try {
                            BigDecimal(normalized)
                        } catch (e: NumberFormatException) {
                            throw EvalException(ErrorKind.SYNTAX)
                        }
                    )
                }
                c == '+' -> { out += Token.Op('+'); i++ }
                c == '-' || c == '−' -> { out += Token.Op('-'); i++ }
                c == '*' || c == '×' -> { out += Token.Op('*'); i++ }
                c == '/' || c == '÷' -> { out += Token.Op('/'); i++ }
                c == '(' -> { out += Token.LParen; i++ }
                c == ')' -> { out += Token.RParen; i++ }
                c == '%' -> { out += Token.Percent; i++ }
                else -> throw EvalException(ErrorKind.SYNTAX)
            }
        }
        return out
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        fun atEnd() = pos >= tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.c == '+' || t.c == '-')) {
                    pos++
                    val right = parseTerm()
                    left = if (t.c == '+') left.add(right, MC) else left.subtract(right, MC)
                } else {
                    return left
                }
            }
        }

        private fun parseTerm(): BigDecimal {
            var left = parseUnary()
            while (true) {
                val t = peek()
                when {
                    t is Token.Op && (t.c == '*' || t.c == '/') -> {
                        pos++
                        val right = parseUnary()
                        left = if (t.c == '*') {
                            left.multiply(right, MC)
                        } else {
                            if (right.signum() == 0) throw EvalException(ErrorKind.DIVIDE_BY_ZERO)
                            left.divide(right, MC)
                        }
                    }
                    t == Token.LParen || t is Token.Num -> {
                        // Implicit multiplication, e.g. 2(3) or (1+1)(2)
                        left = left.multiply(parseUnary(), MC)
                    }
                    else -> return left
                }
            }
        }

        private fun parseUnary(): BigDecimal {
            val t = peek()
            if (t is Token.Op && (t.c == '-' || t.c == '+')) {
                pos++
                val v = parseUnary()
                return if (t.c == '-') v.negate() else v
            }
            return parsePostfix()
        }

        private fun parsePostfix(): BigDecimal {
            var v = parsePrimary()
            while (peek() == Token.Percent) {
                pos++
                v = v.divide(BigDecimal(100), MC)
            }
            return v
        }

        private fun parsePrimary(): BigDecimal {
            return when (val t = peek()) {
                is Token.Num -> { pos++; t.value }
                Token.LParen -> {
                    pos++
                    val v = parseExpression()
                    if (peek() != Token.RParen) throw EvalException(ErrorKind.SYNTAX)
                    pos++
                    v
                }
                else -> throw EvalException(ErrorKind.SYNTAX)
            }
        }
    }

    /**
     * Formats a result for display: rounds to 15 significant digits (hides binary-style
     * artefacts such as 1/3×3), strips trailing zeros and switches to scientific notation
     * for very large or very small magnitudes.
     */
    fun format(value: BigDecimal): String {
        if (value.signum() == 0) return "0"
        val rounded = value.round(MathContext(15, RoundingMode.HALF_EVEN)).stripTrailingZeros()
        val abs = rounded.abs()
        val useScientific = abs >= BigDecimal("1e15") || abs < BigDecimal("1e-9")
        return if (useScientific) {
            val exponent = rounded.precision() - rounded.scale() - 1
            val mantissa = rounded.movePointLeft(exponent).stripTrailingZeros()
            "${mantissa.toPlainString()}E$exponent"
        } else {
            rounded.toPlainString()
        }
    }
}
