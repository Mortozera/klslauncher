package com.irvingguerra.litedash.feature.obd

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FreezeFrameTest {
    @Test
    fun decodesFrameZeroWithOrWithoutCanHeaders() {
        assertArrayEquals(intArrayOf(0x1F, 0x40), parseFreezeFramePid(0x0C, listOf("420C001F40")))
        assertArrayEquals(intArrayOf(0x1F, 0x40), parseFreezeFramePid(0x0C, listOf("7E805420C001F400000")))
    }

    @Test
    fun ignoresOtherFramesAndDecodesTheStoredFault() {
        assertNull(parseFreezeFramePid(0x0C, listOf("420C011F40", "410C1F40", "420D0023")))
        assertNull(freezeFrameCode(intArrayOf(0, 0)))
        assertNull(freezeFrameCode(intArrayOf(3)))
        assertEquals("P0301", freezeFrameCode(intArrayOf(3, 1)))
    }
}
