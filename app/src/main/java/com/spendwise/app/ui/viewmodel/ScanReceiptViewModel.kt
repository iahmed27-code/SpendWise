package com.spendwise.app.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendwise.app.util.DateUtils
import com.spendwise.app.util.ReceiptScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ScanReceiptUiState(
    val isScanning: Boolean = false,
    val imageUri: Uri? = null,
    val extractedAmount: String = "",
    val extractedDateMillis: Long = System.currentTimeMillis(),
    val extractedDateText: String = DateUtils.formatDate(System.currentTimeMillis()),
    val rawText: String = "",
    val scanFailed: Boolean = false
)

class ScanReceiptViewModel(private val app: Application) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanReceiptUiState())
    val uiState: StateFlow<ScanReceiptUiState> = _uiState.asStateFlow()

    fun processImage(uri: Uri) {
        _uiState.value = _uiState.value.copy(
            isScanning = true,
            imageUri = uri,
            scanFailed = false
        )
        viewModelScope.launch {
            try {
                val result = ReceiptScanner.scanReceipt(app, uri)
                val dateMillis = result.dateMillis ?: System.currentTimeMillis()
                _uiState.value = _uiState.value.copy(
                    isScanning = false,
                    extractedAmount = result.amount?.let { String.format("%.2f", it) } ?: "",
                    extractedDateMillis = dateMillis,
                    extractedDateText = DateUtils.formatDate(dateMillis),
                    rawText = result.rawText,
                    scanFailed = result.amount == null && result.dateMillis == null
                )
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isScanning = false,
                    scanFailed = true
                )
            }
        }
    }

    fun updateAmount(amount: String) {
        _uiState.value = _uiState.value.copy(extractedAmount = amount)
    }

    fun updateDate(millis: Long) {
        _uiState.value = _uiState.value.copy(
            extractedDateMillis = millis,
            extractedDateText = DateUtils.formatDate(millis)
        )
    }
}
