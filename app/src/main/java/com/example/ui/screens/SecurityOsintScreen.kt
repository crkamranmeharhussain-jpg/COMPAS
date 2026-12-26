package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.dsa.OsintEdge
import com.example.core.dsa.OsintNode
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AdvisoryAmber
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.RiskBlue
import com.example.ui.theme.RiskRed
import com.example.ui.theme.RiskRedContainer
import com.example.ui.theme.RiskYellow
import com.example.ui.theme.StatusConsistent
import com.example.ui.theme.StatusConsistentContainer
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.CompasUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SecurityOsintScreen(
    uiState: CompasUiState,
    onAddEdge: (String, String, String, String) -> Unit,
    onRunBfs: (String, String) -> Unit,
    onVerifyAudit: () -> Unit,
    onSimulateTamper: () -> Unit,
    onEmergencyWipe: (Boolean) -> Unit,
    onRestoreDemo: () -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var showWipeDialog by remember { mutableStateOf(false) }
    var redactSnapshot by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            title = "Forensics, OSINT & Wipe",
            subtitle = "Adjacency-List Graph · Hash Chain · C:\\ Emergency Snapshot",
            tag = if (uiState.auditVerification.isIntact) "INTACT" else "ALERT"
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                modifier = Modifier.testTag("osint_subtab_graph")
            ) { Text("OSINT Graph (BFS)") }
            SegmentedButton(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                modifier = Modifier.testTag("osint_subtab_audit")
            ) { Text("Audit & Wipe") }
        }

        if (selectedSubTab == 0) {
            OsintGraphSection(
                nodes = uiState.osintNodes,
                edges = uiState.osintEdges,
                bfsPathIds = uiState.bfsPathIds,
                bfsMessage = uiState.bfsStatusMessage,
                onAddEdge = onAddEdge,
                onRunBfs = onRunBfs
            )
        } else {
            AuditAndWipeSection(
                uiState = uiState,
                redactSnapshot = redactSnapshot,
                onToggleRedact = { redactSnapshot = it },
                onVerifyAudit = onVerifyAudit,
                onSimulateTamper = onSimulateTamper,
                onRequestWipe = { showWipeDialog = true },
                onRestoreDemo = onRestoreDemo
            )
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            containerColor = SurfaceDark,
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = RiskRed) },
            title = { Text("Confirm Emergency Wipe", color = TextPrimary) },
            text = {
                Text(
                    "This clears all in-memory suspect records, indices, OSINT graph nodes, and active audit blocks, and writes a ${if (redactSnapshot) "redacted" else "plain"} snapshot under the safe C:\\ProjectCOMPAS_Emergency\\ fallback directory on device storage.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeDialog = false
                        onEmergencyWipe(redactSnapshot)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RiskRed, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_emergency_wipe_button")
                ) {
                    Text("WIPE & SNAPSHOT")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun OsintGraphSection(
    nodes: List<OsintNode>,
    edges: List<OsintEdge>,
    bfsPathIds: List<String>,
    bfsMessage: String?,
    onAddEdge: (String, String, String, String) -> Unit,
    onRunBfs: (String, String) -> Unit
) {
    val nodeIds = nodes.map { it.id }
    var fromId by remember(nodeIds) { mutableStateOf(nodeIds.firstOrNull().orEmpty()) }
    var toId by remember(nodeIds) { mutableStateOf(nodeIds.lastOrNull().orEmpty()) }
    var relation by remember { mutableStateOf("Public citation link") }

    TacticalCard {
        Text("Public-Source OSINT Graph (Adjacency List)", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
        Text("Non-sensitive open-source entity connections only. Redacted edges show BFS path.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .background(VoidNavy, RoundedCornerShape(12.dp))
                .padding(8.dp)
        ) {
            if (nodes.isEmpty()) {
                Text(
                    "No OSINT indicators loaded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val nodeMap = nodes.associateBy { it.id }
                    val pathPairs = bfsPathIds.zipWithNext().toSet()

                    edges.forEach { e ->
                        val a = nodeMap[e.fromId] ?: return@forEach
                        val b = nodeMap[e.toId] ?: return@forEach
                        val inPath = (e.fromId to e.toId) in pathPairs || (e.toId to e.fromId) in pathPairs
                        drawLine(
                            color = if (inPath) AdvisoryAmber else Color(0xFF334B6E),
                            start = Offset(a.xNorm * size.width, a.yNorm * size.height),
                            end = Offset(b.xNorm * size.width, b.yNorm * size.height),
                            strokeWidth = if (inPath) 6f else 2.5f
                        )
                    }

                    nodes.forEach { n ->
                        val color = when {
                            n.id in bfsPathIds -> AdvisoryAmber
                            n.nodeType == "SUBJECT" -> RiskRed
                            n.nodeType == "LOCATION" -> RiskBlue
                            n.nodeType == "INDICATOR" -> ElectricCyan
                            else -> RiskYellow
                        }
                        val center = Offset(n.xNorm * size.width, n.yNorm * size.height)
                        drawCircle(color = color.copy(alpha = 0.25f), radius = 26f, center = center)
                        drawCircle(color = color, radius = 13f, center = center)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendDot("Subject", RiskRed)
            LegendDot("Location", RiskBlue)
            LegendDot("Indicator", ElectricCyan)
            LegendDot("BFS Path", AdvisoryAmber)
        }
    }

    if (nodeIds.size >= 2) {
        TacticalCard {
            Text("BFS Shortest Path & Link Builder", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NodeDropdown("From Node", fromId, nodeIds, Modifier.weight(1f)) { fromId = it }
                NodeDropdown("To Node", toId, nodeIds, Modifier.weight(1f)) { toId = it }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = relation,
                onValueChange = { relation = it },
                label = { Text("Relation Label (for new public edge)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onRunBfs(fromId, toId) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("run_bfs_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy)
                ) {
                    Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Run BFS")
                }
                OutlinedButton(
                    onClick = { onAddEdge(fromId, toId, relation, "Public OSINT") },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("add_osint_edge_button")
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Link Nodes")
                }
            }

            bfsMessage?.let { msg ->
                Spacer(Modifier.height(8.dp))
                Text(msg, style = MaterialTheme.typography.labelMedium, color = AdvisoryAmber)
            }
        }
    }

    TacticalCard {
        Text("Adjacency Edges (${edges.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(Modifier.height(6.dp))
        edges.forEach { e ->
            KeyValueMonoRow("${e.fromId} ↔ ${e.toId}", "${e.relation} (${e.sourceType})")
        }
    }
}

@Composable
private fun AuditAndWipeSection(
    uiState: CompasUiState,
    redactSnapshot: Boolean,
    onToggleRedact: (Boolean) -> Unit,
    onVerifyAudit: () -> Unit,
    onSimulateTamper: () -> Unit,
    onRequestWipe: () -> Unit,
    onRestoreDemo: () -> Unit
) {
    val verification = uiState.auditVerification
    TacticalCard(
        borderColor = if (verification.isIntact) StatusConsistent.copy(alpha = 0.55f) else RiskRed,
        containerColor = if (verification.isIntact) StatusConsistentContainer.copy(alpha = 0.4f) else RiskRedContainer.copy(alpha = 0.6f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                imageVector = if (verification.isIntact) Icons.Rounded.VerifiedUser else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (verification.isIntact) StatusConsistent else RiskRed
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (verification.isIntact) "HASH CHAIN VERIFIED" else "TAMPER ALERT",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (verification.isIntact) StatusConsistent else RiskRed
                )
                Text(verification.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onVerifyAudit,
                modifier = Modifier.weight(1f).height(48.dp).testTag("verify_chain_button"),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy)
            ) {
                Text("Verify O(n)")
            }
            OutlinedButton(
                onClick = onSimulateTamper,
                modifier = Modifier.weight(1f).height(48.dp).testTag("simulate_tamper_button")
            ) {
                Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Test Tamper")
            }
        }
    }

    // Emergency Wipe Card
    TacticalCard(borderColor = RiskRed.copy(alpha = 0.6f), containerColor = RiskRedContainer.copy(alpha = 0.35f)) {
        Text("Emergency Wipe & Local Disk Snapshot", style = MaterialTheme.typography.titleMedium, color = RiskRed, fontWeight = FontWeight.Bold)
        Text(
            text = "Targets C:\\ProjectCOMPAS_Emergency\\ on Windows; on Android Linux safely falls back to app-private filesDir/ProjectCOMPAS_Emergency/.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Redact PII / SHA-256 hash summaries", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            Switch(checked = redactSnapshot, onCheckedChange = onToggleRedact)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onRequestWipe,
                colors = ButtonDefaults.buttonColors(containerColor = RiskRed, contentColor = TextPrimary),
                modifier = Modifier.weight(1f).height(50.dp).testTag("emergency_wipe_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("EMERGENCY WIPE")
            }
            if (uiState.allSuspects.isEmpty()) {
                OutlinedButton(
                    onClick = onRestoreDemo,
                    modifier = Modifier.height(50.dp).testTag("restore_demo_button")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Restore Demo")
                }
            }
        }

        uiState.lastWipeSnapshot?.let { snap ->
            Spacer(Modifier.height(10.dp))
            Surface(color = VoidNavy, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    KeyValueMonoRow("Requested Path", snap.requestedWindowsPath)
                    KeyValueMonoRow("Fallback Saved", snap.actualSavedPath, StatusConsistent)
                    KeyValueMonoRow("Records Cleared", snap.recordsCleared.toString(), RiskRed)
                    KeyValueMonoRow("Snapshot SHA-256", snap.snapshotSha256.take(24) + "…", ElectricCyan)
                }
            }
        }
    }

    // Recent Hash Chain Blocks
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    TacticalCard {
        Text("Chain-of-Custody Log (${uiState.auditEntries.size} blocks)", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
        Spacer(Modifier.height(8.dp))
        uiState.auditEntries.take(12).forEach { entry ->
            Surface(
                color = VoidNavy,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("#${entry.index} · ${entry.action}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        Text(fmt.format(Date(entry.timestampMs)), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("hash=${entry.entryHash.take(18)}… prev=${entry.prevHash.take(10)}…", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NodeDropdown(
    label: String,
    selected: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(10.dp).background(color, RoundedCornerShape(3.dp)))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
