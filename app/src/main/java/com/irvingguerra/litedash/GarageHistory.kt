package com.irvingguerra.litedash

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.GregorianCalendar

internal data class ServiceRecord(
    val date: Long, val meters: Long, val intervalKm: Int, val items: Set<String>, val notes: String, val months: Int,
) {
    fun dueDate(): Day? = months.takeIf { it > 0 }?.let { dayAt(date).plusMonths(it.toLong()) }
}

internal data class FuelRecord(val date: Long, val odometerKm: Double, val liters: Double, val pricePerLiter: Double, val full: Boolean) {
    val cost get() = liters * pricePerLiter
}

internal fun dayAt(millis: Long): Day {
    val date = GregorianCalendar().apply { timeInMillis = millis }
    return Day(date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1, date.get(Calendar.DAY_OF_MONTH))
}

/** Partial fills between two full tanks count in the distance-per-liter calculation. */
internal data class FuelConsumption(val kmPerLiter: Double, val costPerKm: Double)

internal fun fuelConsumption(newestFirst: List<FuelRecord>): FuelConsumption? {
    val end = newestFirst.indexOfFirst { it.full }
    if (end < 0) return null
    val previous = newestFirst.subList(end + 1, newestFirst.size).indexOfFirst { it.full }
    if (previous < 0) return null
    val start = end + 1 + previous
    val distance = newestFirst[end].odometerKm - newestFirst[start].odometerKm
    val fills = newestFirst.subList(end, start)
    val liters = fills.sumOf { it.liters }
    if (distance <= 0 || liters <= 0) return null
    return FuelConsumption(distance / liters, fills.sumOf { it.cost } / distance)
}

internal data class GarageSnapshot(val gpsMeters: Long, val services: List<ServiceRecord>, val fuel: List<FuelRecord>) {
    fun encode() = JSONObject().put("version", 1).put("gpsMeters", gpsMeters)
        .put("services", encodeService(services)).put("fuel", encodeFuel(fuel)).toString()

    companion object {
        fun decode(text: String): GarageSnapshot {
            val json = JSONObject(text)
            require(json.getInt("version") == 1)
            val meters = json.getLong("gpsMeters")
            require(meters in 0..MAX_METERS)
            return GarageSnapshot(meters, decodeService(json.getJSONArray("services")), decodeFuel(json.getJSONArray("fuel")))
        }
    }
}

private const val MAX_METERS = 1_000_000_000_000L

private fun encodeService(records: List<ServiceRecord>) = JSONArray(records.map { entry ->
    JSONObject().put("date", entry.date).put("meters", entry.meters).put("interval", entry.intervalKm)
        .put("months", entry.months).put("items", JSONArray(entry.items.toList())).put("notes", entry.notes)
})

private fun decodeService(data: JSONArray): List<ServiceRecord> = List(data.length()) { i ->
    val entry = data.getJSONObject(i)
    val parts = entry.getJSONArray("items")
    val date = entry.getLong("date")
    val meters = entry.getLong("meters")
    val interval = entry.getInt("interval")
    val months = entry.optInt("months", 0)
    val notes = entry.optString("notes")
    require(date in 1..253_402_300_799_999L && meters in -MAX_METERS..MAX_METERS)
    require(interval in 0..200_000 && months in 0..120 && (interval != 0 || months != 0))
    require(parts.length() in 1..32 && notes.length <= 160)
    ServiceRecord(date, meters, interval, List(parts.length()) { parts.getString(it) }.toSet(), notes, months)
}.sortedByDescending { it.date }

private fun encodeFuel(records: List<FuelRecord>) = JSONArray(records.map {
    JSONObject().put("date", it.date).put("km", it.odometerKm).put("liters", it.liters)
        .put("price", it.pricePerLiter).put("full", it.full)
})

private fun decodeFuel(data: JSONArray): List<FuelRecord> = List(data.length()) { i ->
    val entry = data.getJSONObject(i)
    val record = FuelRecord(entry.getLong("date"), entry.getDouble("km"), entry.getDouble("liters"),
        entry.getDouble("price"), entry.getBoolean("full"))
    require(record.date in 1..253_402_300_799_999L && record.odometerKm in 0.0..10_000_000.0)
    require(record.liters in 0.01..1_000.0 && record.pricePerLiter in 0.01..1_000.0)
    record
}.sortedByDescending { it.date }

internal class GarageHistory(context: Context) {
    private val prefs = context.getSharedPreferences("garage_service", Context.MODE_PRIVATE)
    var records by mutableStateOf(runCatching { decodeService(JSONArray(prefs.getString("records", "[]"))) }.getOrDefault(emptyList()))
        private set
    var fuel by mutableStateOf(runCatching { decodeFuel(JSONArray(prefs.getString("fuel", "[]"))) }.getOrDefault(emptyList()))
        private set

    fun add(record: ServiceRecord) {
        records = listOf(record) + records
        prefs.edit { putString("records", encodeService(records).toString()) }
    }

    fun addFuel(record: FuelRecord) {
        fuel = listOf(record) + fuel
        prefs.edit { putString("fuel", encodeFuel(fuel).toString()) }
    }

    fun snapshot(gpsMeters: Long) = GarageSnapshot(gpsMeters, records, fuel)

    fun restore(snapshot: GarageSnapshot, currentGpsMeters: Long) {
        // Keep the distance already driven since service, even when restoring to another unit.
        val restored = snapshot.services.map { it.copy(meters = currentGpsMeters - (snapshot.gpsMeters - it.meters).coerceIn(0, MAX_METERS)) }
        prefs.edit {
            putString("records", encodeService(restored).toString())
            putString("fuel", encodeFuel(snapshot.fuel).toString())
        }
        records = restored
        fuel = snapshot.fuel
    }
}
