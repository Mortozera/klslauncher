package com.irvingguerra.litedash

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.LocalColors
import com.irvingguerra.litedash.core.ui.SwitchRow
import com.irvingguerra.litedash.core.ui.TextInput
import com.irvingguerra.litedash.core.ui.Typography
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date

private const val BACKUP_MAX_BYTES = 2 * 1024 * 1024

private fun String.decimalInput() = filter { it in "0123456789.," }.take(13)
private fun String.decimalNumber() = replace(',', '.').toDoubleOrNull()

@Composable
internal fun GarageFuel(history: GarageHistory) {
    val c = LocalColors.current
    val locale = currentLocale()
    val number = remember(locale) { NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 } }
    val date = remember(locale) { DateFormat.getDateInstance(DateFormat.MEDIUM, locale) }
    var km by rememberSaveable { mutableStateOf("") }
    var liters by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var full by rememberSaveable { mutableStateOf(false) }
    var shown by rememberSaveable { mutableStateOf(10) }
    val currentKm = km.decimalNumber()?.takeIf { it in 0.0..10_000_000.0 }
    val currentLiters = liters.decimalNumber()?.takeIf { it in 0.01..1_000.0 }
    val currentPrice = price.decimalNumber()?.takeIf { it in 0.01..1_000.0 }
    val lastKm = history.fuel.firstOrNull()?.odometerKm
    val olderMileage = currentKm != null && lastKm != null && currentKm < lastKm
    val today = Day.today()
    val monthTotal = remember(history.fuel, today.year, today.month) {
        history.fuel.filter { val day = dayAt(it.date); day.year == today.year && day.month == today.month }.sumOf { it.cost }
    }

    SettingsCard(stringResource(R.string.garage_fuel)) {
        Label(stringResource(R.string.garage_fuel_month, number.format(monthTotal)), Typography.body)
        val economy = remember(history.fuel) { fuelConsumption(history.fuel) }
        Label(
            if (economy != null) stringResource(R.string.garage_fuel_efficiency, number.format(economy.kmPerLiter), number.format(economy.costPerKm))
            else stringResource(R.string.garage_fuel_need_full),
            Typography.small, c.textMuted,
        )
        TextInput(km, { km = it.decimalInput() }, stringResource(R.string.garage_fuel_odometer), Modifier.fillMaxWidth())
        TextInput(liters, { liters = it.decimalInput() }, stringResource(R.string.garage_fuel_liters), Modifier.fillMaxWidth())
        TextInput(price, { price = it.decimalInput() }, stringResource(R.string.garage_fuel_price), Modifier.fillMaxWidth())
        if (olderMileage) Label(stringResource(R.string.garage_fuel_older), Typography.small, c.warning)
        SwitchRow(stringResource(R.string.garage_fuel_full), full, { full = it })
        Button(stringResource(R.string.garage_fuel_save), {
            if (currentKm != null && currentLiters != null && currentPrice != null && !olderMileage) {
                history.addFuel(FuelRecord(System.currentTimeMillis(), currentKm, currentLiters, currentPrice, full))
                km = ""
                liters = ""
                price = ""
                full = false
            }
        }, primary = true, enabled = currentKm != null && currentLiters != null && currentPrice != null && !olderMileage)
    }
    if (history.fuel.isNotEmpty()) SettingsCard(stringResource(R.string.garage_fuel_history)) {
        for (entry in history.fuel.take(shown)) {
            Label(stringResource(R.string.garage_fuel_entry, date.format(Date(entry.date)),
                number.format(entry.odometerKm), number.format(entry.liters), number.format(entry.cost)), Typography.body)
            if (entry.full) Label(stringResource(R.string.garage_fuel_full), Typography.small, c.textMuted)
        }
        if (shown < history.fuel.size) Button(stringResource(R.string.trips_show_more, shown, history.fuel.size), { shown += 10 })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GarageBackup(history: GarageHistory, trip: TripRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val alerts = LocalAlerts.current
    val title = stringResource(R.string.garage_backup_restore)
    val confirm = stringResource(R.string.garage_backup_confirm)
    val confirmBody = stringResource(R.string.garage_backup_replace)
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Int?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val snapshot = history.snapshot(trip.serviceMeters.toLong())
        busy = true
        scope.launch {
            status = try {
                withContext(Dispatchers.IO) {
                    val bytes = snapshot.encode().toByteArray(Charsets.UTF_8)
                    require(bytes.size <= BACKUP_MAX_BYTES)
                    checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
                }
                R.string.garage_backup_saved
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                R.string.garage_backup_error
            } finally {
                busy = false
            }
        }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                        val bytes = ByteArrayOutputStream()
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            require(bytes.size() + count <= BACKUP_MAX_BYTES)
                            bytes.write(buffer, 0, count)
                        }
                        GarageSnapshot.decode(bytes.toString("UTF-8"))
                    }
                }
                alerts.ask(Alert(title, confirm, confirmBody) {
                    history.restore(snapshot, trip.serviceMeters.toLong())
                    status = R.string.garage_backup_restored
                })
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                status = R.string.garage_backup_error
            } finally {
                busy = false
            }
        }
    }

    SettingsCard(stringResource(R.string.garage_backup), stringResource(R.string.garage_backup_help)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(stringResource(R.string.garage_backup_export), { save.launch("KLSLauncher-Garagem.json") }, primary = true, enabled = !busy)
            Button(title, { load.launch(arrayOf("application/json", "application/octet-stream")) }, enabled = !busy)
        }
        if (busy) Label(stringResource(R.string.checking), Typography.small)
        status?.let { Label(stringResource(it), Typography.small) }
    }
}
