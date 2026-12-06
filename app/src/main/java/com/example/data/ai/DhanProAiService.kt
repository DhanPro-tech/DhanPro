package com.example.data.ai

import android.util.Log
import com.example.data.cloud.ConnectionTestResult
import com.example.data.model.AiProviderMode
import com.example.data.model.ChatMessageItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "DhanProAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class GeneratedRoadmapNode(
    val title: String,
    val summary: String,
    val checklist: List<String>
)

data class GeneratedRoadmapBlueprint(
    val title: String,
    val description: String,
    val nodes: List<GeneratedRoadmapNode>
)

class DhanProAiService {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    private val systemPrompt = content {
        text(
            "Kamu adalah asisten produktivitas pribadi di aplikasi DhanPro. " +
                "Jawablah dalam bahasa Indonesia yang rapi, terstruktur, ringkas, dan praktis. " +
                "Fokus membantu menyusun roadmap belajar, merapikan catatan, merencanakan jadwal fokus, dan latihan konsep."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val roadmapSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul singkat dan jelas untuk learning roadmap"),
            "description" to Schema.string(description = "Deskripsi ringkas tujuan roadmap dalam 1-2 kalimat"),
            "nodes" to Schema.array(
                description = "Daftar 4 sampai 8 tahap belajar berurutan",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Judul tahap atau topik belajar"),
                        "summary" to Schema.string(description = "Ringkasan materi inti yang perlu dipelajari"),
                        "checklist" to Schema.array(
                            items = Schema.string(),
                            description = "2 sampai 4 sub-materi atau langkah praktik"
                        )
                    )
                )
            )
        )
    )

    private fun createRoadmapModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = roadmapSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryRoadmapModel by lazy {
        createRoadmapModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackRoadmapModel by lazy {
        createRoadmapModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Streams assistant reply chunks. Uses Firebase AI Logic by default (no API key needed),
     * or user's personal Gemini API Key via direct REST if explicitly selected in Settings.
     */
    fun streamChatReply(
        historyMessages: List<ChatMessageItem>,
        userPrompt: String,
        providerMode: AiProviderMode,
        personalApiKey: String
    ): Flow<String> = flow {
        if (providerMode == AiProviderMode.CUSTOM_GEMINI_KEY) {
            val key = personalApiKey.trim()
            if (key.isBlank()) {
                throw IllegalStateException(
                    "Gemini API Key pribadi belum diisi. Masukkan API Key di menu Pengaturan Cloud & AI atau alihkan ke Firebase AI Logic (Otomatis)."
                )
            }
            val reply = callPersonalGeminiKey(
                apiKey = key,
                history = historyMessages,
                userPrompt = userPrompt
            )
            emit(reply)
            return@flow
        }

        val firebaseHistory: List<Content> = historyMessages.takeLast(14).map { msg ->
            content(role = if (msg.role == "USER") "user" else "model") {
                text(msg.content)
            }
        }

        val accumulated = StringBuilder()
        var emittedAnything = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primaryChatModel.startChat(history = firebaseHistory)
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emittedAnything = true
                        emit(accumulated.toString())
                    }
                }
            }
            if (emittedAnything) return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (emittedAnything) return@flow
            Log.w(TAG, "Primary stream timed out before first token; trying fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e) || emittedAnything) throw e
            Log.w(TAG, "Primary stream transient error; trying fallback", e)
        }

        accumulated.clear()
        withTimeout(FALLBACK_TIMEOUT_MS) {
            val fallbackChat = fallbackChatModel.startChat(history = firebaseHistory)
            fallbackChat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("AI tidak mengembalikan respons. Silakan coba lagi.")
        }
    }

    /**
     * Converts any AI response text into a structured Learning Roadmap using Gemini JSON schema.
     */
    suspend fun convertTextToRoadmap(
        sourceContent: String,
        requestedTitle: String,
        providerMode: AiProviderMode,
        personalApiKey: String
    ): GeneratedRoadmapBlueprint {
        val prompt = buildString {
            appendLine("Konversi materi berikut menjadi struktur learning roadmap yang runtut dan siap dipelajari.")
            if (requestedTitle.isNotBlank()) {
                appendLine("Judul utama yang diinginkan: $requestedTitle")
            }
            appendLine("Materi sumber:")
            appendLine(sourceContent.take(6000))
        }

        val rawJson = if (providerMode == AiProviderMode.CUSTOM_GEMINI_KEY && personalApiKey.isNotBlank()) {
            callPersonalGeminiKeyForJson(personalApiKey.trim(), prompt)
        } else {
            runWithFallback(primaryRoadmapModel, fallbackRoadmapModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
        }

        return parseRoadmapJson(rawJson, requestedTitle)
    }

    private fun parseRoadmapJson(rawJson: String, fallbackTitle: String): GeneratedRoadmapBlueprint {
        val cleaned = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val root = JSONObject(cleaned)
        val title = root.optString("title").ifBlank { fallbackTitle.ifBlank { "Learning Roadmap Baru" } }
        val description = root.optString("description").ifBlank { "Disusun dari AI Assistant DhanPro" }
        val nodesArray = root.optJSONArray("nodes") ?: JSONArray()
        val nodes = mutableListOf<GeneratedRoadmapNode>()
        for (i in 0 until nodesArray.length()) {
            val obj = nodesArray.optJSONObject(i) ?: continue
            val nodeTitle = obj.optString("title").trim()
            if (nodeTitle.isBlank()) continue
            val summary = obj.optString("summary").trim()
            val checklistArr = obj.optJSONArray("checklist") ?: JSONArray()
            val checklist = (0 until checklistArr.length())
                .mapNotNull { checklistArr.optString(it).trim().takeIf(String::isNotBlank) }
            nodes.add(GeneratedRoadmapNode(nodeTitle, summary, checklist))
        }
        if (nodes.isEmpty()) {
            throw IllegalStateException("Struktur node roadmap tidak dapat diparsing dari respons AI.")
        }
        return GeneratedRoadmapBlueprint(title, description, nodes)
    }

    /**
     * Real-time connection verification for Settings ("Tes Koneksi").
     */
    suspend fun testConnection(
        providerMode: AiProviderMode,
        personalApiKey: String
    ): ConnectionTestResult {
        val start = System.currentTimeMillis()
        return try {
            if (providerMode == AiProviderMode.CUSTOM_GEMINI_KEY) {
                val key = personalApiKey.trim()
                if (key.isBlank()) {
                    return ConnectionTestResult(
                        success = false,
                        latencyMs = 0L,
                        message = "Masukkan Gemini API Key pribadi terlebih dahulu."
                    )
                }
                val reply = callPersonalGeminiKey(
                    apiKey = key,
                    history = emptyList(),
                    userPrompt = "Balas dengan satu kata: OK"
                )
                val elapsed = System.currentTimeMillis() - start
                ConnectionTestResult(
                    success = reply.isNotBlank(),
                    latencyMs = elapsed,
                    message = "Gemini API Key valid (${elapsed}ms). Respons: ${reply.take(40)}"
                )
            } else {
                val response = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                    model.generateContent("Balas dengan satu kata: OK")
                }
                val elapsed = System.currentTimeMillis() - start
                val text = response.text.orEmpty().trim()
                ConnectionTestResult(
                    success = text.isNotBlank(),
                    latencyMs = elapsed,
                    message = "Firebase AI Logic aktif (${elapsed}ms). Respons: ${text.take(40)}"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI connection test failed", e)
            ConnectionTestResult(
                success = false,
                latencyMs = System.currentTimeMillis() - start,
                message = e.localizedMessage ?: "Tes koneksi AI gagal."
            )
        }
    }

    private suspend fun callPersonalGeminiKey(
        apiKey: String,
        history: List<ChatMessageItem>,
        userPrompt: String
    ): String = withContext(Dispatchers.IO) {
        val models = listOf("gemini-3.5-flash-lite", "gemini-4-hydrogen")
        var lastError: Exception? = null

        val contentsArray = JSONArray()
        history.takeLast(12).forEach { msg ->
            contentsArray.put(
                JSONObject().apply {
                    put("role", if (msg.role == "USER") "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
                }
            )
        }
        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            }
        )

        val requestJson = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(
                        JSONObject().put(
                            "text",
                            "Kamu adalah asisten produktivitas pribadi di DhanPro. Jawab dalam bahasa Indonesia yang rapi, praktis, dan terstruktur."
                        )
                    )
                )
            )
            put("contents", contentsArray)
        }

        for (modelId in models) {
            try {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$apiKey"
                val req = Request.Builder()
                    .url(url)
                    .post(requestJson.toString().toRequestBody("application/json".toMediaType()))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val errMsg = runCatching {
                            JSONObject(bodyStr).optJSONObject("error")?.optString("message")
                        }.getOrNull() ?: "HTTP ${resp.code}"
                        throw IllegalStateException("Gemini API ($modelId): $errMsg")
                    }
                    val root = JSONObject(bodyStr)
                    val text = root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        .orEmpty()
                    if (text.isNotBlank()) return@withContext text
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Personal Gemini REST failed on $modelId: ${e.message}")
            }
        }
        throw lastError ?: IllegalStateException("Gagal menghubungi Gemini API.")
    }

    private suspend fun callPersonalGeminiKeyForJson(
        apiKey: String,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val jsonInstruction = "$prompt\n\nKembalikan HANYA JSON valid dengan format: " +
            "{\"title\":\"...\",\"description\":\"...\",\"nodes\":[{\"title\":\"...\",\"summary\":\"...\",\"checklist\":[\"...\"]}]}"
        callPersonalGeminiKey(apiKey, emptyList(), jsonInstruction)
    }
}
