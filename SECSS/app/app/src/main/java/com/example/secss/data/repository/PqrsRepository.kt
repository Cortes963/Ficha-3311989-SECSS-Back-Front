package com.example.secss.data.repository

import com.example.secss.data.remote.SecssApiService
import org.json.JSONObject

class PqrsRepository(private val apiService: SecssApiService) {

    /** El backend devuelve solo las PQRS del usuario del token (excepto ADMINISTRADOR). */
    fun getPqrs(token: String, callback: RepositoryCallback<PagedResult>) {
        apiService.request(
            method = "GET",
            path = "/pqrs?limite=100",
            token = token,
            callback = apiCallback(callback) { it.toPaged() }
        )
    }

    /** Incluye la respuesta del administrador (respuesta_*) cuando ya existe. */
    fun getPqrsDetail(token: String, id: Int, callback: RepositoryCallback<JSONObject>) {
        apiService.request(
            method = "GET",
            path = "/pqrs/$id",
            token = token,
            callback = apiCallback(callback) { it.optJSONObject("datos") ?: JSONObject() }
        )
    }

    fun createPqrs(
        token: String,
        subject: String,
        text: String,
        callback: RepositoryCallback<String>
    ) {
        apiService.request(
            method = "POST",
            path = "/pqrs",
            body = JSONObject().put("asunto", subject).put("cuerpo", text),
            token = token,
            callback = apiCallback(callback) { it.optString("mensaje", "PQRS radicada.") }
        )
    }

    /** Solo el dueño, mientras esté RADICADA y dentro de la ventana de edición del backend. */
    fun updatePqrs(
        token: String,
        id: Int,
        subject: String,
        text: String,
        callback: RepositoryCallback<String>
    ) {
        apiService.request(
            method = "PUT",
            path = "/pqrs/$id",
            body = JSONObject().put("asunto", subject).put("cuerpo", text),
            token = token,
            callback = apiCallback(callback) { it.optString("mensaje", "PQRS actualizada.") }
        )
    }

    /** Solo ADMINISTRADOR puede responder una PQRS; el backend impide respuestas duplicadas. */
    fun answerPqrs(
        token: String,
        id: Int,
        subject: String,
        text: String,
        callback: RepositoryCallback<String>
    ) {
        apiService.request(
            method = "POST",
            path = "/pqrs/$id/respuesta",
            body = JSONObject().put("asunto", subject).put("cuerpo", text),
            token = token,
            callback = apiCallback(callback) { it.optString("mensaje", "Respuesta registrada.") }
        )
    }
}
