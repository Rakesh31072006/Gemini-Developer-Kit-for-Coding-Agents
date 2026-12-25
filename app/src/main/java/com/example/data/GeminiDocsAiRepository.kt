package com.example.data

import android.util.Log
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "GeminiDocsAiRepo"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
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
    "deadline exceeded",
)

private const val SYSTEM_INSTRUCTION = """
You are the SkillMCP developer assistant — a concise, authoritative companion for:
1. Official Gemini API Agent Skills (`google-gemini/gemini-skills`):
   `npx skills add google-gemini/gemini-skills --skill gemini-api-dev --global`
   and the bundled Antigravity plugin.
2. Live Docs MCP Server integration (`https://gemini-api-docs-mcp.dev`) across Antigravity,
   Cursor, Claude Code, Gemini CLI, and VS Code.
3. Up-to-date Gemini models & SDK syntax:
   - Default general/multimodal: `gemini-4-hydrogen` with `ThinkingLevel.LOW`
   - Fast / fallback: `gemini-3.5-flash-lite` with `ThinkingLevel.MINIMAL`
   - Alternative general: `gemini-3.8-flash` with `ThinkingLevel.LOW`
   - Image generation: `gemini-nano-banana-2.1`, `gemini-3-pro-image`, `gemini-3.1-flash-lite-image`
   - Audio TTS: `gemini-3.1-flash-tts-preview`
   Never recommend deprecated models like `gemini-1.5-*`, `gemini-2.0-*`, `gemini-2.5-*`, or `gemini-3.1-flash-image`.
   On Android, recommend Firebase AI Logic (`Firebase.ai`) with App Check rather than hardcoded API keys.

Keep replies structured, practical, and developer-friendly. Wrap code blocks in fenced markdown with the language tag (e.g. ```kotlin, ```json, ```bash).
"""

data class AiStreamOutcome(
    val text: String,
    val modelUsed: String
)

class GeminiDocsAiRepository {

    private val sharedSystemInstruction: Content = content {
        text(SYSTEM_INSTRUCTION.trimIndent())
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency crisp.
        createModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun streamReply(
        priorMessages: List<ChatMessage>,
        userPrompt: String,
        onModelSelected: (String) -> Unit,
        onDelta: (accumulatedText: String, activeModel: String) -> Unit
    ): AiStreamOutcome {
        val history: List<Content> = priorMessages
            .filter { it.text.isNotBlank() && !it.isStreaming }
            .takeLast(14)
            .map { msg ->
                val role = if (msg.role == ChatRole.USER) "user" else "model"
                content(role) { text(msg.text) }
            }

        try {
            onModelSelected(PRIMARY_MODEL_NAME)
            val text = withTimeout(PRIMARY_TIMEOUT_MS) {
                executeStream(primaryModel, PRIMARY_MODEL_NAME, history, userPrompt, onDelta)
            }
            return AiStreamOutcome(text = text, modelUsed = PRIMARY_MODEL_NAME)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }

        onModelSelected(FALLBACK_MODEL_NAME)
        val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
            executeStream(fallbackModel, FALLBACK_MODEL_NAME, history, userPrompt, onDelta)
        }
        return AiStreamOutcome(text = fallbackText, modelUsed = FALLBACK_MODEL_NAME)
    }

    private suspend fun executeStream(
        model: GenerativeModel,
        modelName: String,
        history: List<Content>,
        userPrompt: String,
        onDelta: (String, String) -> Unit
    ): String {
        val chat = model.startChat(history = history)
        val buffer = StringBuilder()
        chat.sendMessageStream(userPrompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onDelta(buffer.toString(), modelName)
            }
        }
        return buffer.toString()
    }
}
