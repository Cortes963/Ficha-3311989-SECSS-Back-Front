package com.example.secss.ui.pqrs

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.example.secss.SecssApplication
import com.example.secss.ui.SecssViewModelFactory
import com.example.secss.ui.UiComponents
import com.example.secss.ui.common.ScreenParts
import com.example.secss.ui.common.UiState

class PqrsFormActivity : ComponentActivity() {
    private lateinit var viewModel: PqrsViewModel
    private var token = ""
    private var submitButton: Button? = null
    private val pqrsId get() = intent.getIntExtra(EXTRA_ID, 0)
    private val editing get() = pqrsId > 0

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val session = ScreenParts.requireSession(this, ScreenParts.PQRS_CREATE_ROLES) ?: return
        token = session.token
        val container = (application as SecssApplication).container
        viewModel = ViewModelProvider(this, SecssViewModelFactory(container))[PqrsViewModel::class.java]
        renderForm()
        viewModel.operationState.observe(this) { operation ->
            when (operation) {
                is UiState.Loading -> submitButton?.isEnabled = false
                is UiState.Success -> {
                    UiComponents.toast(this, operation.data)
                    viewModel.resetOperation()
                    finish()
                }
                is UiState.Error -> {
                    UiComponents.toast(this, operation.message)
                    submitButton?.isEnabled = true
                    viewModel.resetOperation()
                }
                else -> Unit
            }
        }
    }

    private fun renderForm() {
        val root = UiComponents.base(this, if (editing) "Editar PQRS" else "Nueva PQRS")
        root.addView(
            UiComponents.label(
                this,
                if (editing) {
                    "Solo puedes editarla mientras esté radicada y durante los primeros minutos."
                } else {
                    "Cuéntanos tu petición, queja, reclamo o sugerencia."
                }
            )
        )
        val subject = UiComponents.input(this, "Asunto").apply {
            setText(intent.getStringExtra(EXTRA_SUBJECT).orEmpty())
        }
        val body = ScreenParts.multilineInput(this, "Descripción").apply {
            setText(intent.getStringExtra(EXTRA_BODY).orEmpty())
        }
        root.addView(subject)
        root.addView(body)

        val submit = UiComponents.button(this, if (editing) "Guardar cambios" else "Radicar PQRS")
        submit.setOnClickListener {
            val subjectText = subject.text.toString().trim()
            val bodyText = body.text.toString().trim()
            if (subjectText.isEmpty() || bodyText.isEmpty()) {
                UiComponents.toast(this, "Completa el asunto y la descripción.")
                return@setOnClickListener
            }
            if (editing) {
                viewModel.update(token, pqrsId, subjectText, bodyText)
            } else {
                viewModel.create(token, subjectText, bodyText)
            }
        }
        submitButton = submit
        root.addView(submit)
        root.addView(ScreenParts.secondaryButton(this, "Cancelar").apply {
            setOnClickListener { finish() }
        })
    }

    companion object {
        const val EXTRA_ID = "pqrs_id"
        const val EXTRA_SUBJECT = "pqrs_subject"
        const val EXTRA_BODY = "pqrs_body"
    }
}

// ═════════════════════ REPORTES (CELADOR y JEFE_SEGURIDAD) ═════════════════════
/** Lista de reportes: CELADOR ve y crea los suyos; JEFE_SEGURIDAD consulta todos. */
