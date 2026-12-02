package com.example.secss.ui.report

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.example.secss.SecssApplication
import com.example.secss.ui.SecssViewModelFactory
import com.example.secss.ui.UiComponents
import com.example.secss.ui.common.ScreenParts
import com.example.secss.ui.common.UiState

class ReportFormActivity : ComponentActivity() {
    private lateinit var viewModel: ReportViewModel
    private var token = ""
    private var submitButton: Button? = null
    private val reportId get() = intent.getIntExtra(EXTRA_ID, 0)
    private val editing get() = reportId > 0

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val session = ScreenParts.requireSession(this, setOf("CELADOR")) ?: return
        token = session.token
        val container = (application as SecssApplication).container
        viewModel = ViewModelProvider(this, SecssViewModelFactory(container))[ReportViewModel::class.java]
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
        val root = UiComponents.base(this, if (editing) "Editar reporte" else "Nuevo reporte")
        root.addView(
            UiComponents.label(
                this,
                if (editing) {
                    "Solo puedes corregir tus reportes durante los primeros minutos."
                } else {
                    "Describe lo ocurrido. Puedes relacionarlo con una entrada o salida."
                }
            )
        )
        val subject = UiComponents.input(this, "Asunto").apply {
            setText(intent.getStringExtra(EXTRA_SUBJECT).orEmpty())
        }
        val body = ScreenParts.multilineInput(this, "Descripción del reporte").apply {
            setText(intent.getStringExtra(EXTRA_BODY).orEmpty())
        }
        val entryExit = UiComponents.input(this, "ID de entrada/salida (opcional)").apply {
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        root.addView(subject)
        root.addView(body)
        if (!editing) root.addView(entryExit)

        val submit = UiComponents.button(this, if (editing) "Guardar cambios" else "Registrar reporte")
        submit.setOnClickListener {
            val subjectText = subject.text.toString().trim()
            val bodyText = body.text.toString().trim()
            if (subjectText.isEmpty() || bodyText.isEmpty()) {
                UiComponents.toast(this, "Completa el asunto y la descripción.")
                return@setOnClickListener
            }
            if (editing) {
                viewModel.update(token, reportId, subjectText, bodyText)
                return@setOnClickListener
            }
            val rawId = entryExit.text.toString().trim()
            val entryExitId = rawId.toIntOrNull()
            if (rawId.isNotEmpty() && entryExitId == null) {
                UiComponents.toast(this, "El ID de entrada/salida debe ser un número.")
                return@setOnClickListener
            }
            viewModel.create(token, subjectText, bodyText, entryExitId)
        }
        submitButton = submit
        root.addView(submit)
        root.addView(ScreenParts.secondaryButton(this, "Cancelar").apply {
            setOnClickListener { finish() }
        })
    }

    companion object {
        const val EXTRA_ID = "report_id"
        const val EXTRA_SUBJECT = "report_subject"
        const val EXTRA_BODY = "report_body"
    }
}
