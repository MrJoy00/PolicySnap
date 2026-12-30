package com.policysnap.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.policysnap.app.data.local.PaymentStatus
import com.policysnap.app.data.prefs.AppSettings
import com.policysnap.app.domain.FieldConfidence
import com.policysnap.app.domain.Formatters
import com.policysnap.app.ui.ScanFormState
import com.policysnap.app.ui.ScanStage
import com.policysnap.app.ui.components.ConfidenceChip
import com.policysnap.app.ui.components.ScanLaserOverlay
import com.policysnap.app.ui.components.ScanReticleIllustration
import com.policysnap.app.ui.theme.PolicySnapThemeTokens

@Composable
fun ScanScreen(
    state: ScanFormState,
    settings: AppSettings,
    onTakePhoto: () -> Unit,
    onPickImage: () -> Unit,
    onTrySample: () -> Unit,
    onManualEntry: () -> Unit,
    onReset: () -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onPolicyNumberChange: (String) -> Unit,
    onPremiumChange: (String) -> Unit,
    onDueDateChange: (String) -> Unit,
    onInsurerChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onStatusChange: (PaymentStatus) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onOpenSheetsSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PolicySnapThemeTokens.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
    ) {
        AnimatedContent(
            targetState = state.stage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "scanStage"
        ) { stage ->
            when (stage) {
                ScanStage.IDLE -> ScanPickerContent(
                    onTakePhoto = onTakePhoto,
                    onPickImage = onPickImage,
                    onTrySample = onTrySample,
                    onManualEntry = onManualEntry
                )
                ScanStage.SCANNING -> ScanningAnimationContent(state = state)
                ScanStage.REVIEW -> ReviewExtractedContent(
                    state = state,
                    settings = settings,
                    onReset = onReset,
                    onCustomerNameChange = onCustomerNameChange,
                    onPolicyNumberChange = onPolicyNumberChange,
                    onPremiumChange = onPremiumChange,
                    onDueDateChange = onDueDateChange,
                    onInsurerChange = onInsurerChange,
                    onPhoneChange = onPhoneChange,
                    onStatusChange = onStatusChange,
                    onNotesChange = onNotesChange,
                    onSave = onSave,
                    onOpenSheetsSetup = onOpenSheetsSetup
                )
            }
        }
    }
}

@Composable
private fun ScanPickerContent(
    onTakePhoto: () -> Unit,
    onPickImage: () -> Unit,
    onTrySample: () -> Unit,
    onManualEntry: () -> Unit
) {
    val colors = PolicySnapThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column {
            Text(
                text = "Scan Policy Image",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = "Extracts details offline on your phone with ML Kit",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ScanReticleIllustration()
                Text(
                    text = "Upload receipt or policy copy",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "PolicySnap automatically pulls Customer Name, Policy Number, Premium Amount, Due Date & Insurer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onTakePhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Take Photo", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onPickImage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, colors.border)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Choose from Gallery", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Quick helper pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onTrySample),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Try sample receipt",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Runs real OCR demo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onManualEntry),
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Enter manually",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Skip image scan",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Scanning tips card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceMuted
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Tips for best extraction",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text("• Works best with printed LIC/insurer receipts, PDFs & UPI screenshots", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text("• Keep the document flat and well-lit without shadows over numbers", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text("• Review & fix any field in one tap before uploading to Google Sheets", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun ScanningAnimationContent(state: ScanFormState) {
    val colors = PolicySnapThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF0A161A))
        ) {
            if (state.imageUri != null) {
                AsyncImage(
                    model = state.imageUri,
                    contentDescription = "Scanning receipt",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
            )
            ScanLaserOverlay(modifier = Modifier.fillMaxSize())
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(50))
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = state.scanningStepText,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun ReviewExtractedContent(
    state: ScanFormState,
    settings: AppSettings,
    onReset: () -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onPolicyNumberChange: (String) -> Unit,
    onPremiumChange: (String) -> Unit,
    onDueDateChange: (String) -> Unit,
    onInsurerChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onStatusChange: (PaymentStatus) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onOpenSheetsSetup: () -> Unit
) {
    val colors = PolicySnapThemeTokens.colors
    val clipboard = LocalClipboardManager.current
    var showRawText by remember { mutableStateOf(false) }
    var copiedRawText by remember { mutableStateOf(false) }
    var showZoomDialog by remember { mutableStateOf(false) }
    val parsedAmountPreview = Formatters.parseAmountInput(state.premiumAmountText)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (state.editingRecordId != 0L) "Edit Policy Record" else "Review Details",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = if (state.imageUri != null) "Verify extracted values before saving" else "Enter customer & premium details",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            TextButton(onClick = onReset) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New scan")
            }
        }

        // Image preview card (tappable to zoom)
        if (state.imageUri != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                    .clickable { showZoomDialog = true }
            ) {
                AsyncImage(
                    model = state.imageUri,
                    contentDescription = "Receipt image preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("View full image", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }

        // Duplicate policy warning banner
        AnimatedVisibility(visible = !state.duplicatePolicyOwner.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.warningBg
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = colors.warningText,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Policy #${state.policyNumber} already exists (${state.duplicatePolicyOwner}). Saving adds a new row.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warningText
                    )
                }
            }
        }

        // Core Extracted Fields Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Key Details",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )

                LabeledInputField(
                    label = "Customer Name *",
                    value = state.customerName,
                    onValueChange = onCustomerNameChange,
                    placeholder = "e.g. Rajesh Kumar Sharma",
                    confidence = if (state.imageUri != null) state.nameConfidence else null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )

                LabeledInputField(
                    label = "Policy Number *",
                    value = state.policyNumber,
                    onValueChange = onPolicyNumberChange,
                    placeholder = "e.g. 845219037",
                    confidence = if (state.imageUri != null) state.policyConfidence else null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Premium Amount (₹) *",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        if (parsedAmountPreview != null && parsedAmountPreview > 0.0) {
                            Text(
                                text = Formatters.formatInr(parsedAmountPreview),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (state.imageUri != null) {
                            ConfidenceChip(confidence = state.premiumConfidence)
                        }
                    }
                    OutlinedTextField(
                        value = state.premiumAmountText,
                        onValueChange = onPremiumChange,
                        placeholder = { Text("e.g. 24850") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                        colors = modernTextFieldColors()
                    )
                }
            }
        }

        // Additional Details Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Additional Info (Optional)",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )

                // Payment status pill selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Payment Status",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentStatus.entries.forEach { status ->
                            val selected = status == state.paymentStatus
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else colors.surfaceMuted
                                    )
                                    .clickable { onStatusChange(status) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = status.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                LabeledInputField(
                    label = "Due / Receipt Date",
                    value = state.dueDate,
                    onValueChange = onDueDateChange,
                    placeholder = "e.g. 30 Dec 2027",
                    confidence = if (state.imageUri != null && state.dueDate.isNotBlank()) state.dueDateConfidence else null
                )

                LabeledInputField(
                    label = "Insurer / Plan Name",
                    value = state.insurerOrPlan,
                    onValueChange = onInsurerChange,
                    placeholder = "e.g. LIC of India · Jeevan Anand",
                    confidence = if (state.imageUri != null && state.insurerOrPlan.isNotBlank()) state.insurerConfidence else null
                )

                LabeledInputField(
                    label = "Mobile Number",
                    value = state.phoneNumber,
                    onValueChange = onPhoneChange,
                    placeholder = "e.g. 9820412345",
                    confidence = if (state.imageUri != null && state.phoneNumber.isNotBlank()) state.phoneConfidence else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )

                LabeledInputField(
                    label = "Notes",
                    value = state.notes,
                    onValueChange = onNotesChange,
                    placeholder = "Agent remark, payment mode, etc."
                )
            }
        }

        // Raw OCR Text Drawer
        if (state.rawLines.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRawText = !showRawText }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "View raw extracted text (${state.rawLines.size} lines)",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Icon(
                            imageVector = if (showRawText) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = colors.textSecondary
                        )
                    }
                    AnimatedVisibility(visible = showRawText) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tap copy to paste any line above",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(state.rawText))
                                        copiedRawText = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        if (copiedRawText) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (copiedRawText) "Copied!" else "Copy all", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceMuted)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = state.rawText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Validation error
        if (state.validationError != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.errorBg
            ) {
                Text(
                    text = state.validationError,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.errorText,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Save / Sync CTA
        Button(
            onClick = onSave,
            enabled = !state.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            if (state.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = Color.White
                )
                Spacer(Modifier.width(10.dp))
                Text("Saving…", style = MaterialTheme.typography.labelLarge)
            } else {
                Icon(
                    imageVector = if (settings.isSheetConfigured && settings.autoSyncOnSave) {
                        Icons.Rounded.CloudUpload
                    } else {
                        Icons.Rounded.Save
                    },
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (settings.isSheetConfigured && settings.autoSyncOnSave) {
                        "Save & Upload to Google Sheets"
                    } else {
                        "Save Record Locally"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (!settings.isSheetConfigured) {
            TextButton(
                onClick = onOpenSheetsSetup,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Link Google Sheets to enable auto-upload →", style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    if (showZoomDialog && state.imageUri != null) {
        Dialog(
            onDismissRequest = { showZoomDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { showZoomDialog = false }
            ) {
                AsyncImage(
                    model = state.imageUri,
                    contentDescription = "Full receipt",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { showZoomDialog = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun LabeledInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    confidence: FieldConfidence? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    val colors = PolicySnapThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
            if (confidence != null) {
                ConfidenceChip(confidence = confidence)
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = keyboardOptions,
            colors = modernTextFieldColors()
        )
    }
}

@Composable
private fun modernTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = PolicySnapThemeTokens.colors.border,
    focusedContainerColor = PolicySnapThemeTokens.colors.surfaceMuted.copy(alpha = 0.45f),
    unfocusedContainerColor = PolicySnapThemeTokens.colors.surfaceMuted.copy(alpha = 0.35f)
)
