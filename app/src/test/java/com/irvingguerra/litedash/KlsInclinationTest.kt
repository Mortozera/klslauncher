package com.irvingguerra.litedash
import org.junit.Test
import org.junit.Assert.assertEquals
class KlsInclinationTest {
    @Test fun wrap() {
        assertEquals(0f, relativeAngle(20f,20f),0.001f)
        assertEquals(20f, relativeAngle(-170f,170f),0.001f)
        assertEquals(-20f, relativeAngle(170f,-170f),0.001f)
    }
}
