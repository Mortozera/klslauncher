package com.irvingguerra.litedash
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
class KlsPerformanceTest {
    @Test fun usage() {
        assertEquals(75, usedPercent(100, 25))
        assertEquals(0, usedPercent(100, 100))
        assertEquals(100, usedPercent(100, 0))
        assertNull(usedPercent(0, 0))
        assertNull(usedPercent(100, 101))
    }
}
