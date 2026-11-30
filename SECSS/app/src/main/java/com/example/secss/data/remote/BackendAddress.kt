package com.example.secss.data.remote

import android.os.Build

/** Puertos de desarrollo usados por el backend local y por adb reverse. */
object BackendAddress {
    private const val PORT = 4000

    private fun host(): String {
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
