package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Ebook
import com.example.data.model.EbookCategory
import com.example.data.model.LibraryEntry
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.EbookCompactCard
import com.example.ui.components.EbookCoverImage
import com.example.ui.components.EbookListRowCard
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.categoryIcon
import com.example.ui.theme.BorderBlueTint
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MistSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.WarmGold
import com.example.ui.viewmodel.UiState

@Composable
fun HomeScreen(
    ebooksState: UiState<List<Ebook>>,
    libraryEntries: List<LibraryEntry>,
    language: AppLanguage,
    strings: AppStrings,
    userName: String,
    onToggleLanguage: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onSelectCategory: (EbookCategory) -> Unit,
    onOpenBookDetail: (Ebook) -> Unit,
    modifier: Modifier = Modifier
) {
    val ownedIds = libraryEntries.map { it.ebookId }.toSet()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MistSurface),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Brand Header + Search Trigger
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PureWhite)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (userName.isNotBlank()) {
                                if (language == AppLanguage.EN) "Welcome back, $userName" else "ಸ್ವಾಗತ, $userName"
                            } else strings.brandTagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LanguageTogglePill(
                        language = language,
                        onToggle = onToggleLanguage
                    )
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    onClick = onOpenSearch,
                    shape = RoundedCornerShape(16.dp),
                    color = MistSurface,
                    border = BorderStroke(1.dp, BorderBlueTint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("home_search_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = strings.searchPlaceholder,
                            tint = CobaltBlue
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Luxury Dark Blue Hero Banner
        item {
            val featuredList = (ebooksState as? UiState.Success)?.data?.filter { it.featured }
                ?: emptyList()
            val heroBook = featuredList.firstOrNull()
                ?: (ebooksState as? UiState.Success)?.data?.firstOrNull()

            AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically()) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(MidnightNavy, DeepNavy, RoyalNavy)
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.05f),
                            radius = size.height * 0.65f,
                            center = Offset(size.width * 0.92f, size.height * 0.2f)
                        )
                        drawCircle(
                            color = WarmGold.copy(alpha = 0.08f),
                            radius = size.height * 0.42f,
                            center = Offset(size.width * 0.1f, size.height * 0.95f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = WarmGold.copy(alpha = 0.2f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = WarmGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.heroBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = strings.heroTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = strings.heroSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.82f)
                            )

                            Spacer(Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    if (heroBook != null) onOpenBookDetail(heroBook) else onOpenSearch()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WarmGold,
                                    contentColor = MidnightNavy
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("hero_cta_button")
                            ) {
                                Text(
                                    text = strings.browseAll,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (heroBook != null) {
                            Spacer(Modifier.width(12.dp))
                            Surface(
                                onClick = { onOpenBookDetail(heroBook) },
                                shape = RoundedCornerShape(14.dp),
                                shadowElevation = 10.dp,
                                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .width(102.dp)
                                    .height(138.dp)
                            ) {
                                EbookCoverImage(
                                    coverImageKey = heroBook.coverImageKey,
                                    contentDescription = heroBook.localizedTitle(language),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI Book Concierge Entry Card
        item {
            Card(
                onClick = onOpenAiAssistant,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, BorderBlueTint),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .testTag("home_ai_assistant_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SoftIceBlue,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = strings.aiAssistantTitle,
                                tint = CobaltBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.askAiHomeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.aiAssistantSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DeepNavy
                    ) {
                        Text(
                            text = strings.askAiHomeCta,
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // 4 Core eBook Categories Grid
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = strings.categories,
                    style = MaterialTheme.typography.titleLarge,
                    color = DeepNavy,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                val categories = EbookCategory.entries
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (rowIndex in categories.indices step 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (col in 0..1) {
                                val cat = categories[rowIndex + col]
                                Card(
                                    onClick = { onSelectCategory(cat) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                                    border = BorderStroke(1.dp, BorderBlueTint),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("category_card_${cat.key}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SoftIceBlue,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = categoryIcon(cat),
                                                    contentDescription = cat.label(strings),
                                                    tint = CobaltBlue,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = cat.label(strings),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = DeepNavy,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        when (ebooksState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = DeepNavy)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, BorderBlueTint)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = CobaltBlue,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = ebooksState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DeepNavy
                            )
                        }
                    }
                }
            }

            is UiState.Success -> {
                val allBooks = ebooksState.data
                val featured = allBooks.filter { it.featured }.ifEmpty { allBooks.take(4) }

                if (featured.isNotEmpty()) {
                    item {
                        SectionHeaderRow(
                            title = strings.featuredBooks,
                            actionText = strings.viewAll,
                            onAction = onOpenSearch
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(featured, key = { it.id }) { book ->
                                EbookCompactCard(
                                    ebook = book,
                                    language = language,
                                    strings = strings,
                                    isOwned = ownedIds.contains(book.id),
                                    onClick = { onOpenBookDetail(book) }
                                )
                            }
                        }
                    }
                }

                // Category sections for all 4 requested collections
                EbookCategory.entries.forEach { category ->
                    val catBooks = allBooks.filter { it.category == category.key }
                    if (catBooks.isNotEmpty()) {
                        item(key = "section_${category.key}") {
                            SectionHeaderRow(
                                title = category.label(strings),
                                actionText = strings.viewAll,
                                onAction = { onSelectCategory(category) }
                            )
                            Spacer(Modifier.height(8.dp))
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                catBooks.take(3).forEach { book ->
                                    EbookListRowCard(
                                        ebook = book,
                                        language = language,
                                        strings = strings,
                                        isOwned = ownedIds.contains(book.id),
                                        onClick = { onOpenBookDetail(book) }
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

@Composable
private fun SectionHeaderRow(
    title: String,
    actionText: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = DeepNavy,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = CobaltBlue
            )
        }
    }
}
