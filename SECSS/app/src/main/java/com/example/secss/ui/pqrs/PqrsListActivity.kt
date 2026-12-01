package com.example.secss.ui.pqrs

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.example.secss.SecssApplication
import com.example.secss.ui.SecssViewModelFactory
import com.example.secss.data.repository.PagedResult
import com.example.secss.ui.UiComponents
import com.example.secss.ui.common.ScreenParts
import com.example.secss.ui.common.UiState
import com.example.secss.ui.common.dateTime
import com.example.secss.ui.common.str

class PqrsListActivity : ComponentActivity() {
    private lateinit var viewModel: PqrsViewModel
    private var token = ""
    private var role = ""

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val session = ScreenParts.requireSession(this, ScreenParts.PQRS_ROLES) ?: return
        token = session.token
        role = session.role
        val container = (application as SecssApplication).container
        viewModel = ViewModelProvider(this, SecssViewModelFactory(container))[PqrsViewModel::class.java]
        viewModel.listState.observe(this) { render(it) }
    }

    override fun onResume() {
        super.onResume()
        if (token.isNotEmpty()) viewModel.loadList(token)
    }

    private fun render(state: UiState<PagedResult>) {
        val root = UiComponents.base(this, "PQRS")
        root.addView(UiComponents.label(this, if (role == "ADMINISTRADOR") {
            "Consulta las PQRS radicadas y responde las solicitudes pendientes."
        } else {
            "Radica peticiones, quejas, reclamos o sugerencias y consulta la respuesta de la administración."
        }))
        if (role in ScreenParts.PQRS_CREATE_ROLES) {
            root.addView(UiComponents.button(this, "Nueva PQRS").apply {
                setOnClickListener {
                    startActivity(Intent(this@PqrsListActivity, PqrsFormActivity::class.java))
                }
            })
        }
        when (state) {
            is UiState.Success -> renderRows(root, state.data)
            is UiState.Error -> {
                root.addView(ScreenParts.errorLabel(this, state.message))
                root.addView(UiComponents.button(this, "Reintentar").apply {
                    setOnClickListener { viewModel.loadList(token) }
                })
            }
            else -> root.addView(UiComponents.label(this, "Cargando…"))
        }
        root.addView(ScreenParts.secondaryButton(this, "Volver al menú SECSS").apply {
            setOnClickListener { finish() }
        })
    }

    private fun renderRows(root: LinearLayout, data: PagedResult) {
        if (data.rows.length() == 0) {
            root.addView(UiComponents.label(this, if (role == "ADMINISTRADOR") {
                "No hay PQRS registradas."
            } else {
                "Aún no has radicado ninguna PQRS."
            }))
            return
        }
        val search = UiComponents.input(this, "Buscar asunto, descripción o solicitante")
        root.addView(search)
        root.addView(ScreenParts.muted(this, "Filtra por estado"))
        val status = Spinner(this).apply {
            adapter = ArrayAdapter(this@PqrsListActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Todos los estados", "Radicada", "En trámite", "Resuelta", "Cerrada"))
        }
        root.addView(status)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list, LinearLayout.LayoutParams(-1, -2))
        val fill = {
            list.removeAllViews()
            val query = search.text.toString().trim().lowercase()
            val selectedState = status.selectedItem?.toString().orEmpty()
            val filtered = (0 until data.rows.length()).mapNotNull { data.rows.optJSONObject(it) }.filter { row ->
                val stateLabel = ScreenParts.pqrsStatus(ScreenParts.intOf(row, "estado")).first
                val submitter = listOf(row.str("primer_nombre", ""), row.str("primer_apellido", "")).filter(String::isNotBlank).joinToString(" ")
                val text = listOf(row.str("asunto", ""), row.str("cuerpo", ""), submitter).joinToString(" ").lowercase()
                (selectedState == "Todos los estados" || stateLabel.equals(selectedState, ignoreCase = true)) && (query.isBlank() || text.contains(query))
            }
            if (filtered.isEmpty()) list.addView(UiComponents.label(this@PqrsListActivity, "No hay PQRS que coincidan con esos filtros."))
            filtered.forEach { row ->
                val card = ScreenParts.card(this, list)
                card.addView(ScreenParts.title(this, row.str("asunto")))
                if (role == "ADMINISTRADOR") {
                    val submitter = listOf(row.str("primer_nombre"), row.str("primer_apellido"))
                        .filter { it.isNotBlank() }.joinToString(" ")
                    card.addView(ScreenParts.muted(this, "Solicitante: ${submitter.ifBlank { "Usuario" }}"))
                }
                val (label, color) = ScreenParts.pqrsStatus(ScreenParts.intOf(row, "estado"))
                card.addView(ScreenParts.chip(this, label, color))
                card.addView(ScreenParts.muted(this, "Radicada: ${row.dateTime("fecha_creacion")}"))
                if (ScreenParts.intOf(row, "tiene_respuesta") == 1) card.addView(ScreenParts.muted(this, "Ya tiene respuesta de la administración."))
                val id = row.optInt("id", 0)
                card.addView(UiComponents.button(this, "Ver detalle").apply {
                    setOnClickListener { startActivity(Intent(this@PqrsListActivity, PqrsDetailActivity::class.java).putExtra(PqrsDetailActivity.EXTRA_ID, id)) }
                })
            }
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = fill()
            override fun afterTextChanged(s: Editable?) = Unit
        })
        status.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = fill()
        }
        fill()
    }
}

/** Detalle de una PQRS propia, con la respuesta del administrador si ya existe. */
