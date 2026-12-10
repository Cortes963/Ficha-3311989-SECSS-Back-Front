package com.example.secss.ui.report

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.example.secss.SecssApplication
import com.example.secss.ui.SecssViewModelFactory
import com.example.secss.ui.UiComponents
import com.example.secss.ui.common.ScreenParts
import com.example.secss.ui.common.UiState
import com.example.secss.ui.common.dateTime
import com.example.secss.ui.common.str
import org.json.JSONObject

class ReportDetailActivity : ComponentActivity() {
    private lateinit var viewModel: ReportViewModel
    private var token = ""
    private var role = ""
    private val reportId get() = intent.getIntExtra(EXTRA_ID, 0)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val session = ScreenParts.requireSession(this, ScreenParts.REPORT_ROLES) ?: return
        token = session.token
        role = session.role
        val container = (application as SecssApplication).container
        viewModel = ViewModelProvider(this, SecssViewModelFactory(container))[ReportViewModel::class.java]
        viewModel.detailState.observe(this) { render(it) }
    }

    override fun onResume() {
        super.onResume()
        if (token.isNotEmpty()) viewModel.loadDetail(token, reportId)
    }

    private fun render(state: UiState<JSONObject>) {
        val root = UiComponents.base(this, "Detalle del reporte")
        when (state) {
            is UiState.Success -> renderDetail(root, state.data)
            is UiState.Error -> {
                root.addView(ScreenParts.errorLabel(this, state.message))
                root.addView(UiComponents.button(this, "Reintentar").apply {
                    setOnClickListener { viewModel.loadDetail(token, reportId) }
                })
            }
            else -> root.addView(UiComponents.label(this, "Cargando…"))
        }
        root.addView(ScreenParts.secondaryButton(this, "Volver a Reportes").apply {
            setOnClickListener { finish() }
        })
    }

    private fun renderDetail(root: LinearLayout, data: JSONObject) {
        val card = ScreenParts.card(this, root)
        card.addView(ScreenParts.title(this, data.str("asunto")))
        val (label, color) = ScreenParts.reportStatus(ScreenParts.intOf(data, "estado"))
        card.addView(ScreenParts.chip(this, label, color))
        card.addView(ScreenParts.muted(this, "Celador: ${data.str("celador")}"))
        card.addView(ScreenParts.muted(this, data.dateTime("fecha_hora")))
        if (data.has("id_entrada_salida") && !data.isNull("id_entrada_salida")) {
            card.addView(
                ScreenParts.muted(this, "Entrada/salida relacionada: #${data.optInt("id_entrada_salida")}")
            )
        }
        card.addView(UiComponents.label(this, data.str("cuerpo")))

        if (role == "CELADOR") {
            root.addView(UiComponents.button(this, "Editar reporte").apply {
                setOnClickListener {
                    startActivity(
                        Intent(this@ReportDetailActivity, ReportFormActivity::class.java)
                            .putExtra(ReportFormActivity.EXTRA_ID, reportId)
                            .putExtra(ReportFormActivity.EXTRA_SUBJECT, data.optString("asunto", ""))
                            .putExtra(ReportFormActivity.EXTRA_BODY, data.optString("cuerpo", ""))
                    )
                }
            })
        }
    }

    companion object {
        const val EXTRA_ID = "report_id"
    }
}

/** Formulario para crear un reporte nuevo o editar uno existente (EXTRA_ID > 0). Solo CELADOR. */
