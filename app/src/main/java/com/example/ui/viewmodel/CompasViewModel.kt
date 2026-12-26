package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.ai.CompasAiRepository
import com.example.core.ai.VoiceController
import com.example.core.data.CompasStorage
import com.example.core.dsa.AssistantPersona
import com.example.core.dsa.AuditEntry
import com.example.core.dsa.AuditVerificationResult
import com.example.core.dsa.ChatMessage
import com.example.core.dsa.CompasDsaEngine
import com.example.core.dsa.ExifMetadata
import com.example.core.dsa.FirCheckResult
import com.example.core.dsa.FirRecord
import com.example.core.dsa.FirStatus
import com.example.core.dsa.ImageForensics
import com.example.core.dsa.ImageMatchResult
import com.example.core.dsa.InstructorProfile
import com.example.core.dsa.LearnedMemory
import com.example.core.dsa.OpiAnswers
import com.example.core.dsa.OperatorRecord
import com.example.core.dsa.OsintEdge
import com.example.core.dsa.OsintNode
import com.example.core.dsa.RiskTier
import com.example.core.dsa.StagedMemoryItem
import com.example.core.dsa.SuspectRecord
import com.example.core.dsa.TeamMember
import com.example.core.dsa.WipeSnapshotResult
import com.example.core.security.AuthEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "CompasViewModel"
private const val LEARNING_THROTTLE_MS = 6_000L

enum class CompasTab(val route: String) {
    COMMAND("command"),
    INTAKE("intake"),
    CARDS("cards"),
    ASSIST("assist"),
    OSINT("osint"),
    ALPHA("alpha")
}

data class CompasUiState(
    val activeOperator: OperatorRecord? = null,
    val authModeIsRegister: Boolean = false,
    val authMessage: String? = null,
    val authIsError: Boolean = false,
    val failedAttemptCount: Int = 0,
    val lockoutSeconds: Int = 0,
    val currentTab: CompasTab = CompasTab.COMMAND,
    val briefingText: String = "",
    val briefingSpokenOnce: Boolean = false,
    val ttsAvailable: Boolean = false,
    val ttsStatusText: String = "Initializing audio briefing...",
    val isSpeaking: Boolean = false,
    val isListening: Boolean = false,
    val voicePlaybackEnabled: Boolean = true,
    // Suspects & DSA stats
    val rankedLivingSuspects: List<SuspectRecord> = emptyList(),
    val allSuspects: List<SuspectRecord> = emptyList(),
    val selectedCardFilter: RiskTier? = null,
    val selectedSuspectDetail: SuspectRecord? = null,
    // Intake state
    val dHashThreshold: Int = 10,
    val intakeImageUri: String? = null,
    val intakeExif: ExifMetadata? = null,
    val intakeMatchResult: ImageMatchResult? = null,
    val intakeAnalyzingImage: Boolean = false,
    val intakeError: String? = null,
    val intakeSavedNotice: String? = null,
    // Audit & OSINT
    val auditEntries: List<AuditEntry> = emptyList(),
    val auditVerification: AuditVerificationResult = AuditVerificationResult(true, 0, message = "Ready"),
    val osintNodes: List<OsintNode> = emptyList(),
    val osintEdges: List<OsintEdge> = emptyList(),
    val bfsPathIds: List<String> = emptyList(),
    val bfsStatusMessage: String? = null,
    // Emergency wipe
    val lastWipeSnapshot: WipeSnapshotResult? = null,
    // AI Voice Assistants & Self-Learning Mode
    val selectedPersona: AssistantPersona = AssistantPersona.KAMRAN,
    val chatMessages: List<ChatMessage> = emptyList(),
    val aiLoading: Boolean = false,
    val aiError: String? = null,
    val isLearningEnabled: Boolean = false,
    val isExtractingMemory: Boolean = false,
    val learningStatusNote: String? = null,
    val stagedMemories: List<StagedMemoryItem> = emptyList(),
    val committedMemories: List<LearnedMemory> = emptyList(),
    val exportedJsonlPreview: String? = null,
    // Team ALPHA & Instructors
    val teamMembers: List<TeamMember> = emptyList(),
    val instructors: List<InstructorProfile> = emptyList()
)

class CompasViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val authEngine = AuthEngine()
    private val dsaEngine = CompasDsaEngine()
    private val storage = CompasStorage(appContext)
    private val aiRepo = CompasAiRepository()
    private var lastExtractionTimestampMs = 0L

    private val _uiState = MutableStateFlow(CompasUiState())
    val uiState: StateFlow<CompasUiState> = _uiState.asStateFlow()

    private val voiceController: VoiceController = VoiceController(
        context = appContext,
        onTtsReady = { available, status ->
            _uiState.update { it.copy(ttsAvailable = available, ttsStatusText = status) }
            if (available && !_uiState.value.briefingSpokenOnce && _uiState.value.voicePlaybackEnabled) {
                triggerOpeningBriefing()
            }
        },
        onSpeakingChanged = { speaking ->
            _uiState.update { it.copy(isSpeaking = speaking) }
        },
        onListeningChanged = { listening ->
            _uiState.update { it.copy(isListening = listening) }
        },
        onSpeechResult = { transcript ->
            sendChatMessage(transcript)
        },
        onSpeechError = { errorMsg ->
            _uiState.update { it.copy(aiError = errorMsg) }
        }
    )

    init {
        initializeWorkspace()
    }

    private fun initializeWorkspace() {
        val briefing = appContext.getString(R.string.opening_briefing_text)

        val savedOperators = storage.loadOperators()
        authEngine.loadOperators(savedOperators)
        if (savedOperators.isEmpty()) {
            // Seed default educational operator account (credentials clearly shown on login card)
            authEngine.register("alpha", "compas123", "Team Alpha Operator", "COMMAND LEAD")
            storage.saveOperators(authEngine.getAllOperators())
        }

        val savedSuspects = storage.loadSuspects()
        if (savedSuspects.isEmpty()) {
            dsaEngine.seedDemoDataset()
            persistAllCoreData()
        } else {
            dsaEngine.loadSuspects(savedSuspects)
            dsaEngine.auditChain.load(storage.loadAudit())
            storage.loadOsint()?.let { (n, e) -> dsaEngine.osintGraph.load(n, e) }
        }

        val savedMemories = storage.loadMemories()
        val photoMap = storage.loadInstructorPhotos()

        val team = listOf(
            TeamMember("Kamran Hussain", "929-2025", "Team Lead · DSA Architecture & Briefing AI", "KH"),
            TeamMember("Usman Rehman", "688-2025", "Security, Hashing & Voice Integration", "UR"),
            TeamMember("Aiman Mushtaq", "735-2025", "FIR Cross-Check, OPI Engine & UX", "AM"),
            TeamMember("Saira Mehar", "930-2025", "OSINT Graph, Forensics & Documentation", "SM")
        )
        val instructors = listOf(
            InstructorProfile(
                id = "theory_ameer",
                name = appContext.getString(R.string.instructor_theory_name),
                role = appContext.getString(R.string.instructor_theory_role),
                quote = appContext.getString(R.string.instructor_theory_quote),
                initials = "AM",
                photoUri = photoMap["theory_ameer"]
            ),
            InstructorProfile(
                id = "lab_bisma",
                name = appContext.getString(R.string.instructor_lab_name),
                role = appContext.getString(R.string.instructor_lab_role),
                quote = appContext.getString(R.string.instructor_lab_quote),
                initials = "BH",
                photoUri = photoMap["lab_bisma"]
            )
        )

        val welcomeMessages = listOf(
            ChatMessage(
                sender = "assistant",
                persona = AssistantPersona.KAMRAN,
                text = "Ladies and gentlemen, Project COMPAS AI Assistant is standing by. Select Kamran for formal command guidance or Osman for Urdu guidance with a Pashto accent cadence. Toggle Self-Learning Mode whenever you wish to stage and commit durable memories."
            )
        )

        _uiState.update {
            it.copy(
                briefingText = briefing,
                committedMemories = savedMemories,
                chatMessages = welcomeMessages,
                teamMembers = team,
                instructors = instructors
            )
        }
        refreshDsaSnapshots()
    }

    private fun persistAllCoreData() {
        storage.saveSuspects(dsaEngine.suspects.values.toList())
        storage.saveAudit(dsaEngine.auditChain.getAll())
        storage.saveOsint(dsaEngine.osintGraph.getNodes(), dsaEngine.osintGraph.getUniqueEdges())
    }

    private fun refreshDsaSnapshots() {
        val living = dsaEngine.getPriorityRankedLiving()
        val all = dsaEngine.getAllSuspectsOrdered()
        val verification = dsaEngine.auditChain.verifyIntegrity()
        _uiState.update {
            it.copy(
                rankedLivingSuspects = living,
                allSuspects = all,
                auditEntries = dsaEngine.auditChain.getAll().reversed(),
                auditVerification = verification,
                osintNodes = dsaEngine.osintGraph.getNodes(),
                osintEdges = dsaEngine.osintGraph.getUniqueEdges()
            )
        }
    }

    fun triggerOpeningBriefing() {
        val state = _uiState.value
        _uiState.update { it.copy(briefingSpokenOnce = true) }
        if (state.voicePlaybackEnabled && state.ttsAvailable) {
            voiceController.speak(state.briefingText, AssistantPersona.KAMRAN)
        }
    }

    fun toggleVoicePlayback() {
        val newEnabled = !_uiState.value.voicePlaybackEnabled
        if (!newEnabled) voiceController.stopSpeaking()
        _uiState.update { it.copy(voicePlaybackEnabled = newEnabled) }
    }

    fun stopAudio() {
        voiceController.stopSpeaking()
        voiceController.stopListening()
    }

    // --- Authentication ---
    fun setAuthMode(isRegister: Boolean) {
        _uiState.update { it.copy(authModeIsRegister = isRegister, authMessage = null, authIsError = false) }
    }

    fun login(username: String, password: String) {
        val res = authEngine.login(username, password)
        res.onSuccess { op ->
            dsaEngine.auditChain.append(op.username, "AUTH_LOGIN", "Operator session started (PBKDF2 verified).")
            storage.saveAudit(dsaEngine.auditChain.getAll())
            _uiState.update {
                it.copy(
                    activeOperator = op,
                    authMessage = null,
                    authIsError = false,
                    failedAttemptCount = 0,
                    lockoutSeconds = 0,
                    currentTab = CompasTab.COMMAND
                )
            }
            refreshDsaSnapshots()
        }.onFailure { err ->
            val fails = authEngine.getRecentFailures(username)
            val lock = authEngine.remainingLockoutSeconds(username)
            _uiState.update {
                it.copy(
                    authMessage = err.message ?: "Authentication failed.",
                    authIsError = true,
                    failedAttemptCount = fails,
                    lockoutSeconds = lock
                )
            }
        }
    }

    fun register(username: String, displayName: String, password: String) {
        val res = authEngine.register(username, password, displayName)
        res.onSuccess { op ->
            storage.saveOperators(authEngine.getAllOperators())
            dsaEngine.auditChain.append(op.username, "AUTH_REGISTER", "Registered new salted PBKDF2 operator hash.")
            storage.saveAudit(dsaEngine.auditChain.getAll())
            _uiState.update {
                it.copy(
                    authModeIsRegister = false,
                    authMessage = "Operator '${op.username}' registered. You may sign in now.",
                    authIsError = false
                )
            }
            refreshDsaSnapshots()
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    authMessage = err.message ?: "Registration failed.",
                    authIsError = true
                )
            }
        }
    }

    fun logout() {
        val actor = _uiState.value.activeOperator?.username ?: "unknown"
        dsaEngine.auditChain.append(actor, "AUTH_LOGOUT", "Operator ended active session. Stored records preserved.")
        storage.saveAudit(dsaEngine.auditChain.getAll())
        voiceController.stopSpeaking()
        voiceController.stopListening()
        _uiState.update {
            it.copy(
                activeOperator = null,
                authMessage = "Session closed safely. Prototype records remain intact.",
                authIsError = false,
                selectedSuspectDetail = null
            )
        }
        refreshDsaSnapshots()
    }

    // --- Navigation ---
    fun navigateTo(tab: CompasTab) {
        _uiState.update { it.copy(currentTab = tab, intakeSavedNotice = null) }
    }

    fun setCardFilter(tier: RiskTier?) {
        _uiState.update { it.copy(selectedCardFilter = tier) }
    }

    fun selectSuspectDetail(suspect: SuspectRecord?) {
        _uiState.update { it.copy(selectedSuspectDetail = suspect) }
    }

    // --- Image Intake, EXIF, GPS, SHA-256 & dHash ---
    fun updateDHashThreshold(value: Int) {
        val clamped = value.coerceIn(0, 32)
        _uiState.update { state ->
            val updatedMatch = state.intakeMatchResult?.let { prev ->
                dsaEngine.checkImageMatches(prev.sha256, prev.dHashValue, prev.dHashHex, clamped)
            }
            state.copy(dHashThreshold = clamped, intakeMatchResult = updatedMatch)
        }
    }

    fun analyzePickedImage(uri: Uri) {
        _uiState.update {
            it.copy(
                intakeAnalyzingImage = true,
                intakeImageUri = uri.toString(),
                intakeError = null,
                intakeSavedNotice = null
            )
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ImageForensics.analyzeUri(appContext, uri)
            }
            result.onSuccess { analyzed ->
                val match = dsaEngine.checkImageMatches(
                    sha256 = analyzed.sha256,
                    dHashValue = analyzed.dHashValue,
                    dHashHex = analyzed.dHashHex,
                    threshold = _uiState.value.dHashThreshold
                )
                _uiState.update {
                    it.copy(
                        intakeAnalyzingImage = false,
                        intakeExif = analyzed.exif,
                        intakeMatchResult = match
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        intakeAnalyzingImage = false,
                        intakeError = "Image analysis failed: ${err.localizedMessage ?: "unknown"}"
                    )
                }
            }
        }
    }

    fun clearIntakePreview() {
        _uiState.update {
            it.copy(
                intakeImageUri = null,
                intakeExif = null,
                intakeMatchResult = null,
                intakeError = null,
                intakeSavedNotice = null
            )
        }
    }

    fun evaluateFirLive(firs: List<FirRecord>, statement: String): FirCheckResult =
        dsaEngine.crossCheckFir(firs, statement)

    fun evaluateOpiPreview(isDeceased: Boolean, firResult: FirCheckResult, opi: OpiAnswers): Pair<Int?, RiskTier> {
        val (score, tier, _) = dsaEngine.evaluateSuspect(isDeceased, firResult, opi)
        return score to tier
    }

    fun saveSuspectRecord(
        suspectId: String,
        fullName: String,
        alias: String,
        age: Int,
        region: String,
        isDeceased: Boolean,
        deceasedNote: String,
        firRecords: List<FirRecord>,
        opi: OpiAnswers
    ) {
        val id = suspectId.trim().uppercase().ifBlank { "CMP-${1000 + dsaEngine.suspects.size + 1}" }
        if (fullName.isBlank()) {
            _uiState.update { it.copy(intakeError = "Please enter the subject's name or prototype label.") }
            return
        }
        val state = _uiState.value
        val firCheck = dsaEngine.crossCheckFir(firRecords, opi.interviewStatement)
        val (score, tier, guidance) = dsaEngine.evaluateSuspect(isDeceased, firCheck, opi)

        val record = SuspectRecord(
            suspectId = id,
            fullName = fullName.trim(),
            alias = alias.trim().ifBlank { "Unassigned" },
            age = age.coerceIn(0, 120),
            region = region.trim().ifBlank { "Unspecified" },
            isDeceased = isDeceased,
            deceasedNote = deceasedNote.trim(),
            imageUri = state.intakeImageUri,
            sha256 = state.intakeMatchResult?.sha256.orEmpty(),
            dHashHex = state.intakeMatchResult?.dHashHex.orEmpty(),
            dHashValue = state.intakeMatchResult?.dHashValue ?: 0L,
            exif = state.intakeExif ?: ExifMetadata(),
            firRecords = firRecords,
            firCheckResult = firCheck,
            opiAnswers = opi,
            riskScore = score,
            riskTier = tier,
            guidance = guidance,
            isDemoRecord = false
        )

        dsaEngine.addOrUpdateSuspect(record)
        // Add subject node to OSINT graph automatically
        val existingCount = dsaEngine.osintGraph.getNodes().size
        val angleX = (0.20f + (existingCount % 4) * 0.20f).coerceIn(0.15f, 0.85f)
        val angleY = (0.25f + (existingCount / 4) * 0.25f).coerceIn(0.18f, 0.82f)
        dsaEngine.osintGraph.addNode(OsintNode(id, fullName.take(12), "SUBJECT", angleX, angleY))

        val actor = state.activeOperator?.username ?: "operator"
        val verdictText = if (isDeceased) "NO_PREDICTION_DECEASED" else "${tier.badgeCode} ($score/100)"
        dsaEngine.auditChain.append(actor, "SUSPECT_SAVED", "$id saved · $verdictText · FIR: ${firCheck.status.label}")
        persistAllCoreData()
        refreshDsaSnapshots()

        _uiState.update {
            it.copy(
                intakeError = null,
                intakeSavedNotice = "Saved $id → $verdictText (${firCheck.status.label})",
                intakeImageUri = null,
                intakeExif = null,
                intakeMatchResult = null
            )
        }
    }

    // --- OSINT Graph & Audit Chain ---
    fun addOsintEdge(fromId: String, toId: String, relation: String, sourceType: String) {
        if (fromId == toId || relation.isBlank()) return
        dsaEngine.osintGraph.addEdge(OsintEdge(fromId, toId, relation.trim(), sourceType.trim().ifBlank { "Public OSINT" }))
        val actor = _uiState.value.activeOperator?.username ?: "operator"
        dsaEngine.auditChain.append(actor, "OSINT_LINK", "$fromId <-> $toId ($relation)")
        persistAllCoreData()
        refreshDsaSnapshots()
    }

    fun runBfsPath(fromId: String, toId: String) {
        val path = dsaEngine.osintGraph.findShortestPath(fromId, toId)
        _uiState.update {
            it.copy(
                bfsPathIds = path,
                bfsStatusMessage = if (path.isEmpty()) "No public indicator path between $fromId and $toId."
                else "BFS Shortest Path (${path.size - 1} hops): ${path.joinToString(" → ")}"
            )
        }
    }

    fun verifyAuditChain() {
        val res = dsaEngine.auditChain.verifyIntegrity()
        _uiState.update { it.copy(auditVerification = res) }
    }

    fun simulateAuditTamper() {
        if (dsaEngine.auditChain.simulateTamperForDemo()) {
            verifyAuditChain()
            _uiState.update { it.copy(auditEntries = dsaEngine.auditChain.getAll().reversed()) }
        }
    }

    // --- Emergency Wipe ---
    fun executeEmergencyWipe(redactSnapshot: Boolean) {
        val actor = _uiState.value.activeOperator?.username ?: "operator"
        val summaries = dsaEngine.suspects.values.map {
            "${it.suspectId} | ${it.fullName} | ${it.riskTier.badgeCode} | Score=${it.riskScore ?: "N/A"}"
        }
        val count = dsaEngine.suspects.size
        val result = storage.writeEmergencySnapshotAndClear(actor, count, summaries, redactSnapshot)
        dsaEngine.clearAllData()
        dsaEngine.auditChain.append(
            actor = "SYSTEM",
            action = "EMERGENCY_WIPE",
            detail = "Cleared $count records. Snapshot SHA256=${result.snapshotSha256.take(12)}..."
        )
        storage.saveAudit(dsaEngine.auditChain.getAll())
        refreshDsaSnapshots()
        _uiState.update {
            it.copy(
                lastWipeSnapshot = result,
                selectedSuspectDetail = null,
                bfsPathIds = emptyList(),
                bfsStatusMessage = null
            )
        }
    }

    fun restoreDemoRecordsAfterWipe() {
        dsaEngine.seedDemoDataset()
        persistAllCoreData()
        refreshDsaSnapshots()
    }

    // --- AI Voice Assistants & Self-Learning Mode ---
    fun selectPersona(persona: AssistantPersona) {
        voiceController.stopSpeaking()
        _uiState.update { state ->
            val intro = when (persona) {
                AssistantPersona.OSMAN ->
                    "Assalam-o-Alaikum janab! Za Osman yum — ستاسو خدمت کې حاضر یم۔ میں اردو میں، پشتو لہجے کی سادگی کے ساتھ آپ کو Project COMPAS کے تمام فیچرز سمجھاؤں گا۔ پوچھیے کیا سیکھنا ہے؟"
                AssistantPersona.KAMRAN ->
                    "Ladies and gentlemen, Officer Kamran reporting for duty. All Project COMPAS modules are briefed and ready. State your operational question."
            }
            val msg = ChatMessage(sender = "assistant", persona = persona, text = intro)
            state.copy(
                selectedPersona = persona,
                chatMessages = state.chatMessages + msg,
                aiError = null
            )
        }
        if (_uiState.value.voicePlaybackEnabled && _uiState.value.ttsAvailable) {
            val latest = _uiState.value.chatMessages.last().text
            voiceController.speak(latest, persona)
        }
    }

    fun startVoiceCapture() {
        voiceController.startListening(_uiState.value.selectedPersona)
    }

    fun speakMessage(text: String, persona: AssistantPersona?) {
        voiceController.speak(text, persona ?: _uiState.value.selectedPersona)
    }

    fun dismissAiError() {
        _uiState.update { it.copy(aiError = null) }
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank()) return

        val persona = _uiState.value.selectedPersona
        val userMsg = ChatMessage(sender = "user", text = text)
        val placeholderId = "stream_${System.currentTimeMillis()}"
        val streamingPlaceholder = ChatMessage(id = placeholderId, sender = "assistant", persona = persona, text = "")

        val contextSummary = "Suspects=${dsaEngine.suspects.size}, " +
            "Living=${_uiState.value.rankedLivingSuspects.size}, " +
            "Red=${dsaEngine.suspects.values.count { it.riskTier == RiskTier.RED }}, " +
            "Blue=${dsaEngine.suspects.values.count { it.riskTier == RiskTier.BLUE }}, " +
            "Yellow=${dsaEngine.suspects.values.count { it.riskTier == RiskTier.YELLOW }}, " +
            "Deceased=${dsaEngine.suspects.values.count { it.isDeceased }}, " +
            "AuditIntact=${_uiState.value.auditVerification.isIntact}"

        val priorHistory = _uiState.value.chatMessages
        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg + streamingPlaceholder,
                aiLoading = true,
                aiError = null
            )
        }

        viewModelScope.launch {
            try {
                val reply = aiRepo.streamAssistantReply(
                    persona = persona,
                    userMessage = text,
                    history = priorHistory,
                    committedMemories = _uiState.value.committedMemories,
                    contextSummary = contextSummary,
                    onChunk = { accumulated ->
                        _uiState.update { state ->
                            state.copy(
                                chatMessages = state.chatMessages.map { m ->
                                    if (m.id == placeholderId) m.copy(text = accumulated) else m
                                }
                            )
                        }
                    }
                )

                if (reply.isBlank()) {
                    _uiState.update { state ->
                        state.copy(
                            aiLoading = false,
                            aiError = "Gemini returned an empty response.",
                            chatMessages = state.chatMessages.filterNot { it.id == placeholderId }
                        )
                    }
                    return@launch
                }

                _uiState.update { it.copy(aiLoading = false) }
                if (_uiState.value.voicePlaybackEnabled && _uiState.value.ttsAvailable) {
                    voiceController.speak(reply, persona)
                }

                // Trigger throttled JSON-mode extraction only when Self-Learning Mode is ON
                if (_uiState.value.isLearningEnabled) {
                    maybeExtractMemories(text, reply, persona)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI reply timed out", e)
                _uiState.update { state ->
                    state.copy(
                        aiLoading = false,
                        aiError = "Assistant response timed out. Check connection and try again.",
                        chatMessages = state.chatMessages.filterNot { it.id == placeholderId }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI reply failed", e)
                _uiState.update { state ->
                    state.copy(
                        aiLoading = false,
                        aiError = e.localizedMessage ?: "Gemini request failed.",
                        chatMessages = state.chatMessages.filterNot { it.id == placeholderId }
                    )
                }
            }
        }
    }

    /**
     * Separate Self-Learning Mode toggle — independent of voice playback.
     * On STOP: flush, deduplicate, and commit staged items to persistent local JSON storage.
     */
    fun toggleSelfLearningMode() {
        val turningOn = !_uiState.value.isLearningEnabled
        if (turningOn) {
            _uiState.update {
                it.copy(
                    isLearningEnabled = true,
                    learningStatusNote = "Self-Learning active: extracting durable facts/rules from conversation turns (6s throttle)."
                )
            }
        } else {
            commitStagedMemoriesAndStop()
        }
    }

    private fun maybeExtractMemories(userTurn: String, assistantTurn: String, persona: AssistantPersona) {
        val now = System.currentTimeMillis()
        if (now - lastExtractionTimestampMs < LEARNING_THROTTLE_MS) {
            _uiState.update {
                it.copy(learningStatusNote = "Extraction throttled to avoid 429 rate limits. Will run on next turn.")
            }
            return
        }
        lastExtractionTimestampMs = now
        _uiState.update { it.copy(isExtractingMemory = true, learningStatusNote = "Extracting durable memories (JSON mode)...") }

        viewModelScope.launch {
            try {
                val extracted = aiRepo.extractMemories(userTurn, assistantTurn, persona)
                if (extracted.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isExtractingMemory = false,
                            learningStatusNote = "No new durable facts/rules detected in the last turn."
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            isExtractingMemory = false,
                            stagedMemories = state.stagedMemories + extracted,
                            learningStatusNote = "Staged ${extracted.size} new item(s). Edit or delete before tapping Stop Learning."
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(
                        isExtractingMemory = false,
                        learningStatusNote = "Memory extraction timed out (assistant reply unaffected)."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Self-learning extraction failed", e)
                val msg = e.localizedMessage.orEmpty()
                val friendly = if ("429" in msg || "quota" in msg.lowercase()) {
                    "Rate limit (429) hit during extraction. Slow down and retry."
                } else {
                    "Extraction error: ${msg.ifBlank { "check network/App Check" }}"
                }
                _uiState.update { it.copy(isExtractingMemory = false, learningStatusNote = friendly) }
            }
        }
    }

    fun editStagedMemory(id: String, newContent: String, newCategory: String) {
        val clean = newContent.trim()
        if (clean.isBlank()) return
        _uiState.update { state ->
            state.copy(
                stagedMemories = state.stagedMemories.map { item ->
                    if (item.id == id) item.copy(content = clean, category = newCategory) else item
                }
            )
        }
    }

    fun deleteStagedMemory(id: String) {
        _uiState.update { state ->
            state.copy(stagedMemories = state.stagedMemories.filterNot { it.id == id })
        }
    }

    fun deleteCommittedMemory(id: String) {
        val updated = _uiState.value.committedMemories.filterNot { it.id == id }
        storage.saveMemories(updated)
        _uiState.update { it.copy(committedMemories = updated) }
    }

    private fun commitStagedMemoriesAndStop() {
        val staged = _uiState.value.stagedMemories
        val existing = _uiState.value.committedMemories
        val existingKeys = existing.map { normalizeKey(it.content) }.toMutableSet()

        val newlyCommitted = mutableListOf<LearnedMemory>()
        var dedupSkipped = 0
        for (item in staged) {
            val key = normalizeKey(item.content)
            if (existingKeys.add(key)) {
                newlyCommitted.add(
                    LearnedMemory(
                        id = item.id,
                        category = item.category,
                        content = item.content.trim(),
                        confidence = item.confidence
                    )
                )
            } else {
                dedupSkipped++
            }
        }

        val merged = existing + newlyCommitted
        storage.saveMemories(merged)
        val actor = _uiState.value.activeOperator?.username ?: "operator"
        if (newlyCommitted.isNotEmpty()) {
            dsaEngine.auditChain.append(
                actor,
                "MEMORY_COMMIT",
                "Committed ${newlyCommitted.size} learned memory item(s) ($dedupSkipped duplicates removed)."
            )
            storage.saveAudit(dsaEngine.auditChain.getAll())
        }

        _uiState.update {
            it.copy(
                isLearningEnabled = false,
                isExtractingMemory = false,
                stagedMemories = emptyList(),
                committedMemories = merged,
                learningStatusNote = "Committed ${newlyCommitted.size} memory item(s) (${dedupSkipped} duplicate skipped). Active in system prompt now.",
                auditEntries = dsaEngine.auditChain.getAll().reversed()
            )
        }
    }

    fun buildJsonlExport(): String {
        val jsonl = storage.buildMemoriesJsonl(_uiState.value.committedMemories)
        _uiState.update { it.copy(exportedJsonlPreview = jsonl) }
        return jsonl
    }

    fun clearJsonlPreview() {
        _uiState.update { it.copy(exportedJsonlPreview = null) }
    }

    private fun normalizeKey(text: String): String =
        text.lowercase().replace(Regex("[^a-z0-9 ]"), "").replace(Regex("\\s+"), " ").trim()

    // --- Instructor photo attachment ---
    fun setInstructorPhoto(instructorId: String, uri: Uri) {
        val updated = _uiState.value.instructors.map { inst ->
            if (inst.id == instructorId) inst.copy(photoUri = uri.toString()) else inst
        }
        val map = updated.mapNotNull { i -> i.photoUri?.let { i.id to it } }.toMap()
        storage.saveInstructorPhotos(map)
        _uiState.update { it.copy(instructors = updated) }
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
