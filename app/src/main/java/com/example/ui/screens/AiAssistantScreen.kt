package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.dsa.AssistantPersona
import com.example.core.dsa.ChatMessage
import com.example.core.dsa.StagedMemoryItem
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AdvisoryAmber
import com.example.ui.theme.AdvisoryAmberContainer
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.RiskRed
import com.example.ui.theme.RiskRedContainer
import com.example.ui.theme.StatusConsistent
import com.example.ui.theme.StatusConsistentContainer
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.CompasUiState

@Composable
fun AiAssistantScreen(
    uiState: CompasUiState,
    onSelectPersona: (AssistantPersona) -> Unit,
    onSendMessage: (String) -> Unit,
    onStartVoice: () -> Unit,
    onToggleVoicePlayback: () -> Unit,
    onSpeakMessage: (String, AssistantPersona?) -> Unit,
    onStopAudio: () -> Unit,
    onDismissError: () -> Unit,
    onToggleLearning: () -> Unit,
    onEditStaged: (String, String, String) -> Unit,
    onDeleteStaged: (String) -> Unit,
    onDeleteCommitted: (String) -> Unit,
    onBuildJsonl: () -> String,
    onClearJsonl: () -> Unit
) {
    val context = LocalContext.current
    var draft by rememberSaveable { mutableStateOf("") }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micNotice = null
            onStartVoice()
        } else {
            micNotice = "Microphone permission denied. You can still type questions below."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        SectionHeader(
            title = "AI Voice Assistants",
            subtitle = "Gemini via Firebase AI Logic · Self-Learning Mode",
            tag = if (uiState.isLearningEnabled) "LEARNING" else "VOICE READY"
        )

        Spacer(Modifier.height(10.dp))

        // Selectable Assistants: Osman vs Kamran
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PersonaChipCard(
                persona = AssistantPersona.OSMAN,
                imageRes = R.drawable.img_avatar_osman_1797945256249,
                selected = uiState.selectedPersona == AssistantPersona.OSMAN,
                accent = AdvisoryAmber,
                onClick = { onSelectPersona(AssistantPersona.OSMAN) },
                modifier = Modifier.weight(1f)
            )
            PersonaChipCard(
                persona = AssistantPersona.KAMRAN,
                imageRes = R.drawable.img_avatar_kamran_1797945255189,
                selected = uiState.selectedPersona == AssistantPersona.KAMRAN,
                accent = ElectricCyan,
                onClick = { onSelectPersona(AssistantPersona.KAMRAN) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Separate Toggle Button: "Start Learning" / "Stop Learning" (Independent of Voice Playback!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onToggleLearning,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("toggle_self_learning_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.isLearningEnabled) RiskRed else ElectricCyan,
                    contentColor = VoidNavy
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = if (uiState.isLearningEnabled) Icons.Rounded.Stop else Icons.Rounded.Psychology,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (uiState.isLearningEnabled) "Stop Learning (${uiState.stagedMemories.size})" else "Start Learning",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Independent Voice Playback toggle
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (uiState.voicePlaybackEnabled) ElectricCyan.copy(alpha = 0.5f) else BorderSubtle)
            ) {
                IconButton(
                    onClick = {
                        if (uiState.isSpeaking) onStopAudio() else onToggleVoicePlayback()
                    },
                    modifier = Modifier.testTag("voice_playback_toggle")
                ) {
                    Icon(
                        imageVector = if (uiState.isSpeaking) Icons.Rounded.GraphicEq else if (uiState.voicePlaybackEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = "Toggle assistant voice playback",
                        tint = if (uiState.voicePlaybackEnabled) ElectricCyan else TextSecondary
                    )
                }
            }
        }

        // Scrollable chat + live learning feed + committed memories
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Live Self-Learning Feed directly below toggle
            item {
                AnimatedVisibility(visible = uiState.isLearningEnabled || uiState.stagedMemories.isNotEmpty() || uiState.learningStatusNote != null) {
                    TacticalCard(
                        borderColor = if (uiState.isLearningEnabled) AdvisoryAmber.copy(alpha = 0.65f) else BorderSubtle,
                        containerColor = if (uiState.isLearningEnabled) AdvisoryAmberContainer.copy(alpha = 0.35f) else SurfaceDark
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AdvisoryAmber, modifier = Modifier.size(16.dp))
                                Text("LIVE LEARNING FEED (STAGED)", style = MaterialTheme.typography.labelMedium, color = AdvisoryAmber)
                            }
                            if (uiState.isExtractingMemory) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = AdvisoryAmber)
                            }
                        }
                        uiState.learningStatusNote?.let { note ->
                            Spacer(Modifier.height(4.dp))
                            Text(note, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Spacer(Modifier.height(6.dp))
                        if (uiState.stagedMemories.isEmpty()) {
                            Text(
                                text = "Turn learning ON and chat about facts, preferences, corrections, or rules. Staged items appear here with inline edit/delete before committing on STOP.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                uiState.stagedMemories.forEach { item ->
                                    StagedMemoryRow(
                                        item = item,
                                        onEdit = { newText, newCat -> onEditStaged(item.id, newText, newCat) },
                                        onDelete = { onDeleteStaged(item.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Explicit note about hosted APIs not mutating weights + JSONL Export
            item {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.self_learning_notice),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Committed Memories: ${uiState.committedMemories.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = StatusConsistent
                            )
                            OutlinedButton(
                                onClick = {
                                    val jsonl = onBuildJsonl()
                                    if (jsonl.isNotBlank()) {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "project_compas_memories.jsonl")
                                            putExtra(Intent.EXTRA_TEXT, jsonl)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Export JSONL Memories"))
                                    }
                                },
                                enabled = uiState.committedMemories.isNotEmpty(),
                                modifier = Modifier.height(48.dp).testTag("export_jsonl_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export JSONL", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (uiState.committedMemories.isNotEmpty()) {
                            uiState.committedMemories.takeLast(3).forEach { mem ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "[${mem.category.uppercase()}] ${mem.content}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onDeleteCommitted(mem.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete memory", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Errors
            val activeErr = micNotice ?: uiState.aiError
            if (!activeErr.isNullOrBlank()) {
                item {
                    Surface(
                        color = RiskRedContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RiskRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(activeErr, style = MaterialTheme.typography.bodySmall, color = RiskRed, modifier = Modifier.weight(1f))
                            Text(
                                "DISMISS",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier
                                    .clickable {
                                        micNotice = null
                                        onDismissError()
                                    }
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }

            // Chat Messages
            items(uiState.chatMessages, key = { it.id }) { msg ->
                ChatBubble(msg = msg, onSpeak = { onSpeakMessage(msg.text, msg.persona) })
            }

            if (uiState.aiLoading) {
                item {
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricCyan)
                        Text("${uiState.selectedPersona.displayName} is composing response...", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }

            item { Spacer(Modifier.height(6.dp)) }
        }

        // Bottom Composer with Mic + Text Input + Send
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = if (uiState.isListening) RiskRedContainer else SurfaceElevated,
                shape = CircleShape,
                border = BorderStroke(1.dp, if (uiState.isListening) RiskRed else ElectricCyan.copy(alpha = 0.45f))
            ) {
                IconButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            onStartVoice()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.testTag("mic_input_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = "Speak to assistant",
                        tint = if (uiState.isListening) RiskRed else ElectricCyan
                    )
                }
            }

            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = {
                    Text(
                        if (uiState.selectedPersona == AssistantPersona.OSMAN) "Ask Osman (Urdu/English)..."
                        else "Ask Officer Kamran..."
                    )
                },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("chat_prompt_input")
            )

            Surface(
                color = ElectricCyan,
                shape = CircleShape
            ) {
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            val toSend = draft
                            draft = ""
                            onSendMessage(toSend)
                        }
                    },
                    enabled = !uiState.aiLoading,
                    modifier = Modifier.testTag("send_chat_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = VoidNavy)
                }
            }
        }
    }
}

@Composable
private fun PersonaChipCard(
    persona: AssistantPersona,
    imageRes: Int,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("persona_${persona.name.lowercase()}"),
        color = if (selected) accent.copy(alpha = 0.14f) else SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(imageRes),
                contentDescription = "${persona.displayName} avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(42.dp).clip(CircleShape)
            )
            Column {
                Text(persona.displayName, style = MaterialTheme.typography.titleSmall, color = if (selected) accent else TextPrimary)
                Text(persona.languageHint, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun StagedMemoryRow(
    item: StagedMemoryItem,
    onEdit: (String, String) -> Unit,
    onDelete: () -> Unit
) {
    var editing by remember(item.id) { mutableStateOf(false) }
    var editedText by remember(item.id) { mutableStateOf(item.content) }

    Surface(
        color = VoidNavy,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AdvisoryAmber.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (editing) {
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = editedText,
                    onValueChange = { editedText = it },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    onEdit(editedText, item.category)
                    editing = false
                }) {
                    Icon(Icons.Rounded.Check, contentDescription = "Save memory edit", tint = StatusConsistent)
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = AdvisoryAmber)
                    Text(item.content, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
                IconButton(onClick = { editing = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit staged memory", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete staged memory", tint = RiskRed, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatMessage, onSpeak: () -> Unit) {
    val isUser = msg.sender == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) ElectricCyanContainer else SurfaceElevated,
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isUser) 14.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 14.dp
            ),
            border = BorderStroke(1.dp, if (isUser) ElectricCyan.copy(alpha = 0.45f) else BorderSubtle),
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg.persona?.displayName?.uppercase() ?: "ASSISTANT",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (msg.persona == AssistantPersona.OSMAN) AdvisoryAmber else ElectricCyan
                        )
                        IconButton(onClick = onSpeak) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = "Speak reply",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Text(
                    text = msg.text.ifBlank { "…" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }
    }
}
