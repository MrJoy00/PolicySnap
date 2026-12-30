package com.policysnap.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.policysnap.app.data.local.PolicyRecord
import com.policysnap.app.data.local.SyncStatus
import com.policysnap.app.domain.FieldConfidence
import com.policysnap.app.domain.Formatters
import com.policysnap.app.ui.theme.PolicySnapThemeTokens

enum class AppDestination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    SCAN("Scan", Icons.Rounded.DocumentScanner),
    RECORDS("Records", Icons.Rounded.FolderCopy),
    SHEETS("Sheets", Icons.Rounded.TableChart)
}

@Composable
fun FloatingBottomNav(
    current: AppDestination,
    pendingCount: Int,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PolicySnapThemeTokens.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.14f)
                ),
            shape = RoundedCornerShape(28.dp),
            color = colors.surface.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppDestination.entries.forEach { dest ->
                    val selected = dest == current
                    val bg by animateColorAsState(
                        targetValue = when {
                            dest == AppDestination.SCAN && selected -> MaterialTheme.colorScheme.primary
                            selected -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.Transparent
                        },
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "navBg"
                    )
                    val tint by animateColorAsState(
                        targetValue = when {
                            dest == AppDestination.SCAN && selected -> MaterialTheme.colorScheme.onPrimary
                            selected -> MaterialTheme.colorScheme.primary
                            else -> colors.textSecondary
                        },
                        animationSpec = tween(200),
                        label = "navTint"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(bg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(dest) }
                            )
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = dest.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (dest == AppDestination.RECORDS && pendingCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFD97706))
                                            .border(1.5.dp, colors.surface, CircleShape)
                                    )
                                }
                            }
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SyncStatusBadge(
    status: SyncStatus,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = PolicySnapThemeTokens.colors
    val (bg, fg, label, icon) = when (status) {
        SyncStatus.SYNCED -> Quad(colors.successBg, colors.successText, "Synced", Icons.Rounded.CloudDone)
        SyncStatus.PENDING -> Quad(colors.warningBg, colors.warningText, "Pending", Icons.Rounded.Schedule)
        SyncStatus.FAILED -> Quad(colors.errorBg, colors.errorText, "Retry", Icons.Rounded.CloudOff)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun ConfidenceChip(confidence: FieldConfidence, modifier: Modifier = Modifier) {
    val colors = PolicySnapThemeTokens.colors
    val (bg, fg, label, icon) = when (confidence) {
        FieldConfidence.HIGH -> Quad(colors.successBg, colors.successText, "Auto-filled", Icons.Rounded.CheckCircle)
        FieldConfidence.MEDIUM -> Quad(colors.warningBg, colors.warningText, "Check this", Icons.Rounded.WarningAmber)
        FieldConfidence.LOW -> Quad(colors.surfaceMuted, colors.textSecondary, "Enter manually", Icons.Rounded.WarningAmber)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg)
    }
}

@Composable
fun MonogramAvatar(name: String, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val palette = listOf(
        Color(0xFF0D7C72) to Color(0xFFDDF3F0),
        Color(0xFF1E4E79) to Color(0xFFE3EEF8),
        Color(0xFF6B4C9A) to Color(0xFFF0EAF8),
        Color(0xFF9A5804) to Color(0xFFFFF3DC),
        Color(0xFF0F766E) to Color(0xFFCCFBF1)
    )
    val idx = (name.hashCode() and 0x7FFFFFFF) % palette.size
    val (fg, bg) = palette[idx]

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = Formatters.initials(name),
            style = MaterialTheme.typography.titleSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PolicyRecordCard(
    record: PolicyRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PolicySnapThemeTokens.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonogramAvatar(name = record.customerName, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = record.customerName.ifBlank { "Unnamed Customer" },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "#${record.policyNumber.ifBlank { "—" }}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (record.insurerOrPlan.isNotBlank()) {
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Text(
                            text = record.insurerOrPlan.substringBefore(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = Formatters.formatInr(record.premiumAmount),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                SyncStatusBadge(status = record.syncStatus, compact = true)
            }
        }
    }
}

@Composable
fun ScanLaserOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "scanLaser")
    val progress by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserY"
    )
    Canvas(modifier = modifier) {
        val y = size.height * progress
        val glowBrush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF2DD4BF).copy(alpha = 0.35f),
                Color.Transparent
            ),
            startY = y - 55f,
            endY = y + 55f
        )
        drawRect(brush = glowBrush)
        drawLine(
            color = Color(0xFF5EEAD4),
            start = Offset(24f, y),
            end = Offset(size.width - 24f, y),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )

        // Crisp corner viewfinder brackets
        val cornerLen = 46f
        val stroke = 7f
        val pad = 22f
        val c = Color.White.copy(alpha = 0.92f)
        // Top-left
        drawLine(c, Offset(pad, pad), Offset(pad + cornerLen, pad), stroke, StrokeCap.Round)
        drawLine(c, Offset(pad, pad), Offset(pad, pad + cornerLen), stroke, StrokeCap.Round)
        // Top-right
        drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad - cornerLen, pad), stroke, StrokeCap.Round)
        drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad, pad + cornerLen), stroke, StrokeCap.Round)
        // Bottom-left
        drawLine(c, Offset(pad, size.height - pad), Offset(pad + cornerLen, size.height - pad), stroke, StrokeCap.Round)
        drawLine(c, Offset(pad, size.height - pad), Offset(pad, size.height - pad - cornerLen), stroke, StrokeCap.Round)
        // Bottom-right
        drawLine(c, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - cornerLen, size.height - pad), stroke, StrokeCap.Round)
        drawLine(c, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - cornerLen), stroke, StrokeCap.Round)
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = PolicySnapThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun ScanReticleIllustration(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val soft = MaterialTheme.colorScheme.primaryContainer
    Box(
        modifier = modifier
            .size(96.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(soft),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(60.dp)) {
            val len = 18f
            val stroke = 6f
            val c = primary
            drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
            drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)

            drawLine(c, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke, StrokeCap.Round)
            drawLine(c, Offset(size.width, 0f), Offset(size.width, len), stroke, StrokeCap.Round)

            drawLine(c, Offset(0f, size.height), Offset(len, size.height), stroke, StrokeCap.Round)
            drawLine(c, Offset(0f, size.height), Offset(0f, size.height - len), stroke, StrokeCap.Round)

            drawLine(c, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke, StrokeCap.Round)
            drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke, StrokeCap.Round)
        }
        Icon(
            imageVector = Icons.Rounded.DocumentScanner,
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(32.dp)
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
