package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.dsa.FirCheckResult
import com.example.core.dsa.FirRecord
import com.example.core.dsa.OpiAnswers
import com.example.core.dsa.RiskTier
import com.example.ui.components.FirStatusBadge
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.RiskTierBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.components.riskColors
import com.example.ui.theme.AdvisoryAmber
import com.example.ui.theme.DeceasedBorder
import com.example.ui.theme.DeceasedContainer
import com.example.ui.theme.DeceasedSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.RiskRed
import com.example.ui.theme.RiskRedContainer
import com.example.ui.theme.StatusConsistent
import com.example.ui.theme.StatusConsistentContainer
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.CompasUiState
import java.util.Locale

@Composable
fun AddSuspectScreen(
    uiState: CompasUiState,
    onPickImage: (android.net.Uri) -> Unit,
    onThresholdChange: (Int) -> Unit,
    onEvaluateFir: (List<FirRecord>, String) -> FirCheckResult,
    onEvaluateOpi: (Boolean, FirCheckResult, OpiAnswers) -> Pair<Int?, RiskTier>,
    onSaveSuspect: (
        suspectId: String,
        fullName: String,
        alias: String,
        age: Int,
        region: String,
        isDeceased: Boolean,
        deceasedNote: String,
        firRecords: List<FirRecord>,
        opi: OpiAnswers
    ) -> Unit
) {
    var suspectId by rememberSaveable { mutableStateOf("") }
    var fullName by rememberSaveable { mutableStateOf("") }
    var alias by rememberSaveable { mutableStateOf("") }
    var ageText by rememberSaveable { mutableStateOf("30") }
    var region by rememberSaveable { mutableStateOf("Sindh Sector") }
    var isDeceased by rememberSaveable { mutableStateOf(false) }
    var deceasedNote by rememberSaveable { mutableStateOf("") }

    // FIR Builder
    val firList = remember { mutableStateListOf<FirRecord>() }
    var firNum by remember { mutableStateOf("FIR-2025-101") }
    var firYear by remember { mutableStateOf("2025") }
    var firLocation by remember { mutableStateOf("") }
    var firOffense by remember { mutableStateOf("") }
    var firRole by remember { mutableStateOf("Primary Suspect") }

    // OPI Questions
    var qPrior by rememberSaveable { mutableIntStateOf(1) }
    var qCompliance by rememberSaveable { mutableIntStateOf(1) }
    var qInstability by rememberSaveable { mutableIntStateOf(0) }
    var qAssociates by rememberSaveable { mutableIntStateOf(1) }
    var qCooperation by rememberSaveable { mutableIntStateOf(1) }
    var interviewStatement by rememberSaveable { mutableStateOf("") }

    val opi = OpiAnswers(qPrior, qCompliance, qInstability, qAssociates, qCooperation, interviewStatement)
    val liveFirCheck = onEvaluateFir(firList.toList(), interviewStatement)
    val (previewScore, previewTier) = onEvaluateOpi(isDeceased, liveFirCheck, opi)

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickImage(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            title = "Suspect Intake & Forensics",
            subtitle = "HashMap O(1) · SHA-256 · dHash · EXIF/GPS · FIR · OPI",
            tag = "INTAKE"
        )

        uiState.intakeSavedNotice?.let { msg ->
            Surface(
                color = StatusConsistentContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StatusConsistent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(msg, color = StatusConsistent, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }
        uiState.intakeError?.let { msg ->
            Surface(
                color = RiskRedContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RiskRed.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(msg, color = RiskRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        // 1. Identity Form
        TacticalCard {
            Text("1. Subject Profile", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = suspectId,
                    onValueChange = { suspectId = it },
                    label = { Text("Suspect ID (auto)") },
                    singleLine = true,
                    modifier = Modifier.weight(0.45f).testTag("intake_id_input")
                )
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Age") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.25f)
                )
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text("Alias") },
                    singleLine = true,
                    modifier = Modifier.weight(0.30f)
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Subject Name / Prototype Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("intake_name_input")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = region,
                onValueChange = { region = it },
                label = { Text("Sector / Region") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 2. Photo Upload, SHA-256 Exact Match, dHash Similar Match & Full EXIF / GPS
        TacticalCard {
            SectionHeader(
                title = "2. Image Forensics & GPS",
                subtitle = "Zero-permission Photo Picker · SHA-256 & 64-bit dHash",
                tag = "EXIF"
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_suspect_image_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (uiState.intakeImageUri == null) "Select Photo for Match & EXIF Scan" else "Replace Uploaded Photo")
            }

            if (uiState.intakeAnalyzingImage) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ElectricCyan, strokeWidth = 2.dp)
                    Text("Computing SHA-256, dHash, and EXIF/GPS...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            uiState.intakeImageUri?.let { uriStr ->
                Spacer(Modifier.height(10.dp))
                AsyncImage(
                    model = uriStr,
                    contentDescription = "Uploaded subject photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "dHash Hamming Similarity Threshold: ≤ ${uiState.dHashThreshold} / 64 bits",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan
            )
            Slider(
                value = uiState.dHashThreshold.toFloat(),
                onValueChange = { onThresholdChange(it.toInt()) },
                valueRange = 0f..24f,
                colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
            )

            uiState.intakeMatchResult?.let { match ->
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KeyValueMonoRow("SHA-256", match.sha256.take(24) + "…", ElectricCyan)
                        KeyValueMonoRow("64-bit dHash", match.dHashHex)
                        if (match.exactMatchSuspectId != null) {
                            KeyValueMonoRow("EXACT MATCH O(1)", match.exactMatchSuspectId, RiskRed)
                        } else {
                            KeyValueMonoRow("EXACT MATCH O(1)", "None (Unique Digest)", StatusConsistent)
                        }
                        if (match.similarMatches.isEmpty()) {
                            KeyValueMonoRow("SIMILAR (dHash)", "0 within Hamming ≤ ${match.thresholdUsed}", TextSecondary)
                        } else {
                            match.similarMatches.forEach { sim ->
                                KeyValueMonoRow(
                                    "SIMILAR",
                                    "${sim.suspectId} (${sim.similarityPercent}% · dist=${sim.hammingDistance})",
                                    AdvisoryAmber
                                )
                            }
                        }
                    }
                }
            }

            uiState.intakeExif?.let { exif ->
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DeceasedBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (exif.hasExifData) "CAMERA EXIF & GPS METADATA" else "No Camera EXIF/GPS Tags Found (Safe Fallback)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (exif.hasExifData) ElectricCyan else TextSecondary
                            )
                        }
                        KeyValueMonoRow("Camera Make/Model", "${exif.make} · ${exif.model}")
                        KeyValueMonoRow("Timestamp", exif.dateTime)
                        KeyValueMonoRow("Exposure / f / ISO", "${exif.exposureTime} · ${exif.fNumber} · ISO ${exif.iso}")
                        KeyValueMonoRow("Focal / Flash", "${exif.focalLength} · ${exif.flash}")
                        if (exif.latitude != null && exif.longitude != null) {
                            KeyValueMonoRow(
                                "GPS Decimal",
                                String.format(Locale.US, "%.5f, %.5f", exif.latitude, exif.longitude),
                                StatusConsistent
                            )
                            KeyValueMonoRow("GPS DMS", "${exif.gpsLatDms ?: "N/A"} | ${exif.gpsLonDms ?: "N/A"}")
                            exif.altitudeMeters?.let { alt ->
                                KeyValueMonoRow("Altitude", String.format(Locale.US, "%.1f m", alt))
                            }
                        } else {
                            KeyValueMonoRow("GPS Coordinates", "Not embedded in file", TextSecondary)
                        }
                    }
                }
            }
        }

        // 3. Deceased Check Guard
        TacticalCard(
            borderColor = if (isDeceased) DeceasedBorder else ElectricCyan.copy(alpha = 0.25f),
            containerColor = if (isDeceased) DeceasedContainer else SurfaceDark
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("3. Deceased Check Guard", style = MaterialTheme.typography.titleMedium, color = if (isDeceased) DeceasedSlate else TextPrimary)
                    Text(
                        text = if (isDeceased) "NO_PREDICTION_DECEASED — Risk prediction skipped." else "Active living subject check before OPI scoring.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = isDeceased,
                    onCheckedChange = { isDeceased = it },
                    modifier = Modifier.testTag("deceased_guard_switch")
                )
            }
            if (isDeceased) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = deceasedNote,
                    onValueChange = { deceasedNote = it },
                    label = { Text("Archive Verification Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 4. FIR Cross-Check / Lie Detector
        TacticalCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("4. FIR Records & Cross-Check", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                FirStatusBadge(liveFirCheck.status)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = firNum, onValueChange = { firNum = it }, label = { Text("FIR #") }, singleLine = true, modifier = Modifier.weight(0.55f))
                OutlinedTextField(value = firYear, onValueChange = { firYear = it.filter(Char::isDigit).take(4) }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(0.45f))
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = firLocation, onValueChange = { firLocation = it }, label = { Text("Location (e.g. Karachi)") }, singleLine = true, modifier = Modifier.weight(0.5f))
                OutlinedTextField(value = firOffense, onValueChange = { firOffense = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(0.5f))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    if (firNum.isNotBlank()) {
                        firList.add(
                            FirRecord(
                                firNumber = firNum.trim(),
                                year = firYear.toIntOrNull() ?: 2025,
                                location = firLocation.trim().ifBlank { "Unspecified" },
                                offenseCategory = firOffense.trim().ifBlank { "General" },
                                roleClaimed = firRole.trim(),
                                summary = "Operator-logged prototype FIR"
                            )
                        )
                        firNum = "FIR-2025-${101 + firList.size}"
                        firLocation = ""
                        firOffense = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_fir_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Attach FIR Record (${firList.size})")
            }

            firList.forEachIndexed { idx, fir ->
                Spacer(Modifier.height(6.dp))
                Surface(color = SurfaceDark, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, DeceasedBorder.copy(alpha = 0.4f))) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${fir.firNumber} · ${fir.year} · ${fir.location}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text("${fir.offenseCategory} (${fir.roleClaimed})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        IconButton(onClick = { firList.removeAt(idx) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove FIR", tint = RiskRed)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = interviewStatement,
                onValueChange = { interviewStatement = it },
                label = { Text("Interview Statement (try: 'I have no prior FIRs')") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("fir_statement_input")
            )
            liveFirCheck.findings.forEach { finding ->
                Spacer(Modifier.height(4.dp))
                Text("• $finding", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        // 5. OPI Questionnaire (Skipped if Deceased!)
        if (!isDeceased) {
            TacticalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("5. OPI Risk Questionnaire", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    RiskTierBadge(previewTier, previewScore)
                }
                Spacer(Modifier.height(8.dp))
                OpiSlider("Prior Severe Incidents", qPrior) { qPrior = it }
                OpiSlider("Supervision / Compliance Risk", qCompliance) { qCompliance = it }
                OpiSlider("Situational Instability Factors", qInstability) { qInstability = it }
                OpiSlider("Unverified Associate Signals", qAssociates) { qAssociates = it }
                OpiSlider("Verification Non-Cooperation", qCooperation) { qCooperation = it }
            }
        } else {
            Surface(
                color = DeceasedContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, DeceasedBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = DeceasedSlate)
                    Column {
                        Text("NO_PREDICTION_DECEASED", style = MaterialTheme.typography.titleSmall, color = DeceasedSlate)
                        Text("OPI questionnaire bypassed because subject is marked deceased.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        // Save CTA
        val (tierFg, _, _) = riskColors(previewTier)
        Button(
            onClick = {
                onSaveSuspect(
                    suspectId,
                    fullName,
                    alias,
                    ageText.toIntOrNull() ?: 30,
                    region,
                    isDeceased,
                    deceasedNote,
                    firList.toList(),
                    opi
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("save_suspect_button"),
            colors = ButtonDefaults.buttonColors(containerColor = tierFg, contentColor = VoidNavy),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isDeceased) "SAVE ARCHIVE (NO PREDICTION)" else "SAVE TO COMPAS (${previewTier.badgeCode} · ${previewScore ?: 0})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun OpiSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            Text("$value / 3", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(0, 3)) },
            valueRange = 0f..3f,
            steps = 2,
            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
        )
    }
}
