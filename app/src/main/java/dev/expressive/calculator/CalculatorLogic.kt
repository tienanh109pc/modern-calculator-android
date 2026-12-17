package dev.expressive.calculator

/** Keys on the keypad. */
sealed interface Key {
    data class Digit(val d: Char) : Key
    data class Operator(val symbol: Char) : Key // one of + − × ÷
    data object Decimal : Key
    data object Percent : Key
    data object Parentheses : Key
    data object Backspace : Key
    data object Clear : Key
    data object Equals : Key
}

/** Immutable UI state. [expression] uses display symbols (× ÷ −). */
data class CalcState(
    val expression: String = "",
    val preview: String = "",
    val error: Evaluator.ErrorKind? = null,
    /** True right after "=" so the next digit starts a new calculation. */
    val justEvaluated: Boolean = false,
)

object CalculatorLogic {

    const val PLUS = '+'
    const val MINUS = '−'
    const val TIMES = '×'
    const val DIVIDE = '÷'
    private val operators = setOf(PLUS, MINUS, TIMES, DIVIDE)
    private const val MAX_LENGTH = 200

    fun reduce(state: CalcState, key: Key): CalcState {
        val next = when (key) {
            is Key.Digit -> digit(state, key.d)
            Key.Decimal -> decimal(state)
            is Key.Operator -> operator(state, key.symbol)
            Key.Percent -> percent(state)
            Key.Parentheses -> parentheses(state)
            Key.Backspace -> state.copy(
                expression = state.expression.dropLastToken(),
                justEvaluated = false,
            )
            Key.Clear -> CalcState()
            Key.Equals -> return equals(state)
        }
        val capped = if (next.expression.length > MAX_LENGTH) state else next
        return capped.copy(error = null, preview = previewOf(capped.expression))
    }

    private fun String.dropLastToken(): String {
        if (isEmpty()) return this
        // Delete one character, but never leave a dangling "E" or "E-".
        var s = dropLast(1)
        while (s.isNotEmpty() && (s.last() == 'E' || (s.last() == '-' && s.getOrNull(s.length - 2) == 'E'))) {
            s = s.dropLast(1)
        }
        return s
    }

    /** The number currently being typed at the end of the expression ("" if none). */
    private fun currentNumber(expr: String): String {
        var i = expr.length
        while (i > 0) {
            val c = expr[i - 1]
            val isExpSign = c == '-' && i >= 2 && expr[i - 2] == 'E'
            if (c.isDigit() || c == '.' || c == 'E' || isExpSign) i-- else break
        }
        return expr.substring(i)
    }

    private fun digit(state: CalcState, d: Char): CalcState {
        val base = if (state.justEvaluated) "" else state.expression
        val number = currentNumber(base)
        val expr = when {
            number == "0" -> base.dropLast(1) + d // no leading zeros
            else -> base + d
        }
        return state.copy(expression = expr, justEvaluated = false)
    }

    private fun decimal(state: CalcState): CalcState {
        val base = if (state.justEvaluated) "" else state.expression
        val number = currentNumber(base)
        val expr = when {
            number.contains('.') || number.contains('E') -> base
            number.isEmpty() -> base + "0."
            else -> "$base."
        }
        return state.copy(expression = expr, justEvaluated = false)
    }

    private fun operator(state: CalcState, op: Char): CalcState {
        val expr = state.expression
        if (expr.isEmpty()) {
            return if (op == MINUS) state.copy(expression = "$MINUS") else state
        }
        val last = expr.last()
        val newExpr = when {
            last == '(' -> if (op == MINUS) expr + op else expr
            last in operators -> {
                val beforeLast = expr.getOrNull(expr.length - 2)
                when {
                    // Allow a negative operand after × or ÷, e.g. 5×−3
                    op == MINUS && (last == TIMES || last == DIVIDE) -> expr + op
                    // "×−" followed by another operator replaces both
                    last == MINUS && beforeLast != null && beforeLast in operators ->
                        if (op == MINUS) expr else expr.dropLast(2) + op
                    expr.length == 1 -> expr // a lone leading minus stays
                    beforeLast == '(' -> expr // "(−" stays
                    else -> expr.dropLast(1) + op
                }
            }
            last == '.' -> expr + op
            else -> expr + op
        }
        return state.copy(expression = newExpr, justEvaluated = false)
    }

    private fun percent(state: CalcState): CalcState {
        val expr = state.expression
        val last = expr.lastOrNull() ?: return state
        return if (last.isDigit() || last == ')' || last == '%' || last == '.') {
            state.copy(expression = "$expr%", justEvaluated = false)
        } else {
            state
        }
    }

    private fun parentheses(state: CalcState): CalcState {
        val expr = state.expression
        val open = expr.count { it == '(' } - expr.count { it == ')' }
        val last = expr.lastOrNull()
        val closes = open > 0 && last != null && (last.isDigit() || last == ')' || last == '%' || last == '.')
        return state.copy(expression = expr + if (closes) ')' else '(', justEvaluated = false)
    }

    private fun equals(state: CalcState): CalcState {
        val expr = state.expression
        if (expr.isEmpty()) return state
        return when (val r = Evaluator.evaluate(trimIncomplete(expr))) {
            is Evaluator.Result.Value -> CalcState(
                expression = Evaluator.format(r.value).replace('-', MINUS).let {
                    // keep exponent sign ASCII so it parses as part of the number
                    it.replace("E$MINUS", "E-")
                },
                justEvaluated = true,
            )
            is Evaluator.Result.Error -> state.copy(error = r.kind, preview = "")
        }
    }

    /** Drops trailing operators / open parentheses so a half-typed expression still previews. */
    fun trimIncomplete(expr: String): String {
        var s = expr
        while (s.isNotEmpty() && (s.last() in operators || s.last() == '(')) s = s.dropLast(1)
        return s
    }

    /** Live result shown under the expression; empty when there is nothing worth showing. */
    fun previewOf(expr: String): String {
        val trimmed = trimIncomplete(expr)
        if (trimmed.isEmpty()) return ""
        // A plain number (optionally negative) needs no preview.
        val hasOperation = trimmed.drop(1).any { it in operators || it == '%' || it == '(' } ||
            trimmed.first() == '('
        if (!hasOperation) return ""
        return when (val r = Evaluator.evaluate(trimmed)) {
            is Evaluator.Result.Value -> Evaluator.format(r.value)
                .replace('-', MINUS).replace("E$MINUS", "E-")
            is Evaluator.Result.Error -> ""
        }
    }
}
