package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StorePaymentConfig
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.theme.BorderBlueTint
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MistSurface
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import com.example.ui.viewmodel.UiState

@Composable
fun SupportScreen(
    ticketsState: UiState<List<SupportTicket>>,
    paymentConfig: StorePaymentConfig,
    language: AppLanguage,
    strings: AppStrings,
    onSubmitTicket: (String, String, String?) -> Unit,
    onBack: () -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var orderId by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var expandedFaq by remember { mutableIntStateOf(0) }

    val faqs = if (language == AppLanguage.EN) {
        listOf(
            "How does automatic PDF delivery work?" to
                "Once you pay via UPI and submit your 12-digit UTR, our backend verifies the transaction and unlocks the PDF inside My Library automatically.",
            "My UPI payment is pending verification. What should I do?" to
                "Ensure you entered the exact 12-digit UTR from your UPI app (PhonePe, GPay, Paytm, BHIM). You can re-submit or check status under Order History.",
            "Can I read my eBooks offline?" to
                "Yes! Verified eBooks are cached securely inside private app storage so you can read them anytime in the built-in PDF reader."
        )
    } else {
        listOf(
            "ಸ್ವಯಂಚಾಲಿತ PDF ವಿತರಣೆ ಹೇಗೆ ಕೆಲಸ ಮಾಡುತ್ತದೆ?" to
                "ನೀವು UPI ಮೂಲಕ ಪಾವತಿಸಿ 12-ಅಂಕಿಯ UTR ಸಲ್ಲಿಸಿದ ನಂತರ, ಪಾವತಿ ದೃಢೀಕರಣಗೊಂಡ ತಕ್ಷಣ ನನ್ನ ಲೈಬ್ರರಿಯಲ್ಲಿ PDF ಸ್ವಯಂಚಾಲಿತವಾಗಿ ತೆರೆಯುತ್ತದೆ.",
            "ನನ್ನ UPI ಪಾವತಿ ಪರಿಶೀಲನೆ ಬಾಕಿ ಇದೆ, ಏನು ಮಾಡಬೇಕು?" to
                "ನಿಮ್ಮ UPI ಆ್ಯಪ್‌ನಿಂದ ಸರಿಯಾದ 12-ಅಂಕಿಯ UTR ಸಂಖ್ಯೆಯನ್ನು ನಮೂದಿಸಿ. ಆರ್ಡರ್ ಇತಿಹಾಸದಲ್ಲಿ ಸ್ಥಿತಿಯನ್ನು ಪರಿಶೀಲಿಸಬಹುದು.",
            "ಇ-ಬುಕ್‌ಗಳನ್ನು ಆಫ್‌ಲೈನ್‌ನಲ್ಲಿ ಓದಬಹುದೇ?" to
                "ಹೌದು! ದೃಢೀಕೃತ ಇ-ಬುಕ್‌ಗಳು ಆ್ಯಪ್‌ನ ಸುರಕ್ಷಿತ ಸಂಗ್ರಹದಲ್ಲಿ ಉಳಿಯುತ್ತವೆ, ಇಂಟರ್ನೆಟ್ ಇಲ್ಲದೆಯೂ ಓದಬಹುದು."
        )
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("support_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = PureWhite
                        )
                    }
                    Text(
                        text = strings.customerSupportTitle,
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
            // Contact Header Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderBlueTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = CobaltBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.customerSupportTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.supportIntro,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = DeepNavy, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(paymentConfig.supportEmail, style = MaterialTheme.typography.bodySmall, color = DeepNavy)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = DeepNavy, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(paymentConfig.supportPhone, style = MaterialTheme.typography.bodySmall, color = DeepNavy)
                    }
                }
            }

            // FAQ Accordion
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderBlueTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = strings.faqTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepNavy,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    faqs.forEachIndexed { idx, (q, a) ->
                        val isExpanded = expandedFaq == idx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isExpanded) SoftIceBlue else MistSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { expandedFaq = if (isExpanded) -1 else idx }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = q,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepNavy,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = CobaltBlue
                                    )
                                }
                                AnimatedVisibility(visible = isExpanded) {
                                    Text(
                                        text = a,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Support Ticket Form
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderBlueTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.submitTicketTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepNavy,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text(strings.ticketSubject) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("support_subject_input")
                    )
                    OutlinedTextField(
                        value = orderId,
                        onValueChange = { orderId = it },
                        label = { Text(strings.ticketOrderOptional) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text(strings.ticketMessage) },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("support_message_input")
                    )
                    Button(
                        onClick = {
                            onSubmitTicket(subject, message, orderId.ifBlank { null })
                            subject = ""
                            orderId = ""
                            message = ""
                        },
                        enabled = subject.trim().length >= 3 && message.trim().length >= 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("support_submit_button")
                    ) {
                        Text(strings.sendTicket, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // User's Submitted Tickets
            val tickets = (ticketsState as? UiState.Success)?.data ?: emptyList()
            if (tickets.isNotEmpty()) {
                Text(
                    text = strings.myTicketsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepNavy,
                    fontWeight = FontWeight.Bold
                )
                tickets.forEach { ticket ->
                    val statusBg = if (ticket.statusEnum() == TicketStatus.RESOLVED) VerifiedEmeraldBg else PendingAmberBg
                    val statusFg = if (ticket.statusEnum() == TicketStatus.RESOLVED) VerifiedEmerald else PendingAmber
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, BorderBlueTint),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ticket.subject,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepNavy,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(shape = RoundedCornerShape(50), color = statusBg) {
                                    Text(
                                        text = ticket.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = ticket.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ticket.adminReply?.takeIf { it.isNotBlank() }?.let { reply ->
                                Spacer(Modifier.height(8.dp))
                                Surface(shape = RoundedCornerShape(10.dp), color = SoftIceBlue) {
                                    Text(
                                        text = "Support Reply: $reply",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DeepNavy,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
