package com.policysnap.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.policysnap.app.data.local.PolicyRecord
import com.policysnap.app.data.local.SyncStatus
import com.policysnap.app.domain.Formatters
import com.policysnap.app.ui.MainViewModel
import com.policysnap.app.ui.UiEvent
import com.policysnap.app.ui.components.AppDestination
import com.policysnap.app.ui.components.FloatingBottomNav
import com.policysnap.app.ui.components.RecordDetailSheet
import com.policysnap.app.ui.screens.HomeScreen
import com.policysnap.app.ui.screens.RecordsScreen
import com.policysnap.app.ui.screens.ScanScreen
import com.policysnap.app.ui.screens.SheetsScreen
import com.policysnap.app.ui.theme.PolicySnapTheme
import com.policysnap.app.ui.theme.PolicySnapThemeTokens
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PolicySnapApp
        val factory = MainViewModel.Factory(app.repository, app.textExtractor)

        setContent {
            PolicySnapTheme {
                val vm: MainViewModel = viewModel(factory = factory)
                PolicySnapRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun PolicySnapRoot(vm: MainViewModel) {
    val context = LocalContext.current
    val colors = PolicySnapThemeTokens.colors
    val snackbarHostState = remember { SnackbarHostState() }

    val records by vm.records.collectAsState()
    val settings by vm.settings.collectAsState()
    val currentTab by vm.currentTab.collectAsState()
    val scanState by vm.scanState.collectAsState()
    val searchQuery by vm.searchQuery.collectAsState()
    val activeFilter by vm.recordFilter.collectAsState()
    val isBatchSyncing by vm.isBatchSyncing.collectAsState()
    val sheetsTestState by vm.sheetsTestState.collectAsState()
    val selectedRecord by vm.selectedRecord.collectAsState()

    val pendingCount = remember(records) { records.count { it.syncStatus != SyncStatus.SYNCED } }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Modern Android Photo Picker
    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            vm.startScanningImage(uri)
        }
    }

    // Camera Capture
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            vm.startScanningImage(uri)
        }
    }

    fun launchCameraCapture() {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        pendingCameraUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            vm.notifyMessage("Camera permission is needed to take photos. You can also upload from gallery.", isError = true)
        }
    }

    fun requestTakePhoto() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun requestPickImage() {
        pickImageLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun shareRecordSummary(record: PolicyRecord) {
        val summary = buildString {
            appendLine("Policy Details")
            appendLine("Customer: ${record.customerName}")
            appendLine("Policy No: ${record.policyNumber}")
            appendLine("Premium: ${Formatters.formatInr(record.premiumAmount)}")
            if (record.insurerOrPlan.isNotBlank()) appendLine("Plan: ${record.insurerOrPlan}")
            if (record.dueDate.isNotBlank()) appendLine("Date: ${record.dueDate}")
            if (record.phoneNumber.isNotBlank()) appendLine("Phone: ${record.phoneNumber}")
            appendLine("Status: ${record.paymentStatus.label}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, summary.trim())
        }
        context.startActivity(Intent.createChooser(intent, "Share policy details"))
    }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is UiEvent.Snackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is UiEvent.ShareCsv -> {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        event.file
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Export PolicySnap CSV"))
                }
            }
        }
    }

    Scaffold(
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 86.dp, start = 12.dp, end = 12.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = colors.textPrimary,
                    contentColor = colors.surface
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "mainTab"
            ) { tab ->
                when (tab) {
                    AppDestination.HOME -> HomeScreen(
                        records = records,
                        settings = settings,
                        onTakePhoto = ::requestTakePhoto,
                        onPickImage = ::requestPickImage,
                        onManualEntry = vm::startManualEntry,
                        onTrySample = vm::scanSampleReceipt,
                        onOpenSheets = { vm.navigateTo(AppDestination.SHEETS) },
                        onSeeAllRecords = { vm.navigateTo(AppDestination.RECORDS) },
                        onSyncPending = vm::syncAllPending,
                        onRecordClick = vm::selectRecord
                    )

                    AppDestination.SCAN -> ScanScreen(
                        state = scanState,
                        settings = settings,
                        onTakePhoto = ::requestTakePhoto,
                        onPickImage = ::requestPickImage,
                        onTrySample = vm::scanSampleReceipt,
                        onManualEntry = vm::startManualEntry,
                        onReset = vm::resetScan,
                        onCustomerNameChange = vm::updateCustomerName,
                        onPolicyNumberChange = vm::updatePolicyNumber,
                        onPremiumChange = vm::updatePremiumAmount,
                        onDueDateChange = vm::updateDueDate,
                        onInsurerChange = vm::updateInsurer,
                        onPhoneChange = vm::updatePhone,
                        onStatusChange = vm::updateStatus,
                        onNotesChange = vm::updateNotes,
                        onSave = vm::saveAndSyncCurrent,
                        onOpenSheetsSetup = { vm.navigateTo(AppDestination.SHEETS) }
                    )

                    AppDestination.RECORDS -> RecordsScreen(
                        records = records,
                        searchQuery = searchQuery,
                        activeFilter = activeFilter,
                        isBatchSyncing = isBatchSyncing,
                        onSearchChange = vm::updateSearch,
                        onFilterChange = vm::updateFilter,
                        onSyncAll = vm::syncAllPending,
                        onExportCsv = vm::exportAllCsv,
                        onRecordClick = vm::selectRecord
                    )

                    AppDestination.SHEETS -> SheetsScreen(
                        settings = settings,
                        testState = sheetsTestState,
                        onSaveSettings = vm::saveSheetsSettings,
                        onTestConnection = vm::testSheetsConnection,
                        onScriptCopied = {
                            vm.notifyMessage("Apps Script copied! Paste it into Google Sheets → Extensions → Apps Script.")
                        }
                    )
                }
            }

            FloatingBottomNav(
                current = currentTab,
                pendingCount = pendingCount,
                onSelect = vm::navigateTo,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    selectedRecord?.let { record ->
        RecordDetailSheet(
            record = record,
            onDismiss = { vm.selectRecord(null) },
            onEdit = { vm.editExistingRecord(record) },
            onRetrySync = { vm.retrySync(record) },
            onShare = { shareRecordSummary(record) },
            onDelete = { vm.deleteRecord(record) }
        )
    }
}
