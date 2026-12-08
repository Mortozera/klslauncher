package com.irvingguerra.litedash
import org.junit.Assert.*
import org.junit.Test
class KlsLabTest {
    @Test fun gpsFreshness() {
        assertTrue(freshFix(5000, 30f))
        assertFalse(freshFix(5001, 10f))
        assertFalse(freshFix(-1, 10f))
        assertFalse(freshFix(0, Float.NaN))
    }
    @Test fun directions() {
        assertEquals("N", compassDirection(359f))
        assertEquals("L", compassDirection(90f))
        assertEquals("O", compassDirection(-90f))
    }
}
