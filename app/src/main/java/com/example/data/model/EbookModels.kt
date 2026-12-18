package com.example.data.model

import androidx.annotation.Keep
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EbookCategory(val key: String) {
    DIGITAL_MARKETING("DIGITAL_MARKETING"),
    ONLINE_EARNING("ONLINE_EARNING"),
    BUSINESS_IDEAS("BUSINESS_IDEAS"),
    DESIGN_SELLING_GUIDES("DESIGN_SELLING_GUIDES");

    fun label(strings: AppStrings): String = when (this) {
        DIGITAL_MARKETING -> strings.catDigitalMarketing
        ONLINE_EARNING -> strings.catOnlineEarning
        BUSINESS_IDEAS -> strings.catBusinessIdeas
        DESIGN_SELLING_GUIDES -> strings.catDesignSelling
    }

    companion object {
        fun fromKey(raw: String?): EbookCategory =
            entries.firstOrNull { it.key == raw } ?: DIGITAL_MARKETING
    }
}

enum class OrderStatus(val key: String) {
    PENDING_VERIFICATION("PENDING_VERIFICATION"),
    VERIFIED("VERIFIED"),
    REJECTED("REJECTED");

    companion object {
        fun fromKey(raw: String?): OrderStatus =
            entries.firstOrNull { it.key == raw } ?: PENDING_VERIFICATION
    }
}

enum class TicketStatus(val key: String) {
    OPEN("OPEN"),
    IN_PROGRESS("IN_PROGRESS"),
    RESOLVED("RESOLVED");

    companion object {
        fun fromKey(raw: String?): TicketStatus =
            entries.firstOrNull { it.key == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phoneNumber: String? = null,
    val preferredLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Ebook(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleKn: String = "",
    val author: String = "",
    val category: String = EbookCategory.DIGITAL_MARKETING.key,
    val descriptionEn: String = "",
    val descriptionKn: String = "",
    val priceInr: Long = 0L,
    val originalPriceInr: Long = 0L,
    val languageTag: String = "EN_KN",
    val pageCount: Long = 1L,
    val fileSizeLabel: String = "2.5 MB",
    val coverImageKey: String = "res:cover_marketing",
    val previewTextEn: String = "",
    val previewTextKn: String = "",
    val rating: Double = 4.8,
    val featured: Boolean = false,
    val published: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.KN && titleKn.isNotBlank()) titleKn else titleEn

    fun localizedDescription(lang: AppLanguage): String =
        if (lang == AppLanguage.KN && descriptionKn.isNotBlank()) descriptionKn else descriptionEn

    fun localizedPreview(lang: AppLanguage): String =
        if (lang == AppLanguage.KN && previewTextKn.isNotBlank()) previewTextKn else previewTextEn

    fun categoryEnum(): EbookCategory = EbookCategory.fromKey(category)

    fun discountPercent(): Int {
        if (originalPriceInr <= priceInr || originalPriceInr <= 0L) return 0
        return (((originalPriceInr - priceInr) * 100) / originalPriceInr).toInt()
    }
}

@Keep
@IgnoreExtraProperties
data class EbookAsset(
    @DocumentId val id: String = "",
    val pdfSourceType: String = "BUNDLED_PRO_PDF",
    val pdfUrl: String = "",
    val sampleSummary: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val ebookId: String = "",
    val ebookTitle: String = "",
    val amountInr: Long = 0L,
    val upiTransactionRef: String = "",
    val paymentMethod: String = "UPI",
    val status: String = OrderStatus.PENDING_VERIFICATION.key,
    val verificationNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): OrderStatus = OrderStatus.fromKey(status)
}

@Keep
@IgnoreExtraProperties
data class LibraryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ebookId: String = "",
    val orderId: String = "",
    val ebookTitle: String = "",
    val author: String = "",
    val coverImageKey: String = "res:cover_marketing",
    val category: String = EbookCategory.DIGITAL_MARKETING.key,
    val languageTag: String = "EN_KN",
    val lastOpenedPage: Long = 0L,
    @ServerTimestamp val grantedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StorePaymentConfig(
    @DocumentId val id: String = "",
    val merchantUpiId: String = "ebookstore@upi",
    val merchantName: String = "E-BOOK Digital Store",
    val verificationEndpointUrl: String = "",
    val supportEmail: String = "kmveeresh349@gmail.com",
    val supportPhone: String = "+91 98450 00000",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val subject: String = "",
    val message: String = "",
    val orderId: String? = null,
    val status: String = TicketStatus.OPEN.key,
    val adminReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): TicketStatus = TicketStatus.fromKey(status)
}
