package com.policysnap.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.policysnap.app.data.local.PolicyRecord
import com.policysnap.app.data.local.SyncStatus
import com.policysnap.app.data.prefs.AppSettings
import com.policysnap.app.domain.Formatters
import com.policysnap.app.ui.components.PolicyRecordCard
import com.policysnap.app.ui.components.ScanReticleIllustration
import com.policysnap.app.ui.components.SectionHeader
import com.policysnap.app.ui.theme.PolicySnapThemeTokens

@Composable
fun HomeScreen(
    records: List<PolicyRecord>,
    settings: AppSettings,
    onTakePhoto: () -> Unit,
    onPickImage: () -> Unit,
    onManualEntry: () -> Unit,
    onTrySample: () -> Unit,
    onOpenSheets: () -> Unit,
    onSeeAllRecords: () -> Unit,
    onSyncPending: () -> Unit,
    onRecordClick: (PolicyRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PolicySnapThemeTokens.colors
    val totalPremium = records.sumOf { it.premiumAmount }
    val syncedCount = records.count { it.syncStatus == SyncStatus.SYNCED }
    val pendingCount = records.size - syncedCount
    val recent = records.take(6)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PolicySnap",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Scan policy · Sync to Sheets",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                // Live Sheet connection pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (settings.isSheetConfigured) colors.successBg else colors.warningBg)
                        .clickable(onClick = onOpenSheets)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (settings.isSheetConfigured) colors.successText else colors.warningText)
                    )
                    Text(
                        text = if (settings.isSheetConfigured) "Sheet linked" else "Link sheet",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (settings.isSheetConfigured) colors.successText else colors.warningText
                    )
                }
            }
        }

        // Hero Summary Card
        item {
            HeroSummaryCard(
                totalPremium = totalPremium,
                totalCount = records.size,
                syncedCount = syncedCount,
                pendingCount = pendingCount,
                onSyncPending = onSyncPending
            )
        }

        // Quick Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        title = "Take Photo",
                        subtitle = "Camera scan",
                        icon = Icons.Rounded.CameraAlt,
                        isPrimary = true,
                        onClick = onTakePhoto,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Upload Image",
                        subtitle = "From gallery",
                        icon = Icons.Rounded.PhotoLibrary,
                        isPrimary = false,
                        onClick = onPickImage,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Secondary quick actions strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SmallActionPill(
                        label = "Manual entry",
                        icon = Icons.Rounded.EditNote,
                        onClick = onManualEntry,
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionPill(
                        label = "Try sample receipt",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onTrySample,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recent records header
        item {
            SectionHeader(
                title = "Recent Entries",
                actionText = if (records.isNotEmpty()) "See all (${records.size})" else null,
                onActionClick = onSeeAllRecords
            )
        }

        if (recent.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ScanReticleIllustration()
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "No policy entries yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Upload a policy receipt or screenshot to extract customer name, policy no, and premium amount automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onTrySample,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Test with Sample Receipt")
                        }
                    }
                }
            }
        } else {
            items(recent, key = { it.id }) { record ->
                PolicyRecordCard(
                    record = record,
                    onClick = { onRecordClick(record) }
                )
            }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    totalPremium: Double,
    totalCount: Int,
    syncedCount: Int,
    pendingCount: Int,
    onSyncPending: () -> Unit
) {
    val colors = PolicySnapThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(colors.heroStart, colors.heroEnd)
                )
            )
            .drawBehind {
                drawCircle(
                    color = colors.heroGlow.copy(alpha = 0.14f),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.92f, size.height * 0.1f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.width * 0.3f,
                    center = Offset(size.width * 0.12f, size.height * 1.05f)
                )
            }
            .padding(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Premium Logged",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFFCCFBF1)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$totalCount ${if (totalCount == 1) "policy" else "policies"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = Color.White
                    )
                }
            }

            Text(
                text = Formatters.formatInr(totalPremium),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = Color(0xFF6EE7B7),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$syncedCount synced",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = Color.White
                    )
                }

                if (pendingCount > 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.28f))
                            .clickable(onClick = onSyncPending)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "$pendingCount pending · Sync",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color.White
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.10f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = Color(0xFFCCFBF1),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "All caught up",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFE6FFFA)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PolicySnapThemeTokens.colors
    val bg = if (isPrimary) MaterialTheme.colorScheme.primary else colors.surface
    val fg = if (isPrimary) MaterialTheme.colorScheme.onPrimary else colors.textPrimary
    val subFg = if (isPrimary) Color.White.copy(alpha = 0.8f) else colors.textSecondary
    val iconBg = if (isPrimary) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer
    val iconTint = if (isPrimary) Color.White else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = bg,
        border = if (isPrimary) null else BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = fg,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subFg
                )
            }
        }
    }
}

@Composable
private fun SmallActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PolicySnapThemeTokens.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceMuted
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}
