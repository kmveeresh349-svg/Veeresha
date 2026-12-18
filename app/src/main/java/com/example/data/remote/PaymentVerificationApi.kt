package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class VerifyUpiPaymentRequest(
    val orderId: String,
    val ebookId: String,
    val upiTransactionRef: String,
    val amountInr: Long,
    val userId: String
)

@JsonClass(generateAdapter = true)
data class VerifyUpiPaymentResponse(
    val verified: Boolean = false,
    val status: String = "PENDING_VERIFICATION",
    val message: String = "",
    val deliveryToken: String? = null
)

interface PaymentVerificationService {
    @POST
    suspend fun verifyUpiPayment(
        @Url fullUrl: String,
        @Header("Authorization") bearerToken: String,
        @Body request: VerifyUpiPaymentRequest
    ): Response<VerifyUpiPaymentResponse>
}

sealed interface BackendVerificationResult {
    data class Verified(val message: String) : BackendVerificationResult
    data class PendingReview(val reason: String) : BackendVerificationResult
    data class Rejected(val reason: String) : BackendVerificationResult
}

class PaymentVerificationClient {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://localhost/") // Full URL supplied dynamically via @Url from store config
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val service = retrofit.create(PaymentVerificationService::class.java)

    suspend fun verifyPayment(
        endpointUrl: String,
        firebaseIdToken: String,
        request: VerifyUpiPaymentRequest
    ): BackendVerificationResult = withContext(Dispatchers.IO) {
        val trimmed = endpointUrl.trim()
        if (!trimmed.startsWith("https://")) {
            return@withContext BackendVerificationResult.PendingReview(
                "Backend verification endpoint not configured yet. Your UTR is queued for Admin verification."
            )
        }
        return@withContext try {
            val response = service.verifyUpiPayment(
                fullUrl = trimmed,
                bearerToken = "Bearer $firebaseIdToken",
                request = request
            )
            if (response.isSuccessful) {
                val body = response.body()
                when {
                    body?.verified == true -> BackendVerificationResult.Verified(
                        body.message.ifBlank { "Payment verified by backend server." }
                    )
                    body?.status == "REJECTED" -> BackendVerificationResult.Rejected(
                        body.message.ifBlank { "Transaction could not be verified." }
                    )
                    else -> BackendVerificationResult.PendingReview(
                        body?.message?.ifBlank { "Awaiting confirmation from payment gateway." }
                            ?: "Awaiting confirmation from payment gateway."
                    )
                }
            } else {
                BackendVerificationResult.PendingReview(
                    "Verification server returned HTTP ${response.code()}. Order remains queued for verification."
                )
            }
        } catch (e: Exception) {
            BackendVerificationResult.PendingReview(
                "Unable to reach verification server (${e.localizedMessage ?: "network error"}). Order remains pending verification."
            )
        }
    }

    fun httpClient(): OkHttpClient = okHttpClient
}
