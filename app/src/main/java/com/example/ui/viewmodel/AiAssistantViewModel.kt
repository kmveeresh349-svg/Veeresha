package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiEbookAiService
import com.example.data.model.Ebook
import com.example.localization.AppLanguage
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiInferenceState {
    data object Idle : AiInferenceState
    data object Loading : AiInferenceState
    data class Streaming(val text: String) : AiInferenceState
    data object Success : AiInferenceState
    data class Error(val message: String) : AiInferenceState
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val matchedBooks: List<Ebook> = emptyList()
)

data class AiAssistantUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val inferenceState: AiInferenceState = AiInferenceState.Idle,
    val focusedBook: Ebook? = null,
    val lastFailedPrompt: String? = null
)

class AiAssistantViewModel(
    private val aiService: GeminiEbookAiService = GeminiEbookAiService()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiAssistantUiState())
    val uiState: StateFlow<AiAssistantUiState> = _uiState.asStateFlow()

    fun setFocusedBook(book: Ebook?) {
        if (_uiState.value.focusedBook?.id == book?.id) return
        _uiState.update { it.copy(focusedBook = book) }
    }

    fun clearFocusedBook() {
        _uiState.update { it.copy(focusedBook = null) }
    }

    fun clearConversation() {
        _uiState.update {
            it.copy(
                messages = emptyList(),
                inferenceState = AiInferenceState.Idle,
                lastFailedPrompt = null
            )
        }
    }

    fun sendMessage(
        prompt: String,
        catalogBooks: List<Ebook>,
        language: AppLanguage
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        val currentInf = _uiState.value.inferenceState
        if (currentInf is AiInferenceState.Loading || currentInf is AiInferenceState.Streaming) {
            return
        }

        val priorHistory: List<Content> = _uiState.value.messages.map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }
        val userMsg = AiChatMessage(isUser = true, text = trimmed)

        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                inferenceState = AiInferenceState.Loading,
                lastFailedPrompt = null
            )
        }

        runInference(
            prompt = trimmed,
            priorHistory = priorHistory,
            catalogBooks = catalogBooks,
            focusedBook = _uiState.value.focusedBook,
            language = language
        )
    }

    fun retryLastMessage(
        catalogBooks: List<Ebook>,
        language: AppLanguage
    ) {
        val failedPrompt = _uiState.value.lastFailedPrompt ?: return
        val currentMessages = _uiState.value.messages
        // Prior history excludes the failed user message at the tail if already displayed
        val historyMessages = if (currentMessages.lastOrNull()?.isUser == true &&
            currentMessages.lastOrNull()?.text == failedPrompt
        ) {
            currentMessages.dropLast(1)
        } else {
            currentMessages
        }
        val priorHistory: List<Content> = historyMessages.map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        _uiState.update {
            it.copy(
                inferenceState = AiInferenceState.Loading,
                lastFailedPrompt = null
            )
        }

        runInference(
            prompt = failedPrompt,
            priorHistory = priorHistory,
            catalogBooks = catalogBooks,
            focusedBook = _uiState.value.focusedBook,
            language = language
        )
    }

    private fun runInference(
        prompt: String,
        priorHistory: List<Content>,
        catalogBooks: List<Ebook>,
        focusedBook: Ebook?,
        language: AppLanguage
    ) {
        viewModelScope.launch {
            try {
                val replyText = aiService.streamChatReply(
                    userPrompt = prompt,
                    priorHistory = priorHistory,
                    catalogBooks = catalogBooks,
                    focusedBook = focusedBook,
                    language = language
                ) { accumulated ->
                    _uiState.update {
                        it.copy(inferenceState = AiInferenceState.Streaming(accumulated))
                    }
                }

                if (replyText.isNotBlank()) {
                    val matched = matchCatalogBooksInReply(replyText, catalogBooks, focusedBook)
                    val assistantMsg = AiChatMessage(
                        isUser = false,
                        text = replyText,
                        matchedBooks = matched
                    )
                    _uiState.update {
                        it.copy(
                            messages = it.messages + assistantMsg,
                            inferenceState = AiInferenceState.Success,
                            lastFailedPrompt = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            inferenceState = AiInferenceState.Error("Model returned an empty response."),
                            lastFailedPrompt = prompt
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        inferenceState = AiInferenceState.Error("Request timed out. Please check your connection and try again."),
                        lastFailedPrompt = prompt
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI chat failed", e)
                _uiState.update {
                    it.copy(
                        inferenceState = AiInferenceState.Error(
                            e.localizedMessage ?: "AI Assistant request failed."
                        ),
                        lastFailedPrompt = prompt
                    )
                }
            }
        }
    }

    private fun matchCatalogBooksInReply(
        reply: String,
        catalogBooks: List<Ebook>,
        focusedBook: Ebook?
    ): List<Ebook> {
        val lower = reply.lowercase()
        val matched = catalogBooks.filter { book ->
            val enTitle = book.titleEn.trim().lowercase()
            val knTitle = book.titleKn.trim().lowercase()
            (enTitle.length > 4 && lower.contains(enTitle)) ||
                (knTitle.length > 4 && lower.contains(knTitle))
        }
        return if (matched.isNotEmpty()) {
            matched.take(3)
        } else if (focusedBook != null) {
            listOf(focusedBook)
        } else {
            emptyList()
        }
    }

    private companion object {
        const val TAG = "AiAssistantVM"
    }
}
