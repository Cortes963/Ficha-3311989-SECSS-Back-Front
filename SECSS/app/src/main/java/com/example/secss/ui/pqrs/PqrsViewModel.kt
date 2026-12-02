package com.example.secss.ui.pqrs

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.secss.data.repository.PagedResult
import com.example.secss.data.repository.PqrsRepository
import com.example.secss.ui.common.UiState
import com.example.secss.ui.common.callbackTo
import org.json.JSONObject

class PqrsViewModel(private val repository: PqrsRepository) : ViewModel() {
    private val mutableListState = MutableLiveData<UiState<PagedResult>>(UiState.Idle)
    val listState: LiveData<UiState<PagedResult>> = mutableListState

    private val mutableDetailState = MutableLiveData<UiState<JSONObject>>(UiState.Idle)
    val detailState: LiveData<UiState<JSONObject>> = mutableDetailState

    private val mutableOperationState = MutableLiveData<UiState<String>>(UiState.Idle)
    val operationState: LiveData<UiState<String>> = mutableOperationState

    fun loadList(token: String) {
        mutableListState.value = UiState.Loading
        repository.getPqrs(token, callbackTo(mutableListState))
    }

    fun loadDetail(token: String, id: Int) {
        mutableDetailState.value = UiState.Loading
        repository.getPqrsDetail(token, id, callbackTo(mutableDetailState))
    }

    fun create(token: String, subject: String, text: String) {
        mutableOperationState.value = UiState.Loading
        repository.createPqrs(token, subject, text, callbackTo(mutableOperationState))
    }

    fun update(token: String, id: Int, subject: String, text: String) {
        mutableOperationState.value = UiState.Loading
        repository.updatePqrs(token, id, subject, text, callbackTo(mutableOperationState))
    }

    fun answer(token: String, id: Int, subject: String, text: String) {
        mutableOperationState.value = UiState.Loading
        repository.answerPqrs(token, id, subject, text, callbackTo(mutableOperationState))
    }

    fun resetOperation() {
        mutableOperationState.value = UiState.Idle
    }
}
