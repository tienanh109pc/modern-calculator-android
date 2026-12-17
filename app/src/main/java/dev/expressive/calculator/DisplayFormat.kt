package dev.expressive.calculator

/**
 * Turns the internal expression (always '.' as decimal point) into what the user sees,
 * with locale-aware decimal and digit-group separators, e.g. "1234567.5" -> "1.234.567,5"
 * for Vietnamese or "1,234,567.5" for English.
 */
object DisplayFormat {

    fun format(expr: String, decimalSep: Char, groupSep: Char): String {
        val out = StringBuilder()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            if (c.isDigit() || c == '.') {
                val start = i
                while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                val run = expr.substring(start, i)
                val dot = run.indexOf('.')
                val intPart = if (dot >= 0) run.substring(0, dot) else run
                val fracPart = if (dot >= 0) run.substring(dot + 1) else null
                out.append(group(intPart, groupSep))
                if (fracPart != null) out.append(decimalSep).append(fracPart)
                // Exponent digits are shown as typed, without grouping.
                if (i < expr.length && expr[i] == 'E') {
                    out.append('E')
                    i++
                    if (i < expr.length && expr[i] == '-') { out.append('-'); i++ }
                    while (i < expr.length && expr[i].isDigit()) { out.append(expr[i]); i++ }
                }
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }

    private fun group(digits: String, sep: Char): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder()
        val first = digits.length % 3
        if (first > 0) sb.append(digits, 0, first)
        var j = first
        while (j < digits.length) {
            if (sb.isNotEmpty()) sb.append(sep)
            sb.append(digits, j, j + 3)
            j += 3
        }
        return sb.toString()
    }
}
