package com.policysnap.app.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.policysnap.app.data.local.PaymentStatus
import com.policysnap.app.data.local.PolicyRecord
import com.policysnap.app.data.local.SyncStatus
import com.policysnap.app.data.prefs.AppSettings
import com.policysnap.app.data.remote.SyncResult
import com.policysnap.app.data.repository.PolicyRepository
import com.policysnap.app.domain.FieldConfidence
import com.policysnap.app.domain.Formatters
import com.policysnap.app.domain.PolicyTextParser
import com.policysnap.app.ocr.MlKitTextExtractor
import com.policysnap.app.ui.components.AppDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

enum class ScanStage {
    IDLE,
    SCANNING,
    REVIEW
}

enum class RecordFilter(val label: String) {
    ALL("All"),
    SYNCED("Synced"),
    PENDING("Pending"),
    FAILED("Failed")
}

data class ScanFormState(
    val editingRecordId: Long = 0L,
    val editingCreatedAt: Long? = null,
    val stage: ScanStage = ScanStage.IDLE,
    val imageUri: Uri? = null,
    val storedImagePath: String? = null,
    val scanningStepText: String = "Reading image text…",
    val customerName: String = "",
    val policyNumber: String = "",
    val premiumAmountText: String = "",
    val dueDate: String = "",
    val insurerOrPlan: String = "",
    val phoneNumber: String = "",
    val paymentStatus: PaymentStatus = PaymentStatus.PAID,
    val notes: String = "",
    val nameConfidence: FieldConfidence = FieldConfidence.LOW,
    val policyConfidence: FieldConfidence = FieldConfidence.LOW,
    val premiumConfidence: FieldConfidence = FieldConfidence.LOW,
    val dueDateConfidence: FieldConfidence = FieldConfidence.LOW,
    val insurerConfidence: FieldConfidence = FieldConfidence.LOW,
    val phoneConfidence: FieldConfidence = FieldConfidence.LOW,
    val rawLines: List<String> = emptyList(),
    val rawText: String = "",
    val duplicatePolicyOwner: String? = null,
    val isSaving: Boolean = false,
    val validationError: String? = null
)

data class SheetsTestState(
    val isTesting: Boolean = false,
    val message: String? = null,
    val isSuccess: Boolean? = null
)

sealed class UiEvent {
    data class Snackbar(val message: String, val isError: Boolean = false) : UiEvent()
    data class ShareCsv(val file: File) : UiEvent()
}

class MainViewModel(
    private val repository: PolicyRepository,
    private val textExtractor: MlKitTextExtractor
) : ViewModel() {

    val records: StateFlow<List<PolicyRecord>> = repository.recordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<AppSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _currentTab = MutableStateFlow(AppDestination.HOME)
    val currentTab: StateFlow<AppDestination> = _currentTab.asStateFlow()

    private val _scanState = MutableStateFlow(ScanFormState())
    val scanState: StateFlow<ScanFormState> = _scanState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _recordFilter = MutableStateFlow(RecordFilter.ALL)
    val recordFilter: StateFlow<RecordFilter> = _recordFilter.asStateFlow()

    private val _isBatchSyncing = MutableStateFlow(false)
    val isBatchSyncing: StateFlow<Boolean> = _isBatchSyncing.asStateFlow()

    private val _sheetsTestState = MutableStateFlow(SheetsTestState())
    val sheetsTestState: StateFlow<SheetsTestState> = _sheetsTestState.asStateFlow()

    private val _selectedRecord = MutableStateFlow<PolicyRecord?>(null)
    val selectedRecord: StateFlow<PolicyRecord?> = _selectedRecord.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    fun navigateTo(destination: AppDestination) {
        _currentTab.value = destination
    }

    fun selectRecord(record: PolicyRecord?) {
        _selectedRecord.value = record
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun updateFilter(filter: RecordFilter) {
        _recordFilter.value = filter
    }

    fun startScanningImage(uri: Uri) {
        _currentTab.value = AppDestination.SCAN
        _scanState.value = ScanFormState(
            stage = ScanStage.SCANNING,
            imageUri = uri,
            scanningStepText = "Reading image with ML Kit…"
        )

        viewModelScope.launch {
            runCatching {
                val raw = textExtractor.extractTextFromUri(uri)
                _scanState.update { it.copy(scanningStepText = "Extracting customer & policy details…") }
                delay(350) // brief polish so users perceive extraction step smoothly
                val parsed = PolicyTextParser.parse(raw)
                val storedPath = repository.copyImageToInternalStorage(uri)
                val duplicate = repository.findDuplicatePolicy(parsed.policyNumber.value)

                _scanState.value = ScanFormState(
                    stage = ScanStage.REVIEW,
                    imageUri = uri,
                    storedImagePath = storedPath,
                    customerName = parsed.customerName.value,
                    policyNumber = parsed.policyNumber.value,
                    premiumAmountText = parsed.premiumAmount.value?.let {
                        if (it % 1.0 == 0.0) it.toLong().toString() else String.format(Locale.US, "%.2f", it)
                    }.orEmpty(),
                    dueDate = parsed.dueDate.value,
                    insurerOrPlan = parsed.insurerOrPlan.value,
                    phoneNumber = parsed.phoneNumber.value,
                    paymentStatus = parsed.inferredStatus,
                    nameConfidence = parsed.customerName.confidence,
                    policyConfidence = parsed.policyNumber.confidence,
                    premiumConfidence = parsed.premiumAmount.confidence,
                    dueDateConfidence = parsed.dueDate.confidence,
                    insurerConfidence = parsed.insurerOrPlan.confidence,
                    phoneConfidence = parsed.phoneNumber.confidence,
                    rawLines = parsed.rawLines,
                    rawText = parsed.rawText,
                    duplicatePolicyOwner = duplicate?.customerName
                )
            }.onFailure { err ->
                _scanState.value = ScanFormState(stage = ScanStage.IDLE)
                _events.emit(UiEvent.Snackbar("Could not read image: ${err.message ?: "Try another photo"}", isError = true))
            }
        }
    }

    fun scanSampleReceipt() {
        viewModelScope.launch {
            runCatching {
                val uri = textExtractor.createSampleReceiptUri()
                startScanningImage(uri)
            }.onFailure { err ->
                _events.emit(UiEvent.Snackbar("Could not create sample: ${err.message}", isError = true))
            }
        }
    }

    fun startManualEntry() {
        _currentTab.value = AppDestination.SCAN
        _scanState.value = ScanFormState(stage = ScanStage.REVIEW)
    }

    fun editExistingRecord(record: PolicyRecord) {
        _selectedRecord.value = null
        _currentTab.value = AppDestination.SCAN
        _scanState.value = ScanFormState(
            editingRecordId = record.id,
            editingCreatedAt = record.createdAt,
            stage = ScanStage.REVIEW,
            imageUri = record.imagePath?.let { Uri.fromFile(File(it)) },
            storedImagePath = record.imagePath,
            customerName = record.customerName,
            policyNumber = record.policyNumber,
            premiumAmountText = if (record.premiumAmount % 1.0 == 0.0) {
                record.premiumAmount.toLong().toString()
            } else {
                String.format(Locale.US, "%.2f", record.premiumAmount)
            },
            dueDate = record.dueDate,
            insurerOrPlan = record.insurerOrPlan,
            phoneNumber = record.phoneNumber,
            paymentStatus = record.paymentStatus,
            notes = record.notes,
            nameConfidence = FieldConfidence.HIGH,
            policyConfidence = FieldConfidence.HIGH,
            premiumConfidence = FieldConfidence.HIGH,
            dueDateConfidence = if (record.dueDate.isNotBlank()) FieldConfidence.HIGH else FieldConfidence.LOW,
            insurerConfidence = if (record.insurerOrPlan.isNotBlank()) FieldConfidence.HIGH else FieldConfidence.LOW,
            phoneConfidence = if (record.phoneNumber.isNotBlank()) FieldConfidence.HIGH else FieldConfidence.LOW,
            rawLines = record.rawExtractedText.lines().filter { it.isNotBlank() },
            rawText = record.rawExtractedText
        )
    }

    fun resetScan() {
        _scanState.value = ScanFormState(stage = ScanStage.IDLE)
    }

    fun updateCustomerName(value: String) {
        _scanState.update { it.copy(customerName = value, validationError = null) }
    }

    fun updatePolicyNumber(value: String) {
        _scanState.update { it.copy(policyNumber = value, validationError = null) }
        val editingId = _scanState.value.editingRecordId
        viewModelScope.launch {
            val dup = repository.findDuplicatePolicy(value, excludeId = editingId)
            _scanState.update { it.copy(duplicatePolicyOwner = dup?.customerName) }
        }
    }

    fun updatePremiumAmount(value: String) {
        _scanState.update { it.copy(premiumAmountText = value, validationError = null) }
    }

    fun updateDueDate(value: String) {
        _scanState.update { it.copy(dueDate = value) }
    }

    fun updateInsurer(value: String) {
        _scanState.update { it.copy(insurerOrPlan = value) }
    }

    fun updatePhone(value: String) {
        _scanState.update { it.copy(phoneNumber = value) }
    }

    fun updateStatus(status: PaymentStatus) {
        _scanState.update { it.copy(paymentStatus = status) }
    }

    fun updateNotes(value: String) {
        _scanState.update { it.copy(notes = value) }
    }

    fun saveAndSyncCurrent() {
        val state = _scanState.value
        val name = state.customerName.trim()
        val policyNo = state.policyNumber.trim()
        val amount = Formatters.parseAmountInput(state.premiumAmountText)

        when {
            name.isBlank() -> {
                _scanState.update { it.copy(validationError = "Please enter the customer name.") }
                return
            }
            policyNo.isBlank() -> {
                _scanState.update { it.copy(validationError = "Please enter the policy number.") }
                return
            }
            amount == null || amount <= 0.0 -> {
                _scanState.update { it.copy(validationError = "Enter a valid premium amount.") }
                return
            }
        }

        _scanState.update { it.copy(isSaving = true, validationError = null) }

        viewModelScope.launch {
            val record = PolicyRecord(
                id = state.editingRecordId,
                customerName = name,
                policyNumber = policyNo,
                premiumAmount = amount,
                dueDate = state.dueDate.trim(),
                insurerOrPlan = state.insurerOrPlan.trim(),
                phoneNumber = state.phoneNumber.trim(),
                paymentStatus = state.paymentStatus,
                notes = state.notes.trim(),
                imagePath = state.storedImagePath,
                rawExtractedText = state.rawText,
                syncStatus = SyncStatus.PENDING,
                createdAt = state.editingCreatedAt ?: System.currentTimeMillis()
            )

            val outcome = repository.saveAndMaybeSync(record)
            _scanState.value = ScanFormState(stage = ScanStage.IDLE)
            _currentTab.value = AppDestination.HOME

            val msg = when (val res = outcome.syncResult) {
                is SyncResult.Success -> "Saved & synced to Google Sheets (${res.message})"
                is SyncResult.Error -> "Saved locally. Sync failed: ${res.message}"
                null -> "Saved locally. Link Google Sheets anytime to upload."
            }
            _events.emit(UiEvent.Snackbar(msg, isError = outcome.syncResult is SyncResult.Error))
        }
    }

    fun retrySync(record: PolicyRecord) {
        viewModelScope.launch {
            val res = repository.syncRecord(record)
            if (_selectedRecord.value?.id == record.id) {
                _selectedRecord.value = null
            }
            when (res) {
                is SyncResult.Success -> _events.emit(UiEvent.Snackbar("Uploaded ${record.customerName} to Google Sheets"))
                is SyncResult.Error -> _events.emit(UiEvent.Snackbar(res.message, isError = true))
            }
        }
    }

    fun syncAllPending() {
        if (_isBatchSyncing.value) return
        _isBatchSyncing.value = true
        viewModelScope.launch {
            val outcome = repository.syncAllPending()
            _isBatchSyncing.value = false
            val msg = when {
                outcome.syncedCount == 0 && outcome.failedCount == 0 -> outcome.lastError ?: "Everything is already synced."
                outcome.failedCount == 0 -> "Synced ${outcome.syncedCount} record(s) to Google Sheets!"
                else -> "Synced ${outcome.syncedCount}, failed ${outcome.failedCount}: ${outcome.lastError.orEmpty()}"
            }
            _events.emit(UiEvent.Snackbar(msg, isError = outcome.failedCount > 0))
        }
    }

    fun deleteRecord(record: PolicyRecord) {
        viewModelScope.launch {
            repository.deleteRecord(record)
            _selectedRecord.value = null
            _events.emit(UiEvent.Snackbar("Deleted ${record.customerName}"))
        }
    }

    fun saveSheetsSettings(url: String, tabName: String, autoSync: Boolean) {
        viewModelScope.launch {
            repository.saveSheetsConfig(url, tabName, autoSync)
            _events.emit(UiEvent.Snackbar("Google Sheets settings saved"))
        }
    }

    fun testSheetsConnection(url: String, tabName: String) {
        _sheetsTestState.value = SheetsTestState(isTesting = true)
        viewModelScope.launch {
            when (val res = repository.testSheetsConnection(url, tabName)) {
                is SyncResult.Success -> {
                    repository.saveSheetsConfig(url, tabName, settings.value.autoSyncOnSave)
                    _sheetsTestState.value = SheetsTestState(isTesting = false, message = res.message, isSuccess = true)
                }
                is SyncResult.Error -> {
                    _sheetsTestState.value = SheetsTestState(isTesting = false, message = res.message, isSuccess = false)
                }
            }
        }
    }

    fun exportAllCsv() {
        viewModelScope.launch {
            val list = records.value
            if (list.isEmpty()) {
                _events.emit(UiEvent.Snackbar("No records to export yet."))
                return@launch
            }
            runCatching {
                val file = repository.exportCsvFile(list)
                _events.emit(UiEvent.ShareCsv(file))
            }.onFailure { err ->
                _events.emit(UiEvent.Snackbar("Export failed: ${err.message}", isError = true))
            }
        }
    }

    fun notifyMessage(message: String, isError: Boolean = false) {
        viewModelScope.launch {
            _events.emit(UiEvent.Snackbar(message, isError = isError))
        }
    }

    class Factory(
        private val repository: PolicyRepository,
        private val textExtractor: MlKitTextExtractor
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, textExtractor) as T
        }
    }
}
