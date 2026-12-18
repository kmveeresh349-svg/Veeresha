package com.example.data.repository

import com.example.data.model.Ebook
import com.example.data.model.LibraryEntry
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.remote.BackendVerificationResult
import com.example.data.remote.OperationType
import com.example.data.remote.PaymentVerificationClient
import com.example.data.remote.VerifyUpiPaymentRequest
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

class OrderRepository(
    private val db: FirebaseFirestore,
    private val paymentClient: PaymentVerificationClient,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    fun observeUserOrders(userId: String): Flow<List<Order>> = flow {
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllOrdersForAdmin(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeUserLibrary(userId: String): Flow<List<LibraryEntry>> = flow {
        val path = "users/$userId/library"
        emitAll(
            db.collection("users").document(userId).collection("library")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LibraryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.grantedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createPendingUpiOrder(ebook: Ebook): Result<Order> {
        val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "orders/$orderId"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("User must be signed in.")
            val email = (user.email?.takeIf { it.isNotBlank() } ?: "reader@ebookstore.app").take(160)
            val payload = mapOf(
                "userId" to user.uid,
                "userEmail" to email,
                "ebookId" to ebook.id,
                "ebookTitle" to ebook.titleEn.take(120),
                "amountInr" to ebook.priceInr,
                "upiTransactionRef" to "",
                "paymentMethod" to "UPI",
                "status" to OrderStatus.PENDING_VERIFICATION.key,
                "verificationNote" to "Awaiting UPI payment & UTR submission",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("orders").document(orderId).set(payload).await()
            val created = db.collection("orders").document(orderId).get().await()
                .toObject(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: Order(
                    id = orderId,
                    userId = user.uid,
                    userEmail = email,
                    ebookId = ebook.id,
                    ebookTitle = ebook.titleEn,
                    amountInr = ebook.priceInr,
                    status = OrderStatus.PENDING_VERIFICATION.key
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitUpiReferenceAndVerify(
        order: Order,
        upiTransactionRef: String,
        verificationEndpointUrl: String
    ): Result<BackendVerificationResult> {
        val path = "orders/${order.id}"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("User must be signed in.")
            val cleanRef = upiTransactionRef.trim().take(80)
            require(cleanRef.length >= 6) { "Enter a valid UPI Transaction / UTR ID (min 6 characters)." }

            db.collection("orders").document(order.id).update(
                mapOf(
                    "upiTransactionRef" to cleanRef,
                    "verificationNote" to "UTR submitted; awaiting backend verification",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val idToken = user.getIdToken(false).await().token.orEmpty()
            val result = paymentClient.verifyPayment(
                endpointUrl = verificationEndpointUrl,
                firebaseIdToken = idToken,
                request = VerifyUpiPaymentRequest(
                    orderId = order.id,
                    ebookId = order.ebookId,
                    upiTransactionRef = cleanRef,
                    amountInr = order.amountInr,
                    userId = user.uid
                )
            )
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminVerifyAndDeliverOrder(order: Order, ebook: Ebook?): Result<Unit> {
        val orderPath = "orders/${order.id}"
        val libraryPath = "users/${order.userId}/library/${order.ebookId}"
        return try {
            requireUserId()
            val batch = db.batch()
            val orderRef = db.collection("orders").document(order.id)
            batch.update(
                orderRef,
                mapOf(
                    "status" to OrderStatus.VERIFIED.key,
                    "verificationNote" to "Payment verified & PDF delivered",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val libRef = db.collection("users").document(order.userId)
                .collection("library").document(order.ebookId)
            batch.set(
                libRef,
                mapOf(
                    "userId" to order.userId,
                    "ebookId" to order.ebookId,
                    "orderId" to order.id,
                    "ebookTitle" to (ebook?.titleEn ?: order.ebookTitle).take(120),
                    "author" to (ebook?.author ?: "E-BOOK Digital Store").take(80),
                    "coverImageKey" to (ebook?.coverImageKey ?: "res:cover_marketing").take(500),
                    "category" to (ebook?.category ?: "DIGITAL_MARKETING").take(40),
                    "languageTag" to (ebook?.languageTag ?: "EN_KN").take(10),
                    "lastOpenedPage" to 0L,
                    "grantedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$orderPath + $libraryPath")
            Result.failure(e)
        }
    }

    suspend fun adminRejectOrder(orderId: String, reason: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.REJECTED.key,
                    "verificationNote" to reason.trim().ifBlank { "Payment reference could not be verified" }.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLastOpenedPage(userId: String, ebookId: String, page: Int): Result<Unit> {
        val path = "users/$userId/library/$ebookId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user write blocked" }
            db.collection("users").document(userId)
                .collection("library").document(ebookId)
                .update("lastOpenedPage", page.coerceAtLeast(0).toLong())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
