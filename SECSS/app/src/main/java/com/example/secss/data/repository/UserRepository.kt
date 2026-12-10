package com.example.secss.data.repository

import android.net.Uri
import com.example.secss.data.remote.ApiCallback
import com.example.secss.data.remote.SecssApiService
import org.json.JSONArray
import org.json.JSONObject

/** Acceso móvil al módulo de usuarios. La API conserva la autorización final por rol. */
class UserRepository(private val api: SecssApiService) {
    fun list(token: String, role: String?, callback: RepositoryCallback<JSONArray>) {
        val query = buildString {
            append("?limite=100")
            role?.let { append("&rol=$it") }
        }
        api.request("GET", "/users$query", token = token, callback = mapped(callback) { it.optJSONArray("datos") ?: JSONArray() })
    }

    fun profile(token: String, callback: RepositoryCallback<JSONObject>) =
        api.request("GET", "/users/me", token = token, callback = mapped(callback) { it.optJSONObject("datos") ?: JSONObject() })

    fun user(token: String, id: Int, callback: RepositoryCallback<JSONObject>) =
        api.request("GET", "/users/$id", token = token, callback = mapped(callback) { it.optJSONObject("datos") ?: JSONObject() })

    fun changeState(token: String, id: Int, state: Int, self: Boolean = false, callback: RepositoryCallback<String>) =
        api.request("PATCH", if (self) "/users/me/estado" else "/users/$id/estado", JSONObject().put("estado", state), token, callback = mapped(callback) { it.optString("mensaje") })

    fun updateProfile(token: String, body: JSONObject, callback: RepositoryCallback<String>) =
        api.request("PATCH", "/users/me", body, token, callback = mapped(callback) { it.optString("mensaje") })

    fun updateAcademicDetail(token: String, body: JSONObject, files: Map<String, Uri>, callback: RepositoryCallback<String>) =
        api.request("PATCH", "/users/me/aprendiz", body, token, files, mapped(callback) { it.optString("mensaje") })

    fun updatePassword(token: String, current: String, next: String, callback: RepositoryCallback<String>) =
        api.request("PATCH", "/users/me/password", JSONObject().put("password_actual", current).put("password_nueva", next), token, callback = mapped(callback) { it.optString("mensaje") })

    fun eligible(token: String, query: String, role: String, callback: RepositoryCallback<JSONArray>) =
        api.request("GET", "/users/elegibles?q=${query.encodeQuery()}&rol=$role", token = token, callback = mapped(callback) { it.optJSONArray("datos") ?: JSONArray() })

    fun registerStaff(token: String, role: String, body: JSONObject, callback: RepositoryCallback<JSONObject>) {
        val endpoint = if (role == "JEFE_SEGURIDAD") "/users/jefe" else "/users/celador"
        api.request("POST", endpoint, body, token, callback = mapped(callback) { it })
    }

    private fun String.encodeQuery() = java.net.URLEncoder.encode(this, "UTF-8")

    private fun <T> mapped(callback: RepositoryCallback<T>, transform: (JSONObject) -> T) = object : ApiCallback {
        override fun onSuccess(response: JSONObject) = callback.onSuccess(transform(response))
        override fun onFailure(message: String) = callback.onError(message)
    }
}
