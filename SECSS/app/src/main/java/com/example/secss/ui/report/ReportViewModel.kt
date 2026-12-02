package com.example.secss.ui.report

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.secss.data.repository.PagedResult
import com.example.secss.data.repository.ReportRepository
import com.example.secss.ui.common.UiState
import com.example.secss.ui.common.callbackTo
import org.json.JSONObject

class ReportViewModel(private val repository: ReportRepository) : ViewModel() {
    private val mutableListState = MutableLiveData<UiState<PagedResult>>(UiState.Idle)
    val listState: LiveData<UiState<PagedResult>> = mutableListState

    private val mutableDetailState = MutableLiveData<UiState<JSONObject>>(UiState.Idle)
    val detailState: LiveData<UiState<JSONObject>> = mutableDetailState

    private val mutableOperationState = MutableLiveData<UiState<String>>(UiState.Idle)
    val operationState: LiveData<UiState<String>> = mutableOperationState

    fun loadList(token: String) {
        mutableListState.value = UiState.Loading
        repository.getReports(token, callbackTo(mutableListState))
    }

    fun loadDetail(token: String, id: Int) {
        mutableDetailState.value = UiState.Loading
        repository.getReportDetail(token, id, callbackTo(mutableDetailState))
    }

    fun create(token: String, subject: String, text: String, entryExitId: Int?) {
        mutableOperationState.value = UiState.Loading
        repository.createReport(token, subject, text, entryExitId, callbackTo(mutableOperationState))
    }

    fun update(token: String, id: Int, subject: String, text: String) {
        mutableOperationState.value = UiState.Loading
        repository.updateReport(token, id, subject, text, callbackTo(mutableOperationState))
    }

    fun resetOperation() {
        mutableOperationState.value = UiState.Idle
    }
}
