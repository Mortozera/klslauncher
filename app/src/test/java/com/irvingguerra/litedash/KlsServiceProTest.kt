package com.irvingguerra.litedash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KlsServiceProTest {
    @Test fun remainingUntilReview() {
        assertEquals(2_000, remainingServiceKm(40_000, 10_000, 48_000))
        assertEquals(0, remainingServiceKm(40_000, 10_000, 50_000))
        assertEquals(-1_500, remainingServiceKm(40_000, 10_000, 51_500))
    }
    @Test fun rejectInvalidInputs() {
        assertNull(remainingServiceKm(-1, 10_000, 10_000))
        assertNull(remainingServiceKm(20_000, 999, 21_000))
        assertNull(remainingServiceKm(20_000, 10_000, 19_000))
        assertNull(remainingServiceKm(20_000, 50_001, 21_000))
        assertNull(remainingServiceKm(0, 10_000, 10_000_000))
    }
}
