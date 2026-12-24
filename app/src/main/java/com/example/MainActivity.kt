package com.example

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppScreen
import com.example.data.NimbaRepository
import com.example.data.PreferencesStore
import com.example.data.signOutSecurely
import com.example.ui.NimbaViewModel
import com.example.ui.components.PinUnlockDialog
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EmployeesScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SalesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SuppliersScreen
import com.example.ui.screens.TransfersScreen
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.NimbaStockProTheme
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueLight
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NimbaStockProTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            NimbaMainScaffold(currentUserId = uid)
        }
    }
}

private data class NavTab(
    val screen: AppScreen,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NimbaMainScaffold(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: NimbaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                NimbaViewModel(
                    repository = NimbaRepository(db),
                    prefs = PreferencesStore(app.applicationContext),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var openScannerOnProducts by remember { mutableStateOf(false) }
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Live connectivity monitoring
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val active = cm?.getNetworkCapabilities(cm.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        viewModel.setOnlineStatus(active)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { viewModel.setOnlineStatus(true) }
            override fun onLost(network: Network) { viewModel.setOnlineStatus(false) }
        }
        cm?.registerDefaultNetworkCallback(callback)
        onDispose {
            try { cm?.unregisterNetworkCallback(callback) } catch (_: Exception) {}
        }
    }

    // Auto-logout inactivity check
    LaunchedEffect(state.autoLogoutMinutes, lastInteractionMs) {
        val mins = state.autoLogoutMinutes
        if (mins > 0) {
            delay(mins * 60_000L)
            if (System.currentTimeMillis() - lastInteractionMs >= mins * 60_000L) {
                signOutSecurely(
                    credentialManager = credentialManager,
                    scope = scope,
                    beforeSignOut = { viewModel.recordLogoutEvent() }
                )
            }
        }
    }

    // Snackbar messages
    LaunchedEffect(state.snackbarMessage, state.errorMessage) {
        val msg = state.snackbarMessage ?: state.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val primaryTabs = listOf(
        NavTab(AppScreen.DASHBOARD, "Accueil", Icons.Outlined.Dashboard, Icons.Filled.Dashboard),
        NavTab(AppScreen.PRODUCTS, "Produits", Icons.Outlined.Inventory2, Icons.Filled.Inventory2),
        NavTab(AppScreen.SALES, "Ventes", Icons.Outlined.PointOfSale, Icons.Filled.PointOfSale),
        NavTab(AppScreen.ALERTS, "Alertes", Icons.Outlined.Notifications, Icons.Filled.Notifications),
        NavTab(AppScreen.MORE, "Plus", Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz)
    )
    val isPrimaryScreen = primaryTabs.any { it.screen == state.currentScreen }

    if (!isPrimaryScreen || state.currentScreen != AppScreen.DASHBOARD) {
        BackHandler {
            viewModel.navigateBack()
        }
    }

    if (state.isLoadingOrg) {
        Box(
            modifier = Modifier.fillMaxSize().background(PureWhite),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = RoyalBlue)
                Text(
                    "Chargement de Nimba StockPro...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NavyBlue,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent()
                        lastInteractionMs = System.currentTimeMillis()
                    }
                }
            }
    ) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!isPrimaryScreen) {
                    TopAppBar(
                        title = { Text(state.currentScreen.label, fontWeight = FontWeight.Bold, color = PureWhite) },
                        navigationIcon = {
                            IconButton(onClick = { viewModel.navigateBack() }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = PureWhite)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyBlue)
                    )
                }
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(containerColor = NavyBlue, contentColor = PureWhite) {
                        primaryTabs.forEach { tab ->
                            val selected = state.currentScreen == tab.screen ||
                                (tab.screen == AppScreen.MORE && !isPrimaryScreen)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(tab.screen) },
                                icon = {
                                    if (tab.screen == AppScreen.ALERTS && state.alerts.isNotEmpty()) {
                                        BadgedBox(badge = {
                                            Badge(containerColor = SkyBlueLight, contentColor = NavyBlue) {
                                                Text(state.alerts.size.coerceAtMost(99).toString())
                                            }
                                        }) {
                                            Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.screen.name.lowercase()}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NavyBlue,
                                    selectedTextColor = PureWhite,
                                    unselectedIconColor = SkyBlueLight,
                                    unselectedTextColor = SkyBlueLight,
                                    indicatorColor = PureWhite
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(containerColor = NavyBlue, contentColor = PureWhite) {
                        primaryTabs.forEach { tab ->
                            val selected = state.currentScreen == tab.screen ||
                                (tab.screen == AppScreen.MORE && !isPrimaryScreen)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(tab.screen) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NavyBlue,
                                    selectedTextColor = PureWhite,
                                    unselectedIconColor = SkyBlueLight,
                                    unselectedTextColor = SkyBlueLight,
                                    indicatorColor = PureWhite
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 1200.dp)) {
                        when (state.currentScreen) {
                            AppScreen.DASHBOARD -> DashboardScreen(
                                state = state,
                                onSelectBoutique = viewModel::selectBoutique,
                                onNavigate = viewModel::navigateTo,
                                onQuickScan = {
                                    openScannerOnProducts = true
                                    viewModel.navigateTo(AppScreen.PRODUCTS)
                                }
                            )
                            AppScreen.PRODUCTS -> ProductsScreen(
                                state = state,
                                onSelectBoutique = viewModel::selectBoutique,
                                onSaveProduct = viewModel::saveProduct,
                                onDeleteProduct = viewModel::deleteProduct,
                                openScannerOnStart = openScannerOnProducts,
                                onScannerConsumed = { openScannerOnProducts = false }
                            )
                            AppScreen.SALES -> SalesScreen(
                                state = state,
                                isOwner = viewModel.isOwner,
                                onSelectBoutique = viewModel::selectBoutique,
                                onAddToCart = viewModel::addToCart,
                                onUpdateQty = viewModel::updateCartQty,
                                onUpdatePrice = viewModel::updateCartPrice,
                                onClearCart = viewModel::clearCart,
                                onSubmitSale = viewModel::submitSale,
                                onCancelSale = viewModel::cancelSale,
                                onDismissReceipt = viewModel::clearLastReceipt,
                                onPostMessage = viewModel::postMessage
                            )
                            AppScreen.ALERTS -> AlertsScreen(
                                state = state,
                                onSelectBoutique = viewModel::selectBoutique,
                                onNavigate = viewModel::navigateTo
                            )
                            AppScreen.MORE -> MoreHubScreen(
                                state = state,
                                onNavigate = viewModel::navigateTo
                            )
                            AppScreen.TRANSFERS -> TransfersScreen(
                                state = state,
                                isOwner = viewModel.isOwner,
                                onRequestTransfer = viewModel::requestTransfer,
                                onValidateTransfer = viewModel::validateTransfer
                            )
                            AppScreen.SUPPLIERS -> SuppliersScreen(
                                state = state,
                                onSaveSupplier = viewModel::saveSupplier,
                                onPayDebt = viewModel::paySupplierDebt,
                                onRecordPurchase = viewModel::recordPurchase
                            )
                            AppScreen.EXPENSES -> ExpensesScreen(
                                state = state,
                                onSelectBoutique = viewModel::selectBoutique,
                                onAddExpense = viewModel::addExpense
                            )
                            AppScreen.EMPLOYEES -> EmployeesScreen(
                                state = state,
                                onSaveEmployee = viewModel::saveEmployee
                            )
                            AppScreen.INVENTORY -> InventoryScreen(
                                state = state,
                                onRecordCount = viewModel::recordInventoryCount
                            )
                            AppScreen.REPORTS -> ReportsScreen(
                                state = state,
                                onSelectBoutique = viewModel::selectBoutique,
                                onPostMessage = viewModel::postMessage
                            )
                            AppScreen.CUSTOMERS -> CustomersScreen(
                                state = state,
                                onRecordPayment = viewModel::recordCustomerPayment
                            )
                            AppScreen.SETTINGS -> SettingsScreen(
                                state = state,
                                onSaveSettings = viewModel::saveSettings,
                                onUpdatePin = viewModel::updateOwnerPin,
                                onSignOut = {
                                    signOutSecurely(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        beforeSignOut = { viewModel.recordLogoutEvent() }
                                    )
                                },
                                onPostMessage = viewModel::postMessage
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showPinUnlockFor != null) {
        PinUnlockDialog(
            onVerify = viewModel::verifyAndUnlockOwner,
            onDismiss = viewModel::dismissPinDialog
        )
    }
}
