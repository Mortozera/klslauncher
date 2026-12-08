package com.irvingguerra.litedash

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.Typography

internal fun relativeAngle(value: Float, zero: Float): Float =
    ((value - zero + 540f) % 360f) - 180f

@Composable
internal fun KlsInclination() {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember(manager) { manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    var angles by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var zero by remember { mutableStateOf(0f to 0f) }
    LifecycleResumeEffect(manager, sensor) {
        val matrix = FloatArray(9)
        val orientation = FloatArray(3)
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                SensorManager.getOrientation(matrix, orientation)
                angles = Math.toDegrees(orientation[1].toDouble()).toFloat() to
                    Math.toDegrees(orientation[2].toDouble()).toFloat()
            }
        }
        if (sensor != null) manager.registerListener(listener, sensor, 200000)
        onPauseOrDispose { manager.unregisterListener(listener); angles = null }
    }
    SettingsCard("KLS Inclinômetro", "Inclinação relativa da central. Calibre com o veículo parado em piso plano. Não use como instrumento de segurança.") {
        val a = angles
        Label(if (sensor == null) "Sensor indisponível nesta central" else if (a == null) "Aguardando sensor" else "Sensor ativo", Typography.body)
        if (a != null) {
            Label("Eixo 1: " + String.format(currentLocale(), "%.1f°", relativeAngle(a.first, zero.first)), Typography.body)
            Label("Eixo 2: " + String.format(currentLocale(), "%.1f°", relativeAngle(a.second, zero.second)), Typography.body)
        }
        Button("Calibrar posição atual", { angles?.let { zero = it } }, enabled = a != null)
        Button("Limpar calibração", { zero = 0f to 0f })
    }
}

@Composable
internal fun KlsQuickPanel() {
    val context = LocalContext.current
    var message by remember { mutableStateOf("") }
    SettingsCard("KLS Central de controle", "Atalhos para funções nativas da central Android.") {
        for ((label, action) in listOf(
            "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS,
            "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
            "Som" to Settings.ACTION_SOUND_SETTINGS,
            "Tela" to Settings.ACTION_DISPLAY_SETTINGS,
            "Aplicativos" to Settings.ACTION_APPLICATION_SETTINGS,
            "Armazenamento" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
            "Localização" to Settings.ACTION_LOCATION_SOURCE_SETTINGS
        )) {
            Button(label, {
                try { context.startActivity(Intent(action)); message = "" }
                catch (_: android.content.ActivityNotFoundException) { message = "Função indisponível nesta central" }
                catch (_: SecurityException) { message = "Acesso não permitido pela central" }
            })
        }
        if (message.isNotEmpty()) Label(message, Typography.body)
    }
}
