package com.example.data.repository

import com.example.data.model.StorePaymentConfig
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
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

class StoreConfigRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    fun observePaymentConfig(): Flow<StorePaymentConfig> = flow {
        val uid = requireUserId()
        val path = "store_config/payment"
        emitAll(
            db.collection("store_config").document("payment")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StorePaymentConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: StorePaymentConfig()
                    } else {
                        StorePaymentConfig()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun savePaymentConfig(
        merchantUpiId: String,
        merchantName: String,
        verificationEndpointUrl: String,
        supportEmail: String,
        supportPhone: String
    ): Result<Unit> {
        val path = "store_config/payment"
        return try {
            requireUserId()
            val cleanUpi = merchantUpiId.trim().take(100)
            val cleanMerchant = merchantName.trim().take(80)
            val cleanEndpoint = verificationEndpointUrl.trim().take(300)
            val cleanEmail = supportEmail.trim().take(160)
            val cleanPhone = supportPhone.trim().take(30)
            require(cleanUpi.length >= 3 && cleanUpi.contains("@")) { "Valid UPI ID required (e.g., store@upi)" }
            require(cleanMerchant.isNotEmpty()) { "Merchant name is required" }

            db.collection("store_config").document("payment").set(
                mapOf(
                    "merchantUpiId" to cleanUpi,
                    "merchantName" to cleanMerchant,
                    "verificationEndpointUrl" to cleanEndpoint,
                    "supportEmail" to cleanEmail.ifBlank { AuthRepository.BOOTSTRAPPED_ADMIN_EMAIL },
                    "supportPhone" to cleanPhone.ifBlank { "+91 98450 00000" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val path = "support_tickets"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeAllTicketsForAdmin(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val path = "support_tickets"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun createSupportTicket(
        subject: String,
        message: String,
        orderId: String?
    ): Result<Unit> {
        val ticketId = "tkt_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "support_tickets/$ticketId"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("User must be signed in.")
            val cleanSubject = subject.trim().take(120)
            val cleanMessage = message.trim().take(1500)
            require(cleanSubject.length >= 3) { "Subject must be at least 3 characters." }
            require(cleanMessage.length >= 5) { "Message must be at least 5 characters." }

            val payload = mutableMapOf<String, Any>(
                "userId" to user.uid,
                "userEmail" to (user.email?.takeIf { it.isNotBlank() } ?: "reader@ebookstore.app").take(160),
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "status" to TicketStatus.OPEN.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            orderId?.trim()?.takeIf { it.isNotBlank() }?.let {
                payload["orderId"] = it.take(128)
            }
            db.collection("support_tickets").document(ticketId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun replySupportTicket(
        ticketId: String,
        status: TicketStatus,
        adminReply: String
    ): Result<Unit> {
        val path = "support_tickets/$ticketId"
        return try {
            requireUserId()
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "status" to status.key,
                    "adminReply" to adminReply.trim().take(1000),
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
}
