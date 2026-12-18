package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.Ebook
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.EbookCoverImage
import com.example.ui.theme.BorderBlueTint
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MistSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftGoldBg
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarmGold

@Composable
fun EbookDetailScreen(
    ebook: Ebook,
    isOwned: Boolean,
    language: AppLanguage,
    strings: AppStrings,
    onBack: () -> Unit,
    onBuyNow: (Ebook) -> Unit,
    onOpenPdf: (Ebook) -> Unit,
    onAskAiAboutBook: (Ebook) -> Unit
) {
    Scaffold(
        containerColor = MistSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = PureWhite,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, BorderBlueTint)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        if (!isOwned) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "₹${ebook.priceInr}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = DeepNavy,
                                    fontWeight = FontWeight.Bold
                                )
                                if (ebook.originalPriceInr > ebook.priceInr) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "₹${ebook.originalPriceInr}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkMuted,
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                }
                            }
                            Text(
                                text = "Instant verified PDF delivery",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = strings.alreadyOwned,
                                style = MaterialTheme.typography.titleMedium,
                                color = VerifiedEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${ebook.pageCount} ${strings.pagesLabel} • ${ebook.fileSizeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Button(
                        onClick = { if (isOwned) onOpenPdf(ebook) else onBuyNow(ebook) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOwned) VerifiedEmerald else DeepNavy,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag(if (isOwned) "detail_open_pdf_button" else "detail_buy_now_button")
                    ) {
                        Icon(
                            imageVector = if (isOwned) Icons.Rounded.AutoStories else Icons.Rounded.Payment,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isOwned) strings.openPdfNow else strings.buyNowUpi,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // Deep Navy Cover Showcase Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(MidnightNavy, DeepNavy, RoyalNavy))
                    )
                    .statusBarsPadding()
                    .padding(bottom = 26.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                            Surface(
                                shape = CircleShape,
                                color = PureWhite.copy(alpha = 0.14f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = PureWhite,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = WarmGold.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = WarmGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${String.format("%.1f", ebook.rating)} / 5.0",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 12.dp,
                            border = BorderStroke(1.5.dp, PureWhite.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .width(126.dp)
                                .height(170.dp)
                        ) {
                            EbookCoverImage(
                                coverImageKey = ebook.coverImageKey,
                                contentDescription = ebook.localizedTitle(language),
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(Modifier.width(18.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CobaltBlue.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = ebook.categoryEnum().label(strings),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = ebook.localizedTitle(language),
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = ebook.author,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite.copy(alpha = 0.85f)
                            )

                            val discount = ebook.discountPercent()
                            if (discount > 0 && !isOwned) {
                                Spacer(Modifier.height(10.dp))
                                Surface(shape = RoundedCornerShape(8.dp), color = WarmGold) {
                                    Text(
                                        text = "${strings.saveBadge} $discount%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MidnightNavy,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Specs Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpecCard(
                    icon = Icons.Rounded.Description,
                    label = strings.pagesLabel,
                    value = "${ebook.pageCount}",
                    modifier = Modifier.weight(1f)
                )
                SpecCard(
                    icon = Icons.Rounded.FolderZip,
                    label = strings.fileSizeLabel,
                    value = ebook.fileSizeLabel,
                    modifier = Modifier.weight(1f)
                )
                SpecCard(
                    icon = Icons.Rounded.Translate,
                    label = strings.languageLabel,
                    value = when (ebook.languageTag) {
                        "KN" -> "ಕನ್ನಡ"
                        "EN" -> "English"
                        else -> "EN & ಕ"
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Description Card
            Surface(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderBlueTint)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = strings.aboutThisBook,
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepNavy,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = ebook.localizedDescription(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Preview Card
            if (ebook.localizedPreview(language).isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SoftIceBlue,
                    border = BorderStroke(1.dp, BorderBlueTint)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = strings.samplePreview,
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = ebook.localizedPreview(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DeepNavy
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Ask Gemini AI about this eBook card
            Card(
                onClick = { onAskAiAboutBook(ebook) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, CobaltBlue.copy(alpha = 0.4f)),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .testTag("detail_ask_ai_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SoftIceBlue,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = strings.askAiAboutBook,
                                tint = CobaltBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.askAiAboutBook,
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.aiAssistantSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = CobaltBlue
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Security assurance row
            Surface(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SoftGoldBg
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = DeepNavy
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (language == AppLanguage.EN)
                            "Protected PDF delivery. Unlocks automatically in My Library after backend payment verification."
                        else
                            "ಸುರಕ್ಷಿತ PDF ವಿತರಣೆ. ಪಾವತಿ ದೃಢೀಕರಣದ ನಂತರ ನನ್ನ ಲೈಬ್ರರಿಯಲ್ಲಿ ಸ್ವಯಂಚಾಲಿತವಾಗಿ ಲಭ್ಯವಾಗುತ್ತದೆ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepNavy
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SpecCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderBlueTint),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = CobaltBlue, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(5.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = DeepNavy,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
