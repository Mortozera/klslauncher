package com.irvingguerra.litedash
import org.junit.Assert.*
import org.junit.Test
class SensorSearchTest {
    @Test fun searchIgnoresAccentsAndCase() {
        assertTrue(matchesSensorQuery("Pressão do coletor", "map", "PRESSAO"))
        assertTrue(matchesSensorQuery("Rotação", "rpm", " rpm "))
        assertTrue(matchesSensorQuery("Rotação", "rpm", ""))
        assertFalse(matchesSensorQuery("Rotação", "rpm", "óleo"))
    }
}
