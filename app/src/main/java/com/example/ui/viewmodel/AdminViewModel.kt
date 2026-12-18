package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiEbookAiService
import com.example.ai.KannadaEbookDraft
import com.example.data.model.Ebook
import com.example.data.model.EbookCategory
import com.example.data.model.Order
import com.example.data.model.StorePaymentConfig
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
import com.example.data.repository.EbookRepository
import com.example.data.repository.OrderRepository
import com.example.data.repository.StoreConfigRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface KannadaDraftUiState {
    data object Idle : KannadaDraftUiState
    data object Loading : KannadaDraftUiState
    data class Success(val draft: KannadaEbookDraft) : KannadaDraftUiState
    data class Error(val message: String) : KannadaDraftUiState
}

class AdminViewModel(
    private val ebookRepository: EbookRepository,
    private val orderRepository: OrderRepository,
    private val configRepository: StoreConfigRepository,
    private val aiService: GeminiEbookAiService = GeminiEbookAiService()
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _kannadaDraftState = MutableStateFlow<KannadaDraftUiState>(KannadaDraftUiState.Idle)
    val kannadaDraftState: StateFlow<KannadaDraftUiState> = _kannadaDraftState.asStateFlow()

    val allEbooksState: StateFlow<UiState<List<Ebook>>> = ebookRepository.observeAllEbooksForAdmin()
        .toUiState("admin ebooks")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allOrdersState: StateFlow<UiState<List<Order>>> = orderRepository.observeAllOrdersForAdmin()
        .toUiState("admin orders")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allTicketsState: StateFlow<UiState<List<SupportTicket>>> = configRepository.observeAllTicketsForAdmin()
        .toUiState("admin tickets")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val paymentConfig: StateFlow<StorePaymentConfig> = configRepository.observePaymentConfig()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(StorePaymentConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StorePaymentConfig())

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun clearKannadaDraftState() {
        _kannadaDraftState.value = KannadaDraftUiState.Idle
    }

    fun generateKannadaDraft(titleEn: String, descriptionEn: String) {
        if (titleEn.isBlank() || descriptionEn.isBlank()) {
            _kannadaDraftState.value = KannadaDraftUiState.Error("Enter English title and description first.")
            return
        }
        viewModelScope.launch {
            _kannadaDraftState.value = KannadaDraftUiState.Loading
            try {
                val draft = aiService.generateKannadaDraft(titleEn.trim(), descriptionEn.trim())
                _kannadaDraftState.value = KannadaDraftUiState.Success(draft)
            } catch (e: TimeoutCancellationException) {
                Log.e("AdminVM", "Kannada draft AI timed out", e)
                _kannadaDraftState.value = KannadaDraftUiState.Error("AI translation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AdminVM", "Kannada draft AI failed", e)
                _kannadaDraftState.value = KannadaDraftUiState.Error(
                    e.localizedMessage ?: "Failed to generate Kannada translation."
                )
            }
        }
    }

    fun seedCatalog() {
        viewModelScope.launch {
            _isBusy.value = true
            ebookRepository.seedInitialCatalogIfEmpty()
                .onSuccess { count ->
                    _statusMessage.value = if (count > 0) "Loaded $count starter eBooks" else "Catalog already populated"
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to seed catalog"
                }
            _isBusy.value = false
        }
    }

    fun verifyAndDeliverOrder(order: Order) {
        viewModelScope.launch {
            _isBusy.value = true
            val book = (allEbooksState.value as? UiState.Success)?.data?.firstOrNull { it.id == order.ebookId }
            orderRepository.adminVerifyAndDeliverOrder(order, book)
                .onSuccess {
                    _statusMessage.value = "Payment verified & PDF delivered to ${order.userEmail}"
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Verification failed"
                }
            _isBusy.value = false
        }
    }

    fun rejectOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            orderRepository.adminRejectOrder(orderId, reason)
                .onSuccess { _statusMessage.value = "Order rejected" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to reject order" }
            _isBusy.value = false
        }
    }

    fun saveEbook(
        existingId: String?,
        titleEn: String,
        titleKn: String,
        author: String,
        category: EbookCategory,
        descriptionEn: String,
        descriptionKn: String,
        priceInr: Long,
        originalPriceInr: Long,
        languageTag: String,
        pageCount: Long,
        fileSizeLabel: String,
        coverImageKey: String,
        previewTextEn: String,
        previewTextKn: String,
        featured: Boolean,
        published: Boolean,
        pdfSourceType: String,
        pdfUrl: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            ebookRepository.saveEbookWithAsset(
                existingId = existingId,
                titleEn = titleEn,
                titleKn = titleKn,
                author = author,
                category = category,
                descriptionEn = descriptionEn,
                descriptionKn = descriptionKn,
                priceInr = priceInr,
                originalPriceInr = originalPriceInr,
                languageTag = languageTag,
                pageCount = pageCount,
                fileSizeLabel = fileSizeLabel,
                coverImageKey = coverImageKey,
                previewTextEn = previewTextEn,
                previewTextKn = previewTextKn,
                rating = 4.9,
                featured = featured,
                published = published,
                pdfSourceType = pdfSourceType,
                pdfUrl = pdfUrl,
                sampleSummary = descriptionEn
            ).onSuccess {
                _statusMessage.value = if (existingId == null) "eBook published!" else "eBook updated!"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save eBook"
            }
            _isBusy.value = false
        }
    }

    fun deleteEbook(ebookId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            ebookRepository.deleteEbook(ebookId)
                .onSuccess { _statusMessage.value = "eBook deleted" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to delete eBook" }
            _isBusy.value = false
        }
    }

    fun savePaymentConfig(
        merchantUpiId: String,
        merchantName: String,
        verificationEndpointUrl: String,
        supportEmail: String,
        supportPhone: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            configRepository.savePaymentConfig(
                merchantUpiId, merchantName, verificationEndpointUrl, supportEmail, supportPhone
            ).onSuccess {
                _statusMessage.value = "Store UPI & support config saved"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save config"
            }
            _isBusy.value = false
        }
    }

    fun replyTicket(ticketId: String, status: TicketStatus, reply: String) {
        viewModelScope.launch {
            _isBusy.value = true
            configRepository.replySupportTicket(ticketId, status, reply)
                .onSuccess { _statusMessage.value = "Ticket updated" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update ticket" }
            _isBusy.value = false
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("AdminVM", "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
}
