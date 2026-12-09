package com.irvingguerra.litedash

import org.junit.Assert.*
import org.junit.Test

class KlsNwdMonitorTest {
    @Test fun primitiveValues() {
        assertEquals("42", nwdRawValue(42))
        assertEquals("true", nwdRawValue(true))
        assertEquals("255,0", nwdRawValue(byteArrayOf(-1, 0)))
        assertNull(nwdRawValue(Float.NaN))
        assertNull(nwdRawValue("unknown"))
        assertEquals(32, nwdRawValue(IntArray(100))!!.split(",").size)
    }
}
