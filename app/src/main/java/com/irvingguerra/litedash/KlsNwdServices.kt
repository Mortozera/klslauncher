package com.irvingguerra.litedash

import android.content.Context
import android.content.pm.PackageManager

/** Read-only inspection. No service binding, starting, or permission requests. */
@Suppress("DEPRECATION")
internal fun klsNwdServiceReport(context: Context): String {
    val pm = context.packageManager
    return listOf("com.nwd.can.service", "com.nwd.can.setting").joinToString("\n") { pkg ->
        try {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SERVICES or PackageManager.GET_PERMISSIONS)
            val services = info.services.orEmpty().take(40).joinToString("\n") { s ->
                val permission = s.permission
                val access = if (permission == null) "sem permissão declarada" else
                    if (pm.checkPermission(permission, context.packageName) == PackageManager.PERMISSION_GRANTED)
                        "$permission (concedida)" else "$permission (não concedida)"
                "${s.name} | exportado=${s.exported} | ativo=${s.enabled} | $access"
            }
            "$pkg | versão ${info.versionName ?: "?"}\n" + services.ifEmpty { "Nenhum serviço declarado visível" }
        } catch (_: PackageManager.NameNotFoundException) {
            "$pkg: não encontrado ou não visível"
        } catch (_: Exception) {
            "$pkg: consulta indisponível"
        }
    }
}
