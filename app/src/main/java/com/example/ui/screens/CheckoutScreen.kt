package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Ebook
import com.example.data.model.LibraryEntry
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.StorePaymentConfig
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.EbookCoverImage
import com.example.ui.theme.BorderBlueTint
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorBg
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MistSurface
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import com.example.ui.theme.WarmGold
import com.example.ui.viewmodel.CheckoutActionState

@Composable
fun CheckoutScreen(
    ebook: Ebook,
    activeOrder: Order?,
    checkoutState: CheckoutActionState,
    paymentConfig: StorePaymentConfig,
    libraryEntries: List<LibraryEntry>,
    userOrders: List<Order>,
    language: AppLanguage,
    strings: AppStrings,
    onBack: () -> Unit,
    onSubmitUtr: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenOrders: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var utrInput by remember(activeOrder?.id) {
        mutableStateOf(activeOrder?.upiTransactionRef.orEmpty())
    }
    var upiLaunchMessage by remember { mutableStateOf<String?>(null) }

    // Real-time check: if backend or Admin verifies this order, unlock immediately!
    val liveOrder = userOrders.firstOrNull { it.id == activeOrder?.id } ?: activeOrder
    val isDeliveredInLibrary = libraryEntries.any { it.ebookId == ebook.id } ||
        liveOrder?.statusEnum() == OrderStatus.VERIFIED

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val responseStr = result.data?.getStringExtra("response").orEmpty()
        // Parse NPCI UPI response fields if returned by UPI app, NEVER assume success without backend check
        val txnRef = Regex("txnRef=([^&]+)", RegexOption.IGNORE_CASE)
            .find(responseStr)?.groupValues?.getOrNull(1)
            ?: Regex("ApprovalRefNo=([^&]+)", RegexOption.IGNORE_CASE)
                .find(responseStr)?.groupValues?.getOrNull(1)
        if (!txnRef.isNullOrBlank()) {
            utrInput = txnRef
        }
        upiLaunchMessage = if (responseStr.contains("Status=FAILURE", ignoreCase = true)) {
            "UPI app reported transaction failure or cancellation."
        } else {
            "Returned from UPI app. Confirm your 12-digit UTR below to run backend verification."
        }
    }

    LaunchedEffect(activeOrder?.upiTransactionRef) {
        if (!activeOrder?.upiTransactionRef.isNullOrBlank() && utrInput.isBlank()) {
            utrInput = activeOrder!!.upiTransactionRef
        }
    }

    Scaffold(
        containerColor = MistSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = DeepNavy) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("checkout_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = PureWhite
                        )
                    }
                    Text(
                        text = strings.checkoutTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Order Summary Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderBlueTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.orderSummary,
                        style = MaterialTheme.typography.titleSmall,
                        color = CobaltBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EbookCoverImage(
                            coverImageKey = ebook.coverImageKey,
                            contentDescription = ebook.localizedTitle(language),
                            modifier = Modifier
                                .width(64.dp)
                                .height(86.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ebook.localizedTitle(language),
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = ebook.author,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (liveOrder != null) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Order: ${liveOrder.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = SoftIceBlue) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.payableAmount,
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepNavy
                            )
                            Text(
                                text = "₹${ebook.priceInr}.00",
                                style = MaterialTheme.typography.headlineSmall,
                                color = DeepNavy,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (isDeliveredInLibrary) {
                // Real-time Verified & Delivered Card (only shown when Firestore confirms VERIFIED / Library entitlement)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VerifiedEmeraldBg,
                    border = BorderStroke(1.5.dp, VerifiedEmerald),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = VerifiedEmerald,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.verifiedDeliveredTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = VerifiedEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.verifiedDeliveredDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DeepNavy
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onOpenLibrary,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("checkout_open_library_button")
                        ) {
                            Text(strings.goToLibrary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Merchant UPI Details & UPI App Intent Launcher
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderBlueTint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = DeepNavy
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.merchantUpiLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepNavy,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MistSurface,
                            border = BorderStroke(1.dp, BorderBlueTint)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = paymentConfig.merchantUpiId,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DeepNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = paymentConfig.merchantName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(paymentConfig.merchantUpiId))
                                        upiLaunchMessage = "Copied UPI ID: ${paymentConfig.merchantUpiId}"
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy UPI ID",
                                        tint = CobaltBlue
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = {
                                val orderRef = liveOrder?.id ?: "ebook_${ebook.id}"
                                val upiUri = Uri.Builder()
                                    .scheme("upi")
                                    .authority("pay")
                                    .appendQueryParameter("pa", paymentConfig.merchantUpiId)
                                    .appendQueryParameter("pn", paymentConfig.merchantName)
                                    .appendQueryParameter("tr", orderRef)
                                    .appendQueryParameter("tn", "eBook: ${ebook.titleEn.take(40)}")
                                    .appendQueryParameter("am", "${ebook.priceInr}.00")
                                    .appendQueryParameter("cu", "INR")
                                    .build()
                                val intent = Intent(Intent.ACTION_VIEW, upiUri)
                                val chooser = Intent.createChooser(intent, strings.payWithUpiApp)
                                if (intent.resolveActivity(context.packageManager) != null) {
                                    upiLauncher.launch(chooser)
                                } else {
                                    upiLaunchMessage = strings.noUpiAppFound
                                }
                            },
                            enabled = liveOrder != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepNavy,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("launch_upi_app_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = WarmGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(strings.payWithUpiApp, fontWeight = FontWeight.Bold)
                        }

                        AnimatedVisibility(visible = upiLaunchMessage != null) {
                            Text(
                                text = upiLaunchMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = CobaltBlue,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }

                // UTR & Backend Verification Submission Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderBlueTint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = CobaltBlue
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.utrLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepNavy,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = utrInput,
                            onValueChange = { utrInput = it },
                            placeholder = { Text(strings.utrHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DeepNavy,
                                unfocusedBorderColor = BorderBlueTint
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("utr_reference_input")
                        )

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = { onSubmitUtr(utrInput) },
                            enabled = liveOrder != null &&
                                utrInput.trim().length >= 6 &&
                                checkoutState !is CheckoutActionState.VerifyingBackend,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltBlue,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("submit_utr_button")
                        ) {
                            if (checkoutState is CheckoutActionState.VerifyingBackend ||
                                checkoutState is CheckoutActionState.CreatingOrder
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = PureWhite,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(strings.verifyingWithBackend)
                            } else {
                                Text(strings.submitForVerification, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Honest Backend Verification Status Banner (NEVER fake success)
                when {
                    liveOrder?.statusEnum() == OrderStatus.REJECTED || checkoutState is CheckoutActionState.Failed -> {
                        val msg = (checkoutState as? CheckoutActionState.Failed)?.message
                            ?: liveOrder?.verificationNote
                            ?: "Verification failed."
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CrimsonErrorBg,
                            border = BorderStroke(1.dp, CrimsonError),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonError)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = strings.verificationRejectedTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CrimsonError,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(text = msg, style = MaterialTheme.typography.bodySmall, color = DeepNavy)
                                }
                            }
                        }
                    }

                    checkoutState is CheckoutActionState.PendingVerification ||
                        (liveOrder != null && liveOrder.upiTransactionRef.isNotBlank() &&
                            liveOrder.statusEnum() == OrderStatus.PENDING_VERIFICATION) -> {
                        val reason = (checkoutState as? CheckoutActionState.PendingVerification)?.message
                            ?: strings.pendingVerificationDesc
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PendingAmberBg,
                            border = BorderStroke(1.dp, PendingAmber),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.HourglassTop,
                                        contentDescription = null,
                                        tint = PendingAmber
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.pendingVerificationTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PendingAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepNavy
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onOpenOrders,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(strings.orderHistoryTitle, color = DeepNavy)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
