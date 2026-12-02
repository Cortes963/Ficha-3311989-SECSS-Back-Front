package com.example.secss.data.remote

import android.os.Build
import com.example.secss.BuildConfig

/** Dirección del backend local; en teléfonos físicos se puede configurar con -PsecssApiHost. */
object BackendAddress {
    private const val PORT = 4000

    private fun host(): String {
        BuildConfig.SECSS_API_HOST.trim().takeIf { it.isNotEmpty() }?.let { return it }
        val emulator = Build.FINGERPRINT.startsWith("generic") ||
            Build.MODEL.contains("Emulator") ||
            Build.HARDWARE.contains("ranchu")
        return if (emulator) "10.0.2.2" else "127.0.0.1"
    }

    fun apiBase(): String = "http://${host()}:$PORT/api"

    fun storageUrl(path: String): String {
        val normalized = path.trim().trimStart('/')
        return if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
            normalized
        } else {
            "http://${host()}:$PORT/storage/$normalized"
        }
    }
}
