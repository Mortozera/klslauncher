package com.irvingguerra.litedash

import android.content.Context
import java.io.File
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object FutureModelLoader {
    private const val LIMIT = 1024 * 1024
    private val kinds = setOf("gauge", "clock", "button", "icon-base")
    private fun valid(bytes: ByteArray): Boolean {
        if (bytes.size !in 20..LIMIT) return false
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return b.int == 0x46546c67 && b.int == 2 && b.int == bytes.size
    }
    suspend fun load(context: Context, design: String, kind: String): ByteBuffer? = withContext(Dispatchers.IO) {
        if (design !in futureGaugeIds || kind !in kinds) return@withContext null
        val name = design.replace('_','-') + "-" + kind + ".glb"
        val dir = File(context.cacheDir, "future-models").apply { mkdirs() }
        val file = File(dir, name)
        try {
            val cached = if (file.isFile && file.length() <= LIMIT) file.readBytes() else null
            val bytes = if (cached != null && valid(cached)) cached else {
                val connection = URL("https://raw.githubusercontent.com/Mortozera/litedashtheme/future-wallpapers/models/" + name).openConnection() as javax.net.ssl.HttpsURLConnection
                connection.connectTimeout = 8000
                connection.readTimeout = 10000
                val data = try {
                    connection.inputStream.use { input ->
                        val out = java.io.ByteArrayOutputStream()
                        val chunk = ByteArray(8192)
                        while (true) {
                            val n = input.read(chunk)
                            if (n < 0) break
                            if (out.size() + n > LIMIT) throw java.io.IOException("Model too large")
                            out.write(chunk,0,n)
                        }
                        out.toByteArray()
                    }
                } finally { connection.disconnect() }
                if (!valid(data)) return@withContext null
                file.writeBytes(data)
                data
            }
            ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.LITTLE_ENDIAN).apply { put(bytes); rewind() }
        } catch (e: java.io.IOException) { null }
    }
}
