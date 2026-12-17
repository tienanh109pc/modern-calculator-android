package dev.expressive.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluatorTest {

    private fun eval(s: String): String = when (val r = Evaluator.evaluate(s)) {
        is Evaluator.Result.Value -> Evaluator.format(r.value)
        is Evaluator.Result.Error -> "ERR:${r.kind}"
    }

    @Test fun precedence() {
        assertEquals("14", eval("2+3×4"))
        assertEquals("20", eval("(2+3)×4"))
        assertEquals("1", eval("10−3×3"))
        assertEquals("2.5", eval("10÷4"))
        assertEquals("7", eval("1+2*3"))
    }

    @Test fun leftAssociativity() {
        assertEquals("5", eval("10−3−2"))
        assertEquals("1.25", eval("10÷4÷2"))
    }

    @Test fun decimalsAreExact() {
        assertEquals("0.3", eval("0.1+0.2"))
        assertEquals("1", eval("1÷3×3"))
        assertEquals("0.333333333333333", eval("1÷3"))
        assertEquals("0.666666666666667", eval("2÷3"))
    }

    @Test fun unaryMinus() {
        assertEquals("-5", eval("−5"))
        assertEquals("-15", eval("5×−3"))
        assertEquals("5", eval("−(−5)"))
        assertEquals("-1", eval("2+−3"))
    }

    @Test fun percent() {
        assertEquals("0.5", eval("50%"))
        assertEquals("50.1", eval("50+10%"))
        assertEquals("20", eval("200×10%"))
    }

    @Test fun implicitMultiplication() {
        assertEquals("6", eval("2(3)"))
        assertEquals("6", eval("(2)(3)"))
        assertEquals("6", eval("(2)3"))
    }

    @Test fun autoClosesParentheses() {
        assertEquals("8", eval("(2+3×(2"))
        assertTrue(eval("(2+3").startsWith("5"))
    }

    @Test fun divideByZero() {
        assertEquals("ERR:DIVIDE_BY_ZERO", eval("5÷0"))
        assertEquals("ERR:DIVIDE_BY_ZERO", eval("1÷(2−2)"))
    }

    @Test fun syntaxErrors() {
        assertEquals("ERR:SYNTAX", eval(""))
        assertEquals("ERR:SYNTAX", eval("5+"))
        assertEquals("ERR:SYNTAX", eval("×5"))
        assertEquals("ERR:SYNTAX", eval("."))
        assertEquals("ERR:SYNTAX", eval("1.2.3"))
        assertEquals("ERR:SYNTAX", eval("()"))
    }

    @Test fun partialDecimalsParse() {
        assertEquals("5", eval("5."))
        assertEquals("0.5", eval(".5"))
    }

    @Test fun largeAndSmallNumbersUseScientific() {
        assertEquals("1E15", eval("1000000000000000"))
        assertEquals("1.23456789E20", eval("123456789×1000000000000"))
        assertEquals("1E-10", eval("1÷10000000000"))
        assertEquals("999999999999999", eval("999999999999999"))
        assertEquals("1E20", eval("1E20"))
        assertEquals("3E-12", eval("1E-12×3"))
    }

    @Test fun overflow() {
        // 1E9000 × 1E9000 exceeds the supported range
        assertEquals("ERR:OVERFLOW", eval("1E9000×1E9000"))
    }

    @Test fun zeroResults() {
        assertEquals("0", eval("5−5"))
        assertEquals("0", eval("0×−3"))
    }
}
