package dev.expressive.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorLogicTest {

    private fun press(vararg keys: Key, from: CalcState = CalcState()): CalcState =
        keys.fold(from) { s, k -> CalculatorLogic.reduce(s, k) }

    private fun digits(s: String): Array<Key> = s.map { c ->
        when (c) {
            '.' -> Key.Decimal
            '+', '−', '×', '÷' -> Key.Operator(c)
            '%' -> Key.Percent
            '(' -> Key.Parentheses
            else -> Key.Digit(c)
        }
    }.toTypedArray()

    @Test fun typingBuildsExpressionAndPreview() {
        val s = press(*digits("12+3×4"))
        assertEquals("12+3×4", s.expression)
        assertEquals("24", s.preview)
    }

    @Test fun noPreviewForPlainNumber() {
        assertEquals("", press(*digits("123")).preview)
    }

    @Test fun previewIgnoresTrailingOperator() {
        assertEquals("5", press(*digits("2+3+")).preview)
    }

    @Test fun operatorReplacesPreviousOperator() {
        assertEquals("5×", press(*digits("5+×")).expression)
        assertEquals("5−", press(*digits("5+−")).expression)
    }

    @Test fun negativeOperandAfterTimes() {
        assertEquals("5×−", press(*digits("5×−")).expression)
        assertEquals("5+", press(*digits("5×−+")).expression)
        assertEquals("-15", press(*digits("5×−3"), Key.Equals).expression.replace('−', '-'))
    }

    @Test fun onlyMinusAllowedAtStart() {
        assertEquals("", press(Key.Operator('×')).expression)
        assertEquals("−", press(Key.Operator('−')).expression)
    }

    @Test fun singleDecimalPointPerNumber() {
        assertEquals("1.25", press(*digits("1.2.5")).expression)
        assertEquals("0.", press(Key.Decimal).expression)
        assertEquals("3+0.", press(*digits("3+.")).expression)
    }

    @Test fun noLeadingZeros() {
        assertEquals("5", press(*digits("005")).expression)
        assertEquals("1+5", press(*digits("1+05")).expression)
        assertEquals("100", press(*digits("100")).expression)
    }

    @Test fun smartParentheses() {
        assertEquals("(", press(Key.Parentheses).expression)
        assertEquals("(2+3)", press(Key.Parentheses, *digits("2+3"), Key.Parentheses).expression)
        assertEquals("(2+(", press(Key.Parentheses, *digits("2+"), Key.Parentheses).expression)
        val s = press(Key.Parentheses, *digits("2+3"), Key.Parentheses, *digits("×4"))
        assertEquals("20", s.preview)
    }

    @Test fun equalsShowsResultAndNextDigitStartsFresh() {
        val s = press(*digits("7×6"), Key.Equals)
        assertEquals("42", s.expression)
        assertTrue(s.justEvaluated)
        assertEquals("9", press(Key.Digit('9'), from = s).expression)
        assertEquals("42+", press(Key.Operator('+'), from = s).expression)
    }

    @Test fun divideByZeroShowsErrorAndKeepsExpression() {
        val s = press(*digits("5÷0"), Key.Equals)
        assertEquals("5÷0", s.expression)
        assertEquals(Evaluator.ErrorKind.DIVIDE_BY_ZERO, s.error)
        assertNull(press(Key.Backspace, from = s).error)
    }

    @Test fun backspaceAndClear() {
        assertEquals("12", press(*digits("123"), Key.Backspace).expression)
        assertEquals("", press(*digits("123+4"), Key.Clear).expression)
        assertEquals("", press(Key.Backspace).expression)
    }

    @Test fun backspaceNeverLeavesDanglingExponent() {
        val s = CalcState(expression = "1E-5", justEvaluated = true)
        assertEquals("1", press(Key.Backspace, from = s).expression)
    }

    @Test fun percentOnlyAfterNumber() {
        assertEquals("", press(Key.Percent).expression)
        assertEquals("50%", press(*digits("50%")).expression)
        assertEquals("0.5", press(*digits("50%")).preview)
    }

    @Test fun scientificResultCanBeUsedAgain() {
        val s = press(*digits("1÷10000000000"), Key.Equals)
        assertEquals("1E-10", s.expression)
        assertEquals("2E-10", press(*digits("×2"), from = s).preview)
    }

    @Test fun negativeResultContinues() {
        val s = press(*digits("2−5"), Key.Equals)
        assertEquals("−3", s.expression)
        assertEquals("-1", press(*digits("+2"), from = s).preview.replace('−', '-'))
    }
}
