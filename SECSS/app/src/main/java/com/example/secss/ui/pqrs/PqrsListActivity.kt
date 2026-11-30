package com.example.secss.ui.pqrs

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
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
        for (index in 0 until data.rows.length()) {
            val row = data.rows.optJSONObject(index) ?: continue
            val card = ScreenParts.card(this, root)
            card.addView(ScreenParts.title(this, row.str("asunto")))
            if (role == "ADMINISTRADOR") {
                val submitter = listOf(row.str("primer_nombre"), row.str("primer_apellido"))
                    .filter { it.isNotBlank() }.joinToString(" ")
                card.addView(ScreenParts.muted(this, "Solicitante: ${submitter.ifBlank { "Usuario" }}"))
            }
            val (label, color) = ScreenParts.pqrsStatus(ScreenParts.intOf(row, "estado"))
            card.addView(ScreenParts.chip(this, label, color))
            card.addView(ScreenParts.muted(this, "Radicada: ${row.dateTime("fecha_creacion")}"))
            if (ScreenParts.intOf(row, "tiene_respuesta") == 1) {
                card.addView(ScreenParts.muted(this, "Ya tiene respuesta de la administración."))
            }
            val id = row.optInt("id", 0)
            card.addView(UiComponents.button(this, "Ver detalle").apply {
                setOnClickListener {
                    startActivity(
                        Intent(this@PqrsListActivity, PqrsDetailActivity::class.java)
                            .putExtra(PqrsDetailActivity.EXTRA_ID, id)
                    )
                }
            })
        }
    }
}

/** Detalle de una PQRS propia, con la respuesta del administrador si ya existe. */
