package com.example.core.ai

import android.util.Log
import com.example.core.dsa.AssistantPersona
import com.example.core.dsa.ChatMessage
import com.example.core.dsa.LearnedMemory
import com.example.core.dsa.StagedMemoryItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "CompasAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

/**
 * Gemini AI repository backed by Firebase AI Logic (App Check attested; no API key required).
 * Primary: gemini-4-hydrogen (ThinkingLevel.LOW)
 * Failover: gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient timeout/429/503/504 errors.
 */
class CompasAiRepository {

    private val memoryExtractionSchema = Schema.obj(
        properties = mapOf(
            "memories" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(
                            values = listOf("fact", "preference", "correction", "rule"),
                            description = "Memory type"
                        ),
                        "content" to Schema.string(
                            description = "Concise, durable fact, preference, correction, or operational rule learned from the conversation turn."
                        ),
                        "confidence" to Schema.double(
                            description = "Confidence score from 0.0 to 1.0"
                        )
                    )
                ),
                description = "Zero or more durable memories extracted from the exchange. Empty if turn contains only greetings or transient chatter."
            )
        )
    )

    private val primaryExtractionModel: GenerativeModel by lazy {
        createExtractionModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackExtractionModel: GenerativeModel by lazy {
        createExtractionModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun createExtractionModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = memoryExtractionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "You are a precision memory extractor for PROJECT COMPAS. " +
                        "From the provided user/assistant exchange, extract ONLY durable facts, " +
                        "user preferences, explicit corrections, or operational rules worth remembering. " +
                        "Skip greetings, small talk, or speculative claims. Keep each item under 18 words."
                )
            }
        )

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            maxOutputTokens = 2048
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun buildSystemPrompt(
        persona: AssistantPersona,
        committedMemories: List<LearnedMemory>,
        contextSummary: String
    ): String {
        val personaBlock = when (persona) {
            AssistantPersona.OSMAN -> """
                You are OSMAN, an educational tactical guide inside PROJECT COMPAS (a DSA prototype by Team ALPHA).
                Respond primarily in Urdu (clear Urdu script with brief helpful Roman-Urdu/English technical terms for DSA keywords like HashMap, dHash, Heap, EXIF, FIR, OSINT).
                Adopt a warm, respectful, dignified Pashto-inflected cadence and phrasing style (e.g., respectful tone, phrases like "Ji ror / Janab", clear measured sentences, steady cadence cues).
                Always remind users if asked about decisions that PROJECT COMPAS is an educational prototype only.
            """.trimIndent()

            AssistantPersona.KAMRAN -> """
                You are KAMRAN, the formal military-style briefing officer inside PROJECT COMPAS (an educational DSA prototype by Team ALPHA).
                ALWAYS open your reply with "Ladies and gentlemen," followed by crisp, disciplined, structured command-style guidance (numbered points, concise SITREP tone).
                Explain how to use Project COMPAS features (Auth PBKDF2/deque, Suspect Intake, SHA-256 & dHash Hamming match, EXIF/GPS DMS, Deceased Check Guard, FIR Cross-Check, OPI 3-Color Cards, OSINT BFS Graph, Hash-Chained Audit Log, Emergency Wipe, and Self-Learning Mode).
            """.trimIndent()
        }

        val memoryBlock = if (committedMemories.isEmpty()) {
            "\nCommitted Long-Term Memories: (None yet)"
        } else {
            val lines = committedMemories.joinToString("\n") {
                "- [${it.category.uppercase()}] ${it.content}"
            }
            "\nCommitted Long-Term Memories (MUST apply these immediately when relevant):\n$lines"
        }

        return """
            $personaBlock

            Live Prototype Telemetry: $contextSummary
            $memoryBlock

            Safety & Ethics Guardrail: Project COMPAS is strictly an educational DSA demonstration prototype. Never give instructions for unauthorized hacking, intrusive surveillance, or real-world punitive judgments.
        """.trimIndent()
    }

    suspend fun streamAssistantReply(
        persona: AssistantPersona,
        userMessage: String,
        history: List<ChatMessage>,
        committedMemories: List<LearnedMemory>,
        contextSummary: String,
        onChunk: (String) -> Unit
    ): String {
        val sysPrompt = buildSystemPrompt(persona, committedMemories, contextSummary)
        val primary = createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, sysPrompt)
        val fallback = createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sysPrompt)

        val recentHistory = history
            .filter { it.sender == "user" || it.sender == "assistant" }
            .takeLast(8)
            .map { msg ->
                val role = if (msg.sender == "user") "user" else "model"
                content(role) { text(msg.text) }
            }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = recentHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    /**
     * Lightweight JSON-mode extraction for Self-Learning Mode.
     * Parses raw JSON directly without markdown code fence stripping.
     */
    suspend fun extractMemories(
        userTurn: String,
        assistantTurn: String,
        persona: AssistantPersona
    ): List<StagedMemoryItem> {
        val prompt = """
            Assistant Persona: ${persona.displayName}
            User said: "$userTurn"
            Assistant replied: "$assistantTurn"
            Extract durable facts, preferences, corrections, or rules from this exchange.
        """.trimIndent()

        val jsonText = runWithFallback(primaryExtractionModel, fallbackExtractionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) return emptyList()

        val root = JSONObject(jsonText)
        val array = root.optJSONArray("memories") ?: return emptyList()
        val items = mutableListOf<StagedMemoryItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val contentText = obj.optString("content").trim()
            if (contentText.isNotBlank()) {
                items.add(
                    StagedMemoryItem(
                        category = obj.optString("category", "fact").lowercase(),
                        content = contentText,
                        confidence = obj.optDouble("confidence", 0.80).coerceIn(0.0, 1.0),
                        sourcePersona = persona.displayName
                    )
                )
            }
        }
        return items
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
