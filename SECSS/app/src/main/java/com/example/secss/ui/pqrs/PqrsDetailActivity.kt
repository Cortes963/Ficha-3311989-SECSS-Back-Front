package com.example.secss.ui.pqrs

import android.content.Intent
import android.os.Bundle
import android.widget.Button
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

class PqrsDetailActivity : ComponentActivity() {
    private lateinit var viewModel: PqrsViewModel
    private var token = ""
    private var role = ""
    private var answerButton: Button? = null
    private val pqrsId get() = intent.getIntExtra(EXTRA_ID, 0)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val session = ScreenParts.requireSession(this, ScreenParts.PQRS_ROLES) ?: return
        token = session.token
        role = session.role
        val container = (application as SecssApplication).container
        viewModel = ViewModelProvider(this, SecssViewModelFactory(container))[PqrsViewModel::class.java]
        viewModel.detailState.observe(this) { render(it) }
        viewModel.operationState.observe(this) { operation ->
            when (operation) {
                is UiState.Loading -> answerButton?.isEnabled = false
                is UiState.Success -> {
                    UiComponents.toast(this, operation.data)
                    viewModel.resetOperation()
                    finish()
                }
                is UiState.Error -> {
                    UiComponents.toast(this, operation.message)
                    answerButton?.isEnabled = true
                    viewModel.resetOperation()
                }
                else -> Unit
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (token.isNotEmpty()) viewModel.loadDetail(token, pqrsId)
    }

    private fun render(state: UiState<JSONObject>) {
        val root = UiComponents.base(this, "Detalle de la PQRS")
        when (state) {
            is UiState.Success -> renderDetail(root, state.data)
            is UiState.Error -> {
                root.addView(ScreenParts.errorLabel(this, state.message))
                root.addView(UiComponents.button(this, "Reintentar").apply {
                    setOnClickListener { viewModel.loadDetail(token, pqrsId) }
                })
            }
            else -> root.addView(UiComponents.label(this, "Cargando…"))
        }
        root.addView(ScreenParts.secondaryButton(this, "Volver a PQRS").apply {
            setOnClickListener { finish() }
        })
    }

    private fun renderDetail(root: LinearLayout, data: JSONObject) {
        val estado = ScreenParts.intOf(data, "estado")
        val card = ScreenParts.card(this, root)
        card.addView(ScreenParts.title(this, data.str("asunto")))
        val (label, color) = ScreenParts.pqrsStatus(estado)
        card.addView(ScreenParts.chip(this, label, color))
        card.addView(ScreenParts.muted(this, "Radicada: ${data.dateTime("fecha_creacion")}"))
        card.addView(UiComponents.label(this, data.str("cuerpo")))

        val answered = data.has("respuesta_id") && !data.isNull("respuesta_id")
        val answerCard = ScreenParts.card(this, root)
        if (answered) {
            answerCard.addView(ScreenParts.muted(this, "Respuesta de la administración"))
            answerCard.addView(ScreenParts.title(this, data.str("respuesta_asunto")))
            answerCard.addView(UiComponents.label(this, data.str("respuesta_cuerpo")))
            answerCard.addView(
                ScreenParts.muted(
                    this,
                    "Respondida por ${data.str("respuesta_respondiente")} · ${data.dateTime("respuesta_fecha")}"
                )
            )
        } else {
            answerCard.addView(UiComponents.label(this, "Aún no tiene respuesta de la administración."))
        }

        if (role == "ADMINISTRADOR" && !answered) {
            val answerSubject = UiComponents.input(this, "Asunto de la respuesta")
            val answerBody = ScreenParts.multilineInput(this, "Respuesta de la administración")
            root.addView(answerSubject)
            root.addView(answerBody)
            answerButton = UiComponents.button(this, "Responder PQRS").apply {
                setOnClickListener {
                    val subject = answerSubject.text.toString().trim()
                    val body = answerBody.text.toString().trim()
                    if (subject.isEmpty() || body.isEmpty()) {
                        UiComponents.toast(this@PqrsDetailActivity, "Completa el asunto y la respuesta.")
                    } else {
                        viewModel.answer(token, pqrsId, subject, body)
                    }
                }
            }
            root.addView(answerButton)
        }

        if (role != "ADMINISTRADOR" && estado == 1 && !answered) {
            root.addView(UiComponents.button(this, "Editar PQRS").apply {
                setOnClickListener {
                    startActivity(
                        Intent(this@PqrsDetailActivity, PqrsFormActivity::class.java)
                            .putExtra(PqrsFormActivity.EXTRA_ID, pqrsId)
                            .putExtra(PqrsFormActivity.EXTRA_SUBJECT, data.optString("asunto", ""))
                            .putExtra(PqrsFormActivity.EXTRA_BODY, data.optString("cuerpo", ""))
                    )
                }
            })
        }
    }

    companion object {
        const val EXTRA_ID = "pqrs_id"
    }
}

/** Formulario para radicar una PQRS nueva o editar una existente (EXTRA_ID > 0). */
