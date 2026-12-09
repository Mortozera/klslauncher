package com.irvingguerra.litedash

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.Typography

@Composable
internal fun KlsFileCenter() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf<Uri?>(null) }
    var message by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        selected = it
        message = if (it == null) "Nenhum arquivo selecionado" else "Arquivo selecionado"
    }
    SettingsCard("KLS File Center", "Abra arquivos pelo seletor seguro do Android, incluindo USB quando disponível.") {
        Button("Selecionar arquivo", { picker.launch(arrayOf("*/*")) })
        selected?.let { uri ->
            val mime = remember(uri) { runCatching { context.contentResolver.getType(uri) }.getOrNull() }
            Label("Tipo: ${mime ?: "Desconhecido"}", Typography.body)
            Button("Abrir arquivo", {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime ?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                }.onFailure { message = "Nenhum aplicativo compatível" }
            })
            Button("Compartilhar arquivo", {
                runCatching {
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(mime ?: "application/octet-stream").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Compartilhar arquivo"))
                }.onFailure { message = "Compartilhamento indisponível" }
            })
            Button("Limpar seleção", { selected = null; message = "" })
        }
        if (message.isNotEmpty()) Label(message, Typography.body)
    }
}

@Composable
internal fun KlsSystemInfo() {
    val context = LocalContext.current
    var message by remember { mutableStateOf("") }
    SettingsCard("KLS System · Informações", "Informações fornecidas pelo Android; a versão do MCU não é inferida.") {
        Label("Fabricante: ${android.os.Build.MANUFACTURER}", Typography.body)
        Label("Modelo: ${android.os.Build.MODEL}", Typography.body)
        Label("Android: ${android.os.Build.VERSION.RELEASE} · API ${android.os.Build.VERSION.SDK_INT}", Typography.body)
        Label("Arquiteturas: ${android.os.Build.SUPPORTED_ABIS.joinToString()}", Typography.body)
        Label("Processadores disponíveis: ${Runtime.getRuntime().availableProcessors()}", Typography.body)
        val metrics = context.resources.displayMetrics
        Label("Tela: ${metrics.widthPixels} × ${metrics.heightPixels} px", Typography.body)
        Button("Gerenciar KLSLauncher", {
            runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }
                .onFailure { message = "Configuração indisponível" }
        })
        Button("Gerenciar aplicativos Android", {
            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) }
                .onFailure { message = "Configuração indisponível" }
        })
        if (message.isNotEmpty()) Label(message, Typography.body)
    }
}
