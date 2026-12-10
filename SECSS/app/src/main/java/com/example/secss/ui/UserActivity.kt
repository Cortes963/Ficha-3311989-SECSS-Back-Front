package com.example.secss.ui

import android.graphics.Color
import android.graphics.Typeface
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.secss.SecssApplication
import com.example.secss.data.repository.AuthSession
import com.example.secss.data.repository.RepositoryCallback
import org.json.JSONArray
import org.json.JSONObject

/** Directorio, consulta de usuario, perfil propio y alta/asignación de personal. */
class UserActivity : ComponentActivity() {
    private lateinit var session: AuthSession
    private lateinit var container: LinearLayout
    private val repository by lazy { (application as SecssApplication).container.userRepository }
    private var selectedRole: String? = null
    private var staffRole = ""
    private var selectedExistingId: Int? = null
    private var editingProfile = false
    private var editingAcademic = false
    private var showingDetail = false
    private val academicImages = mutableMapOf<String, Uri>()
    private var pendingAcademicImage: String? = null
    private val academicImagePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val mime = contentResolver.getType(uri)
            if (mime !in setOf("image/jpeg", "image/png", "image/webp")) {
                UiComponents.toast(this, "Selecciona una imagen JPG, PNG o WEBP.")
            } else if ((UiComponents.imageSizeBytes(this, uri) ?: 0L) > UiComponents.maxImageSizeBytes) {
                UiComponents.toast(this, "Cada imagen debe pesar 5 MB o menos.")
            } else {
                pendingAcademicImage?.let { academicImages[it] = uri }
                UiComponents.toast(this, "Imagen académica seleccionada.")
            }
        }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        session = (application as SecssApplication).container.tokenManager.getSession() ?: run { finish(); return }
        when (intent.getStringExtra(EXTRA_MODE)) {
            MODE_PROFILE -> showProfile()
            MODE_REGISTER -> showRegistration(intent.getStringExtra(EXTRA_ROLE).orEmpty())
            else -> {
                selectedRole = intent.getStringExtra(EXTRA_ROLE)?.takeIf { it.isNotBlank() }
                showDirectory()
            }
        }
    }

    private fun base(title: String): LinearLayout {
        container = UiComponents.base(this, title)
        container.addView(UiComponents.button(this, "Volver") {
            if (showingDetail) showDirectory() else onBackPressedDispatcher.onBackPressed()
        })
        return container
    }

    private fun showDirectory() {
        showingDetail = false
        val roleTitle = selectedRole?.replace('_', ' ') ?: "Todos los usuarios"
        val root = base(roleTitle)
        root.addView(UiComponents.label(this, when (session.role) {
            "CELADOR" -> "Solo puedes consultar invitados y reactivar una cuenta de invitado inactiva."
            "JEFE_SEGURIDAD" -> "Puedes consultar usuarios y administrar el estado de los celadores."
            else -> "Consulta usuarios. Los cambios de estado dependen de tu rol y de la clase de usuario."
        }))
        if (session.role == "ADMINISTRADOR" && selectedRole == "JEFE_SEGURIDAD") {
            root.addView(UiComponents.button(this, "Registrar o asignar jefe de seguridad") { showRegistration("JEFE_SEGURIDAD") })
        }
        if (session.role == "JEFE_SEGURIDAD" && selectedRole == "CELADOR") {
            root.addView(UiComponents.button(this, "Registrar o asignar celador") { showRegistration("CELADOR") })
        }
        val loading = UiComponents.label(this, "Cargando usuarios…")
        root.addView(loading)
        repository.list(session.token, selectedRole, object : RepositoryCallback<JSONArray> {
            override fun onSuccess(value: JSONArray) {
                root.removeView(loading)
                val search = UiComponents.input(this@UserActivity, "Buscar nombre, documento o ficha")
                root.addView(search)
                val users = (0 until value.length()).mapNotNull { value.optJSONObject(it) }
                val statusSpinner = addSpinner(root, "Estado", listOf("Todos", "Activo", "Inactivo"))
                val roleOptions = listOf("Todos") + users.flatMap { user ->
                    (user.optJSONArray("roles")?.toRoleList().orEmpty() + user.optJSONArray("roles_asignados")?.toRoleList().orEmpty())
                }.distinct().sorted()
                val roleSpinner = addSpinner(root, "Rol", roleOptions)
                val fichaOptions = listOf("Todas") + users.map { it.optString("ficha") }.filter { it.isNotBlank() && it != "null" }.distinct().sorted()
                val fichaSpinner = addSpinner(root, "Ficha", fichaOptions)
                val sortSpinner = addSpinner(root, "Orden", listOf("Recientes", "Nombre A-Z", "Nombre Z-A", "Documento"))
                val list = LinearLayout(this@UserActivity).apply { orientation = LinearLayout.VERTICAL }
                root.addView(list, LinearLayout.LayoutParams(-1, -2))
                val fill = {
                    list.removeAllViews()
                    val query = search.text.toString().trim().lowercase()
                    val stateFilter = statusSpinner.selectedItem?.toString().orEmpty()
                    val roleFilter = roleSpinner.selectedItem?.toString().orEmpty()
                    val fichaFilter = fichaSpinner.selectedItem?.toString().orEmpty()
                    val filtered = users.filter { user ->
                        val active = user.optInt("estado") == 1
                        val roles = user.optJSONArray("roles")?.toRoleList().orEmpty()
                        val assigned = user.optJSONArray("roles_asignados")?.toRoleList().orEmpty()
                        val stateMatches = stateFilter == "Todos" || (stateFilter == "Activo") == active
                        val roleMatches = roleFilter == "Todos" || roleFilter in roles || roleFilter in assigned
                        val ficha = user.optString("ficha").takeUnless { it == "null" }.orEmpty()
                        val fichaMatches = fichaFilter == "Todas" || ficha == fichaFilter
                        val text = listOf(user.optString("nombre"), user.optString("numero_documento"), ficha, roles.joinToString(), assigned.joinToString()).joinToString(" ").lowercase()
                        stateMatches && roleMatches && fichaMatches && (query.isBlank() || text.contains(query))
                    }.let { matches ->
                        when (sortSpinner.selectedItemPosition) {
                            1 -> matches.sortedBy { it.optString("nombre").lowercase() }
                            2 -> matches.sortedByDescending { it.optString("nombre").lowercase() }
                            3 -> matches.sortedBy { it.optString("numero_documento").toLongOrNull() ?: Long.MAX_VALUE }
                            else -> matches
                        }
                    }
                    if (filtered.isEmpty()) list.addView(UiComponents.label(this@UserActivity, "No hay usuarios que coincidan con esos filtros."))
                    filtered.forEach { user ->
                        val id = user.optInt("id")
                        val activeRoles = user.optJSONArray("roles")?.toRoleList().orEmpty()
                        val assignedRoles = user.optJSONArray("roles_asignados")?.toRoleList().orEmpty()
                        val displayRoles = if (activeRoles.isNotEmpty()) activeRoles.joinToString() else assignedRoles.joinToString { "$it (inactivo)" }.ifBlank { "Sin rol" }
                        val name = user.optString("nombre", "Usuario")
                        val card = LinearLayout(this@UserActivity).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(UiComponents.dp(this@UserActivity, 14), UiComponents.dp(this@UserActivity, 10), UiComponents.dp(this@UserActivity, 14), UiComponents.dp(this@UserActivity, 10))
                            background = UiComponents.rounded(this@UserActivity, Color.WHITE, Color.rgb(220, 226, 229))
                        }
                        list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, UiComponents.dp(this@UserActivity, 8), 0, 0) })
                        card.addView(UiComponents.label(this@UserActivity, name).apply { textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(UiComponents.secssNavy) })
                        card.addView(UiComponents.label(this@UserActivity, "${user.optString("tipo_documento")} ${user.optString("numero_documento")} · $displayRoles · ${if (user.optInt("estado") == 1) "Activo" else "Inactivo"}"))
                        card.addView(UiComponents.button(this@UserActivity, "Consultar") { loadDetail(id, name, activeRoles) })
                    }
                }
                val watcher = object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = fill()
                    override fun afterTextChanged(s: Editable?) = Unit
                }
                search.addTextChangedListener(watcher)
                listOf(statusSpinner, roleSpinner, fichaSpinner, sortSpinner).forEach { spinner ->
                    spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
                        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = fill()
                    }
                }
                fill()
            }
            override fun onError(message: String) { loading.text = message }
        })
    }

    private fun loadDetail(id: Int, name: String, roles: List<String>) {
        repository.user(session.token, id, object : RepositoryCallback<JSONObject> {
            override fun onSuccess(value: JSONObject) {
                showingDetail = true
                val root = base("Perfil de usuario")
                val assignedRoles = value.optJSONArray("roles_asignados")?.toRoleList().orEmpty().ifEmpty { roles }
                root.addView(UiComponents.label(this@UserActivity, name).apply { textSize = 21f; setTypeface(null, Typeface.BOLD); setTextColor(UiComponents.secssNavy) })
                val details = listOf(
                    "Documento" to "${value.optString("tipo_documento")} ${value.optString("numero_documento")}",
                    "Correo" to value.optString("correo"), "Celular" to value.optString("n_celular"),
                    "Roles activos" to roles.joinToString().ifBlank { "Sin rol activo" },
                    "Roles asignados" to assignedRoles.joinToString().ifBlank { "Sin roles" },
                    "Estado" to if (value.optInt("estado") == 1) "Activo" else "Inactivo"
                )
                details.forEach { (label, text) -> root.addView(UiComponents.label(this@UserActivity, "$label: $text")) }
                value.optJSONObject("detalle_aprendiz")?.let { academic ->
                    root.addView(UiComponents.label(this@UserActivity, "Información académica").apply { textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(UiComponents.secssNavy) })
                    listOf("Ficha" to academic.optString("ficha"), "Centro" to academic.optString("nombre_centro"), "Dirección" to academic.optString("direccion"), "Vinculación" to academic.optString("fecha_vinculacion"), "Terminación" to academic.optString("fecha_terminacion"))
                        .forEach { (label, text) -> if (text.isNotBlank() && text != "null") root.addView(UiComponents.label(this@UserActivity, "$label: $text")) }
                }
                val nextState = if (value.optInt("estado") == 1) 0 else 1
                if (canChangeTargetState(assignedRoles, nextState)) {
                    root.addView(UiComponents.button(this@UserActivity, if (nextState == 0) "Deshabilitar usuario" else "Habilitar usuario") {
                        repository.changeState(session.token, id, nextState, callback = object : RepositoryCallback<String> {
                            override fun onSuccess(value: String) { UiComponents.toast(this@UserActivity, value); showDirectory() }
                            override fun onError(message: String) = UiComponents.toast(this@UserActivity, message)
                        })
                    })
                }
            }
            override fun onError(message: String) = UiComponents.toast(this@UserActivity, message)
        })
    }

    private fun canChangeTargetState(targetRoles: List<String>, nextState: Int): Boolean = when (session.role) {
        "ADMINISTRADOR" -> targetRoles.none { it == "ADMINISTRADOR" } && targetRoles.any { it in setOf("JEFE_SEGURIDAD", "APRENDIZ", "INVITADO") }
        "JEFE_SEGURIDAD" -> "CELADOR" in targetRoles
        "CELADOR" -> nextState == 1 && "INVITADO" in targetRoles
        else -> false
    }

    private fun showProfile() {
        editingProfile = false
        editingAcademic = false
        academicImages.clear()
        repository.profile(session.token, object : RepositoryCallback<JSONObject> {
            override fun onSuccess(value: JSONObject) { renderProfile(value) }
            override fun onError(message: String) { base("Mi perfil").addView(UiComponents.label(this@UserActivity, message)) }
        })
    }

    private fun renderProfile(profile: JSONObject) {
        val root = base("Mi información y cuenta")
        root.addView(UiComponents.label(this, "${profile.optString("tipo_documento")} ${profile.optString("numero_documento")} · ${profile.optJSONArray("roles")?.toRoleList()?.joinToString().orEmpty()}"))
        val canEdit = "INVITADO" !in profile.optJSONArray("roles")?.toRoleList().orEmpty()
        val name1 = field(root, "Primer nombre", profile.optString("primer_nombre"), !editingProfile || !canEdit)
        val name2 = field(root, "Segundo nombre", profile.optString("segundo_nombre"), !editingProfile || !canEdit)
        val last1 = field(root, "Primer apellido", profile.optString("primer_apellido"), !editingProfile || !canEdit)
        val last2 = field(root, "Segundo apellido", profile.optString("segundo_apellido"), !editingProfile || !canEdit)
        val phone = field(root, "Celular", profile.optString("n_celular"), !editingProfile || !canEdit, InputType.TYPE_CLASS_PHONE)
        val email = field(root, "Correo", profile.optString("correo"), !editingProfile || !canEdit, InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val detail = profile.optJSONObject("detalle_aprendiz")
        if (detail != null) {
            root.addView(UiComponents.label(this, "Información académica").apply { textSize = 19f; setTypeface(null, Typeface.BOLD); setTextColor(UiComponents.secssNavy) })
            val ficha = field(root, "Ficha", detail.optString("ficha"), !editingAcademic || "APRENDIZ" !in profile.optJSONArray("roles")?.toRoleList().orEmpty())
            val centerId = field(root, "Código del centro", detail.optString("id_centro"), !editingAcademic || "APRENDIZ" !in profile.optJSONArray("roles")?.toRoleList().orEmpty(), InputType.TYPE_CLASS_NUMBER)
            root.addView(UiComponents.label(this, "Centro actual: ${detail.optString("nombre_centro", "—")}"))
            val address = field(root, "Dirección", detail.optString("direccion"), !editingAcademic || "APRENDIZ" !in profile.optJSONArray("roles")?.toRoleList().orEmpty())
            val linked = field(root, "Fecha de vinculación (AAAA-MM-DD)", detail.optString("fecha_vinculacion"), !editingAcademic || "APRENDIZ" !in profile.optJSONArray("roles")?.toRoleList().orEmpty())
            val ended = field(root, "Fecha de terminación (AAAA-MM-DD)", detail.optString("fecha_terminacion"), !editingAcademic || "APRENDIZ" !in profile.optJSONArray("roles")?.toRoleList().orEmpty())
            val isApprentice = "APRENDIZ" in profile.optJSONArray("roles")?.toRoleList().orEmpty()
            if (isApprentice && editingAcademic) {
                listOf(
                    "imagen_url_carnet_sena" to "Foto del carné SENA",
                    "imagen_url_identificacion" to "Documento de identidad",
                    "imagen_url_aprendiz" to "Foto de perfil"
                ).forEach { (key, label) ->
                    root.addView(UiComponents.button(this, if (academicImages.containsKey(key)) "$label · imagen seleccionada" else "Seleccionar $label") {
                        pendingAcademicImage = key
                        academicImagePicker.launch(arrayOf("image/*"))
                    })
                }
            }
            if (isApprentice) root.addView(UiComponents.button(this, if (editingAcademic) "Guardar detalle académico" else "Editar detalle académico") {
                if (!editingAcademic) { editingAcademic = true; renderProfile(profile) }
                else {
                    val parsedCenterId = centerId.text.toString().trim().toIntOrNull()
                    if (parsedCenterId == null) { UiComponents.toast(this, "Indica un código de centro válido."); return@button }
                    val body = JSONObject().put("ficha", ficha.text.toString().trim()).put("id_centro", parsedCenterId).put("direccion", address.text.toString().trim()).put("fecha_vinculacion", linked.text.toString().trim().ifBlank { JSONObject.NULL }).put("fecha_terminacion", ended.text.toString().trim().ifBlank { JSONObject.NULL })
                    repository.updateAcademicDetail(session.token, body, academicImages.toMap(), object : RepositoryCallback<String> {
                        override fun onSuccess(value: String) { UiComponents.toast(this@UserActivity, value); showProfile() }
                        override fun onError(message: String) = UiComponents.toast(this@UserActivity, message)
                    })
                }
            })
        }
        if (canEdit) root.addView(UiComponents.button(this, if (editingProfile) "Guardar cambios" else "Editar perfil") {
            if (!editingProfile) { editingProfile = true; renderProfile(profile) }
            else {
                val body = JSONObject().put("primer_nombre", name1.text.toString().trim()).put("segundo_nombre", name2.text.toString().trim().ifBlank { JSONObject.NULL }).put("primer_apellido", last1.text.toString().trim()).put("segundo_apellido", last2.text.toString().trim().ifBlank { JSONObject.NULL }).put("n_celular", phone.text.toString().trim()).put("correo", email.text.toString().trim())
                repository.updateProfile(session.token, body, object : RepositoryCallback<String> {
                    override fun onSuccess(value: String) { UiComponents.toast(this@UserActivity, value); showProfile() }
                    override fun onError(message: String) = UiComponents.toast(this@UserActivity, message)
                })
            }
        })
        root.addView(UiComponents.label(this, "Cambiar contraseña").apply { textSize = 19f; setTypeface(null, Typeface.BOLD); setTextColor(UiComponents.secssNavy) })
        val current = field(root, "Contraseña actual", "", false, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        val next = field(root, "Nueva contraseña", "", false, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        root.addView(UiComponents.button(this, "Actualizar contraseña") {
            if (next.text.length < 8) { UiComponents.toast(this, "La nueva contraseña debe tener al menos 8 caracteres."); return@button }
            repository.updatePassword(session.token, current.text.toString(), next.text.toString(), object : RepositoryCallback<String> {
                override fun onSuccess(value: String) { UiComponents.toast(this@UserActivity, value); showProfile() }
                override fun onError(message: String) = UiComponents.toast(this@UserActivity, message)
            })
        })
        root.addView(UiComponents.button(this, "Desactivar mi cuenta") {
            repository.changeState(session.token, 0, 0, self = true, callback = object : RepositoryCallback<String> {
                override fun onSuccess(value: String) {
                    (application as SecssApplication).container.tokenManager.clearSession()
                    UiComponents.toast(this@UserActivity, value)
                    startActivity(Intent(this@UserActivity, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK))
                    finishAffinity()
                }
                override fun onError(message: String) = UiComponents.toast(this@UserActivity, message)
            })
        })
    }

    private fun showRegistration(role: String) {
        staffRole = role
        selectedExistingId = null
        val root = base(if (role == "JEFE_SEGURIDAD") "Registrar jefe de seguridad" else "Registrar celador")
        root.addView(UiComponents.label(this, "Puedes crear una cuenta o asignar el rol a un usuario elegible. La asignación respeta las restricciones del backend."))
        root.addView(UiComponents.button(this, "Buscar usuario existente") { searchEligible(root) })
        val documentType = field(root, "Tipo de documento (CC, TI, CE, PEP o PPT)", "CC", false)
        val document = field(root, "Número de documento", "", false)
        val firstName = field(root, "Primer nombre", "", false)
        val secondName = field(root, "Segundo nombre (opcional)", "", false)
        val lastName = field(root, "Primer apellido", "", false)
        val secondLastName = field(root, "Segundo apellido (opcional)", "", false)
        val phone = field(root, "Celular", "", false, InputType.TYPE_CLASS_PHONE)
        val email = field(root, "Correo", "", false, InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val password = field(root, "Contraseña (opcional; mínimo 8 caracteres)", "", false, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        root.addView(UiComponents.button(this, "Crear usuario y asignar rol") {
            if (listOf(document, firstName, lastName, phone, email).any { it.text.isBlank() }) { UiComponents.toast(this, "Completa documento, nombre, apellido, celular y correo."); return@button }
            val user = JSONObject().put("tipo_documento", documentType.text.toString().trim()).put("numero_documento", document.text.toString().trim()).put("primer_nombre", firstName.text.toString().trim()).put("segundo_nombre", secondName.text.toString().trim().ifBlank { JSONObject.NULL }).put("primer_apellido", lastName.text.toString().trim()).put("segundo_apellido", secondLastName.text.toString().trim().ifBlank { JSONObject.NULL }).put("n_celular", phone.text.toString().trim()).put("correo", email.text.toString().trim())
            if (password.text.isNotBlank()) user.put("password", password.text.toString())
            submitStaff(JSONObject().put("usuario", user))
        })
    }

    private fun searchEligible(root: LinearLayout) {
        val query = field(root, "Nombre o documento (mínimo 2 caracteres)", "", false)
        root.addView(UiComponents.button(this, "Buscar elegibles") {
            if (query.text.trim().length < 2) { UiComponents.toast(this, "Escribe al menos dos caracteres."); return@button }
            repository.eligible(session.token, query.text.toString(), staffRole, object : RepositoryCallback<JSONArray> {
                override fun onSuccess(value: JSONArray) {
                    if (value.length() == 0) UiComponents.toast(this@UserActivity, "No hay usuarios elegibles.")
                    for (i in 0 until value.length()) {
                        val item = value.optJSONObject(i) ?: continue
                        val id = item.optInt("id")
                        root.addView(UiComponents.button(this@UserActivity, "${item.optString("nombre")} · ${item.optString("numero_documento")} · ${(item.optJSONArray("roles")?.toRoleList() ?: emptyList()).joinToString()}") {
                            selectedExistingId = id
                            UiComponents.toast(this@UserActivity, "Seleccionado: ${item.optString("nombre")}")
                        })
                    }
                    root.addView(UiComponents.button(this@UserActivity, "Asignar rol al usuario seleccionado") {
                        val id = selectedExistingId
                        if (id == null) UiComponents.toast(this@UserActivity, "Selecciona un usuario de la lista.") else submitStaff(JSONObject().put("id_usuario", id))
                    })
                }
                override fun onError(message: String) = UiComponents.toast(this@UserActivity, message)
            })
        })
    }

    private fun submitStaff(body: JSONObject) {
        repository.registerStaff(session.token, staffRole, body, object : RepositoryCallback<JSONObject> {
            override fun onSuccess(value: JSONObject) {
                val credentials = value.optJSONObject("credenciales_temporales")
                val message = if (credentials != null) "${value.optString("mensaje")}\nCorreo: ${credentials.optString("correo")}\nContraseña temporal: ${credentials.optString("password")}" else value.optString("mensaje")
                Toast.makeText(this@UserActivity, message, Toast.LENGTH_LONG).show()
                finish()
            }
            override fun onError(message: String) = UiComponents.toast(this@UserActivity, message)
        })
    }

    private fun field(root: LinearLayout, label: String, value: String, readOnly: Boolean, inputType: Int = InputType.TYPE_CLASS_TEXT): EditText {
        root.addView(UiComponents.label(this, label))
        val uppercase = !Regex("correo|password|contraseña|fecha", RegexOption.IGNORE_CASE).containsMatchIn(label)
        return UiComponents.input(this, label, uppercase).apply {
            setText(if (value == "null") "" else value)
            this.inputType = inputType
            isEnabled = !readOnly
            root.addView(this)
        }
    }

    private fun addSpinner(root: LinearLayout, label: String, options: List<String>): Spinner {
        root.addView(UiComponents.label(this, label))
        return Spinner(this).apply {
            adapter = ArrayAdapter(this@UserActivity, android.R.layout.simple_spinner_dropdown_item, options)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = UiComponents.dp(this@UserActivity, 6) }
            root.addView(this)
        }
    }

    private fun JSONArray.toRoleList() = (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }

    companion object {
        const val EXTRA_MODE = "user_mode"
        const val EXTRA_ROLE = "user_role"
        const val MODE_PROFILE = "profile"
        const val MODE_REGISTER = "register"
    }
}
