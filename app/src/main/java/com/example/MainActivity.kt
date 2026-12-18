package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.data.remote.PaymentVerificationClient
import com.example.data.repository.AuthRepository
import com.example.data.repository.EbookRepository
import com.example.data.repository.OrderRepository
import com.example.data.repository.StoreConfigRepository
import com.example.data.repository.authStateFlow
import com.example.localization.AppLanguage
import com.example.localization.BilingualStrings
import com.example.localization.LanguagePreferences
import com.example.pdf.SecurePdfManager
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.CatalogSearchScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.EbookDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftIceBlue
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.PdfOpenState
import com.example.ui.viewmodel.StoreViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object StoreRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_EXPLORE = "explore"
    const val ROUTE_LIBRARY = "library"
    const val ROUTE_ORDERS = "orders"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_BOOK_DETAIL = "book_detail/{ebookId}"
    const val ROUTE_CHECKOUT = "checkout/{ebookId}"
    const val ROUTE_PDF_READER = "pdf_reader"
    const val ROUTE_SUPPORT = "support"
    const val ROUTE_ADMIN = "admin_dashboard"
    const val ROUTE_AI_ASSISTANT = "ai_assistant"

    fun bookDetail(ebookId: String) = "book_detail/$ebookId"
    fun checkout(ebookId: String) = "checkout/$ebookId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            EbookStoreRoot()
        }
    }
}

@Composable
fun EbookStoreRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languagePreferences = remember(context) { LanguagePreferences(context.applicationContext) }
    val appLanguage by languagePreferences.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
    val strings = BilingualStrings.forLanguage(appLanguage)

    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    EbookStoreThemeWrapper(isKannada = appLanguage == AppLanguage.KN) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                strings = strings,
                currentLanguage = appLanguage,
                onToggleLanguage = {
                    val next = if (appLanguage == AppLanguage.EN) AppLanguage.KN else AppLanguage.EN
                    scope.launch { languagePreferences.setLanguage(next) }
                },
                onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ }
            )
        } else {
            val uid = user.uid
            val email = user.email.orEmpty()
            key(uid) {
                AuthenticatedStoreHost(
                    currentUserId = uid,
                    currentUserEmail = email
                )
            }
        }
    }
}

@Composable
private fun EbookStoreThemeWrapper(
    isKannada: Boolean,
    content: @Composable () -> Unit
) {
    com.example.ui.theme.EbookStoreTheme(isKannada = isKannada, content = content)
}

@Composable
private fun AuthenticatedStoreHost(
    currentUserId: String,
    currentUserEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val storeViewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val paymentClient = PaymentVerificationClient()
                StoreViewModel(
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    authRepository = AuthRepository(db),
                    ebookRepository = EbookRepository(db),
                    orderRepository = OrderRepository(db, paymentClient),
                    configRepository = StoreConfigRepository(db),
                    languagePreferences = LanguagePreferences(app),
                    securePdfManager = SecurePdfManager(app, paymentClient.httpClient())
                )
            }
        }
    )

    val aiAssistantViewModel: AiAssistantViewModel = viewModel(
        key = "ai_$currentUserId"
    )

    val appLanguage by storeViewModel.appLanguage.collectAsStateWithLifecycle()
    val strings = BilingualStrings.forLanguage(appLanguage)
    val isAdmin by storeViewModel.isAdmin.collectAsStateWithLifecycle()
    val ebooksState by storeViewModel.ebooksState.collectAsStateWithLifecycle()
    val filteredEbooks by storeViewModel.filteredEbooks.collectAsStateWithLifecycle()
    val libraryState by storeViewModel.libraryState.collectAsStateWithLifecycle()
    val ordersState by storeViewModel.ordersState.collectAsStateWithLifecycle()
    val ticketsState by storeViewModel.ticketsState.collectAsStateWithLifecycle()
    val userProfile by storeViewModel.userProfile.collectAsStateWithLifecycle()
    val paymentConfig by storeViewModel.paymentConfig.collectAsStateWithLifecycle()
    val searchQuery by storeViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by storeViewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedLanguageFilter by storeViewModel.selectedLanguageFilter.collectAsStateWithLifecycle()
    val activeOrder by storeViewModel.activeOrder.collectAsStateWithLifecycle()
    val checkoutState by storeViewModel.checkoutState.collectAsStateWithLifecycle()
    val pdfOpenState by storeViewModel.pdfOpenState.collectAsStateWithLifecycle()
    val actionMessage by storeViewModel.actionMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            storeViewModel.clearMessage()
        }
    }

    LaunchedEffect(pdfOpenState) {
        when (val state = pdfOpenState) {
            is PdfOpenState.Ready -> {
                if (navController.currentDestination?.route != StoreRoutes.ROUTE_PDF_READER) {
                    navController.navigate(StoreRoutes.ROUTE_PDF_READER)
                }
            }
            is PdfOpenState.Error -> {
                snackbarHostState.showSnackbar(state.message)
                storeViewModel.closePdfReader()
            }
            else -> Unit
        }
    }

    val bottomTabs = listOf(
        BottomNavTab(StoreRoutes.ROUTE_HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
        BottomNavTab(StoreRoutes.ROUTE_EXPLORE, strings.navExplore, Icons.Rounded.Explore, Icons.Outlined.Explore),
        BottomNavTab(StoreRoutes.ROUTE_LIBRARY, strings.navLibrary, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
        BottomNavTab(StoreRoutes.ROUTE_ORDERS, strings.navOrders, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
        BottomNavTab(StoreRoutes.ROUTE_PROFILE, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person)
    )
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    val catalogBooks = (ebooksState as? UiState.Success)?.data ?: emptyList()
    val libraryEntries = (libraryState as? UiState.Success)?.data ?: emptyList()
    val userOrders = (ordersState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = if (showBottomBar) WindowInsets(0, 0, 0, 0) else WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = PureWhite,
                    tonalElevation = 6.dp
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DeepNavy,
                                selectedTextColor = DeepNavy,
                                indicatorColor = SoftIceBlue,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = StoreRoutes.ROUTE_HOME,
                modifier = if (showBottomBar) Modifier.padding(innerPadding) else Modifier.fillMaxSize()
            ) {
                composable(StoreRoutes.ROUTE_HOME) {
                    HomeScreen(
                        ebooksState = ebooksState,
                        libraryEntries = libraryEntries,
                        language = appLanguage,
                        strings = strings,
                        userName = userProfile?.displayName.orEmpty(),
                        onToggleLanguage = { storeViewModel.toggleLanguage() },
                        onOpenSearch = {
                            navController.navigate(StoreRoutes.ROUTE_EXPLORE) {
                                launchSingleTop = true
                            }
                        },
                        onOpenAiAssistant = {
                            aiAssistantViewModel.clearFocusedBook()
                            navController.navigate(StoreRoutes.ROUTE_AI_ASSISTANT) {
                                launchSingleTop = true
                            }
                        },
                        onSelectCategory = { cat ->
                            storeViewModel.selectCategory(cat)
                            navController.navigate(StoreRoutes.ROUTE_EXPLORE) {
                                launchSingleTop = true
                            }
                        },
                        onOpenBookDetail = { book ->
                            navController.navigate(StoreRoutes.bookDetail(book.id))
                        }
                    )
                }

                composable(StoreRoutes.ROUTE_EXPLORE) {
                    CatalogSearchScreen(
                        ebooks = filteredEbooks,
                        libraryEntries = libraryEntries,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        selectedLangFilter = selectedLanguageFilter,
                        language = appLanguage,
                        strings = strings,
                        onSearchQueryChange = storeViewModel::updateSearchQuery,
                        onSelectCategory = storeViewModel::selectCategory,
                        onSelectLangFilter = storeViewModel::selectLanguageFilter,
                        onOpenBookDetail = { book ->
                            navController.navigate(StoreRoutes.bookDetail(book.id))
                        }
                    )
                }

                composable(StoreRoutes.ROUTE_LIBRARY) {
                    LibraryScreen(
                        libraryState = libraryState,
                        catalogBooks = catalogBooks,
                        language = appLanguage,
                        strings = strings,
                        onReadEntry = { entry, book ->
                            storeViewModel.openBookForReading(book, entry.lastOpenedPage.toInt())
                        },
                        onBrowseStore = {
                            navController.navigate(StoreRoutes.ROUTE_EXPLORE)
                        }
                    )
                }

                composable(StoreRoutes.ROUTE_ORDERS) {
                    OrdersScreen(
                        ordersState = ordersState,
                        strings = strings,
                        onRetryVerification = { order ->
                            storeViewModel.selectExistingOrderForVerification(order)
                            navController.navigate(StoreRoutes.checkout(order.ebookId))
                        },
                        onOpenLibrary = {
                            navController.navigate(StoreRoutes.ROUTE_LIBRARY)
                        }
                    )
                }

                composable(StoreRoutes.ROUTE_PROFILE) {
                    ProfileScreen(
                        userProfile = userProfile,
                        userEmail = currentUserEmail,
                        isAdmin = isAdmin,
                        language = appLanguage,
                        strings = strings,
                        onSaveProfile = storeViewModel::saveProfile,
                        onSetLanguage = storeViewModel::setLanguage,
                        onOpenSupport = { navController.navigate(StoreRoutes.ROUTE_SUPPORT) },
                        onOpenOrders = { navController.navigate(StoreRoutes.ROUTE_ORDERS) },
                        onOpenAdminDashboard = {
                            if (isAdmin) navController.navigate(StoreRoutes.ROUTE_ADMIN)
                        },
                        onSignOut = {
                            signOutUser(credentialManager, scope)
                        }
                    )
                }

                composable(
                    route = StoreRoutes.ROUTE_BOOK_DETAIL,
                    arguments = listOf(navArgument("ebookId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val ebookId = backStackEntry.arguments?.getString("ebookId").orEmpty()
                    val ebook = catalogBooks.firstOrNull { it.id == ebookId }
                    val libraryEntry = libraryEntries.firstOrNull { it.ebookId == ebookId }
                    if (ebook != null) {
                        EbookDetailScreen(
                            ebook = ebook,
                            isOwned = libraryEntry != null,
                            language = appLanguage,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onBuyNow = { selectedBook ->
                                storeViewModel.prepareCheckout(selectedBook)
                                navController.navigate(StoreRoutes.checkout(selectedBook.id))
                            },
                            onOpenPdf = { selectedBook ->
                                storeViewModel.openBookForReading(
                                    selectedBook,
                                    libraryEntry?.lastOpenedPage?.toInt() ?: 0
                                )
                            },
                            onAskAiAboutBook = { selectedBook ->
                                aiAssistantViewModel.setFocusedBook(selectedBook)
                                navController.navigate(StoreRoutes.ROUTE_AI_ASSISTANT) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = DeepNavy)
                        }
                    }
                }

                composable(
                    route = StoreRoutes.ROUTE_CHECKOUT,
                    arguments = listOf(navArgument("ebookId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val ebookId = backStackEntry.arguments?.getString("ebookId").orEmpty()
                    val ebook = catalogBooks.firstOrNull { it.id == ebookId }
                    if (ebook != null) {
                        CheckoutScreen(
                            ebook = ebook,
                            activeOrder = activeOrder,
                            checkoutState = checkoutState,
                            paymentConfig = paymentConfig,
                            libraryEntries = libraryEntries,
                            userOrders = userOrders,
                            language = appLanguage,
                            strings = strings,
                            onBack = {
                                storeViewModel.resetCheckoutState()
                                navController.popBackStack()
                            },
                            onSubmitUtr = { utr -> storeViewModel.submitUpiTransactionRef(utr) },
                            onOpenLibrary = {
                                storeViewModel.resetCheckoutState()
                                navController.navigate(StoreRoutes.ROUTE_LIBRARY) {
                                    popUpTo(StoreRoutes.ROUTE_HOME)
                                }
                            },
                            onOpenOrders = {
                                storeViewModel.resetCheckoutState()
                                navController.navigate(StoreRoutes.ROUTE_ORDERS) {
                                    popUpTo(StoreRoutes.ROUTE_HOME)
                                }
                            }
                        )
                    }
                }

                composable(StoreRoutes.ROUTE_PDF_READER) {
                    val state = pdfOpenState
                    if (state is PdfOpenState.Ready) {
                        PdfReaderScreen(
                            ebook = state.ebook,
                            pdfFile = state.file,
                            initialPage = state.initialPage,
                            buyerEmail = currentUserEmail.ifBlank { currentUserId },
                            language = appLanguage,
                            strings = strings,
                            onPageChanged = { page ->
                                storeViewModel.saveReadingProgress(state.ebook.id, page)
                            },
                            onClose = {
                                storeViewModel.closePdfReader()
                                navController.popBackStack()
                            }
                        )
                    }
                }

                composable(StoreRoutes.ROUTE_SUPPORT) {
                    SupportScreen(
                        ticketsState = ticketsState,
                        paymentConfig = paymentConfig,
                        language = appLanguage,
                        strings = strings,
                        onSubmitTicket = storeViewModel::submitSupportTicket,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(StoreRoutes.ROUTE_AI_ASSISTANT) {
                    val aiUiState by aiAssistantViewModel.uiState.collectAsStateWithLifecycle()
                    AiAssistantScreen(
                        uiState = aiUiState,
                        catalogBooks = catalogBooks,
                        language = appLanguage,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                        onSendMessage = { prompt ->
                            aiAssistantViewModel.sendMessage(
                                prompt = prompt,
                                catalogBooks = catalogBooks,
                                language = appLanguage
                            )
                        },
                        onRetry = {
                            aiAssistantViewModel.retryLastMessage(
                                catalogBooks = catalogBooks,
                                language = appLanguage
                            )
                        },
                        onClearChat = { aiAssistantViewModel.clearConversation() },
                        onClearFocusedBook = { aiAssistantViewModel.clearFocusedBook() },
                        onOpenBookDetail = { book ->
                            navController.navigate(StoreRoutes.bookDetail(book.id))
                        }
                    )
                }

                composable(StoreRoutes.ROUTE_ADMIN) {
                    if (isAdmin) {
                        val adminViewModel: AdminViewModel = viewModel(
                            key = "admin_$currentUserId",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(dbId)
                                    AdminViewModel(
                                        ebookRepository = EbookRepository(db),
                                        orderRepository = OrderRepository(db, PaymentVerificationClient()),
                                        configRepository = StoreConfigRepository(db)
                                    )
                                }
                            }
                        )
                        val allBooksState by adminViewModel.allEbooksState.collectAsStateWithLifecycle()
                        val allOrdersState by adminViewModel.allOrdersState.collectAsStateWithLifecycle()
                        val allTicketsState by adminViewModel.allTicketsState.collectAsStateWithLifecycle()
                        val adminConfig by adminViewModel.paymentConfig.collectAsStateWithLifecycle()
                        val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()
                        val adminStatus by adminViewModel.statusMessage.collectAsStateWithLifecycle()

                        AdminDashboardScreen(
                            adminViewModel = adminViewModel,
                            allEbooksState = allBooksState,
                            allOrdersState = allOrdersState,
                            allTicketsState = allTicketsState,
                            paymentConfig = adminConfig,
                            isBusy = isBusy,
                            statusMessage = adminStatus,
                            strings = strings,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }

            if (pdfOpenState is PdfOpenState.Loading) {
                Surface(
                    color = DeepNavy.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PureWhite)
                    }
                }
            }
        }
    }
}
