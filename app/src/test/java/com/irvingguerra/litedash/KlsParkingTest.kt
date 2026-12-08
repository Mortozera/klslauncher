package com.irvingguerra.litedash
import org.junit.Test
import org.junit.Assert.*
class KlsParkingTest {
    @Test fun coordinates() {
        assertTrue(validParkingCoordinates(-28.26, -52.4))
        assertFalse(validParkingCoordinates(91.0, 0.0))
        assertFalse(validParkingCoordinates(0.0, 181.0))
        assertFalse(validParkingCoordinates(Double.NaN, 0.0))
    }
}
