package com.policysnap.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.policysnap.app.data.prefs.AppSettings
import com.policysnap.app.data.remote.SheetsSyncClient
import com.policysnap.app.domain.Formatters
import com.policysnap.app.ui.SheetsTestState
import com.policysnap.app.ui.theme.PolicySnapThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SheetsScreen(
    settings: AppSettings,
    testState: SheetsTestState,
    onSaveSettings: (url: String, tabName: String, autoSync: Boolean) -> Unit,
    onTestConnection: (url: String, tabName: String) -> Unit,
    onScriptCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PolicySnapThemeTokens.colors
    val clipboard = LocalClipboardManager.current

    var url by remember { mutableStateOf(settings.sheetsWebhookUrl) }
    var tabName by remember { mutableStateOf(settings.sheetTabName) }
    var autoSync by remember { mutableStateOf(settings.autoSyncOnSave) }
    var showScriptCode by remember { mutableStateOf(false) }

    LaunchedEffect(settings.sheetsWebhookUrl, settings.sheetTabName, settings.autoSyncOnSave) {
        if (url.isBlank() && settings.sheetsWebhookUrl.isNotBlank()) {
            url = settings.sheetsWebhookUrl
        }
        if (settings.sheetTabName.isNotBlank() && tabName == "Customers") {
            tabName = settings.sheetTabName
        }
        autoSync = settings.autoSyncOnSave
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Google Sheets",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = "Send scanned rows directly to your spreadsheet",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        // Status Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = if (settings.isSheetConfigured) colors.successBg else colors.warningBg
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            (if (settings.isSheetConfigured) colors.successText else colors.warningText).copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TableChart,
                        contentDescription = null,
                        tint = if (settings.isSheetConfigured) colors.successText else colors.warningText
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (settings.isSheetConfigured) "Spreadsheet connected" else "Setup required",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (settings.isSheetConfigured) colors.successText else colors.warningText
                    )
                    Text(
                        text = when {
                            settings.lastSyncedAt != null -> "Last synced ${Formatters.formatDateTime(settings.lastSyncedAt)}"
                            settings.isSheetConfigured -> "Tab: ${settings.sheetTabName}"
                            else -> "Follow the 3-step setup below (takes ~2 mins)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = (if (settings.isSheetConfigured) colors.successText else colors.warningText).copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Configuration Form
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
                    text = "Connection Settings",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Apps Script Web App URL",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        placeholder = { Text("https://script.google.com/macros/s/…/exec") },
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = colors.border,
                            focusedContainerColor = colors.surfaceMuted.copy(alpha = 0.4f),
                            unfocusedContainerColor = colors.surfaceMuted.copy(alpha = 0.3f)
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Sheet Tab Name",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = tabName,
                        onValueChange = { tabName = it },
                        placeholder = { Text("Customers") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = colors.border,
                            focusedContainerColor = colors.surfaceMuted.copy(alpha = 0.4f),
                            unfocusedContainerColor = colors.surfaceMuted.copy(alpha = 0.3f)
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-upload on save",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Immediately append rows to Google Sheets after review",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = autoSync,
                        onCheckedChange = {
                            autoSync = it
                            onSaveSettings(url, tabName, it)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
                    )
                }

                if (testState.message != null) {
                    val isOk = testState.isSuccess == true
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isOk) colors.successBg else colors.errorBg
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (isOk) colors.successText else colors.errorText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = testState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isOk) colors.successText else colors.errorText
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onTestConnection(url, tabName) },
                        enabled = !testState.isTesting && url.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.2.dp, colors.border)
                    ) {
                        if (testState.isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Test", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Button(
                        onClick = { onSaveSettings(url, tabName, autoSync) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 3-Step Setup Guide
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
                    text = "Quick 3-Step Setup (Free)",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )

                SetupStep(
                    number = "1",
                    title = "Open Apps Script in your Sheet",
                    body = "Open any Google Sheet on desktop/browser → Extensions → Apps Script."
                )
                SetupStep(
                    number = "2",
                    title = "Paste the PolicySnap script",
                    body = "Delete the default code, paste our script below, and press Save."
                )
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(SheetsSyncClient.APPS_SCRIPT_TEMPLATE))
                        onScriptCopied()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy Apps Script Code", style = MaterialTheme.typography.labelLarge)
                }

                // Expandable preview of the script
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showScriptCode = !showScriptCode }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showScriptCode) "Hide script code" else "Preview script code",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showScriptCode) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                AnimatedVisibility(visible = showScriptCode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0E1B24))
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = SheetsSyncClient.APPS_SCRIPT_TEMPLATE,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD5E9E7)
                        )
                    }
                }

                SetupStep(
                    number = "3",
                    title = "Deploy as Web App",
                    body = "Click Deploy → New deployment → Web app. Set Execute as: Me and Who has access: Anyone. Copy the /exec URL and paste it above."
                )
            }
        }

        // Columns Created Preview
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceMuted
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Columns created automatically in your sheet",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Timestamp",
                        "Customer Name",
                        "Policy Number",
                        "Premium Amount (INR)",
                        "Due / Receipt Date",
                        "Insurer / Plan",
                        "Phone Number",
                        "Status",
                        "Notes"
                    ).forEach { col ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.surface)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(col, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupStep(number: String, title: String, body: String) {
    val colors = PolicySnapThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}
