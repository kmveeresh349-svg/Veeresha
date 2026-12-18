package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Ebook
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.EbookCoverImage
import com.example.ui.theme.BorderBlueTint
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorBg
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MistSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftGoldBg
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.WarmGold
import com.example.ui.viewmodel.AiAssistantUiState
import com.example.ui.viewmodel.AiChatMessage
import com.example.ui.viewmodel.AiInferenceState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    uiState: AiAssistantUiState,
    catalogBooks: List<Ebook>,
    language: AppLanguage,
    strings: AppStrings,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    onClearFocusedBook: () -> Unit,
    onOpenBookDetail: (Ebook) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isGenerating = uiState.inferenceState is AiInferenceState.Loading ||
        uiState.inferenceState is AiInferenceState.Streaming

    LaunchedEffect(uiState.messages.size, uiState.inferenceState) {
        val totalItems = uiState.messages.size +
            (if (uiState.inferenceState is AiInferenceState.Loading ||
                uiState.inferenceState is AiInferenceState.Streaming ||
                uiState.inferenceState is AiInferenceState.Error
            ) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems)
        }
    }

    val starterPrompts = remember(uiState.focusedBook?.id, language) {
        if (uiState.focusedBook != null) {
            if (language == AppLanguage.KN) {
                listOf(
                    "ಈ ಇ-ಬುಕ್‌ನಲ್ಲಿ ನಾನು ಏನನ್ನು ಕಲಿಯುತ್ತೇನೆ?",
                    "ಈ ಪುಸ್ತಕ ಯಾರಿಗೆ ಹೆಚ್ಚು ಉಪಯುಕ್ತವಾಗಿದೆ?",
                    "ಮಾದರಿ ಪಠ್ಯದ 3 ಪ್ರಮುಖ ಅಂಶಗಳನ್ನು ತಿಳಿಸಿ",
                    "ಈ ವಿಷಯವನ್ನು ಸರಳ ಕನ್ನಡದಲ್ಲಿ ವಿವರಿಸಿ"
                )
            } else {
                listOf(
                    "Summarize what I will learn from this eBook",
                    "Who is this eBook best suited for?",
                    "Give me 3 actionable takeaways from the preview",
                    "Explain this topic in simple beginner terms"
                )
            }
        } else {
            if (language == AppLanguage.KN) {
                listOf(
                    "ಆನ್‌ಲೈನ್ ಗಳಿಕೆಗೆ ಉತ್ತಮ ಇ-ಬುಕ್ ಸೂಚಿಸಿ",
                    "ಡಿಜಿಟಲ್ ಮಾರ್ಕೆಟಿಂಗ್ ಆರಂಭಿಸಲು ಯಾವ ಪುಸ್ತಕ ಉತ್ತಮ?",
                    "ಕಡಿಮೆ ಬಂಡವಾಳದ ವ್ಯಾಪಾರ ಕಲ್ಪನೆಗಳ ಬಗ್ಗೆ ತಿಳಿಸಿ",
                    "₹300 ಒಳಗಿನ ಉತ್ತಮ ಇ-ಬುಕ್‌ಗಳನ್ನು ತೋರಿಸಿ"
                )
            } else {
                listOf(
                    "Recommend an eBook to start earning online",
                    "Which Digital Marketing guide is best for beginners?",
                    "Suggest low-investment business ideas",
                    "Compare top eBooks under ₹300"
                )
            }
        }
    }

    Scaffold(
        containerColor = MistSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(MidnightNavy, DeepNavy, RoyalNavy)))
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ai_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = PureWhite
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = WarmGold.copy(alpha = 0.22f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = WarmGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.aiAssistantTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.aiAssistantSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            enabled = !isGenerating,
                            modifier = Modifier.testTag("ai_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = strings.aiClearChat,
                                tint = PureWhite
                            )
                        }
                    }
                }

                uiState.focusedBook?.let { book ->
                    Surface(
                        color = PureWhite.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EbookCoverImage(
                                coverImageKey = book.coverImageKey,
                                contentDescription = book.localizedTitle(language),
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (language == AppLanguage.KN) "ಆಯ್ದ ಇ-ಬುಕ್:" else "Focused eBook:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmGold
                                )
                                Text(
                                    text = book.localizedTitle(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = onClearFocusedBook) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear focused eBook",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = PureWhite,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, BorderBlueTint)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = strings.aiInputHint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 3,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepNavy,
                            unfocusedBorderColor = BorderBlueTint,
                            focusedContainerColor = MistSurface,
                            unfocusedContainerColor = MistSurface
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (!isGenerating && inputText.isNotBlank()) {
                                    onSendMessage(inputText)
                                    inputText = ""
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_prompt_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        onClick = {
                            if (!isGenerating && inputText.isNotBlank()) {
                                onSendMessage(inputText)
                                inputText = ""
                            }
                        },
                        enabled = !isGenerating && inputText.isNotBlank(),
                        shape = CircleShape,
                        color = if (!isGenerating && inputText.isNotBlank()) DeepNavy else BorderBlueTint,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send",
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.messages.isEmpty()) {
                item {
                    WelcomeConciergeCard(
                        language = language,
                        focusedBook = uiState.focusedBook,
                        catalogSize = catalogBooks.size,
                        starterPrompts = starterPrompts,
                        onSelectPrompt = { prompt ->
                            if (!isGenerating) onSendMessage(prompt)
                        }
                    )
                }
            }

            items(uiState.messages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    language = language,
                    onOpenBookDetail = onOpenBookDetail
                )
            }

            when (val inf = uiState.inferenceState) {
                is AiInferenceState.Loading -> {
                    item(key = "loading_bubble") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = PureWhite,
                                border = BorderStroke(1.dp, BorderBlueTint)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = CobaltBlue
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = strings.aiThinking,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DeepNavy
                                    )
                                }
                            }
                        }
                    }
                }

                is AiInferenceState.Streaming -> {
                    item(key = "streaming_bubble") {
                        ChatMessageBubble(
                            message = AiChatMessage(
                                id = "streaming_temp",
                                isUser = false,
                                text = inf.text
                            ),
                            language = language,
                            onOpenBookDetail = onOpenBookDetail
                        )
                    }
                }

                is AiInferenceState.Error -> {
                    item(key = "error_bubble") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CrimsonErrorBg,
                            border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = CrimsonError,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = inf.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CrimsonError
                                    )
                                }
                                if (uiState.lastFailedPrompt != null) {
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = onRetry,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, CrimsonError),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                        modifier = Modifier.testTag("ai_retry_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.retry)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeConciergeCard(
    language: AppLanguage,
    focusedBook: Ebook?,
    catalogSize: Int,
    starterPrompts: List<String>,
    onSelectPrompt: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderBlueTint),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Surface(
                shape = RoundedCornerShape(50),
                color = SoftGoldBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = WarmGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (language == AppLanguage.KN) "Gemini AI ಮಾರ್ಗದರ್ಶಿ" else "Powered by Gemini AI",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepNavy,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = if (focusedBook != null) {
                    if (language == AppLanguage.KN)
                        "\"${focusedBook.localizedTitle(language)}\" ಬಗ್ಗೆ ಏನನ್ನಾದರೂ ಕೇಳಿ"
                    else
                        "Ask anything about \"${focusedBook.localizedTitle(language)}\""
                } else {
                    if (language == AppLanguage.KN)
                        "ನಿಮ್ಮ ಗುರಿಗೆ ಸೂಕ್ತ ಇ-ಬುಕ್ ಹುಡುಕಲು ಸಹಾಯ ಬೇಕೇ?"
                    else
                        "Find the right eBook for your goals"
                },
                style = MaterialTheme.typography.titleMedium,
                color = DeepNavy,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = if (language == AppLanguage.KN)
                    "ನಮ್ಮ ಸ್ಟೋರ್‌ನಲ್ಲಿರುವ $catalogSize ಇ-ಬುಕ್‌ಗಳ ಮಾಹಿತಿಯ ಆಧಾರದ ಮೇಲೆ ಕನ್ನಡ ಅಥವಾ ಇಂಗ್ಲಿಷ್‌ನಲ್ಲಿ ಉತ್ತರ ಪಡೆಯಿರಿ."
                else
                    "Ask for personalized picks from our $catalogSize store editions, topic comparisons, or beginner study plans in English or ಕನ್ನಡ.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                starterPrompts.forEachIndexed { index, prompt ->
                    SuggestionChip(
                        onClick = { onSelectPrompt(prompt) },
                        label = {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepNavy
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = SoftIceBlue
                        ),
                        border = BorderStroke(1.dp, BorderBlueTint),
                        modifier = Modifier.testTag("ai_starter_chip_$index")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    message: AiChatMessage,
    language: AppLanguage,
    onOpenBookDetail: (Ebook) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            color = if (message.isUser) DeepNavy else PureWhite,
            border = if (message.isUser) null else BorderStroke(1.dp, BorderBlueTint),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.isUser) PureWhite else DeepNavy,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
            )
        }

        if (!message.isUser && message.matchedBooks.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                message.matchedBooks.forEach { book ->
                    SuggestionChip(
                        onClick = { onOpenBookDetail(book) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = CobaltBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "${book.localizedTitle(language)} • ₹${book.priceInr}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = DeepNavy,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(containerColor = SoftIceBlue),
                        border = BorderStroke(1.dp, CobaltBlue.copy(alpha = 0.35f))
                    )
                }
            }
        }
    }
}
