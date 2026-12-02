package com.example.secss.data.repository

import com.example.secss.data.remote.SecssApiService
import org.json.JSONObject

class ReportRepository(private val apiService: SecssApiService) {

    /** CELADOR ve solo sus reportes; JEFE_SEGURIDAD ve todos. */
    fun getReports(token: String, callback: RepositoryCallback<PagedResult>) {
        apiService.request(
            method = "GET",
            path = "/reportes?limite=100",
            token = token,
            callback = apiCallback(callback) { it.toPaged() }
        )
    }

    fun getReportDetail(token: String, id: Int, callback: RepositoryCallback<JSONObject>) {
        apiService.request(
            method = "GET",
            path = "/reportes/$id",
            token = token,
            callback = apiCallback(callback) { it.optJSONObject("datos") ?: JSONObject() }
        )
    }

    /** Solo CELADOR. entryExitId es opcional (entrada/salida relacionada). */
    fun createReport(
        token: String,
        subject: String,
        text: String,
        entryExitId: Int?,
        callback: RepositoryCallback<String>
    ) {
        val body = JSONObject().put("asunto", subject).put("cuerpo", text)
        if (entryExitId != null) body.put("id_entrada_salida", entryExitId)
        apiService.request(
            method = "POST",
            path = "/reportes",
            body = body,
            token = token,
            callback = apiCallback(callback) {
                it.optString("mensaje", "Reporte registrado correctamente.")
            }
        )
    }

    /** Solo el CELADOR dueño, dentro de la ventana de edición del backend. */
    fun updateReport(
        token: String,
        id: Int,
        subject: String,
        text: String,
        callback: RepositoryCallback<String>
    ) {
        apiService.request(
            method = "PUT",
            path = "/reportes/$id",
            body = JSONObject().put("asunto", subject).put("cuerpo", text),
            token = token,
            callback = apiCallback(callback) { it.optString("mensaje", "Reporte actualizado.") }
        )
    }
}
