package com.example.secss.ui.common

object MotorcyclePlate {
    // Serie usual: 3 letras + 2 dígitos; algunas series autorizadas agregan una letra final.
    private val pattern = Regex("^[A-Z]{3}\\d{2}[A-Z]?$")

    fun isValid(value: String): Boolean = pattern.matches(value.trim().uppercase())
}
