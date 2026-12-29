package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.CustomerEntity
import com.example.ui.MainViewModel
import com.example.ui.Routes
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.ActivationScreen
import com.example.ui.screens.AddEditCustomerSheet
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PaywallScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.SmartDebtTheme
import kotlinx.coroutines.flow.collectLatest

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
            var showSplash by remember { mutableStateOf(true) }

            SmartDebtTheme(themeMode = settings.themeMode) {
                when {
                    showSplash -> SplashScreen(onFinished = { showSplash = false })
                    settings.isPinEnabled && !isUnlocked -> PinLockScreen(
                        biometricEnabled = settings.biometricEnabled,
                        onVerifyPin = viewModel::verifyPin,
                        onBiometricSuccess = viewModel::unlockWithBiometric
                    )
                    !settings.hasCompletedOnboarding -> OnboardingScreen(
                        onFinish = viewModel::completeOnboarding
                    )
                    else -> SmartDebtAppShell(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun SmartDebtAppShell(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val customers by viewModel.filteredCustomers.collectAsStateWithLifecycle()
    val allCustomers by viewModel.allCustomerSummaries.collectAsStateWithLifecycle()
    val customerCount by viewModel.customerCount.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()

    var showCustomerSheet by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navItems = remember {
        listOf(
            BottomNavItem(Routes.DASHBOARD, "الرئيسية", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
            BottomNavItem(Routes.CUSTOMERS, "العملاء", Icons.Filled.Groups, Icons.Outlined.Groups),
            BottomNavItem(Routes.REPORTS, "التقارير", Icons.Filled.BarChart, Icons.Outlined.BarChart),
            BottomNavItem(Routes.SETTINGS, "الإعدادات", Icons.Filled.Settings, Icons.Outlined.Settings)
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in navItems.map { it.route }

    fun handleAddCustomerRequest() {
        if (viewModel.canAddCustomer()) {
            editingCustomer = null
            showCustomerSheet = true
        } else {
            navController.navigate(Routes.PAYWALL)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (currentRoute != item.route) {
                                    navController.navigate(item.route) {
                                        popUpTo(Routes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag("nav_${item.route}"),
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { scaffoldPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = scaffoldPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD
            ) {
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        metrics = metrics,
                        settings = settings,
                        onAddCustomerClick = ::handleAddCustomerRequest,
                        onOpenCustomers = {
                            navController.navigate(Routes.CUSTOMERS) {
                                popUpTo(Routes.DASHBOARD) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenCustomerDetail = { id -> navController.navigate(Routes.customerDetail(id)) },
                        onOpenReports = {
                            navController.navigate(Routes.REPORTS) {
                                popUpTo(Routes.DASHBOARD) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenPaywall = { navController.navigate(Routes.PAYWALL) }
                    )
                }

                composable(Routes.CUSTOMERS) {
                    CustomersScreen(
                        customers = customers,
                        totalCustomerCount = customerCount,
                        searchQuery = searchQuery,
                        selectedFilter = selectedFilter,
                        settings = settings,
                        onSearchChange = viewModel::setSearchQuery,
                        onFilterChange = viewModel::setFilter,
                        onAddCustomerClick = ::handleAddCustomerRequest,
                        onCustomerClick = { id -> navController.navigate(Routes.customerDetail(id)) },
                        onWhatsAppClick = viewModel::sendWhatsAppReminder,
                        onOpenPaywall = { navController.navigate(Routes.PAYWALL) }
                    )
                }

                composable(Routes.REPORTS) {
                    ReportsScreen(
                        metrics = metrics,
                        overdueCustomers = allCustomers.filter { it.isOverdue }.sortedByDescending { it.overdueAmount },
                        settings = settings,
                        onCustomerClick = { id -> navController.navigate(Routes.customerDetail(id)) },
                        onExportExcel = viewModel::shareExcelExport,
                        onOpenBackup = { navController.navigate(Routes.BACKUP) },
                        onOpenPaywall = { navController.navigate(Routes.PAYWALL) }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        customerCount = customerCount,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSaveShopInfo = viewModel::setShopInfo,
                        onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                        onSetPin = viewModel::setPin,
                        onClearPin = viewModel::clearPin,
                        onSetBiometricEnabled = viewModel::setBiometricEnabled,
                        onOpenPaywall = { navController.navigate(Routes.PAYWALL) },
                        onOpenActivation = { navController.navigate(Routes.ACTIVATION) },
                        onOpenBackup = { navController.navigate(Routes.BACKUP) },
                        onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                        onOpenAbout = { navController.navigate(Routes.ABOUT) }
                    )
                }

                composable(
                    route = Routes.CUSTOMER_DETAIL,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                ) { entry ->
                    val customerId = entry.arguments?.getLong("customerId") ?: return@composable
                    val detailFlow = remember(customerId) { viewModel.observeCustomerDetail(customerId) }
                    val detail by detailFlow.collectAsStateWithLifecycle()
                    CustomerDetailScreen(
                        detail = detail,
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onEditCustomer = { c ->
                            editingCustomer = c
                            showCustomerSheet = true
                        },
                        onDeleteCustomer = { c ->
                            viewModel.deleteCustomer(c) { navController.popBackStack() }
                        },
                        onAddDebt = { items, manual, due, notes ->
                            viewModel.addDebt(customerId, items, manual, due, notes)
                        },
                        onDeleteDebt = viewModel::deleteDebt,
                        onRecordPayment = { amount, method, note ->
                            viewModel.recordPayment(customerId, amount, method, note)
                        },
                        onDeletePayment = viewModel::deletePayment,
                        onSendWhatsApp = viewModel::sendWhatsAppReminderForDetail,
                        onShareStatement = viewModel::shareCustomerStatement,
                        onExportPdf = { d ->
                            if (settings.isPremiumActive) viewModel.exportPdf(d)
                            else navController.navigate(Routes.PAYWALL)
                        },
                        onOpenPaywall = { navController.navigate(Routes.PAYWALL) }
                    )
                }

                composable(Routes.PAYWALL) {
                    PaywallScreen(
                        settings = settings,
                        customerCount = customerCount,
                        billingState = billingState,
                        onBack = { navController.popBackStack() },
                        onPurchase = viewModel::launchPurchase,
                        onRestorePurchases = viewModel::restorePurchases,
                        onRedeemCode = { code ->
                            viewModel.redeemActivationCode(code) {
                                navController.popBackStack()
                            }
                        }
                    )
                }

                composable(Routes.ACTIVATION) {
                    ActivationScreen(
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onRedeemCode = { code ->
                            viewModel.redeemActivationCode(code)
                        }
                    )
                }

                composable(Routes.BACKUP) {
                    BackupScreen(
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        buildJsonBackup = viewModel::buildJsonBackup,
                        buildExcelBackup = viewModel::buildExcelBackup,
                        onSaveToUri = viewModel::saveTextToUri,
                        onRestoreFromUri = viewModel::restoreJsonFromUri,
                        onShareJsonBackup = viewModel::shareJsonBackup,
                        onShareExcelExport = viewModel::shareExcelExport,
                        onOpenPaywall = { navController.navigate(Routes.PAYWALL) }
                    )
                }

                composable(Routes.PRIVACY) {
                    PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.ABOUT) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }

    if (showCustomerSheet) {
        AddEditCustomerSheet(
            existing = editingCustomer,
            onDismiss = { showCustomerSheet = false },
            onSave = { name, phone, photoUri, address, type, notes ->
                val isNew = editingCustomer == null
                viewModel.saveCustomer(
                    existing = editingCustomer,
                    name = name,
                    phone = phone,
                    photoUri = photoUri,
                    address = address,
                    type = type,
                    notes = notes,
                    onSaved = { id ->
                        showCustomerSheet = false
                        if (isNew) {
                            navController.navigate(Routes.customerDetail(id))
                        }
                    },
                    onLimitReached = {
                        showCustomerSheet = false
                        navController.navigate(Routes.PAYWALL)
                    }
                )
            }
        )
    }
}
