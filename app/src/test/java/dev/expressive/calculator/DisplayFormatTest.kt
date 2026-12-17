package dev.expressive.calculator

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayFormatTest {
    @Test fun englishGrouping() {
        assertEquals("1,234,567.5+12", DisplayFormat.format("1234567.5+12", '.', ','))
    }

    @Test fun vietnameseGrouping() {
        assertEquals("1.234.567,5×3", DisplayFormat.format("1234567.5×3", ',', '.'))
    }

    @Test fun exponentNotGrouped() {
        assertEquals("1,5E-12345", DisplayFormat.format("1.5E-12345", ',', '.'))
    }

    @Test fun partialInput() {
        assertEquals("0,", DisplayFormat.format("0.", ',', '.'))
        assertEquals("(1.000+", DisplayFormat.format("(1000+", ',', '.'))
    }
}
