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
        val consumption = fuelConsumption(listOf(full, partial, baseline))!!
        assertEquals(10.0, consumption.kmPerLiter, 0.001)
        assertEquals(0.5, consumption.costPerKm, 0.001)
        assertNull(fuelConsumption(listOf(full, partial)))
    }

    @Test
    fun backupRoundTripKeepsDateOnlyServicesAndFuel() {
        val service = ServiceRecord(1_700_000_000_000, -100, 0, setOf("oil"), "óleo", 12)
        val fuel = FuelRecord(1_700_000_000_001, 1_400.0, 30.0, 5.0, true)
        val snapshot = GarageSnapshot(50_000, listOf(service), listOf(fuel))
        assertEquals(snapshot, GarageSnapshot.decode(snapshot.encode()))
    }
}
