package com.irvingguerra.litedash

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.AtomicFile
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.TextInput
import com.irvingguerra.litedash.core.ui.Typography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal fun garagePhotoSample(width: Int, height: Int): Int {
    require(width > 0 && height > 0)
    var sample = 1
    while (maxOf(width, height) / sample > 1600) sample *= 2
    return sample
}

private fun importGaragePhoto(context: Context, uri: Uri, file: AtomicFile): Bitmap {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val options = BitmapFactory.Options().apply {
        inSampleSize = garagePhotoSample(bounds.outWidth, bounds.outHeight)
    }
    val bitmap = requireNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) })
    val stream = file.startWrite()
    try {
        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 88, stream))
        file.finishWrite(stream)
    } catch (e: Exception) {
        file.failWrite(stream)
        throw e
    }
    return bitmap
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GaragePhotoProfile(d: Dependencies) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("kls_garage_profile", Context.MODE_PRIVATE) }
    val file = remember(context) { AtomicFile(File(context.filesDir, "garage_photo.jpg")) }
    val scope = rememberCoroutineScope()
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var model by remember { mutableStateOf(prefs.getString("model", "") ?: "") }
    var year by remember { mutableStateOf(prefs.getString("year", "") ?: "") }
    var plate by remember { mutableStateOf(prefs.getString("plate", "") ?: "") }
    var mileage by remember { mutableStateOf(prefs.getString("mileage", "") ?: "") }
    var fuel by remember { mutableStateOf(prefs.getString("fuel", "") ?: "") }
    var insurance by remember { mutableStateOf(prefs.getString("insurance", "") ?: "") }
    var licensing by remember { mutableStateOf(prefs.getString("licensing", "") ?: "") }
    var tireSize by remember { mutableStateOf(prefs.getString("tireSize", "") ?: "") }
    var notes by remember { mutableStateOf(prefs.getString("notes", "") ?: "") }
    LaunchedEffect(file) {
        photo = withContext(Dispatchers.IO) { runCatching { file.openRead().use { BitmapFactory.decodeStream(it) } }.getOrNull() }
        busy = false
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && !busy) {
            busy = true
            error = false
            scope.launch {
                try {
                    photo = withContext(Dispatchers.IO) { importGaragePhoto(context, uri, file) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    error = true
                } finally { busy = false }
            }
        }
    }
    SettingsCard("Minha garagem") {
        Label(d.prefs.carName ?: "Meu veículo", Typography.subtitle)
        photo?.let {
            Image(it.asImageBitmap(), contentDescription = "Foto do veículo", modifier = Modifier.fillMaxWidth().height(240.dp), contentScale = ContentScale.Fit)
        } ?: Label("Adicione uma foto real do seu veículo.", Typography.body)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button("Carregar foto", { picker.launch("image/*") }, primary = true, enabled = !busy)
            Button("Remover foto", {
                busy = true
                scope.launch {
                    withContext(Dispatchers.IO) { file.delete() }
                    photo = null
                    busy = false
                }
            }, enabled = !busy && photo != null)
        }
        if (error) Label("Não foi possível importar esta imagem.", Typography.small)
        Label("Dados do veículo (preenchimento manual)", Typography.label)
        TextInput(model, { model = it.take(80); prefs.edit { putString("model", model) } }, "Marca e modelo", Modifier.fillMaxWidth())
        TextInput(year, { year = it.filter(Char::isDigit).take(4); prefs.edit { putString("year", year) } }, "Ano", Modifier.fillMaxWidth())
        TextInput(plate, { plate = it.uppercase().take(10); prefs.edit { putString("plate", plate) } }, "Placa", Modifier.fillMaxWidth())
        TextInput(mileage, { mileage = it.filter(Char::isDigit).take(7); prefs.edit { putString("mileage", mileage) } }, "Odômetro (km)", Modifier.fillMaxWidth())
        TextInput(fuel, { fuel = it.take(40); prefs.edit { putString("fuel", fuel) } }, "Combustível", Modifier.fillMaxWidth())
        TextInput(tireSize, { tireSize = it.take(40); prefs.edit { putString("tireSize", tireSize) } }, "Medida dos pneus", Modifier.fillMaxWidth())
        TextInput(insurance, { insurance = it.take(80); prefs.edit { putString("insurance", insurance) } }, "Vencimento do seguro", Modifier.fillMaxWidth())
        TextInput(licensing, { licensing = it.take(80); prefs.edit { putString("licensing", licensing) } }, "Vencimento do licenciamento", Modifier.fillMaxWidth())
        TextInput(notes, { notes = it.take(300); prefs.edit { putString("notes", notes) } }, "Observações", Modifier.fillMaxWidth())
        Label("Foto e dados armazenados localmente. O odômetro manual não altera as leituras OBD2.", Typography.small)
    }
}
