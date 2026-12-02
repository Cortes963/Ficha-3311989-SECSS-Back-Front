package com.example.secss.ui.common

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.example.secss.SecssApplication
import com.example.secss.data.repository.AuthSession
import com.example.secss.ui.LoginActivity
import com.example.secss.ui.UiComponents
import org.json.JSONObject

internal object ScreenParts {
    /** El backend permite consultar PQRS a todos los roles autenticados. */
    val PQRS_ROLES = setOf("ADMINISTRADOR", "JEFE_SEGURIDAD", "CELADOR", "APRENDIZ", "INVITADO")

    /** El backend permite radicar PQRS a todos excepto ADMINISTRADOR. */
    val PQRS_CREATE_ROLES = setOf("JEFE_SEGURIDAD", "CELADOR", "APRENDIZ", "INVITADO")

    /** Reportes: el backend solo permite CELADOR (crea/edita los suyos) y JEFE_SEGURIDAD (consulta). */
    val REPORT_ROLES = setOf("CELADOR", "JEFE_SEGURIDAD")

    private val border = Color.rgb(220, 226, 229)
    private val errorColor = Color.rgb(176, 42, 55)

    /** Devuelve la sesión si existe y el rol está permitido; si no, redirige/cierra y devuelve null. */
    fun requireSession(activity: Activity, allowedRoles: Set<String>): AuthSession? {
        val container = (activity.application as SecssApplication).container
        val session = container.tokenManager.getSession()
        if (session == null) {
            activity.startActivity(Intent(activity, LoginActivity::class.java))
            activity.finish()
            return null
        }
        if (session.role !in allowedRoles) {
            UiComponents.toast(activity, "No tienes permisos para este módulo.")
            activity.finish()
            return null
        }
        return session
    }

    fun card(activity: Activity, parent: LinearLayout): LinearLayout {
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val horizontal = UiComponents.dp(activity, 18)
            val vertical = UiComponents.dp(activity, 14)
            setPadding(horizontal, vertical, horizontal, vertical)
            background = UiComponents.rounded(activity, Color.WHITE, border)
        }
        parent.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(0, UiComponents.dp(activity, 10), 0, 0)
        })
        return card
    }

    fun title(activity: Activity, text: String): TextView =
        UiComponents.label(activity, text).apply {
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(UiComponents.secssNavy)
        }

    fun muted(activity: Activity, text: String): TextView =
        UiComponents.label(activity, text).apply {
            textSize = 13f
            setTextColor(Color.rgb(80, 88, 92))
        }

    fun errorLabel(activity: Activity, text: String): TextView =
        UiComponents.label(activity, text).apply { setTextColor(errorColor) }

    fun chip(activity: Activity, text: String, color: Int): TextView =
        TextView(activity).apply {
            this.text = text
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            val horizontal = UiComponents.dp(activity, 10)
            val vertical = UiComponents.dp(activity, 4)
            setPadding(horizontal, vertical, horizontal, vertical)
            background = UiComponents.rounded(activity, color, color)
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply {
                setMargins(0, UiComponents.dp(activity, 4), 0, UiComponents.dp(activity, 4))
            }
        }

    fun secondaryButton(activity: Activity, text: String) =
        UiComponents.button(activity, text).apply {
            backgroundTintList = ColorStateList.valueOf(UiComponents.secssNavy)
        }

    fun multilineInput(activity: Activity, hintText: String): EditText =
        UiComponents.input(activity, hintText, uppercase = false).apply {
            setSingleLine(false)
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 4
            gravity = Gravity.TOP or Gravity.START
        }

    /** Lee un campo 0/1 que el backend puede entregar como número, booleano o texto. */
    fun intOf(json: JSONObject, key: String): Int = when (val value = json.opt(key)) {
        is Boolean -> if (value) 1 else 0
        is Number -> value.toInt()
        is String -> value.toIntOrNull() ?: 0
        else -> 0
    }

    /** PQRS.estado: 1 RADICADO, 2 EN_TRAMITE, 3 RESUELTO, 4 CERRADO. */
    fun pqrsStatus(estado: Int): Pair<String, Int> = when (estado) {
        1 -> "Radicada" to Color.rgb(108, 117, 125)
        2 -> "En trámite" to Color.rgb(196, 120, 0)
        3 -> "Resuelta" to UiComponents.senaGreen
        4 -> "Cerrada" to UiComponents.secssNavy
        else -> "Sin estado" to Color.rgb(108, 117, 125)
    }

    /** reporte.estado: 0 NO_REVISADO, 1 REVISADO. */
    fun reportStatus(estado: Int): Pair<String, Int> =
        if (estado == 1) "Revisado" to UiComponents.senaGreen
        else "No revisado" to Color.rgb(196, 120, 0)
}
