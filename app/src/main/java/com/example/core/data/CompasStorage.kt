package com.example.core.data

import android.content.Context
import com.example.core.dsa.AuditEntry
import com.example.core.dsa.ExifMetadata
import com.example.core.dsa.FirCheckResult
import com.example.core.dsa.FirRecord
import com.example.core.dsa.FirStatus
import com.example.core.dsa.GuidancePlan
import com.example.core.dsa.ImageForensics
import com.example.core.dsa.LearnedMemory
import com.example.core.dsa.OpiAnswers
import com.example.core.dsa.OperatorRecord
import com.example.core.dsa.OsintEdge
import com.example.core.dsa.OsintNode
import com.example.core.dsa.RiskTier
import com.example.core.dsa.SuspectRecord
import com.example.core.dsa.WipeSnapshotResult
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local durable JSON persistence layer inside app-private filesDir.
 * Keeps prototype records, PBKDF2 operator hashes, audit logs, OSINT links,
 * instructor photo URIs, and committed Self-Learning memories on-device,
 * supporting atomic Emergency Wipe and JSONL export for fine-tuning.
 */
class CompasStorage(private val context: Context) {

    private val baseDir: File by lazy {
        File(context.filesDir, "compas_state").apply { mkdirs() }
    }

    private fun file(name: String): File = File(baseDir, name)

    fun saveOperators(list: List<OperatorRecord>) {
        val arr = JSONArray()
        list.forEach { op ->
            arr.put(JSONObject().apply {
                put("username", op.username)
                put("displayName", op.displayName)
                put("roleBadge", op.roleBadge)
                put("saltHex", op.saltHex)
                put("passwordDigestHex", op.passwordDigestHex)
                put("iterations", op.iterations)
                put("createdAtMs", op.createdAtMs)
            })
        }
        file("operators.json").writeText(arr.toString())
    }

    fun loadOperators(): List<OperatorRecord> = runCatching {
        val f = file("operators.json")
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            OperatorRecord(
                username = o.getString("username"),
                displayName = o.optString("displayName", o.getString("username")),
                roleBadge = o.optString("roleBadge", "ALPHA OPERATOR"),
                saltHex = o.getString("saltHex"),
                passwordDigestHex = o.getString("passwordDigestHex"),
                iterations = o.optInt("iterations", 120_000),
                createdAtMs = o.optLong("createdAtMs", 0L)
            )
        }
    }.getOrDefault(emptyList())

    fun saveSuspects(list: List<SuspectRecord>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("suspectId", s.suspectId)
                put("fullName", s.fullName)
                put("alias", s.alias)
                put("age", s.age)
                put("region", s.region)
                put("isDeceased", s.isDeceased)
                put("deceasedNote", s.deceasedNote)
                put("imageUri", s.imageUri ?: JSONObject.NULL)
                put("sha256", s.sha256)
                put("dHashHex", s.dHashHex)
                put("dHashValue", s.dHashValue)
                put("riskScore", s.riskScore ?: JSONObject.NULL)
                put("riskTier", s.riskTier.name)
                put("createdAtMs", s.createdAtMs)
                put("isDemoRecord", s.isDemoRecord)
                put("exif", JSONObject().apply {
                    put("make", s.exif.make)
                    put("model", s.exif.model)
                    put("dateTime", s.exif.dateTime)
                    put("exposureTime", s.exif.exposureTime)
                    put("fNumber", s.exif.fNumber)
                    put("iso", s.exif.iso)
                    put("focalLength", s.exif.focalLength)
                    put("orientation", s.exif.orientation)
                    put("flash", s.exif.flash)
                    put("gpsLatDms", s.exif.gpsLatDms ?: JSONObject.NULL)
                    put("gpsLonDms", s.exif.gpsLonDms ?: JSONObject.NULL)
                    put("latitude", s.exif.latitude ?: JSONObject.NULL)
                    put("longitude", s.exif.longitude ?: JSONObject.NULL)
                    put("altitudeMeters", s.exif.altitudeMeters ?: JSONObject.NULL)
                    put("hasExifData", s.exif.hasExifData)
                })
                put("firs", JSONArray().apply {
                    s.firRecords.forEach { fir ->
                        put(JSONObject().apply {
                            put("firNumber", fir.firNumber)
                            put("year", fir.year)
                            put("location", fir.location)
                            put("offenseCategory", fir.offenseCategory)
                            put("roleClaimed", fir.roleClaimed)
                            put("summary", fir.summary)
                        })
                    }
                })
                put("firCheck", JSONObject().apply {
                    put("status", s.firCheckResult.status.name)
                    put("matchedFirCount", s.firCheckResult.matchedFirCount)
                    put("findings", JSONArray(s.firCheckResult.findings))
                })
                put("opi", JSONObject().apply {
                    put("priorViolentHistory", s.opiAnswers.priorViolentHistory)
                    put("complianceRisk", s.opiAnswers.complianceRisk)
                    put("instabilityFactors", s.opiAnswers.instabilityFactors)
                    put("associateRiskSignals", s.opiAnswers.associateRiskSignals)
                    put("verificationCooperation", s.opiAnswers.verificationCooperation)
                    put("interviewStatement", s.opiAnswers.interviewStatement)
                })
                put("guidance", JSONObject().apply {
                    put("actions", JSONArray(s.guidance.recommendedActions))
                    put("precautions", JSONArray(s.guidance.precautions))
                })
            })
        }
        file("suspects.json").writeText(arr.toString())
    }

    fun loadSuspects(): List<SuspectRecord> = runCatching {
        val f = file("suspects.json")
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val ex = o.optJSONObject("exif")
            val exif = if (ex != null) ExifMetadata(
                make = ex.optString("make", "N/A"),
                model = ex.optString("model", "N/A"),
                dateTime = ex.optString("dateTime", "N/A"),
                exposureTime = ex.optString("exposureTime", "N/A"),
                fNumber = ex.optString("fNumber", "N/A"),
                iso = ex.optString("iso", "N/A"),
                focalLength = ex.optString("focalLength", "N/A"),
                orientation = ex.optString("orientation", "N/A"),
                flash = ex.optString("flash", "N/A"),
                gpsLatDms = ex.optString("gpsLatDms").takeIf { !ex.isNull("gpsLatDms") && it.isNotBlank() },
                gpsLonDms = ex.optString("gpsLonDms").takeIf { !ex.isNull("gpsLonDms") && it.isNotBlank() },
                latitude = if (ex.isNull("latitude")) null else ex.optDouble("latitude"),
                longitude = if (ex.isNull("longitude")) null else ex.optDouble("longitude"),
                altitudeMeters = if (ex.isNull("altitudeMeters")) null else ex.optDouble("altitudeMeters"),
                hasExifData = ex.optBoolean("hasExifData", false)
            ) else ExifMetadata()

            val firArr = o.optJSONArray("firs") ?: JSONArray()
            val firs = (0 until firArr.length()).map { idx ->
                val fo = firArr.getJSONObject(idx)
                FirRecord(
                    firNumber = fo.optString("firNumber"),
                    year = fo.optInt("year", 2024),
                    location = fo.optString("location"),
                    offenseCategory = fo.optString("offenseCategory"),
                    roleClaimed = fo.optString("roleClaimed"),
                    summary = fo.optString("summary")
                )
            }

            val fcObj = o.optJSONObject("firCheck")
            val fcStatus = fcObj?.optString("status")?.let {
                runCatching { FirStatus.valueOf(it) }.getOrDefault(FirStatus.CONSISTENT)
            } ?: FirStatus.CONSISTENT
            val fcFindings = fcObj?.optJSONArray("findings")?.let { a ->
                (0 until a.length()).map { a.getString(it) }
            }.orEmpty()
            val opiObj = o.optJSONObject("opi")
            val opi = if (opiObj != null) OpiAnswers(
                priorViolentHistory = opiObj.optInt("priorViolentHistory", 0),
                complianceRisk = opiObj.optInt("complianceRisk", 0),
                instabilityFactors = opiObj.optInt("instabilityFactors", 0),
                associateRiskSignals = opiObj.optInt("associateRiskSignals", 0),
                verificationCooperation = opiObj.optInt("verificationCooperation", 0),
                interviewStatement = opiObj.optString("interviewStatement")
            ) else OpiAnswers()

            val guideObj = o.optJSONObject("guidance")
            val actions = guideObj?.optJSONArray("actions")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
            val precautions = guideObj?.optJSONArray("precautions")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()

            SuspectRecord(
                suspectId = o.getString("suspectId"),
                fullName = o.getString("fullName"),
                alias = o.optString("alias"),
                age = o.optInt("age", 0),
                region = o.optString("region"),
                isDeceased = o.optBoolean("isDeceased", false),
                deceasedNote = o.optString("deceasedNote"),
                imageUri = if (o.isNull("imageUri")) null else o.optString("imageUri"),
                sha256 = o.optString("sha256"),
                dHashHex = o.optString("dHashHex"),
                dHashValue = o.optLong("dHashValue", 0L),
                exif = exif,
                firRecords = firs,
                firCheckResult = FirCheckResult(fcStatus, fcFindings, fcObj?.optInt("matchedFirCount", 0) ?: 0),
                opiAnswers = opi,
                riskScore = if (o.isNull("riskScore")) null else o.optInt("riskScore"),
                riskTier = runCatching { RiskTier.valueOf(o.optString("riskTier", "YELLOW")) }.getOrDefault(RiskTier.YELLOW),
                guidance = GuidancePlan(actions, precautions),
                createdAtMs = o.optLong("createdAtMs", 0L),
                isDemoRecord = o.optBoolean("isDemoRecord", false)
            )
        }
    }.getOrDefault(emptyList())

    fun saveAudit(entries: List<AuditEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("index", e.index)
                put("timestampMs", e.timestampMs)
                put("actor", e.actor)
                put("action", e.action)
                put("detail", e.detail)
                put("prevHash", e.prevHash)
                put("entryHash", e.entryHash)
            })
        }
        file("audit_chain.json").writeText(arr.toString())
    }

    fun loadAudit(): List<AuditEntry> = runCatching {
        val f = file("audit_chain.json")
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            AuditEntry(
                index = o.getInt("index"),
                timestampMs = o.getLong("timestampMs"),
                actor = o.getString("actor"),
                action = o.getString("action"),
                detail = o.getString("detail"),
                prevHash = o.getString("prevHash"),
                entryHash = o.getString("entryHash")
            )
        }
    }.getOrDefault(emptyList())

    fun saveOsint(nodes: List<OsintNode>, edges: List<OsintEdge>) {
        val obj = JSONObject().apply {
            put("nodes", JSONArray().apply {
                nodes.forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id)
                        put("label", n.label)
                        put("nodeType", n.nodeType)
                        put("xNorm", n.xNorm.toDouble())
                        put("yNorm", n.yNorm.toDouble())
                    })
                }
            })
            put("edges", JSONArray().apply {
                edges.forEach { e ->
                    put(JSONObject().apply {
                        put("fromId", e.fromId)
                        put("toId", e.toId)
                        put("relation", e.relation)
                        put("sourceType", e.sourceType)
                    })
                }
            })
        }
        file("osint_graph.json").writeText(obj.toString())
    }

    fun loadOsint(): Pair<List<OsintNode>, List<OsintEdge>>? = runCatching {
        val f = file("osint_graph.json")
        if (!f.exists()) return null
        val obj = JSONObject(f.readText())
        val na = obj.optJSONArray("nodes") ?: JSONArray()
        val ea = obj.optJSONArray("edges") ?: JSONArray()
        val nodes = (0 until na.length()).map { i ->
            val n = na.getJSONObject(i)
            OsintNode(
                id = n.getString("id"),
                label = n.getString("label"),
                nodeType = n.getString("nodeType"),
                xNorm = n.getDouble("xNorm").toFloat(),
                yNorm = n.getDouble("yNorm").toFloat()
            )
        }
        val edges = (0 until ea.length()).map { i ->
            val e = ea.getJSONObject(i)
            OsintEdge(
                fromId = e.getString("fromId"),
                toId = e.getString("toId"),
                relation = e.getString("relation"),
                sourceType = e.optString("sourceType", "Public OSINT")
            )
        }
        nodes to edges
    }.getOrNull()

    fun saveMemories(memories: List<LearnedMemory>) {
        val arr = JSONArray()
        memories.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("category", m.category)
                put("content", m.content)
                put("confidence", m.confidence)
                put("committedAtMs", m.committedAtMs)
            })
        }
        file("learned_memories.json").writeText(arr.toString())
    }

    fun loadMemories(): List<LearnedMemory> = runCatching {
        val f = file("learned_memories.json")
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            LearnedMemory(
                id = o.getString("id"),
                category = o.optString("category", "fact"),
                content = o.getString("content"),
                confidence = o.optDouble("confidence", 0.85),
                committedAtMs = o.optLong("committedAtMs", 0L)
            )
        }
    }.getOrDefault(emptyList())

    fun saveInstructorPhotos(map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        file("instructor_photos.json").writeText(obj.toString())
    }

    fun loadInstructorPhotos(): Map<String, String> = runCatching {
        val f = file("instructor_photos.json")
        if (!f.exists()) return emptyMap()
        val obj = JSONObject(f.readText())
        val map = mutableMapOf<String, String>()
        obj.keys().forEach { key -> map[key] = obj.getString(key) }
        map
    }.getOrDefault(emptyMap())

    /** Builds fine-tuning compatible JSONL from committed Self-Learning memories. */
    fun buildMemoriesJsonl(memories: List<LearnedMemory>): String {
        return memories.joinToString("\n") { m ->
            JSONObject().apply {
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", "PROJECT COMPAS Assistant learned ${m.category}: ${m.content}")
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", "Apply this memorized ${m.category} in your guidance.")
                    })
                    put(JSONObject().apply {
                        put("role", "assistant")
                        put("content", m.content)
                    })
                })
                put("category", m.category)
                put("confidence", m.confidence)
            }.toString()
        }
    }

    /**
     * Writes an emergency audit snapshot. Mirrors C:\ProjectCOMPAS_Emergency\ semantics,
     * safely falling back to app-private filesDir/ProjectCOMPAS_Emergency/ on Android/Linux.
     */
    fun writeEmergencySnapshotAndClear(
        actor: String,
        recordsCleared: Int,
        suspectSummaries: List<String>,
        redact: Boolean
    ): WipeSnapshotResult {
        val requestedWinPath = "C:\\ProjectCOMPAS_Emergency\\"
        val fallbackDir = File(context.filesDir, "ProjectCOMPAS_Emergency").apply { mkdirs() }
        val now = System.currentTimeMillis()
        val snapshotFile = File(fallbackDir, "compas_wipe_$now.json")

        val payload = JSONObject().apply {
            put("system", "PROJECT COMPAS (Educational Prototype)")
            put("event", "EMERGENCY_WIPE")
            put("requestedWindowsPath", requestedWinPath)
            put("platformNote", "Android Linux runtime does not expose drive C:\\ — safe fallback directory used.")
            put("timestampMs", now)
            put("operator", if (redact) "REDACTED_${ImageForensics.sha256Hex(actor).take(8)}" else actor)
            put("redacted", redact)
            put("recordsCleared", recordsCleared)
            put("subjectsSnapshot", JSONArray().apply {
                suspectSummaries.forEachIndexed { idx, summary ->
                    put(
                        if (redact) "REDACTED_HASH_${ImageForensics.sha256Hex("$idx|$summary").take(12)}"
                        else summary
                    )
                }
            })
        }
        val text = payload.toString(2)
        val sha = ImageForensics.sha256Hex(text)
        snapshotFile.writeText(text)

        // Wipe active operational files while keeping the emergency snapshot audit file.
        listOf("suspects.json", "audit_chain.json", "osint_graph.json").forEach { name ->
            file(name).takeIf { it.exists() }?.delete()
        }

        return WipeSnapshotResult(
            success = true,
            requestedWindowsPath = requestedWinPath,
            actualSavedPath = snapshotFile.absolutePath,
            usedFallback = true,
            redacted = redact,
            recordsCleared = recordsCleared,
            snapshotSha256 = sha,
            timestampMs = now
        )
    }
}
