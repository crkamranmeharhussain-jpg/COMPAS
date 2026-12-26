package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.dsa.RiskTier
import com.example.core.dsa.SuspectRecord
import com.example.ui.components.FirStatusBadge
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.RiskTierBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.components.riskColors
import com.example.ui.theme.AdvisoryAmber
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StatusConsistent
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.CompasUiState
import java.util.Locale

@Composable
fun CompasCardsScreen(
    uiState: CompasUiState,
    onSelectFilter: (RiskTier?) -> Unit,
    onOpenDetail: (SuspectRecord?) -> Unit
) {
    val filtered = if (uiState.selectedCardFilter == null) {
        uiState.allSuspects
    } else {
        uiState.allSuspects.filter { it.riskTier == uiState.selectedCardFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        SectionHeader(
            title = "All COMPAS Cards",
            subtitle = "3-Color Risk Tiers (Red / Blue / Yellow) + Deceased Archive",
            tag = "${filtered.size} CARDS"
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TierFilterChip("ALL (${uiState.allSuspects.size})", uiState.selectedCardFilter == null, "filter_all") {
                onSelectFilter(null)
            }
            RiskTier.entries.forEach { tier ->
                val count = uiState.allSuspects.count { it.riskTier == tier }
                TierFilterChip("${tier.badgeCode} ($count)", uiState.selectedCardFilter == tier, "filter_${tier.name.lowercase()}") {
                    onSelectFilter(tier)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            TacticalCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.FolderOff, contentDescription = null, tint = TextSecondary)
                    Text(
                        text = "No COMPAS cards match this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.suspectId }) { suspect ->
                    CompasCardItem(suspect = suspect, onClick = { onOpenDetail(suspect) })
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    uiState.selectedSuspectDetail?.let { detail ->
        SuspectDetailDialog(suspect = detail, onDismiss = { onOpenDetail(null) })
    }
}

@Composable
private fun TierFilterChip(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        modifier = Modifier.testTag(tag),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
            selectedLabelColor = ElectricCyan
        )
    )
}

@Composable
private fun CompasCardItem(suspect: SuspectRecord, onClick: () -> Unit) {
    val (fg, bg, border) = riskColors(suspect.riskTier)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("compas_card_${suspect.suspectId}"),
        color = bg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, border),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(suspect.suspectId, style = MaterialTheme.typography.labelMedium, color = fg)
                        if (suspect.isDemoRecord) {
                            Text("· DEMO", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Text(suspect.fullName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("Alias: ${suspect.alias} · Age ${suspect.age} · ${suspect.region}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                RiskTierBadge(suspect.riskTier, suspect.riskScore)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FirStatusBadge(suspect.firCheckResult.status)
                Text(
                    text = "${suspect.firRecords.size} FIR(s) · Tap dossier",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            if (suspect.guidance.recommendedActions.isNotEmpty()) {
                Text(
                    text = "Action: ${suspect.guidance.recommendedActions.first()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
fun SuspectDetailDialog(suspect: SuspectRecord, onDismiss: () -> Unit) {
    val (fg, bg, border) = riskColors(suspect.riskTier)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            color = SurfaceDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(suspect.suspectId, style = MaterialTheme.typography.labelMedium, color = fg)
                        Text(suspect.fullName, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_detail_dialog")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close dossier", tint = TextPrimary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    RiskTierBadge(suspect.riskTier, suspect.riskScore)
                    FirStatusBadge(suspect.firCheckResult.status)
                }

                suspect.imageUri?.let { uriStr ->
                    AsyncImage(
                        model = uriStr,
                        contentDescription = "Subject uploaded photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                if (suspect.isDeceased) {
                    Surface(color = bg, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, border), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "NO_PREDICTION_DECEASED: ${suspect.deceasedNote.ifBlank { "Prediction bypassed for deceased subject." }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = fg,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Forensics
                Surface(color = VoidNavy, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("FORENSIC HASHES & EXIF / GPS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        Spacer(Modifier.height(6.dp))
                        KeyValueMonoRow("SHA-256", suspect.sha256.take(24) + if (suspect.sha256.length > 24) "…" else "")
                        KeyValueMonoRow("64-bit dHash", suspect.dHashHex.ifBlank { "N/A" })
                        KeyValueMonoRow("Camera", "${suspect.exif.make} · ${suspect.exif.model}")
                        KeyValueMonoRow("Timestamp", suspect.exif.dateTime)
                        if (suspect.exif.latitude != null && suspect.exif.longitude != null) {
                            KeyValueMonoRow(
                                "GPS Decimal",
                                String.format(Locale.US, "%.5f, %.5f", suspect.exif.latitude, suspect.exif.longitude),
                                StatusConsistent
                            )
                        } else {
                            KeyValueMonoRow("GPS", "Unavailable", TextSecondary)
                        }
                    }
                }

                // FIR findings
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("FIR CROSS-CHECK VERDICT", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    suspect.firCheckResult.findings.forEach { f ->
                        Text("• $f", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    suspect.firRecords.forEach { fir ->
                        Text("  [${fir.firNumber}] ${fir.year} · ${fir.location} — ${fir.offenseCategory}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                // Recommended Solution
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = StatusConsistent, modifier = Modifier.size(16.dp))
                        Text("RECOMMENDED SOLUTION", style = MaterialTheme.typography.labelMedium, color = StatusConsistent, fontWeight = FontWeight.Bold)
                    }
                    suspect.guidance.recommendedActions.forEach { a ->
                        Text("• $a", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }

                // Precautions
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PRECAUTIONS & ETHICAL SAFEGUARDS", style = MaterialTheme.typography.labelMedium, color = AdvisoryAmber, fontWeight = FontWeight.Bold)
                    suspect.guidance.precautions.forEach { p ->
                        Text("• $p", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}
