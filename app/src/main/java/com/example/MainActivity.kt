package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.KdsStatus
import com.example.data.repository.CafeRepository
import com.example.ui.AdvisorUiState
import com.example.ui.CafeViewModel
import com.example.ui.VoiceUiState
import com.example.ui.components.FloatingVoiceWaveButton
import com.example.ui.components.LiveHudBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CloudAndHardwareHubSheet
import com.example.ui.screens.CreditDebtScreen
import com.example.ui.screens.InventoryVisionScreen
import com.example.ui.screens.KdsScreen
import com.example.ui.screens.LiveCameraScannerOverlay
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ProactiveAdvisorDialog
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ShiftStaffSheet
import com.example.ui.screens.ThemeCustomizerSheet
import com.example.ui.screens.VoiceManagerSheet
import com.example.ui.theme.AppBackgroundStyle
import com.example.ui.theme.AppIconVariant
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.FutureCafeTheme
import com.example.ui.theme.LocalThemeSettings
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThemePreferencesRepository
import com.example.ui.theme.ThemeSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class CafeTab(
    val titleArabic: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    POS("الكاشير", Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale),
    KDS("المطبخ", Icons.Filled.RestaurantMenu, Icons.Outlined.RestaurantMenu),
    INVENTORY("المخزون", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    CREDIT("الآجل", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    REPORTS("التقارير", Icons.Filled.BarChart, Icons.Outlined.BarChart)
}

private fun observeAuthState(auth: FirebaseAuth): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or ViewModel creation
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val themeRepo = remember { ThemePreferencesRepository(applicationContext) }
            val themeSettings by themeRepo.themeSettings.collectAsStateWithLifecycle(initialValue = ThemeSettings())
            val currentUser by remember { observeAuthState(Firebase.auth) }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            FutureCafeTheme(themeSettings = themeSettings) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(onAuthSuccess = {})
                } else {
                    key(user.uid) {
                        val appViewModel: CafeViewModel = viewModel(
                            key = user.uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    CafeViewModel(app, CloudSyncRepository(db), user.uid)
                                }
                            }
                        )
                        FutureCafeOsApp(viewModel = appViewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun FutureCafeOsApp(
    viewModel: CafeViewModel
) {
    val context = LocalContext.current
    val menuItems by viewModel.menuItems.collectAsStateWithLifecycle()
    val inventoryItems by viewModel.inventoryItems.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val withdrawals by viewModel.withdrawals.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val staffMembers by viewModel.staffMembers.collectAsStateWithLifecycle()
    val activeStaff by viewModel.activeStaff.collectAsStateWithLifecycle()
    val openShift by viewModel.openShift.collectAsStateWithLifecycle()
    val activeShiftStats by viewModel.activeShiftStats.collectAsStateWithLifecycle()
    val shifts by viewModel.shifts.collectAsStateWithLifecycle()
    val isClosingShift by viewModel.isClosingShift.collectAsStateWithLifecycle()
    val heldOrders by viewModel.heldOrders.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val cartEntries by viewModel.cartEntries.collectAsStateWithLifecycle()
    val orderType by viewModel.orderType.collectAsStateWithLifecycle()
    val selectedTable by viewModel.selectedTable.collectAsStateWithLifecycle()
    val discountLyd by viewModel.discountLyd.collectAsStateWithLifecycle()
    val selectedOrderCustomer by viewModel.selectedOrderCustomer.collectAsStateWithLifecycle()
    val redeemPointsForOrder by viewModel.redeemPointsForOrder.collectAsStateWithLifecycle()
    val lastReceipt by viewModel.lastReceipt.collectAsStateWithLifecycle()
    val hudMetrics by viewModel.hudMetrics.collectAsStateWithLifecycle()
    val visionState by viewModel.visionState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val advisorState by viewModel.advisorState.collectAsStateWithLifecycle()
    val statusToast by viewModel.statusToast.collectAsStateWithLifecycle()
    val kdsSoundEnabled by viewModel.kdsSoundEnabled.collectAsStateWithLifecycle()

    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val activeBranch by viewModel.activeBranch.collectAsStateWithLifecycle()
    val cloudOrders by viewModel.cloudOrders.collectAsStateWithLifecycle()
    val isSyncingCloud by viewModel.isSyncingCloud.collectAsStateWithLifecycle()
    val pairedPrinters by viewModel.pairedPrinters.collectAsStateWithLifecycle()
    val selectedPrinterAddress by viewModel.selectedPrinterAddress.collectAsStateWithLifecycle()

    val todayActiveKdsCount = remember(orders) {
        val start = CafeRepository.startOfTodayMillis()
        orders.count {
            it.timestamp >= start &&
                (it.kdsStatus == KdsStatus.PENDING.name || it.kdsStatus == KdsStatus.PREPARING.name)
        }
    }

    val isVoiceListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceController.rmsLevel.collectAsStateWithLifecycle()
    val partialText by viewModel.voiceController.partialText.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(CafeTab.POS) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showAdvisorDialog by remember { mutableStateOf(false) }
    var showCameraScanner by remember { mutableStateOf(false) }
    var showThemeCustomizer by remember { mutableStateOf(false) }
    var showShiftStaffSheet by remember { mutableStateOf(false) }
    var showCloudHub by remember { mutableStateOf(false) }

    val themeSettings = LocalThemeSettings.current
    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusToast) {
        statusToast?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusToast()
        }
    }

    if (currentTab != CafeTab.POS) {
        BackHandler {
            currentTab = CafeTab.POS
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        // User-selectable luxury wallpaper & dynamic background style
        DynamicAppBackground(
            style = themeSettings.backgroundStyle,
            primaryAccent = primaryAccent,
            secondaryAccent = secondaryAccent
        )

        Scaffold(
            containerColor = OledBlack.copy(alpha = 0.0f),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = DeepSpaceSurface,
                        contentColor = NeonCyan
                    )
                }
            },
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(OledBlack.copy(alpha = 0.92f), OledBlack.copy(alpha = 0.65f))
                            )
                        )
                        .statusBarsPadding()
                        .padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "كافيه المستقبل OS",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = primaryAccent,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeBranch.name,
                                style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { showCloudHub = true },
                                shape = themeSettings.resolveIconContainerShape(),
                                color = DeepSpaceSurface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    NeonEmerald.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier.testTag("open_cloud_hub_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = "السحابة والطابعات وQR",
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "السحابة",
                                        style = MaterialTheme.typography.labelLarge.copy(color = NeonEmerald)
                                    )
                                }
                            }

                            Surface(
                                onClick = { showThemeCustomizer = true },
                                shape = themeSettings.resolveIconContainerShape(),
                                color = DeepSpaceSurface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    primaryAccent.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier.testTag("open_theme_customizer_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Palette,
                                        contentDescription = "تخصيص الألوان والأيقونات",
                                        tint = primaryAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "المظهر",
                                        style = MaterialTheme.typography.labelLarge.copy(color = primaryAccent)
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    currentTab = if (currentTab == CafeTab.KDS) CafeTab.POS else CafeTab.KDS
                                },
                                shape = themeSettings.resolveIconContainerShape(),
                                color = if (currentTab == CafeTab.KDS) secondaryAccent else DeepSpaceSurface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (todayActiveKdsCount > 0) NeonAmber else secondaryAccent.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.testTag("top_kds_toggle_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RestaurantMenu,
                                        contentDescription = "شاشة المطبخ",
                                        tint = if (currentTab == CafeTab.KDS) OledBlack else secondaryAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (todayActiveKdsCount > 0) "المطبخ ($todayActiveKdsCount)" else "المطبخ",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = if (currentTab == CafeTab.KDS) OledBlack else secondaryAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { showShiftStaffSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        color = DeepSpaceSurface.copy(alpha = 0.85f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (openShift != null) NeonEmerald.copy(alpha = 0.55f) else NeonAmber.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("open_shift_staff_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Badge,
                                    contentDescription = "الموظف النشط",
                                    tint = secondaryAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = activeStaff?.name ?: "المالك (المدير)",
                                    style = MaterialTheme.typography.labelLarge.copy(color = secondaryAccent),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LockOpen,
                                    contentDescription = "حالة الوردية",
                                    tint = if (openShift != null) NeonEmerald else NeonAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (openShift != null) {
                                        "وردية مفتوحة • الدرج ${activeShiftStats?.expectedDrawerCashLyd ?: openShift!!.openingCashLyd} د.ل"
                                    } else {
                                        "لا توجد وردية مفتوحة • اضغط للبدء"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (openShift != null) NeonEmerald else NeonAmber,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    LiveHudBar(
                        metrics = hudMetrics,
                        isAdvisorLoading = advisorState is AdvisorUiState.Loading,
                        onAdvisorClick = {
                            showAdvisorDialog = true
                            if (advisorState is AdvisorUiState.Idle) {
                                viewModel.refreshAdvisorInsights()
                            }
                        }
                    )
                }
            },
            bottomBar = {
                FuturisticBottomDock(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    isVoiceListening = isVoiceListening,
                    isVoiceProcessing = voiceState is VoiceUiState.Processing,
                    rmsLevel = rmsLevel,
                    onVoiceClick = { showVoiceSheet = true }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    CafeTab.POS -> PosScreen(
                        menuItems = menuItems,
                        customers = customers,
                        heldOrders = heldOrders,
                        selectedCategory = selectedCategory,
                        cartEntries = cartEntries,
                        orderType = orderType,
                        selectedTable = selectedTable,
                        discountLyd = discountLyd,
                        selectedCustomer = selectedOrderCustomer,
                        redeemPoints = redeemPointsForOrder,
                        lastReceipt = lastReceipt,
                        onSelectCategory = viewModel::selectCategory,
                        onSelectOrderType = viewModel::setOrderType,
                        onSetDiscount = viewModel::setDiscount,
                        onSelectCustomer = viewModel::selectOrderCustomer,
                        onAddToCart = viewModel::addToCart,
                        onDecrementSimple = viewModel::decrementMenuItemSimple,
                        onClearCart = viewModel::clearCart,
                        onHoldCart = { viewModel.holdCurrentCart() },
                        onResumeHeldOrder = viewModel::resumeHeldOrder,
                        onDeleteHeldOrder = viewModel::deleteHeldOrder,
                        onCheckoutCash = { viewModel.checkoutOrder("CASH") },
                        onCheckoutCard = { label -> viewModel.checkoutOrder("CARD", cardTerminalLabel = label) },
                        onCheckoutCredit = { name, phone -> viewModel.checkoutOrder("CREDIT", name, phone) },
                        onCheckoutSplit = { cash, card, credit, splitCount, breakdown, name, phone ->
                            viewModel.checkoutSplitOrder(cash, card, credit, splitCount, breakdown, name, phone)
                        },
                        onDismissReceipt = viewModel::dismissReceipt,
                        onShareReceipt = { receipt -> viewModel.shareReceiptText(context, receipt) },
                        onPrintBluetooth = { receipt -> viewModel.printReceiptBluetooth(context, receipt) },
                        onPrintSystem = { receipt -> viewModel.printReceiptSystem(context, receipt) }
                    )

                    CafeTab.KDS -> KdsScreen(
                        orders = orders,
                        soundEnabled = kdsSoundEnabled,
                        onToggleSound = viewModel::toggleKdsSound,
                        onTestSound = viewModel::playNewOrderChime,
                        onUpdateStatus = viewModel::updateOrderKdsStatus
                    )

                    CafeTab.INVENTORY -> InventoryVisionScreen(
                        inventoryItems = inventoryItems,
                        visionState = visionState,
                        onOpenLiveCamera = { showCameraScanner = true },
                        onAnalyzeBitmap = viewModel::analyzeShelfOrInvoice,
                        onApplyVisionUpdates = viewModel::applyVisionUpdates,
                        onResetVision = viewModel::resetVisionState,
                        onManualAddStock = { key, delta ->
                            viewModel.applyVisionUpdates(
                                listOf(
                                    com.example.ai.VisionDetectedItem(
                                        inventoryKey = key,
                                        arabicName = key,
                                        detectedDescription = "",
                                        quantityInBaseUnit = delta,
                                        displayAmountText = "",
                                        mode = "ADD"
                                    )
                                )
                            )
                        }
                    )

                    CafeTab.CREDIT -> CreditDebtScreen(
                        customers = customers,
                        totalDebtLyd = hudMetrics.totalDebtLyd,
                        onAddCustomer = viewModel::addCustomer,
                        onPayDebt = viewModel::payDebt,
                        onSendWhatsApp = { customer ->
                            viewModel.openWhatsAppStatement(context, customer)
                        }
                    )

                    CafeTab.REPORTS -> ReportsScreen(
                        orders = orders,
                        expenses = expenses,
                        withdrawals = withdrawals,
                        onAddExpense = { title, amt -> viewModel.addExpense(title, amt) },
                        onAddWithdrawal = viewModel::addWithdrawal,
                        onExportReport = { isMonthly, isPdf ->
                            viewModel.exportReport(context, isMonthly, isPdf)
                        }
                    )
                }
            }
        }

        if (showCameraScanner) {
            LiveCameraScannerOverlay(
                onBitmapCaptured = { bmp ->
                    showCameraScanner = false
                    viewModel.analyzeShelfOrInvoice(bmp)
                },
                onClose = { showCameraScanner = false }
            )
        }
    }

    if (showVoiceSheet) {
        VoiceManagerSheet(
            voiceState = voiceState,
            rmsLevel = rmsLevel,
            partialText = partialText,
            onStartMic = viewModel::startVoiceListening,
            onStopMic = viewModel::stopVoiceListening,
            onSubmitTextCommand = viewModel::executeVoiceTextCommand,
            onDismiss = {
                showVoiceSheet = false
                viewModel.resetVoiceState()
            }
        )
    }

    if (showAdvisorDialog) {
        ProactiveAdvisorDialog(
            advisorState = advisorState,
            onRefresh = { viewModel.refreshAdvisorInsights() },
            onDismiss = { showAdvisorDialog = false }
        )
    }

    if (showThemeCustomizer) {
        ThemeCustomizerSheet(
            settings = themeSettings,
            onSelectColor = viewModel::setColorPreset,
            onSelectBackground = viewModel::setBackgroundStyle,
            onSelectIconShape = viewModel::setIconShapeStyle,
            onSelectIconVariant = viewModel::setIconVariant,
            onSelectGlassIntensity = viewModel::setGlassIntensity,
            onDismiss = { showThemeCustomizer = false }
        )
    }

    if (showShiftStaffSheet) {
        ShiftStaffSheet(
            staffMembers = staffMembers,
            activeStaff = activeStaff,
            openShift = openShift,
            activeShiftStats = activeShiftStats,
            recentShifts = shifts,
            isClosingShift = isClosingShift,
            onSwitchStaffWithPin = viewModel::switchStaffWithPin,
            onAddStaff = viewModel::addStaffMember,
            onOpenShift = viewModel::openNewShift,
            onCloseShift = viewModel::closeCurrentShift,
            onPrintShiftReport = { stats -> viewModel.printShiftZReportBluetooth(context, stats) },
            onDismiss = { showShiftStaffSheet = false }
        )
    }

    if (showCloudHub) {
        CloudAndHardwareHubSheet(
            branches = branches,
            activeBranch = activeBranch,
            cloudOrders = cloudOrders,
            isSyncing = isSyncingCloud,
            pairedPrinters = pairedPrinters,
            selectedPrinterAddress = selectedPrinterAddress,
            menuItems = menuItems,
            onSelectBranch = viewModel::selectBranch,
            onAddBranch = viewModel::addBranch,
            onSyncNow = viewModel::syncAllToCloudNow,
            onRefreshPrinters = { viewModel.refreshPairedPrinters(context) },
            onSelectPrinter = viewModel::selectPrinter,
            onSaveMenuItem = viewModel::saveMenuItem,
            onToggleMenuAvailability = viewModel::toggleMenuAvailability,
            onDismiss = { showCloudHub = false }
        )
    }
}

@Composable
private fun DynamicAppBackground(
    style: AppBackgroundStyle,
    primaryAccent: Color,
    secondaryAccent: Color
) {
    when (style) {
        AppBackgroundStyle.ROYAL_OBSIDIAN -> {
            LuxuryWallpaperLayer(R.drawable.img_luxury_royal_gold_1797045379607, alpha = 0.42f)
        }

        AppBackgroundStyle.CYBER_CARBON -> {
            LuxuryWallpaperLayer(R.drawable.img_luxury_cyber_emerald_1797045379559, alpha = 0.42f)
        }

        AppBackgroundStyle.VELVET_MOCHA -> {
            LuxuryWallpaperLayer(R.drawable.img_luxury_velvet_mocha_1797045380279, alpha = 0.44f)
        }

        AppBackgroundStyle.HOLOGRAM_OLED -> {
            Image(
                painter = painterResource(id = R.drawable.img_cafe_hud_bg_1797044116130),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .alpha(0.28f)
            )
        }

        AppBackgroundStyle.CYBER_GRID -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 42.dp.toPx()
                val lineColor = secondaryAccent.copy(alpha = 0.08f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryAccent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.width * 0.8f
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = size.width * 0.8f
                )
            }
        }

        AppBackgroundStyle.DEEP_NEBULA -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                primaryAccent.copy(alpha = 0.18f),
                                secondaryAccent.copy(alpha = 0.09f),
                                OledBlack
                            )
                        )
                    )
            )
        }

        AppBackgroundStyle.PURE_BLACK -> {
            // Pure OLED Black
        }
    }
}

@Composable
private fun LuxuryWallpaperLayer(resId: Int, alpha: Float) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(alpha)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            OledBlack.copy(alpha = 0.35f),
                            OledBlack.copy(alpha = 0.55f),
                            OledBlack.copy(alpha = 0.86f)
                        )
                    )
                )
        )
    }
}

@Composable
private fun FuturisticBottomDock(
    currentTab: CafeTab,
    onSelectTab: (CafeTab) -> Unit,
    isVoiceListening: Boolean,
    isVoiceProcessing: Boolean,
    rmsLevel: Float,
    onVoiceClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(DeepSpaceSurface.copy(alpha = 0.94f))
                .border(1.dp, BorderGlass, RoundedCornerShape(24.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomDockItem(
                tab = CafeTab.POS,
                selected = currentTab == CafeTab.POS,
                onClick = { onSelectTab(CafeTab.POS) },
                modifier = Modifier.weight(1f)
            )
            BottomDockItem(
                tab = CafeTab.INVENTORY,
                selected = currentTab == CafeTab.INVENTORY,
                onClick = { onSelectTab(CafeTab.INVENTORY) },
                modifier = Modifier.weight(1f)
            )

            // Center spacer for floating 3D Voice Wave button
            Spacer(modifier = Modifier.size(72.dp))

            BottomDockItem(
                tab = CafeTab.CREDIT,
                selected = currentTab == CafeTab.CREDIT,
                onClick = { onSelectTab(CafeTab.CREDIT) },
                modifier = Modifier.weight(1f)
            )
            BottomDockItem(
                tab = CafeTab.REPORTS,
                selected = currentTab == CafeTab.REPORTS,
                onClick = { onSelectTab(CafeTab.REPORTS) },
                modifier = Modifier.weight(1f)
            )
        }

        FloatingVoiceWaveButton(
            isListening = isVoiceListening,
            isProcessing = isVoiceProcessing,
            rmsLevel = rmsLevel,
            onClick = onVoiceClick,
            modifier = Modifier.offset(y = (-14).dp)
        )
    }
}

@Composable
private fun BottomDockItem(
    tab: CafeTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeSettings = LocalThemeSettings.current
    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary
    val iconShape = themeSettings.resolveIconContainerShape()
    val useOutlined = themeSettings.iconVariant == AppIconVariant.OUTLINED || !selected

    Column(
        modifier = modifier
            .height(54.dp)
            .clip(iconShape)
            .clickable(onClick = onClick)
            .testTag("nav_tab_${tab.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(iconShape)
                .background(if (selected) secondaryAccent.copy(alpha = 0.16f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (useOutlined) tab.unselectedIcon else tab.selectedIcon,
                contentDescription = tab.titleArabic,
                tint = if (selected) secondaryAccent else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = tab.titleArabic,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (selected) primaryAccent else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        )
    }
}
