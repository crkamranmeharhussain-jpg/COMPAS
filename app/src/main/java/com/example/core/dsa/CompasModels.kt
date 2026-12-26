package com.example.core.dsa

import java.util.UUID

enum class RiskTier(val label: String, val badgeCode: String, val summary: String) {
    RED("High Risk", "RED", "Immediate human-led review & verified escalation"),
    BLUE("Medium Risk", "BLUE", "Structured monitoring & scheduled reassessment"),
    YELLOW("Low Risk", "YELLOW", "Baseline tracking & routine documentation"),
    DECEASED("No Prediction", "DECEASED", "NO_PREDICTION_DECEASED — Risk scoring skipped")
}

enum class FirStatus(val label: String, val severityScore: Int) {
    CONSISTENT("CONSISTENT", 0),
    PARTIAL_MISMATCH("PARTIAL MISMATCH", 12),
    CONTRADICTION_DETECTED("CONTRADICTION DETECTED", 26)
}

enum class AssistantPersona(
    val displayName: String,
    val title: String,
    val languageHint: String,
    val speechRate: Float,
    val pitch: Float
) {
    OSMAN(
        displayName = "Osman",
        title = "Urdu Guide · Pashto Accent Cadence",
        languageHint = "Urdu (Pashto-inflected phrasing)",
        speechRate = 0.90f,
        pitch = 0.88f
    ),
    KAMRAN(
        displayName = "Kamran",
        title = "Military Briefing Officer",
        languageHint = "Formal Command English",
        speechRate = 1.03f,
        pitch = 0.80f
    )
}

data class ExifMetadata(
    val make: String = "N/A",
    val model: String = "N/A",
    val dateTime: String = "N/A",
    val exposureTime: String = "N/A",
    val fNumber: String = "N/A",
    val iso: String = "N/A",
    val focalLength: String = "N/A",
    val orientation: String = "N/A",
    val flash: String = "N/A",
    val gpsLatDms: String? = null,
    val gpsLonDms: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val hasExifData: Boolean = false
)

data class ImageMatchResult(
    val sha256: String,
    val dHashHex: String,
    val dHashValue: Long,
    val exactMatchSuspectId: String? = null,
    val similarMatches: List<SimilarMatch> = emptyList(),
    val thresholdUsed: Int = 10
)

data class SimilarMatch(
    val suspectId: String,
    val suspectName: String,
    val hammingDistance: Int,
    val similarityPercent: Int
)

data class FirRecord(
    val firNumber: String,
    val year: Int,
    val location: String,
    val offenseCategory: String,
    val roleClaimed: String,
    val summary: String
)

data class FirCheckResult(
    val status: FirStatus,
    val findings: List<String>,
    val matchedFirCount: Int
)

data class OpiAnswers(
    val priorViolentHistory: Int = 0,     // 0..3
    val complianceRisk: Int = 0,          // 0..3
    val instabilityFactors: Int = 0,      // 0..3
    val associateRiskSignals: Int = 0,    // 0..3
    val verificationCooperation: Int = 1, // 0=low risk, 3=high risk
    val interviewStatement: String = ""
)

data class GuidancePlan(
    val recommendedActions: List<String>,
    val precautions: List<String>
)

data class SuspectRecord(
    val suspectId: String,
    val fullName: String,
    val alias: String,
    val age: Int,
    val region: String,
    val isDeceased: Boolean,
    val deceasedNote: String = "",
    val imageUri: String? = null,
    val sha256: String = "",
    val dHashHex: String = "",
    val dHashValue: Long = 0L,
    val exif: ExifMetadata = ExifMetadata(),
    val firRecords: List<FirRecord> = emptyList(),
    val firCheckResult: FirCheckResult = FirCheckResult(FirStatus.CONSISTENT, emptyList(), 0),
    val opiAnswers: OpiAnswers = OpiAnswers(),
    val riskScore: Int? = null,
    val riskTier: RiskTier = RiskTier.YELLOW,
    val guidance: GuidancePlan = GuidancePlan(emptyList(), emptyList()),
    val createdAtMs: Long = System.currentTimeMillis(),
    val isDemoRecord: Boolean = false
)

data class AuditEntry(
    val index: Int,
    val timestampMs: Long,
    val actor: String,
    val action: String,
    val detail: String,
    val prevHash: String,
    val entryHash: String
)

data class AuditVerificationResult(
    val isIntact: Boolean,
    val checkedEntries: Int,
    val brokenAtIndex: Int? = null,
    val message: String
)

data class OsintNode(
    val id: String,
    val label: String,
    val nodeType: String, // SUBJECT, LOCATION, INDICATOR, REPORT
    val xNorm: Float,     // 0.1f..0.9f
    val yNorm: Float      // 0.1f..0.9f
)

data class OsintEdge(
    val fromId: String,
    val toId: String,
    val relation: String,
    val sourceType: String = "Public OSINT"
)

data class OperatorRecord(
    val username: String,
    val displayName: String,
    val roleBadge: String,
    val saltHex: String,
    val passwordDigestHex: String,
    val iterations: Int = 120_000,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: String, // "user" | "assistant" | "system"
    val persona: AssistantPersona? = null,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class StagedMemoryItem(
    val id: String = UUID.randomUUID().toString(),
    val category: String, // fact | preference | correction | rule
    val content: String,
    val confidence: Double = 0.85,
    val sourcePersona: String = "Global",
    val capturedAtMs: Long = System.currentTimeMillis()
)

data class LearnedMemory(
    val id: String = UUID.randomUUID().toString(),
    val category: String,
    val content: String,
    val confidence: Double = 0.85,
    val committedAtMs: Long = System.currentTimeMillis()
)

data class TeamMember(
    val name: String,
    val rollNumber: String,
    val role: String,
    val initials: String
)

data class InstructorProfile(
    val id: String,
    val name: String,
    val role: String,
    val quote: String,
    val initials: String,
    val photoUri: String? = null
)

data class WipeSnapshotResult(
    val success: Boolean,
    val requestedWindowsPath: String,
    val actualSavedPath: String,
    val usedFallback: Boolean,
    val redacted: Boolean,
    val recordsCleared: Int,
    val snapshotSha256: String,
    val timestampMs: Long
)
