package com.irvingguerra.litedash

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.LocalColors
import com.irvingguerra.litedash.core.ui.SwitchRow
import com.irvingguerra.litedash.core.ui.TextInput
import com.irvingguerra.litedash.core.ui.Typography
import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import kotlin.math.ceil

private enum class ServiceItem(val key: String, val title: Int) {
    OIL("oil", R.string.service_oil), OIL_FILTER("oil_filter", R.string.service_oil_filter),
    AIR_FILTER("air_filter", R.string.service_air_filter), CABIN_FILTER("cabin_filter", R.string.service_cabin_filter),
    FUEL_FILTER("fuel_filter", R.string.service_fuel_filter), BRAKES("brakes", R.string.service_brakes),
    BRAKE_FLUID("brake_fluid", R.string.service_brake_fluid), COOLANT("coolant", R.string.service_coolant),
    TIRES("tires", R.string.service_tires), BATTERY("battery", R.string.service_battery),
    BELT("belt", R.string.service_belt), SPARK_PLUGS("spark_plugs", R.string.service_spark_plugs),
    TRANSMISSION("transmission", R.string.service_transmission), OTHER("other", R.string.service_other),
}

private data class ServiceRecord(val date: Long, val meters: Long, val intervalKm: Int, val items: Set<String>, val notes: String)

private class ServiceHistory(context: Context) {
    private val prefs = context.getSharedPreferences("garage_service", Context.MODE_PRIVATE)
    var records by mutableStateOf(read())
        private set

    private fun read(): List<ServiceRecord> = runCatching {
        val data = JSONArray(prefs.getString("records", "[]"))
        (0 until data.length()).mapNotNull { i ->
            val item = data.optJSONObject(i) ?: return@mapNotNull null
            val parts = item.optJSONArray("items") ?: return@mapNotNull null
            val date = item.optLong("date")
            val interval = item.optInt("interval")
            if (date <= 0 || interval !in 1..200_000) return@mapNotNull null
            ServiceRecord(date, item.optLong("meters").coerceAtLeast(0), interval,
                (0 until parts.length()).map { parts.optString(it) }.toSet(), item.optString("notes"))
        }
    }.getOrDefault(emptyList())

    fun add(record: ServiceRecord) {
        records = listOf(record) + records
        val data = JSONArray()
        for (entry in records) {
            data.put(JSONObject().put("date", entry.date).put("meters", entry.meters)
                .put("interval", entry.intervalKm).put("items", JSONArray(entry.items.toList())).put("notes", entry.notes))
        }
        prefs.edit { putString("records", data.toString()) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VirtualGarage(d: Dependencies, open: (SettingsSection) -> Unit) {
    val context = LocalContext.current
    val locale = currentLocale()
    val numbers = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val dates = remember(locale) { DateFormat.getDateInstance(DateFormat.MEDIUM, locale) }
    val c = LocalColors.current
    val history = remember(context) { ServiceHistory(context) }
    val trip = d.trip
    var selected by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var interval by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var visible by rememberSaveable { mutableStateOf(10) }
    val intervalKm = interval.toIntOrNull()?.takeIf { it in 1..200_000 }

    SettingsCard {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(stringResource(R.string.your_car), { open(SettingsSection.CAR) })
            Button(stringResource(R.string.tires), { open(SettingsSection.TIRES) })
        }
    }
    SettingsCard(stringResource(R.string.garage_obd)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (page in WorkshopPage.entries) {
                Button(stringResource(page.title), {
                    d.obdModule = true
                    openWorkshopPage(page)
                    open(SettingsSection.WORKSHOP)
                }, primary = page == WorkshopPage.ADAPTER)
            }
        }
    }
    SettingsCard(stringResource(R.string.garage_gps_title), stringResource(R.string.garage_gps_help)) {
        SwitchRow(stringResource(R.string.garage_gps_track), trip.tracksServiceMileage, trip::setServiceTracking)
        if (trip.tracksServiceMileage) PreciseLocationNote(trip)
        Label(stringResource(R.string.garage_gps_total, numbers.format((trip.serviceMeters / 1_000).toLong())), Typography.body)
    }

    val currentServices = remember(history.records) {
        ServiceItem.entries.mapNotNull { item -> history.records.firstOrNull { item.key in it.items }?.let { item to it } }
    }
    if (currentServices.isNotEmpty()) SettingsCard(stringResource(R.string.garage_service_due)) {
        for ((item, record) in currentServices) {
            val remaining = ceil(record.intervalKm - (trip.serviceMeters - record.meters).coerceAtLeast(0.0) / 1_000).toLong()
            val status = if (remaining <= 0) stringResource(R.string.garage_service_overdue)
                else stringResource(R.string.garage_service_remaining, numbers.format(remaining))
            Label(stringResource(R.string.garage_service_status, stringResource(item.title), status), Typography.body,
                if (remaining <= 0) c.warning else c.text)
        }
    }

    SettingsCard(stringResource(R.string.garage_service_new), stringResource(R.string.garage_service_help)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (item in ServiceItem.entries) {
                val checked = item.key in selected
                val label = stringResource(item.title)
                Button(if (checked) "✓ $label" else label, {
                    selected = ArrayList(if (checked) selected - item.key else selected + item.key)
                }, primary = checked)
            }
        }
        TextInput(interval, { interval = it.filter { digit -> digit in '0'..'9' }.take(6) },
            stringResource(R.string.garage_service_interval), Modifier.fillMaxWidth())
        TextInput(notes, { notes = it.take(160) }, stringResource(R.string.garage_service_notes), Modifier.fillMaxWidth())
        Button(stringResource(R.string.garage_service_save), {
            if (intervalKm != null && selected.isNotEmpty()) {
                trip.flushServiceMileage()
                history.add(ServiceRecord(System.currentTimeMillis(), trip.serviceMeters.toLong(), intervalKm, selected.toSet(), notes.trim()))
                selected = arrayListOf()
                interval = ""
                notes = ""
            }
        }, primary = true, enabled = intervalKm != null && selected.isNotEmpty())
    }
    if (history.records.isNotEmpty()) SettingsCard(stringResource(R.string.garage_service_history)) {
        for (entry in history.records.take(visible)) {
            val parts = ServiceItem.entries.filter { it.key in entry.items }.map { stringResource(it.title) }.joinToString(", ")
            Label(stringResource(R.string.garage_service_entry, dates.format(Date(entry.date)), parts,
                numbers.format(entry.intervalKm)), Typography.body)
            if (entry.notes.isNotEmpty()) Label(entry.notes, Typography.small, c.textMuted)
        }
        if (visible < history.records.size) Button(stringResource(R.string.trips_show_more, visible, history.records.size), { visible += 10 })
    }
}
