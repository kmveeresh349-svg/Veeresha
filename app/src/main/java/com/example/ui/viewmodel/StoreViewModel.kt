package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Ebook
import com.example.data.model.EbookCategory
import com.example.data.model.LibraryEntry
import com.example.data.model.Order
import com.example.data.model.StorePaymentConfig
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.remote.BackendVerificationResult
import com.example.data.repository.AuthRepository
import com.example.data.repository.EbookRepository
import com.example.data.repository.OrderRepository
import com.example.data.repository.StoreConfigRepository
import com.example.localization.AppLanguage
import com.example.localization.LanguagePreferences
import com.example.pdf.SecurePdfManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface CheckoutActionState {
    data object Idle : CheckoutActionState
    data object CreatingOrder : CheckoutActionState
    data object ReadyForUpi : CheckoutActionState
    data object VerifyingBackend : CheckoutActionState
    data class PendingVerification(val message: String) : CheckoutActionState
    data class Verified(val message: String) : CheckoutActionState
    data class Failed(val message: String) : CheckoutActionState
}

sealed interface PdfOpenState {
    data object Idle : PdfOpenState
    data object Loading : PdfOpenState
    data class Ready(val ebook: Ebook, val file: File, val initialPage: Int) : PdfOpenState
    data class Error(val message: String) : PdfOpenState
}

class StoreViewModel(
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val authRepository: AuthRepository,
    private val ebookRepository: EbookRepository,
    private val orderRepository: OrderRepository,
    private val configRepository: StoreConfigRepository,
    private val languagePreferences: LanguagePreferences,
    private val securePdfManager: SecurePdfManager
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<EbookCategory?>(null)
    val selectedCategory: StateFlow<EbookCategory?> = _selectedCategory.asStateFlow()

    private val _selectedLanguageFilter = MutableStateFlow<String>("ALL")
    val selectedLanguageFilter: StateFlow<String> = _selectedLanguageFilter.asStateFlow()

    private val _activeOrder = MutableStateFlow<Order?>(null)
    val activeOrder: StateFlow<Order?> = _activeOrder.asStateFlow()

    private val _checkoutState = MutableStateFlow<CheckoutActionState>(CheckoutActionState.Idle)
    val checkoutState: StateFlow<CheckoutActionState> = _checkoutState.asStateFlow()

    private val _pdfOpenState = MutableStateFlow<PdfOpenState>(PdfOpenState.Idle)
    val pdfOpenState: StateFlow<PdfOpenState> = _pdfOpenState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val appLanguage: StateFlow<AppLanguage> = languagePreferences.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.EN)

    val userProfile: StateFlow<UserProfile?> = authRepository.observeUserProfile(currentUserId)
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Profile observation failed", error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val paymentConfig: StateFlow<StorePaymentConfig> = configRepository.observePaymentConfig()
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Payment config observation failed", error)
            emit(StorePaymentConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StorePaymentConfig())

    val ebooksState: StateFlow<UiState<List<Ebook>>> = ebookRepository.observePublishedEbooks()
        .toUiStateFlow("ebooks")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val libraryState: StateFlow<UiState<List<LibraryEntry>>> = orderRepository.observeUserLibrary(currentUserId)
        .toUiStateFlow("library")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ordersState: StateFlow<UiState<List<Order>>> = orderRepository.observeUserOrders(currentUserId)
        .toUiStateFlow("orders")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ticketsState: StateFlow<UiState<List<SupportTicket>>> = configRepository.observeUserTickets(currentUserId)
        .toUiStateFlow("tickets")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val filteredEbooks: StateFlow<List<Ebook>> = combine(
        ebooksState,
        _searchQuery,
        _selectedCategory,
        _selectedLanguageFilter
    ) { state, query, category, langFilter ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        val trimmed = query.trim().lowercase()
        list.filter { book ->
            val matchesCategory = category == null || book.category == category.key
            val matchesLang = when (langFilter) {
                "EN" -> book.languageTag == "EN" || book.languageTag == "EN_KN"
                "KN" -> book.languageTag == "KN" || book.languageTag == "EN_KN"
                else -> true
            }
            val matchesQuery = trimmed.isEmpty() ||
                book.titleEn.lowercase().contains(trimmed) ||
                book.titleKn.lowercase().contains(trimmed) ||
                book.author.lowercase().contains(trimmed) ||
                book.descriptionEn.lowercase().contains(trimmed) ||
                book.descriptionKn.lowercase().contains(trimmed)
            matchesCategory && matchesLang && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val lang = languagePreferences.languageFlow.first()
            authRepository.ensureUserProfile(lang.code)
            val admin = authRepository.checkIsAdmin()
            _isAdmin.value = admin
            if (admin) {
                ebookRepository.seedInitialCatalogIfEmpty()
            }
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (appLanguage.value == AppLanguage.EN) AppLanguage.KN else AppLanguage.EN
            languagePreferences.setLanguage(next)
            userProfile.value?.let { profile ->
                authRepository.updateProfile(
                    displayName = profile.displayName.ifBlank { "Reader" },
                    phoneNumber = profile.phoneNumber.orEmpty(),
                    preferredLanguage = next.code
                )
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            languagePreferences.setLanguage(language)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: EbookCategory?) {
        _selectedCategory.value = category
    }

    fun selectLanguageFilter(filter: String) {
        _selectedLanguageFilter.value = filter
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun prepareCheckout(ebook: Ebook) {
        viewModelScope.launch {
            _checkoutState.value = CheckoutActionState.CreatingOrder
            val existingPending = (ordersState.value as? UiState.Success)?.data?.firstOrNull {
                it.ebookId == ebook.id && it.status == "PENDING_VERIFICATION"
            }
            if (existingPending != null) {
                _activeOrder.value = existingPending
                _checkoutState.value = CheckoutActionState.ReadyForUpi
                return@launch
            }
            orderRepository.createPendingUpiOrder(ebook)
                .onSuccess { created ->
                    _activeOrder.value = created
                    _checkoutState.value = CheckoutActionState.ReadyForUpi
                }
                .onFailure { err ->
                    _checkoutState.value = CheckoutActionState.Failed(
                        err.localizedMessage ?: "Unable to initialize order"
                    )
                }
        }
    }

    fun selectExistingOrderForVerification(order: Order) {
        _activeOrder.value = order
        _checkoutState.value = CheckoutActionState.ReadyForUpi
    }

    fun submitUpiTransactionRef(upiRef: String) {
        val order = _activeOrder.value ?: return
        viewModelScope.launch {
            _checkoutState.value = CheckoutActionState.VerifyingBackend
            val endpoint = paymentConfig.value.verificationEndpointUrl
            orderRepository.submitUpiReferenceAndVerify(order, upiRef, endpoint)
                .onSuccess { backendResult ->
                    when (backendResult) {
                        is BackendVerificationResult.Verified -> {
                            _checkoutState.value = CheckoutActionState.Verified(backendResult.message)
                        }
                        is BackendVerificationResult.PendingReview -> {
                            _checkoutState.value = CheckoutActionState.PendingVerification(backendResult.reason)
                        }
                        is BackendVerificationResult.Rejected -> {
                            _checkoutState.value = CheckoutActionState.Failed(backendResult.reason)
                        }
                    }
                }
                .onFailure { err ->
                    _checkoutState.value = CheckoutActionState.Failed(
                        err.localizedMessage ?: "Failed to submit payment reference"
                    )
                }
        }
    }

    fun resetCheckoutState() {
        _activeOrder.value = null
        _checkoutState.value = CheckoutActionState.Idle
    }

    fun openBookForReading(ebook: Ebook, initialPage: Int = 0) {
        viewModelScope.launch {
            _pdfOpenState.value = PdfOpenState.Loading
            val assetRes = ebookRepository.getEbookAsset(ebook.id)
            assetRes.fold(
                onSuccess = { asset ->
                    if (asset == null) {
                        _pdfOpenState.value = PdfOpenState.Error("Protected PDF record not found for this edition.")
                        return@launch
                    }
                    val pdfRes = securePdfManager.ensureDeliveredPdfAvailable(
                        ebook = ebook,
                        asset = asset,
                        buyerEmail = currentUserEmail.ifBlank { currentUserId }
                    )
                    pdfRes.fold(
                        onSuccess = { file ->
                            _pdfOpenState.value = PdfOpenState.Ready(ebook, file, initialPage)
                        },
                        onFailure = { err ->
                            _pdfOpenState.value = PdfOpenState.Error(
                                err.localizedMessage ?: "Failed to load delivered PDF"
                            )
                        }
                    )
                },
                onFailure = { err ->
                    _pdfOpenState.value = PdfOpenState.Error(
                        err.localizedMessage ?: "Access requires verified purchase."
                    )
                }
            )
        }
    }

    fun saveReadingProgress(ebookId: String, page: Int) {
        viewModelScope.launch {
            orderRepository.updateLastOpenedPage(currentUserId, ebookId, page)
        }
    }

    fun closePdfReader() {
        _pdfOpenState.value = PdfOpenState.Idle
    }

    fun saveProfile(displayName: String, phoneNumber: String, preferredLanguage: AppLanguage) {
        viewModelScope.launch {
            languagePreferences.setLanguage(preferredLanguage)
            authRepository.updateProfile(displayName, phoneNumber, preferredLanguage.code)
                .onSuccess { _actionMessage.value = "Profile saved" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update profile" }
        }
    }

    fun submitSupportTicket(subject: String, message: String, orderId: String?) {
        viewModelScope.launch {
            configRepository.createSupportTicket(subject, message, orderId)
                .onSuccess { _actionMessage.value = "Support ticket submitted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to submit ticket" }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }

    private fun isPureCancellation(error: Throwable): Boolean {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return firestoreError == null && error is CancellationException
    }

    private companion object {
        const val TAG = "StoreVM"
    }
}
