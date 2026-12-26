package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.dsa.FirStatus
import com.example.core.dsa.RiskTier
import com.example.ui.theme.AdvisoryAmber
import com.example.ui.theme.AdvisoryAmberContainer
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DeceasedBorder
import com.example.ui.theme.DeceasedContainer
import com.example.ui.theme.DeceasedSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.RiskBlue
import com.example.ui.theme.RiskBlueBorder
import com.example.ui.theme.RiskBlueContainer
import com.example.ui.theme.RiskRed
import com.example.ui.theme.RiskRedBorder
import com.example.ui.theme.RiskRedContainer
import com.example.ui.theme.RiskYellow
import com.example.ui.theme.RiskYellowBorder
import com.example.ui.theme.RiskYellowContainer
import com.example.ui.theme.StatusConsistent
import com.example.ui.theme.StatusConsistentContainer
import com.example.ui.theme.StatusContradiction
import com.example.ui.theme.StatusContradictionContainer
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusPartialContainer
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun riskColors(tier: RiskTier): Triple<Color, Color, Color> = when (tier) {
    RiskTier.RED -> Triple(RiskRed, RiskRedContainer, RiskRedBorder)
    RiskTier.BLUE -> Triple(RiskBlue, RiskBlueContainer, RiskBlueBorder)
    RiskTier.YELLOW -> Triple(RiskYellow, RiskYellowContainer, RiskYellowBorder)
    RiskTier.DECEASED -> Triple(DeceasedSlate, DeceasedContainer, DeceasedBorder)
}

fun firColors(status: FirStatus): Pair<Color, Color> = when (status) {
    FirStatus.CONSISTENT -> StatusConsistent to StatusConsistentContainer
    FirStatus.PARTIAL_MISMATCH -> StatusPartial to StatusPartialContainer
    FirStatus.CONTRADICTION_DETECTED -> StatusContradiction to StatusContradictionContainer
}

@Composable
fun PrototypeNoticeBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AdvisoryAmberContainer.copy(alpha = 0.85f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AdvisoryAmber.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Prototype notice",
                tint = AdvisoryAmber,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.prototype_notice),
                style = MaterialTheme.typography.labelSmall,
                color = AdvisoryAmber,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TacticalCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderSubtle,
    containerColor: Color = SurfaceElevated,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    tag: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        if (!tag.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(ElectricCyanContainer)
                    .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
            }
        }
    }
}

@Composable
fun RiskTierBadge(tier: RiskTier, score: Int? = null, modifier: Modifier = Modifier) {
    val (fg, bg, border) = riskColors(tier)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(fg)
        )
        Text(
            text = if (score != null && tier != RiskTier.DECEASED) {
                "${tier.badgeCode} · $score"
            } else {
                tier.badgeCode
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
fun FirStatusBadge(status: FirStatus, modifier: Modifier = Modifier) {
    val (fg, bg) = firColors(status)
    val icon = when (status) {
        FirStatus.CONSISTENT -> Icons.Rounded.CheckCircle
        FirStatus.PARTIAL_MISMATCH -> Icons.Rounded.Warning
        FirStatus.CONTRADICTION_DETECTED -> Icons.Rounded.ErrorOutline
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = status.label, tint = fg, modifier = Modifier.size(13.dp))
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun KeyValueMonoRow(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
fun OpeningBriefingCard(
    briefingText: String,
    ttsAvailable: Boolean,
    ttsStatusText: String,
    isSpeaking: Boolean,
    voiceEnabled: Boolean,
    onReplay: () -> Unit,
    onStop: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    TacticalCard(
        modifier = modifier,
        borderColor = ElectricCyan.copy(alpha = 0.45f),
        containerColor = ElectricCyanContainer.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = "Military opening briefing",
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "AUTO-BRIEFING · STANDBY",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = if (ttsAvailable) ttsStatusText else "Fallback text mode (TTS unavailable)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row {
                IconButton(
                    onClick = if (isSpeaking) onStop else onReplay,
                    modifier = Modifier.testTag("briefing_play_stop_button")
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.Shield,
                        contentDescription = if (isSpeaking) "Stop briefing audio" else "Replay opening briefing",
                        tint = ElectricCyan
                    )
                }
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("briefing_mute_button")
                ) {
                    Icon(
                        imageVector = if (voiceEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = if (voiceEnabled) "Mute voice playback" else "Enable voice playback",
                        tint = if (voiceEnabled) TextPrimary else TextSecondary
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = briefingText,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
    }
}
