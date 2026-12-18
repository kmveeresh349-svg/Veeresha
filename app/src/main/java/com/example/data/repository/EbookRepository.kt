package com.example.data.repository

import com.example.data.model.Ebook
import com.example.data.model.EbookAsset
import com.example.data.model.EbookCategory
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class EbookRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    fun observePublishedEbooks(): Flow<List<Ebook>> = flow {
        val uid = requireUserId()
        val path = "ebooks"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Ebook::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Ebook> { it.featured }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllEbooksForAdmin(): Flow<List<Ebook>> = flow {
        val uid = requireUserId()
        val path = "ebooks"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Ebook::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getEbookAsset(ebookId: String): Result<EbookAsset?> {
        val path = "ebook_assets/$ebookId"
        return try {
            requireUserId()
            require(ebookId.isNotBlank()) { "eBook ID cannot be blank" }
            val snapshot = db.collection("ebook_assets").document(ebookId).get().await()
            val asset = if (snapshot.exists()) {
                snapshot.toObject(EbookAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(asset)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveEbookWithAsset(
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
        rating: Double,
        featured: Boolean,
        published: Boolean,
        pdfSourceType: String,
        pdfUrl: String,
        sampleSummary: String
    ): Result<String> {
        val targetId = existingId?.takeIf { it.isNotBlank() }
            ?: "ebook_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val ebookPath = "ebooks/$targetId"
        val assetPath = "ebook_assets/$targetId"

        return try {
            val uid = requireUserId()
            val cleanPrice = priceInr.coerceIn(0L, 100_000L)
            val cleanOriginal = originalPriceInr.coerceIn(cleanPrice, 100_000L)
            val cleanPages = pageCount.coerceIn(1L, 5000L)
            val cleanRating = rating.coerceIn(0.0, 5.0)
            val cleanCover = coverImageKey.trim().ifBlank { "res:cover_marketing" }.take(500)
            val cleanTitleEn = titleEn.trim().take(120)
            val cleanTitleKn = titleKn.trim().ifBlank { cleanTitleEn }.take(120)
            val cleanDescEn = descriptionEn.trim().take(2000)
            val cleanDescKn = descriptionKn.trim().ifBlank { cleanDescEn }.take(2000)

            require(cleanTitleEn.isNotEmpty()) { "Title is required" }
            require(author.trim().isNotEmpty()) { "Author is required" }
            require(cleanDescEn.isNotEmpty()) { "Description is required" }

            val ebookRef = db.collection("ebooks").document(targetId)
            if (existingId.isNullOrBlank()) {
                val createPayload = mapOf(
                    "titleEn" to cleanTitleEn,
                    "titleKn" to cleanTitleKn,
                    "author" to author.trim().take(80),
                    "category" to category.key,
                    "descriptionEn" to cleanDescEn,
                    "descriptionKn" to cleanDescKn,
                    "priceInr" to cleanPrice,
                    "originalPriceInr" to cleanOriginal,
                    "languageTag" to languageTag,
                    "pageCount" to cleanPages,
                    "fileSizeLabel" to fileSizeLabel.trim().ifBlank { "3.0 MB" }.take(30),
                    "coverImageKey" to cleanCover,
                    "previewTextEn" to previewTextEn.trim().take(1500),
                    "previewTextKn" to previewTextKn.trim().take(1500),
                    "rating" to cleanRating,
                    "featured" to featured,
                    "published" to published,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ebookRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "titleEn" to cleanTitleEn,
                    "titleKn" to cleanTitleKn,
                    "author" to author.trim().take(80),
                    "category" to category.key,
                    "descriptionEn" to cleanDescEn,
                    "descriptionKn" to cleanDescKn,
                    "priceInr" to cleanPrice,
                    "originalPriceInr" to cleanOriginal,
                    "languageTag" to languageTag,
                    "pageCount" to cleanPages,
                    "fileSizeLabel" to fileSizeLabel.trim().ifBlank { "3.0 MB" }.take(30),
                    "coverImageKey" to cleanCover,
                    "previewTextEn" to previewTextEn.trim().take(1500),
                    "previewTextKn" to previewTextKn.trim().take(1500),
                    "rating" to cleanRating,
                    "featured" to featured,
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ebookRef.update(updatePayload).await()
            }

            // Write protected asset after parent ebook exists (enforced by firestore.rules)
            val assetPayload = mapOf(
                "pdfSourceType" to if (pdfSourceType == "HTTPS_URL") "HTTPS_URL" else "BUNDLED_PRO_PDF",
                "pdfUrl" to pdfUrl.trim().ifBlank { "bundled://$targetId.pdf" }.take(1000),
                "sampleSummary" to sampleSummary.trim().ifBlank { cleanDescEn.take(600) }.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("ebook_assets").document(targetId).set(assetPayload).await()
            Result.success(targetId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$ebookPath / $assetPath")
            Result.failure(e)
        }
    }

    suspend fun deleteEbook(ebookId: String): Result<Unit> {
        val path = "ebooks/$ebookId"
        return try {
            requireUserId()
            db.collection("ebook_assets").document(ebookId).delete().await()
            db.collection("ebooks").document(ebookId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedInitialCatalogIfEmpty(): Result<Int> {
        return try {
            val uid = requireUserId()
            val existing = db.collection("ebooks").limit(1).get().await()
            if (!existing.isEmpty) return Result.success(0)

            val starterBooks = starterCatalog(uid)
            var count = 0
            for (seed in starterBooks) {
                val ebookRef = db.collection("ebooks").document(seed.id)
                val payload = mapOf(
                    "titleEn" to seed.titleEn,
                    "titleKn" to seed.titleKn,
                    "author" to seed.author,
                    "category" to seed.category,
                    "descriptionEn" to seed.descriptionEn,
                    "descriptionKn" to seed.descriptionKn,
                    "priceInr" to seed.priceInr,
                    "originalPriceInr" to seed.originalPriceInr,
                    "languageTag" to seed.languageTag,
                    "pageCount" to seed.pageCount,
                    "fileSizeLabel" to seed.fileSizeLabel,
                    "coverImageKey" to seed.coverImageKey,
                    "previewTextEn" to seed.previewTextEn,
                    "previewTextKn" to seed.previewTextKn,
                    "rating" to seed.rating,
                    "featured" to seed.featured,
                    "published" to true,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ebookRef.set(payload).await()
                val assetPayload = mapOf(
                    "pdfSourceType" to "BUNDLED_PRO_PDF",
                    "pdfUrl" to "bundled://${seed.id}.pdf",
                    "sampleSummary" to seed.descriptionEn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("ebook_assets").document(seed.id).set(assetPayload).await()
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "ebooks")
            Result.failure(e)
        }
    }

    private fun starterCatalog(uid: String): List<Ebook> = listOf(
        Ebook(
            id = "dm_growth_2026",
            titleEn = "Digital Marketing Mastery 2026",
            titleKn = "ಡಿಜಿಟಲ್ ಮಾರ್ಕೆಟಿಂಗ್ ಮಾಸ್ಟರಿ 2026",
            author = "Arjun Rao",
            category = EbookCategory.DIGITAL_MARKETING.key,
            descriptionEn = "A complete step-by-step playbook covering Meta Ads, Google Search funnels, SEO content clusters, and WhatsApp retention workflows built for Indian creators and businesses.",
            descriptionKn = "ಭಾರತೀಯ ಉದ್ಯಮಿಗಳು ಮತ್ತು ಕ್ರಿಯೇಟರ್‌ಗಳಿಗಾಗಿ ಮೆಟಾ ಜಾಹೀರಾತುಗಳು, ಗೂಗಲ್ SEO ಮತ್ತು ವಾಟ್ಸಾಪ್ ಮಾರ್ಕೆಟಿಂಗ್ ತಂತ್ರಗಳನ್ನು ಒಳಗೊಂಡ ಸಂಪೂರ್ಣ ಕೈಪಿಡಿ.",
            priceInr = 249,
            originalPriceInr = 599,
            languageTag = "EN_KN",
            pageCount = 148,
            fileSizeLabel = "4.8 MB",
            coverImageKey = "res:cover_marketing",
            previewTextEn = "Chapter 1: Why attention is only valuable when captured into an owned funnel. Learn the 3-step Hook, Value Bridge, and UPI Checkout conversion blueprint.",
            previewTextKn = "ಅಧ್ಯಾಯ 1: ಗ್ರಾಹಕರ ಗಮನವನ್ನು ಮಾರಾಟವಾಗಿ ಪರಿವರ್ತಿಸುವ 3-ಹಂತದ ಡಿಜಿಟಲ್ ಫನೆಲ್ ತಂತ್ರವನ್ನು ತಿಳಿಯಿರಿ.",
            rating = 4.9,
            featured = true,
            createdBy = uid
        ),
        Ebook(
            id = "dm_social_karnataka",
            titleEn = "Regional Reels & Brand Growth",
            titleKn = "ಪ್ರಾದೇಶಿಕ ರೀಲ್ಸ್ ಮತ್ತು ಬ್ರ್ಯಾಂಡ್ ಬೆಳವಣಿಗೆ",
            author = "Kavya Shetty",
            category = EbookCategory.DIGITAL_MARKETING.key,
            descriptionEn = "Grow high-intent audiences in Kannada and English using short-form video scripts, regional ad targeting, and creator partnerships.",
            descriptionKn = "ಕನ್ನಡ ಮತ್ತು ಇಂಗ್ಲಿಷ್‌ನಲ್ಲಿ ಕಿರು ವೀಡಿಯೊಗಳು ಹಾಗೂ ಪ್ರಾದೇಶಿಕ ಜಾಹೀರಾತುಗಳ ಮೂಲಕ ನಿಮ್ಮ ಬ್ರ್ಯಾಂಡ್ ಅನ್ನು ವೇಗವಾಗಿ ಬೆಳೆಸಿ.",
            priceInr = 199,
            originalPriceInr = 449,
            languageTag = "KN",
            pageCount = 112,
            fileSizeLabel = "3.4 MB",
            coverImageKey = "res:cover_marketing",
            previewTextEn = "Local storytelling outperforms generic scripts by 3.4x in Tier-1 and Tier-2 Karnataka markets.",
            previewTextKn = "ಸ್ಥಳೀಯ ಭಾಷೆಯ ಕಥೆಗಳು ಮತ್ತು ಪ್ರಾಮಾಣಿಕ ವಿವರಣೆಗಳು ಗ್ರಾಹಕರ ವಿಶ್ವಾಸವನ್ನು 3 ಪಟ್ಟು ಹೆಚ್ಚಿಸುತ್ತವೆ.",
            rating = 4.8,
            featured = false,
            createdBy = uid
        ),
        Ebook(
            id = "oe_freelance_blueprint",
            titleEn = "Online Earning & Freelance Blueprint",
            titleKn = "ಆನ್‌ಲೈನ್ ಗಳಿಕೆ ಮತ್ತು ಫ್ರೀಲ್ಯಾನ್ಸಿಂಗ್ ಮಾರ್ಗದರ್ಶಿ",
            author = "Siddharth Kulkarni",
            category = EbookCategory.ONLINE_EARNING.key,
            descriptionEn = "Practical guide to building predictable monthly online income through high-demand digital services, affiliate systems, and digital templates.",
            descriptionKn = "ಡಿಜಿಟಲ್ ಸೇವೆಗಳು, ಅಫಿಲಿಯೇಟ್ ಮಾರ್ಕೆಟಿಂಗ್ ಮತ್ತು ಟೆಂಪ್ಲೇಟ್‌ಗಳ ಮೂಲಕ ಮನೆಯಿಂದಲೇ ಸ್ಥಿರ ಆದಾಯ ಗಳಿಸುವ ಪ್ರಾಯೋಗಿಕ ಮಾರ್ಗದರ್ಶಿ.",
            priceInr = 299,
            originalPriceInr = 699,
            languageTag = "EN_KN",
            pageCount = 164,
            fileSizeLabel = "5.2 MB",
            coverImageKey = "res:cover_earning",
            previewTextEn = "Start with one skill-to-outcome offer, validate 5 paying clients in 21 days, and automate recurring retainers.",
            previewTextKn = "ಒಂದು ಸ್ಪಷ್ಟ ಕೌಶಲ್ಯವನ್ನು ಆರಿಸಿ 21 ದಿನಗಳಲ್ಲಿ ಮೊದಲ 5 ಗ್ರಾಹಕರನ್ನು ಪಡೆಯುವ ಹಂತ-ಹಂತದ ಯೋಜನೆ.",
            rating = 4.9,
            featured = true,
            createdBy = uid
        ),
        Ebook(
            id = "oe_creator_income",
            titleEn = "Creator Monetization Systems",
            titleKn = "ಕ್ರಿಯೇಟರ್ ಆದಾಯ ವ್ಯವಸ್ಥೆಗಳು",
            author = "Megha Deshpande",
            category = EbookCategory.ONLINE_EARNING.key,
            descriptionEn = "Turn newsletters, YouTube tutorials, and Telegram communities into sustainable digital revenue streams with zero upfront inventory.",
            descriptionKn = "ಯೂಟ್ಯೂಬ್, ನ್ಯೂಸ್‌ಲೆಟರ್ ಮತ್ತು ಆನ್‌ಲೈನ್ ಸಮುದಾಯಗಳಿಂದ ನಿರಂತರ ಆದಾಯ ಪಡೆಯುವ ಆಧುನಿಕ ವಿಧಾನಗಳು.",
            priceInr = 179,
            originalPriceInr = 399,
            languageTag = "EN",
            pageCount = 96,
            fileSizeLabel = "2.9 MB",
            coverImageKey = "res:cover_earning",
            previewTextEn = "You do not need 100k followers to earn reliably—1,000 true readers solving a specific problem is enough.",
            previewTextKn = "ಲಕ್ಷಾಂತರ ಫಾಲೋವರ್ಸ್ ಬೇಕಿಲ್ಲ; 1,000 ನಿಷ್ಠಾವಂತ ಓದುಗರಿಂದಲೇ ಉತ್ತಮ ಆದಾಯ ಸಾಧ್ಯ.",
            rating = 4.7,
            featured = false,
            createdBy = uid
        ),
        Ebook(
            id = "bi_scalable_startups",
            titleEn = "50 Profitable Small Business Ideas",
            titleKn = "50 ಲಾಭದಾಯಕ ಸಣ್ಣ ವ್ಯಾಪಾರ ಕಲ್ಪನೆಗಳು",
            author = "Prashanth Gowda",
            category = EbookCategory.BUSINESS_IDEAS.key,
            descriptionEn = "Low-investment, high-margin startup and local business blueprints across food, D2C, micro-SaaS, and B2B services with unit economics.",
            descriptionKn = "ಕಡಿಮೆ ಬಂಡವಾಳದಲ್ಲಿ ಹೆಚ್ಚು ಲಾಭ ತರುವ 50 ಆಧುನಿಕ ವ್ಯಾಪಾರ ಕಲ್ಪನೆಗಳು, ವೆಚ್ಚದ ಲೆಕ್ಕಾಚಾರ ಮತ್ತು ಮಾರುಕಟ್ಟೆ ಯೋಜನೆಗಳೊಂದಿಗೆ.",
            priceInr = 349,
            originalPriceInr = 799,
            languageTag = "EN_KN",
            pageCount = 190,
            fileSizeLabel = "6.1 MB",
            coverImageKey = "res:cover_business",
            previewTextEn = "Every idea includes startup capital breakdown, break-even timeline, supplier checklist, and first-90-day launch plan.",
            previewTextKn = "ಪ್ರತಿ ವ್ಯಾಪಾರ ಕಲ್ಪನೆಯಲ್ಲೂ ಆರಂಭಿಕ ಬಂಡವಾಳ, ಲಾಭದ ಪ್ರಮಾಣ ಮತ್ತು ಮೊದಲ 90 ದಿನಗಳ ಮಾರ್ಗಸೂಚಿ ಇದೆ.",
            rating = 4.9,
            featured = true,
            createdBy = uid
        ),
        Ebook(
            id = "bi_d2c_karnataka",
            titleEn = "Zero-to-One D2C Brand Playbook",
            titleKn = "ಡಿ2ಸಿ ಬ್ರ್ಯಾಂಡ್ ನಿರ್ಮಾಣ ಕೈಪಿಡಿ",
            author = "Nikhil Hegde",
            category = EbookCategory.BUSINESS_IDEAS.key,
            descriptionEn = "Launch, price, package, and scale a modern direct-to-consumer product brand from Karnataka to pan-India buyers.",
            descriptionKn = "ಉತ್ಪನ್ನದ ಆಯ್ಕೆ, ಪ್ಯಾಕೇಜಿಂಗ್, ಬೆಲೆ ನಿಗದಿ ಮತ್ತು ಆನ್‌ಲೈನ್ ಮಾರಾಟದ ಸಂಪೂರ್ಣ ಬ್ರ್ಯಾಂಡ್ ಮಾರ್ಗದರ್ಶಿ.",
            priceInr = 229,
            originalPriceInr = 499,
            languageTag = "EN",
            pageCount = 128,
            fileSizeLabel = "4.0 MB",
            coverImageKey = "res:cover_business",
            previewTextEn = "Great margins begin with positioning, not discounts. Learn how to bundle products for higher Average Order Value.",
            previewTextKn = "ರಿಯಾಯಿತಿಗಿಂತ ಉತ್ತಮ ಗುಣಮಟ್ಟ ಮತ್ತು ಬ್ರ್ಯಾಂಡಿಂಗ್ ದೀರ್ಘಕಾಲೀನ ಲಾಭ ನೀಡುತ್ತದೆ.",
            rating = 4.7,
            featured = false,
            createdBy = uid
        ),
        Ebook(
            id = "ds_ebook_design_sell",
            titleEn = "eBook Design & Selling Mastery",
            titleKn = "ಇ-ಬುಕ್ ವಿನ್ಯಾಸ ಮತ್ತು ಮಾರಾಟ ಕಲೆ",
            author = "Ananya Murthy",
            category = EbookCategory.DESIGN_SELLING_GUIDES.key,
            descriptionEn = "Design publication-grade PDF eBooks, craft irresistible 3D covers, price for maximum conversion, and automate instant UPI delivery.",
            descriptionKn = "ಆಕರ್ಷಕ ಇ-ಬುಕ್ ವಿನ್ಯಾಸ, ಕವರ್ ತಯಾರಿಕೆ, ಸರಿಯಾದ ಬೆಲೆ ನಿಗದಿ ಮತ್ತು ಸ್ವಯಂಚಾಲಿತ ಮಾರಾಟ ವ್ಯವಸ್ಥೆ ಕಲಿಯಿರಿ.",
            priceInr = 279,
            originalPriceInr = 599,
            languageTag = "EN_KN",
            pageCount = 136,
            fileSizeLabel = "5.5 MB",
            coverImageKey = "res:cover_design",
            previewTextEn = "Typography hierarchy, clean margins, and structured checklists turn simple knowledge into a ₹299+ premium digital product.",
            previewTextKn = "ಸುಂದರ ಟೈಪೋಗ್ರಫಿ ಮತ್ತು ಸ್ಪಷ್ಟ ಅಧ್ಯಾಯ ವಿನ್ಯಾಸವು ನಿಮ್ಮ ಜ್ಞಾನವನ್ನು ಬೆಲೆಬಾಳುವ ಡಿಜಿಟಲ್ ಪುಸ್ತಕವನ್ನಾಗಿಸುತ್ತದೆ.",
            rating = 5.0,
            featured = true,
            createdBy = uid
        ),
        Ebook(
            id = "ds_kannada_publishing",
            titleEn = "Bilingual Publishing & Layout Guide",
            titleKn = "ದ್ವಿಭಾಷಾ ಇ-ಬುಕ್ ಪ್ರಕಟಣಾ ಮಾರ್ಗದರ್ಶಿ",
            author = "Veeresh K.M.",
            category = EbookCategory.DESIGN_SELLING_GUIDES.key,
            descriptionEn = "Everything authors need to format Kannada & English eBooks cleanly, protect PDFs from piracy, and market directly to mobile readers.",
            descriptionKn = "ಕನ್ನಡ ಮತ್ತು ಇಂಗ್ಲಿಷ್ ಇ-ಬುಕ್‌ಗಳನ್ನು ಅಚ್ಚುಕಟ್ಟಾಗಿ ರೂಪಿಸಿ ಮೊಬೈಲ್ ಓದುಗರಿಗೆ ನೇರವಾಗಿ ತಲುಪಿಸುವ ಸಂಪೂರ್ಣ ಕೈಪಿಡಿ.",
            priceInr = 149,
            originalPriceInr = 349,
            languageTag = "KN",
            pageCount = 88,
            fileSizeLabel = "2.7 MB",
            coverImageKey = "res:cover_design",
            previewTextEn = "Mobile-first PDF layouts with 14pt readable typography ensure effortless reading on every Android phone.",
            previewTextKn = "ಮೊಬೈಲ್ ಪರದೆಗೆ ಹೊಂದಿಕೊಳ್ಳುವ ಫಾಂಟ್ ಗಾತ್ರ ಮತ್ತು ಸ್ವಚ್ಛ ಪುಟ ವಿನ್ಯಾಸ ಓದುಗರ ಅನುಭವವನ್ನು ಹೆಚ್ಚಿಸುತ್ತದೆ.",
            rating = 4.8,
            featured = false,
            createdBy = uid
        )
    )
}
