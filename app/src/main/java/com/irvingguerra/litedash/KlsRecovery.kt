package com.irvingguerra.litedash

import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Process
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

internal object KlsRecovery {
    @Volatile var active = false
        private set
    private fun marker(c: Context) = File(c.filesDir, "kls_recovery.flag")
    private fun report(c: Context) = File(c.filesDir, "kls_crash.txt")
    fun install(c: Context) {
        active = marker(c).exists()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                marker(c).writeText("1")
                report(c).writeText(("KLSLauncher ${BuildConfig.VERSION_NAME} | Android ${Build.VERSION.SDK_INT} | ${Build.MODEL}\n" +
                    thread.name + "\n" + error.stackTraceToString()).take(32000))
            } catch (_: Throwable) { }
            if (previous != null) previous.uncaughtException(thread, error)
            else Process.killProcess(Process.myPid())
        }
    }
    fun show(activity: MainActivity) {
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        fun label(s: String) { column.addView(TextView(activity).apply { text = s; textSize = 18f }) }
        fun button(s: String, action: () -> Unit) {
            column.addView(Button(activity).apply { text = s; setOnClickListener { action() } })
        }
        label("KLSLauncher · Recuperação")
        label("Uma falha foi registrada. Os serviços automotivos não serão iniciados nesta sessão. Suas configurações foram preservadas.")
        button("Copiar relatório de erro") {
            val data = runCatching { report(activity).readText().take(32000) }.getOrDefault("Relatório indisponível")
            activity.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("KLS crash", data))
        }
        button("Tentar novamente · reabra o aplicativo") {
            if (marker(activity).delete() || !marker(activity).exists()) {
                activity.finishAndRemoveTask()
                Process.killProcess(Process.myPid())
            }
        }
        button("Configurações do Android") {
            runCatching { activity.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS)) }
        }
        activity.setContentView(ScrollView(activity).apply { addView(column) })
    }
}
