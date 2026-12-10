package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "StageAiViewModel"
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

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val hasAttachment: Boolean = false
)

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val partialReply: String) : AiChatUiState
    data class Error(val message: String) : AiChatUiState
}

class StageAiViewModel : ViewModel() {

    private val systemPrompt = content {
        text(
            """
            You are Stage Studio AI, a refined, constructive creative advisor for university artists,
            musicians, sketch illustrators, and students commissioning campus talent on the Stage app.
            Provide specific, actionable artistic feedback (composition, lighting, value contrast,
            arrangement, harmonic tension, mix clarity), transparent student-friendly commission
            pricing advice, and clear commission brief drafting.
            Keep responses concise, encouraging, and practical without generic hype.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val history = mutableListOf<Content>()

    private val _messages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome",
                isUser = false,
                text = "Welcome to Stage Studio AI. Ask for portfolio critique, attach an artwork for visual feedback, or let me help you price or draft a campus commission."
            )
        )
    )
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _status = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val status: StateFlow<AiChatUiState> = _status.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendMessage(userPrompt: String, attachedBitmap: Bitmap? = null) {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isEmpty() && attachedBitmap == null) return
        if (_status.value is AiChatUiState.Loading || _status.value is AiChatUiState.Streaming) return

        val effectivePrompt = cleanPrompt.ifEmpty { "Please critique this artwork's composition, lighting, and craft." }
        val userMsg = AiChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = effectivePrompt,
            hasAttachment = attachedBitmap != null
        )
        _messages.value = _messages.value + userMsg
        _status.value = AiChatUiState.Loading

        viewModelScope.launch {
            try {
                val turnContent = content("user") {
                    if (attachedBitmap != null) {
                        image(attachedBitmap)
                    }
                    text(effectivePrompt)
                }

                val replyText = runWithFallback { model ->
                    val chat = model.startChat(history = history.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(turnContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _status.value = AiChatUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }

                if (replyText.isNotBlank()) {
                    history.add(content("user") { text(effectivePrompt) })
                    history.add(content("model") { text(replyText) })
                    _messages.value = _messages.value + AiChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isUser = false,
                        text = replyText
                    )
                    _status.value = AiChatUiState.Idle
                } else {
                    _status.value = AiChatUiState.Error("Stage Studio AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out after fallback", e)
                _status.value = AiChatUiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI chat failed", e)
                _status.value = AiChatUiState.Error(
                    e.localizedMessage ?: "Unable to reach Stage Studio AI right now."
                )
            }
        }
    }

    fun clearError() {
        if (_status.value is AiChatUiState.Error) {
            _status.value = AiChatUiState.Idle
        }
    }
}
