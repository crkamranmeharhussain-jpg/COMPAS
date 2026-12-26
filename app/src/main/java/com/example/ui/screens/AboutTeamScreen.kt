package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.dsa.InstructorProfile
import com.example.core.dsa.PythonDsaReference
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.PrototypeNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AdvisoryAmber
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.CompasUiState

@Composable
fun AboutTeamScreen(
    uiState: CompasUiState,
    onSetInstructorPhoto: (String, android.net.Uri) -> Unit
) {
    var activeInstructorIdForPicker by remember { mutableStateOf<String?>(null) }
    var expandedPythonIdx by remember { mutableStateOf<Int?>(0) }

    val instructorPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val id = activeInstructorIdForPicker
        if (uri != null && id != null) {
            onSetInstructorPhoto(id, uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Team Alpha Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(18.dp))
        ) {
            Image(
                painter = painterResource(R.drawable.img_alpha_banner_1797945258860),
                contentDescription = "Team ALPHA emblem banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(VoidNavy.copy(alpha = 0.25f), VoidNavy.copy(alpha = 0.88f))))
                    .padding(16.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                Column {
                    Text("GROUP ALPHA · DSA PROJECT", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    Text("PROJECT COMPAS", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("End-to-End Threat-Assessment & Forensics Prototype", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        PrototypeNoticeBanner()

        // About Project
        TacticalCard {
            SectionHeader(title = "About Project", subtitle = "How the DSA Pipeline Works End-to-End")
            Spacer(Modifier.height(8.dp))
            Text(
                text = "PROJECT COMPAS is an academic prototype inspired by structured risk-assessment workflows. Every core subsystem runs on explicit data structures and algorithms — ported as a live native Android app with Gemini AI voice assistants and paired with Python + Streamlit reference modules below.",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )
            Spacer(Modifier.height(10.dp))
            KeyValueMonoRow("Auth & Rate Limit", "HashMap O(1) + PBKDF2 + ArrayDeque O(1)", ElectricCyan)
            KeyValueMonoRow("Image Exact / Similar", "SHA-256 O(1) + 64-bit dHash Hamming")
            KeyValueMonoRow("EXIF & GPS", "ExifInterface DMS → Decimal Degrees")
            KeyValueMonoRow("Priority Ranking", "Max-Heap (PriorityQueue / heapq) O(log n)")
            KeyValueMonoRow("Deceased Guard", "NO_PREDICTION_DECEASED bypass")
            KeyValueMonoRow("OSINT Indicator Map", "Adjacency-List Graph + BFS O(V + E)")
            KeyValueMonoRow("Audit Integrity", "SHA-256 Hash Chain O(1) / O(n) verify")
        }

        // Team Members
        SectionHeader(title = "Team ALPHA", subtitle = "Project Contributors", tag = "4 MEMBERS")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            uiState.teamMembers.forEach { member ->
                TacticalCard(containerColor = SurfaceDark) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(ElectricCyanContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(member.initials, style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(member.role, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Surface(
                            color = VoidNavy,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = member.rollNumber,
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Instructors
        SectionHeader(title = "Faculty Mentors", subtitle = "Tap a photo slot to attach instructor portrait")
        uiState.instructors.forEach { inst ->
            InstructorCard(
                instructor = inst,
                onPickPhoto = {
                    activeInstructorIdForPicker = inst.id
                    instructorPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
        }

        // Python & Streamlit DSA Reference Viewer
        SectionHeader(
            title = "Python + Streamlit Reference",
            subtitle = "Core DSA engine blueprints mirroring this app",
            tag = "PYTHON"
        )
        PythonDsaReference.modules.forEachIndexed { idx, mod ->
            val expanded = expandedPythonIdx == idx
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (expanded) ElectricCyan.copy(alpha = 0.5f) else BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedPythonIdx = if (expanded) null else idx }
                    .testTag("python_ref_$idx")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Column {
                                Text(mod.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${mod.dsaTag} · ${mod.complexity}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            }
                        }
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Collapse snippet" else "Expand snippet",
                            tint = TextSecondary
                        )
                    }
                    AnimatedVisibility(visible = expanded) {
                        Surface(
                            color = VoidNavy,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        ) {
                            Text(
                                text = mod.snippet,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun InstructorCard(instructor: InstructorProfile, onPickPhoto: () -> Unit) {
    TacticalCard(borderColor = AdvisoryAmber.copy(alpha = 0.45f)) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VoidNavy)
                    .clickable(onClick = onPickPhoto)
                    .testTag("instructor_photo_slot_${instructor.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (instructor.photoUri != null) {
                    AsyncImage(
                        model = instructor.photoUri,
                        contentDescription = "${instructor.name} portrait",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = "Attach photo for ${instructor.name}", tint = AdvisoryAmber, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(instructor.initials, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = AdvisoryAmber, modifier = Modifier.size(16.dp))
                    Text(instructor.role, style = MaterialTheme.typography.labelSmall, color = AdvisoryAmber)
                }
                Text(instructor.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text(
                    text = instructor.quote,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = TextSecondary
                )
            }
        }
    }
}
