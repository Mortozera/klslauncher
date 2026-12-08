package com.irvingguerra.litedash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GarageHistoryTest {
    @Test
    fun fuelEconomyCountsPartialFillsBetweenFullTanks() {
        val full = FuelRecord(3, 1_400.0, 30.0, 5.0, true)
        val partial = FuelRecord(2, 1_100.0, 10.0, 5.0, false)
        val baseline = FuelRecord(1, 1_000.0, 45.0, 5.0, true)
        assertEquals(10.0, fuelEconomy(listOf(full, partial, baseline))!!, 0.001)
        assertNull(fuelEconomy(listOf(full, partial)))
    }

    @Test
    fun backupRoundTripKeepsDateOnlyServicesAndFuel() {
        val service = ServiceRecord(1_700_000_000_000, -100, 0, setOf("oil"), "óleo", 12)
        val fuel = FuelRecord(1_700_000_000_001, 1_400.0, 30.0, 5.0, true)
        val snapshot = GarageSnapshot(50_000, listOf(service), listOf(fuel))
        assertEquals(snapshot, GarageSnapshot.decode(snapshot.encode()))
    }
}
