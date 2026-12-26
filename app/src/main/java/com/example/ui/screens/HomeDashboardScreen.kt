package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.dsa.RiskTier
import com.example.core.dsa.SuspectRecord
import com.example.ui.components.OpeningBriefingCard
import com.example.ui.components.PrototypeNoticeBanner
import com.example.ui.components.RiskTierBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.components.riskColors
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DeceasedSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.RiskBlue
import com.example.ui.theme.RiskRed
import com.example.ui.theme.RiskYellow
import com.example.ui.theme.StatusConsistent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.CompasTab
import com.example.ui.viewmodel.CompasUiState

@Composable
fun HomeDashboardScreen(
    uiState: CompasUiState,
    onNavigate: (CompasTab) -> Unit,
    onOpenSuspect: (SuspectRecord) -> Unit,
    onReplayBriefing: () -> Unit,
    onStopAudio: () -> Unit,
    onToggleMute: () -> Unit,
    onLogout: () -> Unit
) {
    val redCount = uiState.allSuspects.count { it.riskTier == RiskTier.RED }
    val blueCount = uiState.allSuspects.count { it.riskTier == RiskTier.BLUE }
    val yellowCount = uiState.allSuspects.count { it.riskTier == RiskTier.YELLOW }
    val deceasedCount = uiState.allSuspects.count { it.riskTier == RiskTier.DECEASED }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(10.dp))
            // Hero command banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_hero_banner_1797945255952),
                    contentDescription = "Project COMPAS Command HUD",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(VoidNavy.copy(alpha = 0.92f), VoidNavy.copy(alpha = 0.45f))
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "COMMAND CENTER · ONLINE",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                            Text(
                                text = "PROJECT COMPAS",
                                style = MaterialTheme.typography.displayMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Operator: ${uiState.activeOperator?.displayName ?: "ALPHA"} · Hash Chain: " +
                                    if (uiState.auditVerification.isIntact) "INTACT" else "TAMPERED",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (uiState.auditVerification.isIntact) StatusConsistent else RiskRed
                            )
                        }
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Logout without wiping records",
                                tint = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        item { PrototypeNoticeBanner() }

        item {
            OpeningBriefingCard(
                briefingText = uiState.briefingText,
                ttsAvailable = uiState.ttsAvailable,
                ttsStatusText = uiState.ttsStatusText,
                isSpeaking = uiState.isSpeaking,
                voiceEnabled = uiState.voicePlaybackEnabled,
                onReplay = onReplayBriefing,
                onStop = onStopAudio,
                onToggleMute = onToggleMute
            )
        }

        // KPI Grid
        item {
            SectionHeader(title = "Risk Distribution", subtitle = "3-Color COMPAS + Deceased Guard", tag = "HEAP")
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("RED", redCount.toString(), RiskRed, Modifier.weight(1f))
                KpiTile("BLUE", blueCount.toString(), RiskBlue, Modifier.weight(1f))
                KpiTile("YELLOW", yellowCount.toString(), RiskYellow, Modifier.weight(1f))
                KpiTile("DEAD", deceasedCount.toString(), DeceasedSlate, Modifier.weight(1f))
            }
        }

        // Quick Module Tiles
        item {
            SectionHeader(title = "Operations", subtitle = "Jump to any DSA workflow")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionTile(
                        icon = Icons.Rounded.AddCircle,
                        title = "Add Suspect",
                        subtitle = "EXIF · dHash · FIR",
                        accent = ElectricCyan,
                        tag = "quick_add_suspect",
                        onClick = { onNavigate(CompasTab.INTAKE) },
                        modifier = Modifier.weight(1f)
                    )
                    ActionTile(
                        icon = Icons.Rounded.GridView,
                        title = "COMPAS Cards",
                        subtitle = "${uiState.allSuspects.size} Total Records",
                        accent = RiskBlue,
                        tag = "quick_view_cards",
                        onClick = { onNavigate(CompasTab.CARDS) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionTile(
                        icon = Icons.Rounded.Mic,
                        title = "AI Voice & Learn",
                        subtitle = "Osman · Kamran",
                        accent = RiskYellow,
                        tag = "quick_ai_assist",
                        onClick = { onNavigate(CompasTab.ASSIST) },
                        modifier = Modifier.weight(1f)
                    )
                    ActionTile(
                        icon = Icons.Rounded.Hub,
                        title = "OSINT & Wipe",
                        subtitle = "BFS · Audit Chain",
                        accent = if (uiState.auditVerification.isIntact) StatusConsistent else RiskRed,
                        tag = "quick_osint",
                        onClick = { onNavigate(CompasTab.OSINT) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionTile(
                        icon = Icons.Rounded.Groups,
                        title = "Team ALPHA",
                        subtitle = "Python DSA & Instructors",
                        accent = ElectricCyan,
                        tag = "quick_team_alpha",
                        onClick = { onNavigate(CompasTab.ALPHA) },
                        modifier = Modifier.weight(1f)
                    )
                    ActionTile(
                        icon = Icons.Rounded.DeleteForever,
                        title = "Emergency Wipe",
                        subtitle = "C:\\ Fallback Snapshot",
                        accent = RiskRed,
                        tag = "quick_emergency_wipe",
                        onClick = { onNavigate(CompasTab.OSINT) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Max-Heap Ranked Living Threats
        item {
            SectionHeader(
                title = "Priority Heap Queue",
                subtitle = "Living subjects ranked via Max-Heap (Deceased excluded)",
                tag = "O(log n)"
            )
        }

        if (uiState.rankedLivingSuspects.isEmpty()) {
            item {
                TacticalCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ElectricCyan)
                        Text(
                            text = "No living subjects in the active priority heap. Add a suspect or restore demo records from OSINT & Wipe.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            itemsIndexed(uiState.rankedLivingSuspects.take(5), key = { _, s -> s.suspectId }) { index, suspect ->
                val (_, bg, border) = riskColors(suspect.riskTier)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSuspect(suspect) }
                        .testTag("heap_item_${suspect.suspectId}"),
                    color = bg.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, border)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.titleLarge,
                                color = ElectricCyan
                            )
                            Column {
                                Text(suspect.fullName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "${suspect.suspectId} · FIR: ${suspect.firCheckResult.status.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        RiskTierBadge(suspect.riskTier, suspect.riskScore)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun KpiTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = SurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun ActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(tag),
        color = SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}
