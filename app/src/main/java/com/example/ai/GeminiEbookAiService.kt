package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.Ebook
import com.example.localization.AppLanguage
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class KannadaEbookDraft(
    val titleKn: String,
    val descriptionKn: String,
    val previewKn: String
)

class GeminiEbookAiService {

    private val conciergeSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are the helpful, professional AI Book Concierge for E-BOOK Digital Store.
                Your goal is to help shoppers discover the right eBooks, understand what they will learn, compare categories (Digital Marketing, Online Earning, Business Ideas, Design & Selling Guides), and get actionable study takeaways.
                Rules:
                1. Ground all book recommendations, titles, authors, prices (in ₹ INR), page counts, and previews strictly in the provided STORE CATALOG context. Never invent non-existent titles or prices.
                2. Respond in the user's active app language (Kannada if language is KN or if the user writes in Kannada; English otherwise). Use clear, friendly, practical language.
                3. Keep answers concise, well-structured with short bullet points, and mention exact book titles when recommending them so users can open them directly.
                4. For UPI payments, refunds, or order verification issues, remind users they can track verification under Orders or contact Customer Support, and never claim a fake payment verification.
                """.trimIndent()
            )
        }
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = conciergeSystemInstruction,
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

    private val kannadaDraftSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "titleKn" to Schema.string(description = "Natural, polished Kannada title for the eBook"),
                "descriptionKn" to Schema.string(description = "Natural, professional Kannada description of the eBook"),
                "previewKn" to Schema.string(description = "Short Kannada preview summary (2-3 sentences)")
            )
        )
    }

    private fun kannadaDraftConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = kannadaDraftSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val draftSystemInstruction: Content by lazy {
        content {
            text(
                "You are an expert English-to-Kannada editorial translator for E-BOOK Digital Store. " +
                    "Translate eBook titles and descriptions into natural, reader-friendly, grammatical Kannada suitable for digital publishing."
            )
        }
    }

    private val primaryDraftModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = draftSystemInstruction,
            generationConfig = kannadaDraftConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDraftModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = draftSystemInstruction,
            generationConfig = kannadaDraftConfig(ThinkingLevel.MINIMAL)
        )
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
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        userPrompt: String,
        priorHistory: List<Content>,
        catalogBooks: List<Ebook>,
        focusedBook: Ebook?,
        language: AppLanguage,
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val contextBlock = buildCatalogContext(catalogBooks, focusedBook, language)
        val fullHistory = buildList {
            add(content("user") { text(contextBlock) })
            add(content("model") { text("Ready. I have reviewed the store catalog and user language preference.") })
            addAll(priorHistory)
        }

        val reply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = fullHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Received chat reply (${reply.length} chars)")
        }
        return reply
    }

    suspend fun generateKannadaDraft(
        titleEn: String,
        descriptionEn: String
    ): KannadaEbookDraft {
        val prompt = """
            Translate the following eBook details from English into clear, appealing Kannada:
            Title (EN): $titleEn
            Description (EN): $descriptionEn
        """.trimIndent()

        val jsonString = runWithFallback(primaryDraftModel, fallbackDraftModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI model returned an empty translation response.")
        }

        val json = JSONObject(jsonString)
        return KannadaEbookDraft(
            titleKn = json.getString("titleKn"),
            descriptionKn = json.getString("descriptionKn"),
            previewKn = json.getString("previewKn")
        )
    }

    private fun buildCatalogContext(
        catalogBooks: List<Ebook>,
        focusedBook: Ebook?,
        language: AppLanguage
    ): String {
        val sb = StringBuilder()
        sb.appendLine("ACTIVE_APP_LANGUAGE: ${if (language == AppLanguage.KN) "Kannada (KN)" else "English (EN)"}")
        if (focusedBook != null) {
            sb.appendLine("FOCUSED_EBOOK_CONTEXT:")
            sb.appendLine("- Title (EN): ${focusedBook.titleEn}")
            if (focusedBook.titleKn.isNotBlank()) sb.appendLine("- Title (KN): ${focusedBook.titleKn}")
            sb.appendLine("- Author: ${focusedBook.author}")
            sb.appendLine("- Category: ${focusedBook.category}")
            sb.appendLine("- Price: ₹${focusedBook.priceInr} (MRP ₹${focusedBook.originalPriceInr})")
            sb.appendLine("- Pages: ${focusedBook.pageCount}, Language Edition: ${focusedBook.languageTag}")
            sb.appendLine("- Description (EN): ${focusedBook.descriptionEn}")
            if (focusedBook.descriptionKn.isNotBlank()) sb.appendLine("- Description (KN): ${focusedBook.descriptionKn}")
            if (focusedBook.previewTextEn.isNotBlank()) sb.appendLine("- Preview (EN): ${focusedBook.previewTextEn}")
            if (focusedBook.previewTextKn.isNotBlank()) sb.appendLine("- Preview (KN): ${focusedBook.previewTextKn}")
        }
        sb.appendLine("STORE_CATALOG (${catalogBooks.size} eBooks):")
        catalogBooks.take(25).forEachIndexed { idx, book ->
            sb.appendLine(
                "${idx + 1}. \"${book.titleEn}\" / \"${book.titleKn}\" | Category: ${book.category} | " +
                    "Author: ${book.author} | Price: ₹${book.priceInr} | Pages: ${book.pageCount} | " +
                    "Edition: ${book.languageTag} | Summary: ${book.descriptionEn.take(160)}"
            )
        }
        return sb.toString()
    }

    private companion object {
        const val TAG = "GeminiEbookAi"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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
    }
}
