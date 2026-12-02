package com.example.secss.ui.report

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

class ReportListActivity : ComponentActivity() {
    private lateinit var viewModel: ReportViewModel
    private var token = ""
    private var role = ""

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val session = ScreenParts.requireSession(this, ScreenParts.REPORT_ROLES) ?: return
        token = session.token
        role = session.role
        val container = (application as SecssApplication).container
        viewModel = ViewModelProvider(this, SecssViewModelFactory(container))[ReportViewModel::class.java]
        viewModel.listState.observe(this) { render(it) }
    }

    override fun onResume() {
        super.onResume()
        if (token.isNotEmpty()) viewModel.loadList(token)
    }

    private fun render(state: UiState<PagedResult>) {
        val root = UiComponents.base(this, "Reportes")
        root.addView(
            UiComponents.label(
                this,
                if (role == "CELADOR") {
                    "Registra reportes sobre lo ocurrido en el complejo y consulta los tuyos."
                } else {
                    "Consulta los reportes registrados por los celadores."
                }
            )
        )
        if (role == "CELADOR") {
            root.addView(UiComponents.button(this, "Nuevo reporte").apply {
                setOnClickListener {
                    startActivity(Intent(this@ReportListActivity, ReportFormActivity::class.java))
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
            root.addView(UiComponents.label(this, "No hay reportes registrados."))
            return
        }
        for (index in 0 until data.rows.length()) {
            val row = data.rows.optJSONObject(index) ?: continue
            val card = ScreenParts.card(this, root)
            card.addView(ScreenParts.title(this, row.str("asunto")))
            val (label, color) = ScreenParts.reportStatus(ScreenParts.intOf(row, "estado"))
            card.addView(ScreenParts.chip(this, label, color))
            card.addView(ScreenParts.muted(this, "Celador: ${row.str("celador")}"))
            card.addView(ScreenParts.muted(this, row.dateTime("fecha_hora")))
            val id = row.optInt("id", 0)
            card.addView(UiComponents.button(this, "Ver detalle").apply {
                setOnClickListener {
                    startActivity(
                        Intent(this@ReportListActivity, ReportDetailActivity::class.java)
                            .putExtra(ReportDetailActivity.EXTRA_ID, id)
                    )
                }
            })
        }
    }
}

/** Detalle de un reporte. El CELADOR dueño puede editarlo (el backend valida dueño y ventana de edición). */
