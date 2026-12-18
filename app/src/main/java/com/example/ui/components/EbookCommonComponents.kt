package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Ebook
import com.example.data.model.EbookCategory
import com.example.data.model.OrderStatus
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.theme.BorderBlueTint
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorBg
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGoldBg
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import com.example.ui.theme.WarmGold

fun categoryIcon(category: EbookCategory): ImageVector = when (category) {
    EbookCategory.DIGITAL_MARKETING -> Icons.Rounded.Campaign
    EbookCategory.ONLINE_EARNING -> Icons.Rounded.CurrencyRupee
    EbookCategory.BUSINESS_IDEAS -> Icons.Rounded.BusinessCenter
    EbookCategory.DESIGN_SELLING_GUIDES -> Icons.Rounded.Brush
}

fun bundledCoverDrawable(coverImageKey: String): Int? = when (coverImageKey) {
    "res:cover_marketing" -> R.drawable.img_cover_marketing
    "res:cover_earning" -> R.drawable.img_cover_earning
    "res:cover_business" -> R.drawable.img_cover_business
    "res:cover_design" -> R.drawable.img_cover_design
    else -> null
}

@Composable
fun EbookCoverImage(
    coverImageKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val bundledId = bundledCoverDrawable(coverImageKey)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(DeepNavy)
    ) {
        if (bundledId != null) {
            Image(
                painter = painterResource(id = bundledId),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (coverImageKey.startsWith("http") || coverImageKey.startsWith("content://")) {
            AsyncImage(
                model = coverImageKey,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = R.drawable.img_cover_marketing),
                error = painterResource(id = R.drawable.img_cover_marketing),
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_cover_design),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Subtle book spine edge sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.White.copy(alpha = 0.16f),
                        0.06f to Color.Transparent,
                        1.0f to Color.Transparent
                    )
                )
        )
    }
}

@Composable
fun LanguageTogglePill(
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(20.dp),
        color = SoftIceBlue,
        border = BorderStroke(1.dp, BorderBlueTint),
        modifier = modifier.testTag("language_toggle_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Translate,
                contentDescription = "Switch Language",
                tint = DeepNavy,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (language == AppLanguage.EN) "ಕನ್ನಡ" else "EN",
                style = MaterialTheme.typography.labelMedium,
                color = DeepNavy,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun OrderStatusBadge(status: OrderStatus, strings: AppStrings) {
    val (bg, fg, icon, text) = when (status) {
        OrderStatus.VERIFIED -> Quad(
            VerifiedEmeraldBg,
            VerifiedEmerald,
            Icons.Rounded.CheckCircle,
            strings.statusVerified
        )
        OrderStatus.PENDING_VERIFICATION -> Quad(
            PendingAmberBg,
            PendingAmber,
            Icons.Rounded.HourglassTop,
            strings.statusPending
        )
        OrderStatus.REJECTED -> Quad(
            CrimsonErrorBg,
            CrimsonError,
            Icons.Rounded.ErrorOutline,
            strings.statusRejected
        )
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun EbookCompactCard(
    ebook: Ebook,
    language: AppLanguage,
    strings: AppStrings,
    isOwned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BorderBlueTint),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .width(172.dp)
            .testTag("ebook_card_${ebook.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box {
                EbookCoverImage(
                    coverImageKey = ebook.coverImageKey,
                    contentDescription = ebook.localizedTitle(language),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                )
                val discount = ebook.discountPercent()
                if (isOwned) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = VerifiedEmerald,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = strings.alreadyOwned,
                            color = PureWhite,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                } else if (discount > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WarmGold,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "${strings.saveBadge} $discount%",
                            color = DeepNavy,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = ebook.localizedTitle(language),
                style = MaterialTheme.typography.titleSmall,
                color = DeepNavy,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = ebook.author,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "₹${ebook.priceInr}",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepNavy,
                        fontWeight = FontWeight.Bold
                    )
                    if (ebook.originalPriceInr > ebook.priceInr) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "₹${ebook.originalPriceInr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SoftGoldBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = WarmGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = String.format("%.1f", ebook.rating),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepNavy,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EbookListRowCard(
    ebook: Ebook,
    language: AppLanguage,
    strings: AppStrings,
    isOwned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BorderBlueTint),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ebook_row_${ebook.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EbookCoverImage(
                coverImageKey = ebook.coverImageKey,
                contentDescription = ebook.localizedTitle(language),
                modifier = Modifier
                    .width(82.dp)
                    .height(110.dp)
            )

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(6.dp), color = SoftIceBlue) {
                        Text(
                            text = ebook.categoryEnum().label(strings),
                            style = MaterialTheme.typography.labelSmall,
                            color = CobaltBlue,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = SoftGoldBg) {
                        Text(
                            text = when (ebook.languageTag) {
                                "KN" -> "ಕನ್ನಡ"
                                "EN" -> "EN"
                                else -> "EN + ಕ"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepNavy,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = ebook.localizedTitle(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepNavy,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${ebook.author} • ${ebook.pageCount} ${strings.pagesLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isOwned) {
                        Surface(shape = RoundedCornerShape(8.dp), color = VerifiedEmeraldBg) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = VerifiedEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.openPdfNow,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VerifiedEmerald
                                )
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "₹${ebook.priceInr}",
                                style = MaterialTheme.typography.titleLarge,
                                color = DeepNavy,
                                fontWeight = FontWeight.Bold
                            )
                            if (ebook.originalPriceInr > ebook.priceInr) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "₹${ebook.originalPriceInr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = WarmGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = String.format("%.1f", ebook.rating),
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepNavy
                        )
                    }
                }
            }
        }
    }
}
