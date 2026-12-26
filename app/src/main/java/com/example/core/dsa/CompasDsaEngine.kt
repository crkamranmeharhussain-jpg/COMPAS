package com.example.core.dsa

import java.util.PriorityQueue
import kotlin.math.roundToInt

/**
 * Core Project COMPAS Data Structures & Algorithms Engine:
 * - HashMap<String, SuspectRecord> : O(1) average record lookup by suspect_id
 * - HashMap<String, String>        : O(1) SHA-256 exact image duplicate index
 * - HashMap<String, Long>          : O(N) 64-bit dHash Hamming similarity scan
 * - PriorityQueue (Max-Heap)       : O(log N) push / O(N log N) ranked view of living threats
 * - AuditChain (Hash Chain)        : O(1) append, O(N) tamper verification
 * - OsintGraph (Adjacency List)    : O(V + E) BFS public-indicator traversal
 */
class CompasDsaEngine {
    val suspects: HashMap<String, SuspectRecord> = HashMap()
    val sha256Index: HashMap<String, String> = HashMap()
    val dHashIndex: HashMap<String, Long> = HashMap()
    val auditChain = AuditChain()
    val osintGraph = OsintGraph()

    fun loadSuspects(records: List<SuspectRecord>) {
        suspects.clear()
        sha256Index.clear()
        dHashIndex.clear()
        records.forEach { addOrUpdateSuspect(it) }
    }

    fun addOrUpdateSuspect(record: SuspectRecord) {
        suspects[record.suspectId] = record
        if (record.sha256.isNotBlank()) {
            sha256Index[record.sha256] = record.suspectId
        }
        if (record.dHashHex.isNotBlank()) {
            dHashIndex[record.suspectId] = record.dHashValue
        }
    }

    /**
     * Exact O(1) SHA-256 lookup + O(N) perceptual dHash Hamming distance scan.
     */
    fun checkImageMatches(
        sha256: String,
        dHashValue: Long,
        dHashHex: String,
        threshold: Int = 10
    ): ImageMatchResult {
        val exactId = sha256Index[sha256]
        val similar = mutableListOf<SimilarMatch>()
        for ((id, storedHash) in dHashIndex) {
            if (id == exactId) continue
            val dist = ImageForensics.hammingDistance(dHashValue, storedHash)
            if (dist <= threshold) {
                val suspect = suspects[id] ?: continue
                similar.add(
                    SimilarMatch(
                        suspectId = id,
                        suspectName = suspect.fullName,
                        hammingDistance = dist,
                        similarityPercent = ImageForensics.similarityPercent(dist)
                    )
                )
            }
        }
        similar.sortBy { it.hammingDistance }
        return ImageMatchResult(
            sha256 = sha256,
            dHashHex = dHashHex,
            dHashValue = dHashValue,
            exactMatchSuspectId = exactId,
            similarMatches = similar,
            thresholdUsed = threshold
        )
    }

    /**
     * Returns living suspects ranked in descending risk score using a Max-Heap (PriorityQueue).
     * Deceased records are intentionally excluded from threat ranking.
     */
    fun getPriorityRankedLiving(): List<SuspectRecord> {
        val maxHeap = PriorityQueue<SuspectRecord> { a, b ->
            val cmp = (b.riskScore ?: -1).compareTo(a.riskScore ?: -1)
            if (cmp != 0) cmp else a.suspectId.compareTo(b.suspectId)
        }
        for (record in suspects.values) {
            if (!record.isDeceased && record.riskTier != RiskTier.DECEASED) {
                maxHeap.offer(record)
            }
        }
        val ranked = mutableListOf<SuspectRecord>()
        while (maxHeap.isNotEmpty()) {
            ranked.add(maxHeap.poll()!!)
        }
        return ranked
    }

    fun getAllSuspectsOrdered(): List<SuspectRecord> {
        val living = getPriorityRankedLiving()
        val deceased = suspects.values
            .filter { it.isDeceased || it.riskTier == RiskTier.DECEASED }
            .sortedBy { it.suspectId }
        return living + deceased
    }

    /**
     * FIR / Statement Lie-Detector Cross-Check (Rule-based NLP consistency engine).
     * Flags denial of existing FIRs, location conflicts, year conflicts, and role mismatches.
     */
    fun crossCheckFir(firRecords: List<FirRecord>, interviewStatement: String): FirCheckResult {
        val statement = interviewStatement.trim().lowercase()
        if (firRecords.isEmpty()) {
            return FirCheckResult(
                status = FirStatus.CONSISTENT,
                findings = listOf("No prior FIR entries on file to conflict with current statement."),
                matchedFirCount = 0
            )
        }
        if (statement.isBlank()) {
            return FirCheckResult(
                status = FirStatus.PARTIAL_MISMATCH,
                findings = listOf("Interview statement empty — ${firRecords.size} prior FIR(s) require manual verbal verification."),
                matchedFirCount = 0
            )
        }

        val findings = mutableListOf<String>()
        var contradictionScore = 0
        var matched = 0

        val denialPhrases = listOf(
            "no fir", "never arrested", "clean record", "no prior", "no case",
            "never involved", "nothing on record", "deny any", "no police"
        )
        val claimsClean = denialPhrases.any { statement.contains(it) }
        if (claimsClean) {
            contradictionScore += 3
            findings.add("Statement denies prior records while ${firRecords.size} FIR(s) exist on file.")
        }

        for (fir in firRecords) {
            val loc = fir.location.trim().lowercase()
            val locMentioned = loc.isNotBlank() && statement.contains(loc)
            val yearMentioned = statement.contains(fir.year.toString())
            val firDeniedLocation = loc.isNotBlank() &&
                (statement.contains("never been to $loc") || statement.contains("never visited $loc") ||
                    statement.contains("not in $loc"))
            if (firDeniedLocation) {
                contradictionScore += 3
                findings.add("FIR ${fir.firNumber} places subject at '${fir.location}' (${fir.year}), contradicting denial.")
            } else if (locMentioned && yearMentioned) {
                matched++
            } else if (!claimsClean && !locMentioned && !yearMentioned) {
                contradictionScore += 1
                findings.add("FIR ${fir.firNumber} (${fir.location}, ${fir.year}) was omitted from interview summary.")
            }

            if (fir.roleClaimed.isNotBlank() &&
                statement.contains("only a witness") &&
                fir.roleClaimed.lowercase().contains("suspect")
            ) {
                contradictionScore += 2
                findings.add("Role mismatch on ${fir.firNumber}: claimed 'witness' vs FIR role '${fir.roleClaimed}'.")
            }
        }

        val status = when {
            contradictionScore >= 3 -> FirStatus.CONTRADICTION_DETECTED
            contradictionScore >= 1 -> FirStatus.PARTIAL_MISMATCH
            else -> FirStatus.CONSISTENT
        }
        if (findings.isEmpty()) {
            findings.add("Statement aligns consistently with ${firRecords.size} archived FIR record(s).")
        }
        return FirCheckResult(status = status, findings = findings, matchedFirCount = matched)
    }

    /**
     * Deceased Check Guard + OPI Risk Scoring -> 3-Color COMPAS Card Tier.
     * If isDeceased == true, risk prediction is strictly skipped (NO_PREDICTION_DECEASED).
     */
    fun evaluateSuspect(
        isDeceased: Boolean,
        firCheckResult: FirCheckResult,
        opi: OpiAnswers
    ): Triple<Int?, RiskTier, GuidancePlan> {
        if (isDeceased) {
            return Triple(
                null,
                RiskTier.DECEASED,
                buildGuidance(RiskTier.DECEASED, firCheckResult.status)
            )
        }

        val rawOpi = (opi.priorViolentHistory * 2.2) +
            (opi.complianceRisk * 2.0) +
            (opi.instabilityFactors * 1.8) +
            (opi.associateRiskSignals * 1.6) +
            (opi.verificationCooperation * 1.4)
        // Max rawOpi = 3 * 9.0 = 27.0 -> scaled to 74 max + up to 26 from FIR contradiction = 100
        val scaledOpi = (rawOpi / 27.0) * 74.0
        val total = (scaledOpi + firCheckResult.status.severityScore).roundToInt().coerceIn(0, 100)

        val tier = when {
            total >= 70 -> RiskTier.RED
            total >= 40 -> RiskTier.BLUE
            else -> RiskTier.YELLOW
        }
        return Triple(total, tier, buildGuidance(tier, firCheckResult.status))
    }

    fun buildGuidance(tier: RiskTier, firStatus: FirStatus): GuidancePlan {
        val actions = mutableListOf<String>()
        when (tier) {
            RiskTier.RED -> {
                actions += "Escalate immediately for senior human-analyst case review."
                actions += "Cross-verify all biometric/EXIF artifacts and independent witness records."
                actions += "Apply strict chain-of-custody logging for every status modification."
            }
            RiskTier.BLUE -> {
                actions += "Schedule periodic reassessment and verify pending interview statements."
                actions += "Corroborate linked OSINT indicators strictly from public, lawful sources."
                actions += "Maintain documented supervisor sign-off before changing tier classification."
            }
            RiskTier.YELLOW -> {
                actions += "Maintain baseline administrative record and archive supporting evidence hashes."
                actions += "Re-run verification only if new lawful reports or image matches emerge."
            }
            RiskTier.DECEASED -> {
                actions += "NO_PREDICTION_DECEASED: Archive dossier under historical records only."
                actions += "Do not include subject in active threat priority heaps or risk scoring."
            }
        }
        when (firStatus) {
            FirStatus.CONTRADICTION_DETECTED ->
                actions += "Flag FIR contradiction for secondary human-led interview and document audit."
            FirStatus.PARTIAL_MISMATCH ->
                actions += "Clarify omitted FIR date/location details in next verified record update."
            FirStatus.CONSISTENT -> Unit
        }

        val precautions = listOf(
            "Human-in-the-loop required: automated scores are decision-support demos, never verdicts.",
            "Guard against automation bias and historical reporting skew in FIR data.",
            "Verify perceptual hash (dHash) hits visually — low Hamming distance is similarity, not proof.",
            "Protect privacy & PII: restrict access, minimize retention, and honor lawful oversight."
        )
        return GuidancePlan(recommendedActions = actions, precautions = precautions)
    }

    fun clearAllData() {
        suspects.clear()
        sha256Index.clear()
        dHashIndex.clear()
        auditChain.clear()
        osintGraph.clear()
    }

    fun seedDemoDataset() {
        if (suspects.isNotEmpty()) return

        val s1Fir = listOf(
            FirRecord("FIR-2023-418", 2023, "Karachi", "Cyber Fraud", "Primary Suspect", "Demo: Unverified relay device inquiry."),
            FirRecord("FIR-2024-102", 2024, "Hyderabad", "Logistics Diversion", "Suspect", "Demo: Cross-district shipment discrepancy.")
        )
        val s1Opi = OpiAnswers(3, 3, 2, 2, 2, "I have no prior FIRs and never been to Karachi.")
        val s1Check = crossCheckFir(s1Fir, s1Opi.interviewStatement)
        val (s1Score, s1Tier, s1Guide) = evaluateSuspect(false, s1Check, s1Opi)
        addOrUpdateSuspect(
            SuspectRecord(
                suspectId = "CMP-1001",
                fullName = "Subject Alpha-01 (Demo)",
                alias = "Signal Relay",
                age = 34,
                region = "Sindh Sector",
                isDeceased = false,
                sha256 = ImageForensics.sha256Hex("demo-alpha-01"),
                dHashValue = 0x5A3C96E12D4B8F01L,
                dHashHex = "5a3c96e12d4b8f01",
                exif = ExifMetadata(
                    make = "DemoCam",
                    model = "X-Prototype 50",
                    dateTime = "2026:02:14 09:42:11",
                    exposureTime = "1/125s",
                    fNumber = "f/2.0",
                    iso = "400",
                    focalLength = "26mm",
                    orientation = "Normal (0°)",
                    flash = "Off",
                    gpsLatDms = "24/1,51/1,39/1 N",
                    gpsLonDms = "67/1,0/1,34/1 E",
                    latitude = 24.8608,
                    longitude = 67.0094,
                    altitudeMeters = 12.0,
                    hasExifData = true
                ),
                firRecords = s1Fir,
                firCheckResult = s1Check,
                opiAnswers = s1Opi,
                riskScore = s1Score,
                riskTier = s1Tier,
                guidance = s1Guide,
                isDemoRecord = true
            )
        )

        val s2Fir = listOf(
            FirRecord("FIR-2024-219", 2024, "Rawalpindi", "Trespass", "Subject", "Demo: Boundary checkpoint variance.")
        )
        val s2Opi = OpiAnswers(2, 1, 2, 1, 1, "I visited Rawalpindi briefly in 2025 for family business.")
        val s2Check = crossCheckFir(s2Fir, s2Opi.interviewStatement)
        val (s2Score, s2Tier, s2Guide) = evaluateSuspect(false, s2Check, s2Opi)
        addOrUpdateSuspect(
            SuspectRecord(
                suspectId = "CMP-1002",
                fullName = "Subject Bravo-02 (Demo)",
                alias = "Northridge",
                age = 29,
                region = "Punjab Sector",
                isDeceased = false,
                sha256 = ImageForensics.sha256Hex("demo-bravo-02"),
                dHashValue = 0x5A3C96E12D4B8F0FL, // 3 bits from Alpha-01 for demo similarity
                dHashHex = "5a3c96e12d4b8f0f",
                exif = ExifMetadata(hasExifData = false),
                firRecords = s2Fir,
                firCheckResult = s2Check,
                opiAnswers = s2Opi,
                riskScore = s2Score,
                riskTier = s2Tier,
                guidance = s2Guide,
                isDemoRecord = true
            )
        )

        val s3Fir = listOf(
            FirRecord("FIR-2022-077", 2022, "Islamabad", "Minor Citation", "Resolved", "Demo: Routine administrative verification closed.")
        )
        val s3Opi = OpiAnswers(0, 1, 0, 0, 0, "Routine administrative check in Islamabad 2022 was resolved.")
        val s3Check = crossCheckFir(s3Fir, s3Opi.interviewStatement)
        val (s3Score, s3Tier, s3Guide) = evaluateSuspect(false, s3Check, s3Opi)
        addOrUpdateSuspect(
            SuspectRecord(
                suspectId = "CMP-1003",
                fullName = "Subject Charlie-03 (Demo)",
                alias = "Clearwater",
                age = 41,
                region = "ICT Sector",
                isDeceased = false,
                sha256 = ImageForensics.sha256Hex("demo-charlie-03"),
                dHashValue = 0x1122334455667788L,
                dHashHex = "1122334455667788",
                exif = ExifMetadata(hasExifData = false),
                firRecords = s3Fir,
                firCheckResult = s3Check,
                opiAnswers = s3Opi,
                riskScore = s3Score,
                riskTier = s3Tier,
                guidance = s3Guide,
                isDemoRecord = true
            )
        )

        val (s4Score, s4Tier, s4Guide) = evaluateSuspect(
            isDeceased = true,
            firCheckResult = FirCheckResult(FirStatus.CONSISTENT, listOf("Historical record closed — subject deceased."), 0),
            opi = OpiAnswers()
        )
        addOrUpdateSuspect(
            SuspectRecord(
                suspectId = "CMP-1004",
                fullName = "Subject Delta-04 (Demo)",
                alias = "Archive Case",
                age = 58,
                region = "KPK Sector",
                isDeceased = true,
                deceasedNote = "Verified civil archive entry (2024). Risk prediction strictly bypassed.",
                sha256 = ImageForensics.sha256Hex("demo-delta-04"),
                dHashValue = 0x0F0F0F0F12345678L,
                dHashHex = "0f0f0f0f12345678",
                riskScore = s4Score,
                riskTier = s4Tier,
                guidance = s4Guide,
                isDemoRecord = true
            )
        )

        // Seed OSINT adjacency-list graph (non-sensitive public indicators)
        osintGraph.load(
            nodeList = listOf(
                OsintNode("CMP-1001", "Alpha-01", "SUBJECT", 0.22f, 0.28f),
                OsintNode("CMP-1002", "Bravo-02", "SUBJECT", 0.76f, 0.26f),
                OsintNode("CMP-1003", "Charlie-03", "SUBJECT", 0.24f, 0.78f),
                OsintNode("LOC-KHI", "Karachi Port", "LOCATION", 0.50f, 0.18f),
                OsintNode("IND-ASN", "Public ASN-64512", "INDICATOR", 0.50f, 0.52f),
                OsintNode("DOC-NEWS", "Press Report #12", "REPORT", 0.78f, 0.72f)
            ),
            edgeList = listOf(
                OsintEdge("CMP-1001", "LOC-KHI", "Public mention", "Open News"),
                OsintEdge("CMP-1001", "IND-ASN", "Co-listed domain", "WHOIS Archive"),
                OsintEdge("CMP-1002", "IND-ASN", "Shared hosting block", "Public BGP"),
                OsintEdge("CMP-1002", "DOC-NEWS", "Cited entity", "Gazette"),
                OsintEdge("CMP-1003", "IND-ASN", "Academic ref", "Open Portal"),
                OsintEdge("LOC-KHI", "CMP-1002", "Transit hub", "Logistics Feed")
            )
        )

        // Seed Genesis Audit Chain
        if (auditChain.getAll().isEmpty()) {
            auditChain.append("SYSTEM", "GENESIS_INIT", "Project COMPAS prototype initialized with 4 fictional demo records.")
            auditChain.append("DSA_ENGINE", "HEAP_SYNC", "Max-heap ranked 3 living subjects; 1 deceased excluded (NO_PREDICTION_DECEASED).")
            auditChain.append("OSINT_GRAPH", "GRAPH_LOAD", "Loaded 6 public-source nodes and 6 undirected adjacency edges.")
        }
    }
}
