package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Ebook
import com.example.data.model.EbookCategory
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.StorePaymentConfig
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
import com.example.localization.AppStrings
import com.example.ui.components.EbookCoverImage
import com.example.ui.components.OrderStatusBadge
import com.example.ui.theme.BorderBlueTint
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MistSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarmGold
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.KannadaDraftUiState
import com.example.ui.viewmodel.UiState

@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    allEbooksState: UiState<List<Ebook>>,
    allOrdersState: UiState<List<Order>>,
    allTicketsState: UiState<List<SupportTicket>>,
    paymentConfig: StorePaymentConfig,
    isBusy: Boolean,
    statusMessage: String?,
    strings: AppStrings,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingBook by remember { mutableStateOf<Ebook?>(null) }
    var showBookDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearMessage()
        }
    }

    val ebooks = (allEbooksState as? UiState.Success)?.data ?: emptyList()
    val orders = (allOrdersState as? UiState.Success)?.data ?: emptyList()
    val tickets = (allTicketsState as? UiState.Success)?.data ?: emptyList()

    val pendingCount = orders.count { it.statusEnum() == OrderStatus.PENDING_VERIFICATION }
    val verifiedRevenue = orders.filter { it.statusEnum() == OrderStatus.VERIFIED }.sumOf { it.amountInr }

    Scaffold(
        containerColor = MistSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.background(DeepNavy)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = PureWhite
                        )
                    }
                    Text(
                        text = strings.adminDashboardTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (isBusy) {
                    LinearProgressIndicator(
                        color = WarmGold,
                        trackColor = DeepNavy,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Analytics Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PureWhite)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminStatPill("eBooks", "${ebooks.size}", Modifier.weight(1f))
                AdminStatPill("Pending", "$pendingCount", Modifier.weight(1f))
                AdminStatPill("Verified", "₹$verifiedRevenue", Modifier.weight(1f))
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = PureWhite,
                contentColor = DeepNavy
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("${strings.adminTabOrders} ($pendingCount)") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.adminTabBooks) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.adminTabSettings) }
                )
            }

            when (selectedTab) {
                0 -> AdminOrdersTab(
                    orders = orders,
                    strings = strings,
                    onVerify = { adminViewModel.verifyAndDeliverOrder(it) },
                    onReject = { orderId -> adminViewModel.rejectOrder(orderId, "UTR mismatch / unverified") }
                )
                1 -> AdminBooksTab(
                    ebooks = ebooks,
                    strings = strings,
                    onSeedCatalog = { adminViewModel.seedCatalog() },
                    onAddNew = {
                        editingBook = null
                        showBookDialog = true
                    },
                    onEdit = {
                        editingBook = it
                        showBookDialog = true
                    },
                    onDelete = { adminViewModel.deleteEbook(it.id) }
                )
                2 -> AdminConfigAndSupportTab(
                    paymentConfig = paymentConfig,
                    tickets = tickets,
                    onSaveConfig = { upi, name, url, email, phone ->
                        adminViewModel.savePaymentConfig(upi, name, url, email, phone)
                    },
                    onReplyTicket = { ticketId, status, reply ->
                        adminViewModel.replyTicket(ticketId, status, reply)
                    }
                )
            }
        }
    }

    if (showBookDialog) {
        val draftState by adminViewModel.kannadaDraftState.collectAsStateWithLifecycle()
        AdminEbookEditorDialog(
            initialBook = editingBook,
            kannadaDraftState = draftState,
            strings = strings,
            onGenerateKannadaDraft = { tEn, dEn ->
                adminViewModel.generateKannadaDraft(tEn, dEn)
            },
            onConsumeDraft = { adminViewModel.clearKannadaDraftState() },
            onDismiss = {
                adminViewModel.clearKannadaDraftState()
                showBookDialog = false
            },
            onSave = { existingId, titleEn, titleKn, author, category, descEn, descKn, price, origPrice, langTag, pages, sizeLabel, coverKey, prevEn, prevKn, featured, published, pdfType, pdfUrl ->
                adminViewModel.clearKannadaDraftState()
                adminViewModel.saveEbook(
                    existingId, titleEn, titleKn, author, category, descEn, descKn,
                    price, origPrice, langTag, pages, sizeLabel, coverKey, prevEn, prevKn,
                    featured, published, pdfType, pdfUrl
                )
                showBookDialog = false
            }
        )
    }
}

@Composable
private fun AdminStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SoftIceBlue,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = CobaltBlue)
        }
    }
}

@Composable
private fun AdminOrdersTab(
    orders: List<Order>,
    strings: AppStrings,
    onVerify: (Order) -> Unit,
    onReject: (String) -> Unit
) {
    if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("No orders placed yet.", color = DeepNavy)
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(orders, key = { it.id }) { order ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderBlueTint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OrderStatusBadge(order.statusEnum(), strings)
                            Text("₹${order.amountInr}", style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(order.ebookTitle, style = MaterialTheme.typography.titleSmall, color = DeepNavy)
                        Text("Buyer: ${order.userEmail}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "UTR: ${order.upiTransactionRef.ifBlank { "Not submitted yet" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CobaltBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (order.statusEnum() == OrderStatus.PENDING_VERIFICATION) {
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onVerify(order) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                                    modifier = Modifier.weight(1f).testTag("admin_verify_order_${order.id}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(strings.approveAndDeliver, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onReject(order.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CrimsonError)
                                ) {
                                    Text(strings.rejectOrder, color = CrimsonError, style = MaterialTheme.typography.labelMedium)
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
private fun AdminBooksTab(
    ebooks: List<Ebook>,
    strings: AppStrings,
    onSeedCatalog: () -> Unit,
    onAddNew: () -> Unit,
    onEdit: (Ebook) -> Unit,
    onDelete: (Ebook) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddNew,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                    modifier = Modifier.weight(1f).testTag("admin_add_ebook_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.addNewEbook)
                }
                if (ebooks.isEmpty()) {
                    OutlinedButton(
                        onClick = onSeedCatalog,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(strings.seedCatalogBtn, color = DeepNavy)
                    }
                }
            }
        }

        items(ebooks, key = { it.id }) { book ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderBlueTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EbookCoverImage(
                        coverImageKey = book.coverImageKey,
                        contentDescription = book.titleEn,
                        modifier = Modifier.width(58.dp).height(78.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(book.titleEn, style = MaterialTheme.typography.titleSmall, color = DeepNavy)
                        Text("${book.author} • ₹${book.priceInr}", style = MaterialTheme.typography.bodySmall, color = CobaltBlue)
                        Text(
                            text = if (book.published) "Published" else "Draft",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (book.published) VerifiedEmerald else CrimsonError
                        )
                    }
                    IconButton(onClick = { onEdit(book) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = DeepNavy)
                    }
                    IconButton(onClick = { onDelete(book) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = CrimsonError)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminConfigAndSupportTab(
    paymentConfig: StorePaymentConfig,
    tickets: List<SupportTicket>,
    onSaveConfig: (String, String, String, String, String) -> Unit,
    onReplyTicket: (String, TicketStatus, String) -> Unit
) {
    var merchantUpi by remember(paymentConfig.merchantUpiId) { mutableStateOf(paymentConfig.merchantUpiId) }
    var merchantName by remember(paymentConfig.merchantName) { mutableStateOf(paymentConfig.merchantName) }
    var webhookUrl by remember(paymentConfig.verificationEndpointUrl) { mutableStateOf(paymentConfig.verificationEndpointUrl) }
    var supportEmail by remember(paymentConfig.supportEmail) { mutableStateOf(paymentConfig.supportEmail) }
    var supportPhone by remember(paymentConfig.supportPhone) { mutableStateOf(paymentConfig.supportPhone) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, BorderBlueTint),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("UPI & Backend Verification Config", style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = merchantUpi,
                    onValueChange = { merchantUpi = it },
                    label = { Text("Merchant UPI ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = merchantName,
                    onValueChange = { merchantName = it },
                    label = { Text("Merchant Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = webhookUrl,
                    onValueChange = { webhookUrl = it },
                    label = { Text("Backend Verification Endpoint (HTTPS)") },
                    placeholder = { Text("https://api.yourdomain.com/verify-upi-payment") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = supportEmail,
                    onValueChange = { supportEmail = it },
                    label = { Text("Support Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = supportPhone,
                    onValueChange = { supportPhone = it },
                    label = { Text("Support Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveConfig(merchantUpi, merchantName, webhookUrl, supportEmail, supportPhone) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Store Config", fontWeight = FontWeight.Bold)
                }
            }
        }

        Text("Customer Support Tickets (${tickets.size})", style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
        tickets.forEach { ticket ->
            var replyText by remember(ticket.id) { mutableStateOf(ticket.adminReply.orEmpty()) }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderBlueTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${ticket.subject} • ${ticket.status}", style = MaterialTheme.typography.titleSmall, color = DeepNavy)
                    Text("From: ${ticket.userEmail}", style = MaterialTheme.typography.labelSmall, color = CobaltBlue)
                    Text(ticket.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { Text("Admin Reply") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onReplyTicket(ticket.id, TicketStatus.RESOLVED, replyText) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald)
                    ) {
                        Text("Send Reply & Resolve")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEbookEditorDialog(
    initialBook: Ebook?,
    kannadaDraftState: KannadaDraftUiState,
    strings: AppStrings,
    onGenerateKannadaDraft: (titleEn: String, descEn: String) -> Unit,
    onConsumeDraft: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        titleEn: String,
        titleKn: String,
        author: String,
        category: EbookCategory,
        descEn: String,
        descKn: String,
        priceInr: Long,
        origPriceInr: Long,
        langTag: String,
        pages: Long,
        sizeLabel: String,
        coverKey: String,
        prevEn: String,
        prevKn: String,
        featured: Boolean,
        published: Boolean,
        pdfSourceType: String,
        pdfUrl: String
    ) -> Unit
) {
    var titleEn by remember { mutableStateOf(initialBook?.titleEn.orEmpty()) }
    var titleKn by remember { mutableStateOf(initialBook?.titleKn.orEmpty()) }
    var author by remember { mutableStateOf(initialBook?.author.orEmpty()) }
    var category by remember { mutableStateOf(initialBook?.categoryEnum() ?: EbookCategory.DIGITAL_MARKETING) }
    var descEn by remember { mutableStateOf(initialBook?.descriptionEn.orEmpty()) }
    var descKn by remember { mutableStateOf(initialBook?.descriptionKn.orEmpty()) }
    var prevKn by remember { mutableStateOf(initialBook?.previewTextKn.orEmpty()) }
    var priceStr by remember { mutableStateOf(initialBook?.priceInr?.toString() ?: "249") }
    var origPriceStr by remember { mutableStateOf(initialBook?.originalPriceInr?.toString() ?: "499") }
    var langTag by remember { mutableStateOf(initialBook?.languageTag ?: "EN_KN") }
    var pagesStr by remember { mutableStateOf(initialBook?.pageCount?.toString() ?: "120") }
    var sizeLabel by remember { mutableStateOf(initialBook?.fileSizeLabel ?: "3.5 MB") }
    var coverKey by remember { mutableStateOf(initialBook?.coverImageKey ?: "res:cover_marketing") }
    var pdfUrl by remember { mutableStateOf("") }
    var pdfType by remember { mutableStateOf("BUNDLED_PRO_PDF") }
    var featured by remember { mutableStateOf(initialBook?.featured ?: false) }
    var published by remember { mutableStateOf(initialBook?.published ?: true) }

    LaunchedEffect(kannadaDraftState) {
        if (kannadaDraftState is KannadaDraftUiState.Success) {
            titleKn = kannadaDraftState.draft.titleKn
            descKn = kannadaDraftState.draft.descriptionKn
            prevKn = kannadaDraftState.draft.previewKn
            onConsumeDraft()
        }
    }

    // Zero-permission Photo Picker for cover image
    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coverKey = uri.toString()
        }
    }

    // Zero-permission Document Picker for PDF file
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pdfUrl = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialBook == null) strings.addNewEbook else strings.editEbook, color = DeepNavy) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (English)") }, singleLine = true)
                OutlinedTextField(value = titleKn, onValueChange = { titleKn = it }, label = { Text("Title (Kannada)") }, singleLine = true)
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true)

                Text("Category", style = MaterialTheme.typography.labelMedium, color = DeepNavy)
                EbookCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            if (coverKey.startsWith("res:")) {
                                coverKey = when (cat) {
                                    EbookCategory.DIGITAL_MARKETING -> "res:cover_marketing"
                                    EbookCategory.ONLINE_EARNING -> "res:cover_earning"
                                    EbookCategory.BUSINESS_IDEAS -> "res:cover_business"
                                    EbookCategory.DESIGN_SELLING_GUIDES -> "res:cover_design"
                                }
                            }
                        },
                        label = { Text(cat.label(strings)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DeepNavy, selectedLabelColor = PureWhite)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it.filter(Char::isDigit) },
                        label = { Text("Price ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = origPriceStr,
                        onValueChange = { origPriceStr = it.filter(Char::isDigit) },
                        label = { Text("MRP ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pagesStr,
                        onValueChange = { pagesStr = it.filter(Char::isDigit) },
                        label = { Text("Pages") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sizeLabel,
                        onValueChange = { sizeLabel = it },
                        label = { Text("PDF Size") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Description (EN)") }, minLines = 2)

                OutlinedButton(
                    onClick = { onGenerateKannadaDraft(titleEn, descEn) },
                    enabled = kannadaDraftState !is KannadaDraftUiState.Loading && titleEn.isNotBlank() && descEn.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_ai_translate_kn_button")
                ) {
                    if (kannadaDraftState is KannadaDraftUiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = DeepNavy)
                        Spacer(Modifier.width(8.dp))
                        Text("Generating ಕನ್ನಡ...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CobaltBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.aiGenerateKannadaBtn, color = DeepNavy)
                    }
                }
                if (kannadaDraftState is KannadaDraftUiState.Error) {
                    Text(
                        text = kannadaDraftState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonError
                    )
                }

                OutlinedTextField(value = descKn, onValueChange = { descKn = it }, label = { Text("Description (KN)") }, minLines = 2)

                OutlinedButton(
                    onClick = {
                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Cover Image (Photo Picker)")
                }

                OutlinedTextField(
                    value = pdfUrl,
                    onValueChange = {
                        pdfUrl = it
                        pdfType = if (it.trim().startsWith("https://")) "HTTPS_URL" else "BUNDLED_PRO_PDF"
                    },
                    label = { Text("Secure PDF HTTPS URL (or pick file)") },
                    singleLine = true
                )

                OutlinedButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Local PDF File")
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Featured on Home")
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Published in Store")
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceStr.toLongOrNull() ?: 199L
                    val orig = (origPriceStr.toLongOrNull() ?: price).coerceAtLeast(price)
                    val pages = pagesStr.toLongOrNull() ?: 100L
                    onSave(
                        initialBook?.id,
                        titleEn,
                        titleKn.ifBlank { titleEn },
                        author.ifBlank { "E-BOOK Editorial" },
                        category,
                        descEn,
                        descKn.ifBlank { descEn },
                        price,
                        orig,
                        langTag,
                        pages,
                        sizeLabel,
                        coverKey,
                        initialBook?.previewTextEn ?: descEn.take(240),
                        prevKn.ifBlank { descKn.take(240) },
                        featured,
                        published,
                        pdfType,
                        pdfUrl
                    )
                },
                enabled = titleEn.isNotBlank() && descEn.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
