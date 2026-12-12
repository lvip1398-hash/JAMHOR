package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AdvisorInsight
import com.example.ai.CafeAiService
import com.example.ai.VisionDetectedItem
import com.example.ai.VisionScanResult
import com.example.data.cloud.CafeBranch
import com.example.data.cloud.CloudCustomerProfile
import com.example.data.cloud.CloudOrderRecord
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.CafeDatabase
import com.example.data.local.CustomerEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.HeldOrderEntity
import com.example.data.local.InventoryItemEntity
import com.example.data.local.KdsStatus
import com.example.data.local.MenuCategory
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderType
import com.example.data.local.PersonalWithdrawalEntity
import com.example.data.local.ShiftEntity
import com.example.data.local.StaffMemberEntity
import com.example.data.local.StaffRole
import com.example.data.repository.CafeRepository
import com.example.data.repository.CartLine
import com.example.data.repository.CheckoutResult
import com.example.data.repository.ShiftSummaryStats
import com.example.export.ReportExporter
import com.example.printer.PairedPrinterInfo
import com.example.printer.ThermalPrinterManager
import com.example.ui.theme.AppBackgroundStyle
import com.example.ui.theme.AppColorPreset
import com.example.ui.theme.AppGlassIntensity
import com.example.ui.theme.AppIconShapeStyle
import com.example.ui.theme.AppIconVariant
import com.example.ui.theme.ThemePreferencesRepository
import com.example.ui.theme.ThemeSettings
import com.example.voice.VoiceController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val TAG = "CafeViewModel"

sealed interface VisionUiState {
    data object Idle : VisionUiState
    data object Analyzing : VisionUiState
    data class Preview(val result: VisionScanResult, val capturedBitmap: Bitmap) : VisionUiState
    data class Error(val message: String) : VisionUiState
}

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data object Listening : VoiceUiState
    data class Processing(val transcript: String) : VoiceUiState
    data class Success(
        val transcript: String,
        val replyArabic: String,
        val actionLabel: String
    ) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
}

sealed interface AdvisorUiState {
    data object Idle : AdvisorUiState
    data object Loading : AdvisorUiState
    data class Ready(val insight: AdvisorInsight) : AdvisorUiState
    data class Error(val message: String) : AdvisorUiState
}

data class HudMetrics(
    val todaySalesLyd: Int = 0,
    val todayNetProfitLyd: Int = 0,
    val todayExpensesLyd: Int = 0,
    val todayWithdrawalsLyd: Int = 0,
    val todayOrderCount: Int = 0,
    val inventoryHealthPercent: Int = 100,
    val totalDebtLyd: Int = 0,
    val lowStockCount: Int = 0,
    val proactiveBannerText: String = "المقهى جاهز • المخزون 100% والمستشار الذكي نشط"
)

data class CartEntry(
    val key: String,
    val menuItemId: Long,
    val quantity: Int,
    val extraPriceLyd: Int = 0,
    val modifiersNote: String = ""
)

class CafeViewModel(
    private val app: Application,
    private val cloudSync: CloudSyncRepository,
    val currentUserId: String
) : ViewModel() {

    private val db = CafeDatabase.getInstance(app)
    private val repository = CafeRepository(db)
    private val themePrefs = ThemePreferencesRepository(app)
    private val aiService = CafeAiService()
    val voiceController = VoiceController(app)

    val themeSettings: StateFlow<ThemeSettings> = themePrefs.themeSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeSettings())

    // Cloud Sync StateFlows (Two-tier error unwrapping)
    val branches: StateFlow<List<CafeBranch>> = cloudSync.observeBranches(currentUserId)
        .catch { err ->
            if (err is CancellationException && err.cause == null) throw err
            Log.w(TAG, "Cloud branches stream warning", err)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cloudOrders: StateFlow<List<CloudOrderRecord>> = cloudSync.observeCloudOrders(currentUserId)
        .catch { err ->
            if (err is CancellationException && err.cause == null) throw err
            Log.w(TAG, "Cloud orders stream warning", err)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cloudCustomers: StateFlow<List<CloudCustomerProfile>> = cloudSync.observeCloudCustomers(currentUserId)
        .catch { err ->
            if (err is CancellationException && err.cause == null) throw err
            Log.w(TAG, "Cloud customers stream warning", err)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeBranch = MutableStateFlow(
        CafeBranch(id = "main_branch", userId = currentUserId, name = "الفرع الرئيسي", city = "طرابلس")
    )
    val activeBranch: StateFlow<CafeBranch> = _activeBranch.asStateFlow()

    private val _isSyncingCloud = MutableStateFlow(false)
    val isSyncingCloud: StateFlow<Boolean> = _isSyncingCloud.asStateFlow()

    // Bluetooth Printer State
    private val _pairedPrinters = MutableStateFlow<List<PairedPrinterInfo>>(emptyList())
    val pairedPrinters: StateFlow<List<PairedPrinterInfo>> = _pairedPrinters.asStateFlow()

    private val _selectedPrinterAddress = MutableStateFlow<String?>(null)
    val selectedPrinterAddress: StateFlow<String?> = _selectedPrinterAddress.asStateFlow()

    // Local Room StateFlows
    val staffMembers: StateFlow<List<StaffMemberEntity>> = repository.staffMembers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shifts: StateFlow<List<ShiftEntity>> = repository.shifts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val openShift: StateFlow<ShiftEntity?> = repository.openShift
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val heldOrders: StateFlow<List<HeldOrderEntity>> = repository.heldOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val menuItems: StateFlow<List<MenuItemEntity>> = repository.menuItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryItems: StateFlow<List<InventoryItemEntity>> = repository.inventoryItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<OrderEntity>> = repository.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repository.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val withdrawals: StateFlow<List<PersonalWithdrawalEntity>> = repository.withdrawals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeStaff = MutableStateFlow<StaffMemberEntity?>(null)
    val activeStaff: StateFlow<StaffMemberEntity?> = _activeStaff.asStateFlow()

    private val _activeShiftStats = MutableStateFlow<ShiftSummaryStats?>(null)
    val activeShiftStats: StateFlow<ShiftSummaryStats?> = _activeShiftStats.asStateFlow()

    private val _isClosingShift = MutableStateFlow(false)
    val isClosingShift: StateFlow<Boolean> = _isClosingShift.asStateFlow()

    private val _selectedCategory = MutableStateFlow<MenuCategory?>(null)
    val selectedCategory: StateFlow<MenuCategory?> = _selectedCategory.asStateFlow()

    private val _cartEntries = MutableStateFlow<List<CartEntry>>(emptyList())
    val cartEntries: StateFlow<List<CartEntry>> = _cartEntries.asStateFlow()

    private val _orderType = MutableStateFlow(OrderType.TAKEAWAY)
    val orderType: StateFlow<OrderType> = _orderType.asStateFlow()

    private val _selectedTable = MutableStateFlow<Int?>(null)
    val selectedTable: StateFlow<Int?> = _selectedTable.asStateFlow()

    private val _discountLyd = MutableStateFlow(0)
    val discountLyd: StateFlow<Int> = _discountLyd.asStateFlow()

    private val _selectedOrderCustomer = MutableStateFlow<CustomerEntity?>(null)
    val selectedOrderCustomer: StateFlow<CustomerEntity?> = _selectedOrderCustomer.asStateFlow()

    private val _redeemPointsForOrder = MutableStateFlow(0)
    val redeemPointsForOrder: StateFlow<Int> = _redeemPointsForOrder.asStateFlow()

    private val _lastReceipt = MutableStateFlow<CheckoutResult?>(null)
    val lastReceipt: StateFlow<CheckoutResult?> = _lastReceipt.asStateFlow()

    private val _visionState = MutableStateFlow<VisionUiState>(VisionUiState.Idle)
    val visionState: StateFlow<VisionUiState> = _visionState.asStateFlow()

    private val _voiceState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _advisorState = MutableStateFlow<AdvisorUiState>(AdvisorUiState.Idle)
    val advisorState: StateFlow<AdvisorUiState> = _advisorState.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private val _kdsSoundEnabled = MutableStateFlow(true)
    val kdsSoundEnabled: StateFlow<Boolean> = _kdsSoundEnabled.asStateFlow()

    private var toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
    }.getOrNull()
    private var lastKnownMaxOrderId: Long? = null

    val hudMetrics: StateFlow<HudMetrics> = combine(
        orders,
        expenses,
        withdrawals,
        inventoryItems,
        customers,
        _advisorState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allOrders = values[0] as List<OrderEntity>
        @Suppress("UNCHECKED_CAST")
        val allExpenses = values[1] as List<ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val allWithdrawals = values[2] as List<PersonalWithdrawalEntity>
        @Suppress("UNCHECKED_CAST")
        val allInv = values[3] as List<InventoryItemEntity>
        @Suppress("UNCHECKED_CAST")
        val allCust = values[4] as List<CustomerEntity>
        val advisor = values[5] as AdvisorUiState

        val startToday = CafeRepository.startOfTodayMillis()
        val todayOrders = allOrders.filter { it.timestamp >= startToday }
        val todayExps = allExpenses.filter { it.timestamp >= startToday }
        val todayWds = allWithdrawals.filter { it.timestamp >= startToday }

        val sales = todayOrders.sumOf { it.totalLyd }
        val cogs = todayOrders.sumOf { it.costLyd }.roundToInt()
        val expSum = todayExps.sumOf { it.amountLyd }
        val wdSum = todayWds.sumOf { it.amountLyd }
        val netProfit = sales - cogs - expSum

        val healthPct = if (allInv.isEmpty()) 100 else {
            val avg = allInv.map { item ->
                if (item.capacityQuantity <= 0.0) 100.0
                else ((item.currentQuantity / item.capacityQuantity) * 100.0).coerceIn(0.0, 100.0)
            }.average()
            avg.roundToInt().coerceIn(0, 100)
        }
        val lowCount = allInv.count { it.currentQuantity <= it.minAlertThreshold }
        val debtTotal = allCust.sumOf { it.debtBalanceLyd }.roundToInt()

        val banner = when (advisor) {
            is AdvisorUiState.Ready -> advisor.insight.hudAlertArabic
            else -> buildDeterministicTip(allInv, todayOrders.size, lowCount)
        }

        HudMetrics(
            todaySalesLyd = sales,
            todayNetProfitLyd = netProfit,
            todayExpensesLyd = expSum,
            todayWithdrawalsLyd = wdSum,
            todayOrderCount = todayOrders.size,
            inventoryHealthPercent = healthPct,
            totalDebtLyd = debtTotal,
            lowStockCount = lowCount,
            proactiveBannerText = banner
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HudMetrics())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            cloudSync.ensureDefaultBranch()
            refreshPairedPrinters(app)
            refreshAdvisorInsights(silent = true)
        }
        viewModelScope.launch {
            branches.collect { list ->
                if (list.isNotEmpty()) {
                    val currentId = _activeBranch.value.id
                    val match = list.firstOrNull { it.id == currentId } ?: list.first()
                    _activeBranch.value = match
                }
            }
        }
        viewModelScope.launch {
            staffMembers.collect { list ->
                if (_activeStaff.value == null && list.isNotEmpty()) {
                    _activeStaff.value = list.first()
                }
            }
        }
        viewModelScope.launch {
            combine(openShift, orders, expenses, withdrawals) { shift, _, _, _ -> shift }
                .collect { shift ->
                    _activeShiftStats.value = shift?.let { repository.getShiftStats(it) }
                }
        }
        viewModelScope.launch {
            orders.collect { list ->
                val maxId = list.maxOfOrNull { it.id } ?: 0L
                val prev = lastKnownMaxOrderId
                if (prev == null) {
                    lastKnownMaxOrderId = maxId
                } else if (maxId > prev) {
                    lastKnownMaxOrderId = maxId
                    val newest = list.firstOrNull { it.id == maxId }
                    if (newest?.kdsStatus == KdsStatus.PENDING.name) {
                        playNewOrderChime()
                    }
                }
            }
        }
    }

    private fun buildDeterministicTip(
        inv: List<InventoryItemEntity>,
        todayOrderCount: Int,
        lowCount: Int
    ): String {
        if (lowCount > 0) {
            val critical = inv.firstOrNull { it.currentQuantity <= it.minAlertThreshold }
            if (critical != null) {
                return "تنبيه مخزون: ${critical.arabicName} اقترب من الحد الأدنى، يُنصح بالمسح أو التوريد"
            }
        }
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            todayOrderCount == 0 && hour < 12 -> "صباح النشاط: اقترح كابتشينو + كرواسون كعرض صباحي لرفع الفاتورة"
            hour in 12..17 -> "ذروة الظهيرة: مشروبات الآيس لاتيه والموهيتو تحقق أعلى هامش ربح الآن"
            else -> "أداء متوازن: اضغط على أيقونة الذكاء الاصطناعي لتحديث توقعات النفاد بالضبط"
        }
    }

    // Cloud & Multi-Branch Actions
    fun selectBranch(branch: CafeBranch) {
        _activeBranch.value = branch
        _statusToast.value = "الفرع النشط: ${branch.name}"
    }

    fun addBranch(name: String, city: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val res = cloudSync.createBranch(name, city)
            if (res.isSuccess) {
                _statusToast.value = "تم إنشاء ومزامنة فرع: $name"
            } else {
                _statusToast.value = "تعذر إنشاء الفرع سحابياً: ${res.exceptionOrNull()?.localizedMessage ?: ""}"
            }
        }
    }

    fun syncAllToCloudNow() {
        viewModelScope.launch {
            _isSyncingCloud.value = true
            try {
                val branch = _activeBranch.value
                val branchId = branch.id.ifBlank { "main_branch" }
                cloudSync.ensureDefaultBranch()
                val inv = repository.getInventorySnapshot()
                cloudSync.syncInventorySnapshot(branchId, inv)
                val custs = repository.getCustomersSnapshot()
                custs.forEach { cloudSync.syncCustomer(it) }
                val recentOrders = repository.getOrdersSince(CafeRepository.startOfTodayMillis()).take(20)
                recentOrders.forEach { ord ->
                    cloudSync.syncOrder(
                        branchId = branchId,
                        branchName = ord.branchName.ifBlank { branch.name },
                        localOrderId = ord.id,
                        itemsSummary = ord.summaryText,
                        totalLyd = ord.totalLyd,
                        paymentMethod = ord.paymentMethod,
                        orderType = ord.orderType,
                        kdsStatus = ord.kdsStatus,
                        staffName = ord.staffName ?: "المالك"
                    )
                }
                _statusToast.value = "تمت المزامنة السحابية للفرع (${branch.name}) بنجاح"
            } finally {
                _isSyncingCloud.value = false
            }
        }
    }

    // Bluetooth Printer Actions
    fun refreshPairedPrinters(context: Context) {
        val list = ThermalPrinterManager.getPairedPrinters(context)
        _pairedPrinters.value = list
        if (_selectedPrinterAddress.value == null && list.isNotEmpty()) {
            _selectedPrinterAddress.value = list.first().address
        }
    }

    fun selectPrinter(address: String) {
        _selectedPrinterAddress.value = address
        _statusToast.value = "تم تحديد الطابعة الحرارية الافتراضية"
    }

    fun printReceiptBluetooth(context: Context, receipt: CheckoutResult) {
        val addr = _selectedPrinterAddress.value
        if (addr == null) {
            _statusToast.value = "اختر طابعة بلوتوث من مركز الأجهزة أو استخدم الطباعة النظامية PDF"
            return
        }
        viewModelScope.launch {
            val res = ThermalPrinterManager.printReceiptToBluetooth(
                context = context,
                deviceAddress = addr,
                receipt = receipt,
                branchName = _activeBranch.value.name
            )
            _statusToast.value = if (res.isSuccess) {
                "تمت الطباعة الحرارية بنجاح"
            } else {
                "تعذر الاتصال بالطابعة: ${res.exceptionOrNull()?.localizedMessage ?: "تأكد من تشغيل الطابعة"}"
            }
        }
    }

    fun printReceiptSystem(context: Context, receipt: CheckoutResult) {
        ThermalPrinterManager.printReceiptViaSystemPrintManager(
            context = context,
            receipt = receipt,
            branchName = _activeBranch.value.name
        )
    }

    fun printShiftZReportBluetooth(context: Context, stats: ShiftSummaryStats) {
        val addr = _selectedPrinterAddress.value
        if (addr == null) {
            _statusToast.value = "يرجى إقران واختيار طابعة بلوتوث أولاً من مركز الأجهزة"
            return
        }
        viewModelScope.launch {
            val res = ThermalPrinterManager.printShiftReportToBluetooth(
                context = context,
                deviceAddress = addr,
                stats = stats,
                branchName = _activeBranch.value.name
            )
            _statusToast.value = if (res.isSuccess) {
                "تمت طباعة تقرير الوردية على الطابعة الحرارية"
            } else {
                "فشل الطباعة: ${res.exceptionOrNull()?.localizedMessage ?: ""}"
            }
        }
    }

    // Menu Editor Actions
    fun saveMenuItem(id: Long? = null, name: String, category: MenuCategory, priceLyd: Int) {
        viewModelScope.launch {
            repository.saveMenuItem(id, name, category, priceLyd, isAvailable = true)
            _statusToast.value = "تم حفظ الصنف: $name ($priceLyd د.ل)"
        }
    }

    fun toggleMenuAvailability(id: Long, available: Boolean) {
        viewModelScope.launch {
            repository.toggleMenuItemAvailability(id, available)
        }
    }

    // Staff & Shifts
    fun switchStaffWithPin(target: StaffMemberEntity, pin: String): Boolean {
        return if (target.pinCode == pin.trim()) {
            _activeStaff.value = target
            _statusToast.value = "تم تبديل المستخدم إلى: ${target.name}"
            true
        } else {
            false
        }
    }

    fun addStaffMember(name: String, role: StaffRole, pinCode: String) {
        if (name.isBlank() || pinCode.length < 4) return
        viewModelScope.launch {
            repository.addStaffMember(name, role, pinCode)
            _statusToast.value = "تمت إضافة الموظف: $name (${role.arabicTitle})"
        }
    }

    fun openNewShift(openingCashLyd: Int) {
        val staff = _activeStaff.value ?: return
        viewModelScope.launch {
            val shift = repository.openShift(staff, openingCashLyd)
            _activeShiftStats.value = repository.getShiftStats(shift)
            _statusToast.value = "تم فتح وردية ${staff.name} بعهدة ${shift.openingCashLyd} د.ل"
        }
    }

    fun closeCurrentShift(actualCashLyd: Int) {
        val shift = openShift.value ?: return
        viewModelScope.launch {
            _isClosingShift.value = true
            try {
                val stats = repository.getShiftStats(shift)
                val briefing = runCatching {
                    aiService.generateShiftHandoverBriefing(stats, actualCashLyd)
                }.getOrNull()
                val closed = repository.closeShift(shift, actualCashLyd, briefing)
                _activeShiftStats.value = null
                val varText = when {
                    (closed.varianceLyd ?: 0) == 0 -> "الدرج مطابق"
                    (closed.varianceLyd ?: 0) > 0 -> "فائض +${closed.varianceLyd} د.ل"
                    else -> "عجز ${closed.varianceLyd} د.ل"
                }
                _statusToast.value = "تم إغلاق الوردية • $varText"
                if (!briefing.isNullOrBlank()) {
                    voiceController.speakArabic(briefing)
                }
            } finally {
                _isClosingShift.value = false
            }
        }
    }

    // POS Cart, Modifiers, Loyalty & Split Payment
    fun selectCategory(category: MenuCategory?) {
        _selectedCategory.value = category
    }

    fun setOrderType(type: OrderType, table: Int? = null) {
        _orderType.value = type
        _selectedTable.value = if (type == OrderType.DINE_IN) (table ?: _selectedTable.value ?: 1) else null
    }

    fun setDiscount(discountLyd: Int) {
        _discountLyd.value = discountLyd.coerceAtLeast(0)
    }

    fun selectOrderCustomer(customer: CustomerEntity?, redeemPoints: Int = 0) {
        _selectedOrderCustomer.value = customer
        _redeemPointsForOrder.value = if (customer != null) {
            redeemPoints.coerceIn(0, customer.loyaltyPoints)
        } else {
            0
        }
    }

    fun addToCart(menuItemId: Long, extraPriceLyd: Int = 0, modifiersNote: String = "") {
        val key = "${menuItemId}_${extraPriceLyd}_${modifiersNote.trim()}"
        val list = _cartEntries.value.toMutableList()
        val idx = list.indexOfFirst { it.key == key }
        if (idx >= 0) {
            val cur = list[idx]
            list[idx] = cur.copy(quantity = cur.quantity + 1)
        } else {
            list += CartEntry(
                key = key,
                menuItemId = menuItemId,
                quantity = 1,
                extraPriceLyd = extraPriceLyd,
                modifiersNote = modifiersNote.trim()
            )
        }
        _cartEntries.value = list
    }

    fun decrementCartEntry(key: String) {
        val list = _cartEntries.value.toMutableList()
        val idx = list.indexOfFirst { it.key == key }
        if (idx < 0) return
        val cur = list[idx]
        if (cur.quantity <= 1) list.removeAt(idx) else list[idx] = cur.copy(quantity = cur.quantity - 1)
        _cartEntries.value = list
    }

    fun decrementMenuItemSimple(menuItemId: Long) {
        val list = _cartEntries.value
        val match = list.lastOrNull { it.menuItemId == menuItemId } ?: return
        decrementCartEntry(match.key)
    }

    fun clearCart() {
        _cartEntries.value = emptyList()
        _discountLyd.value = 0
        _selectedOrderCustomer.value = null
        _redeemPointsForOrder.value = 0
    }

    fun holdCurrentCart(customLabel: String = "") {
        val entries = _cartEntries.value
        if (entries.isEmpty()) return
        val menuMap = menuItems.value.associateBy { it.id }
        val lines = entries.mapNotNull { entry ->
            menuMap[entry.menuItemId]?.let {
                CartLine(it, entry.quantity, entry.extraPriceLyd, entry.modifiersNote)
            }
        }
        if (lines.isEmpty()) return
        val type = _orderType.value
        val table = _selectedTable.value
        val label = customLabel.trim().ifBlank {
            if (type == OrderType.DINE_IN && table != null) "طاولة $table" else "طلب معلق"
        }
        viewModelScope.launch {
            repository.holdOrder(label, lines, type, table, _discountLyd.value)
            clearCart()
            _statusToast.value = "تم تعليق الطلب: $label"
        }
    }

    fun resumeHeldOrder(held: HeldOrderEntity) {
        viewModelScope.launch {
            val arr = runCatching { JSONArray(held.itemsJson) }.getOrNull() ?: return@launch
            val resumed = mutableListOf<CartEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val itemId = obj.getLong("menuItemId")
                val qty = obj.optInt("quantity", 1)
                val extra = obj.optInt("extraPriceLyd", 0)
                val mod = obj.optString("modifiersNote", "")
                resumed += CartEntry(
                    key = "${itemId}_${extra}_${mod}",
                    menuItemId = itemId,
                    quantity = qty,
                    extraPriceLyd = extra,
                    modifiersNote = mod
                )
            }
            _cartEntries.value = resumed
            _orderType.value = OrderType.entries.firstOrNull { it.name == held.orderType } ?: OrderType.TAKEAWAY
            _selectedTable.value = held.tableNumber
            _discountLyd.value = held.discountLyd
            repository.deleteHeldOrder(held.id)
            _statusToast.value = "تم استئناف الطلب: ${held.label}"
        }
    }

    fun deleteHeldOrder(id: Long) {
        viewModelScope.launch { repository.deleteHeldOrder(id) }
    }

    fun checkoutOrder(
        paymentMethod: String,
        customerName: String? = null,
        customerPhone: String = "",
        cardTerminalLabel: String = ""
    ) {
        val entries = _cartEntries.value
        if (entries.isEmpty()) return
        val menuMap = menuItems.value.associateBy { it.id }
        val lines = entries.mapNotNull { entry ->
            menuMap[entry.menuItemId]?.let {
                CartLine(it, entry.quantity, entry.extraPriceLyd, entry.modifiersNote)
            }
        }
        if (lines.isEmpty()) return
        val loyaltyCust = _selectedOrderCustomer.value
        val redeemPts = _redeemPointsForOrder.value
        val branch = _activeBranch.value

        viewModelScope.launch {
            try {
                val res = repository.placeOrder(
                    lines = lines,
                    paymentMethod = paymentMethod,
                    orderType = _orderType.value,
                    tableNumber = _selectedTable.value,
                    discountLyd = _discountLyd.value,
                    staff = _activeStaff.value,
                    customerId = loyaltyCust?.id,
                    customerName = customerName ?: loyaltyCust?.name,
                    customerPhone = customerPhone,
                    paymentBreakdown = cardTerminalLabel,
                    redeemLoyaltyPoints = redeemPts,
                    branchName = branch.name
                )
                clearCart()
                _lastReceipt.value = res
                syncOrderAndCustomer(res)
                val payAr = when (paymentMethod) {
                    "CARD" -> "بطاقة"
                    "CREDIT" -> "آجل (${res.customerEntitySnapshot?.name ?: customerName ?: ""})"
                    else -> "نقداً"
                }
                _statusToast.value = "تم تسجيل الفاتورة #${res.orderId} ($payAr): ${res.totalLyd} د.ل"
            } catch (e: Exception) {
                _statusToast.value = "تعذر إتمام الطلب: ${e.localizedMessage ?: "خطأ"}"
            }
        }
    }

    fun checkoutSplitOrder(
        cashLyd: Int,
        cardLyd: Int,
        creditLyd: Int,
        splitCount: Int,
        breakdownText: String,
        customerName: String?,
        customerPhone: String = ""
    ) {
        val entries = _cartEntries.value
        if (entries.isEmpty()) return
        val menuMap = menuItems.value.associateBy { it.id }
        val lines = entries.mapNotNull { entry ->
            menuMap[entry.menuItemId]?.let {
                CartLine(it, entry.quantity, entry.extraPriceLyd, entry.modifiersNote)
            }
        }
        if (lines.isEmpty()) return
        val loyaltyCust = _selectedOrderCustomer.value
        val redeemPts = _redeemPointsForOrder.value
        val branch = _activeBranch.value

        viewModelScope.launch {
            try {
                val res = repository.placeOrder(
                    lines = lines,
                    paymentMethod = "SPLIT",
                    orderType = _orderType.value,
                    tableNumber = _selectedTable.value,
                    discountLyd = _discountLyd.value,
                    staff = _activeStaff.value,
                    customerId = loyaltyCust?.id,
                    customerName = customerName ?: loyaltyCust?.name,
                    customerPhone = customerPhone,
                    cashAmountLyd = cashLyd,
                    cardAmountLyd = cardLyd,
                    creditAmountLyd = creditLyd,
                    splitCount = splitCount,
                    paymentBreakdown = breakdownText,
                    redeemLoyaltyPoints = redeemPts,
                    branchName = branch.name
                )
                clearCart()
                _lastReceipt.value = res
                syncOrderAndCustomer(res)
                _statusToast.value = "تم تسجيل الدفع المقسم #${res.orderId}: ${res.totalLyd} د.ل"
            } catch (e: Exception) {
                _statusToast.value = "تعذر إتمام الدفع المقسم: ${e.localizedMessage ?: "خطأ"}"
            }
        }
    }

    private fun syncOrderAndCustomer(res: CheckoutResult) {
        viewModelScope.launch {
            val branch = _activeBranch.value
            val branchId = branch.id.ifBlank { "main_branch" }
            cloudSync.syncOrder(
                branchId = branchId,
                branchName = branch.name,
                localOrderId = res.orderId,
                itemsSummary = res.summary,
                totalLyd = res.totalLyd,
                paymentMethod = res.paymentMethod,
                orderType = res.orderType,
                kdsStatus = KdsStatus.PENDING.name,
                staffName = res.staffName ?: "المالك"
            )
            res.customerEntitySnapshot?.let { cloudSync.syncCustomer(it) }
            val inv = repository.getInventorySnapshot()
            cloudSync.syncInventorySnapshot(branchId, inv)
        }
    }

    fun dismissReceipt() {
        _lastReceipt.value = null
    }

    fun shareReceiptText(context: Context, receipt: CheckoutResult) {
        val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")).format(Date())
        val payAr = when (receipt.paymentMethod) {
            "CARD" -> "بطاقة / مصرفي"
            "CREDIT" -> "آجل"
            "SPLIT" -> "دفع مقسم / مختلط"
            else -> "نقدي"
        }
        val typeAr = OrderType.entries.firstOrNull { it.name == receipt.orderType }?.arabicTitle ?: "سفري"
        val tablePart = receipt.tableNumber?.let { " - طاولة $it" } ?: ""
        val extraInfo = buildString {
            if (receipt.paymentBreakdown.isNotBlank()) appendLine("تفاصيل الدفع: ${receipt.paymentBreakdown}")
            if (receipt.loyaltyPointsEarned > 0) appendLine("نقاط الولاء المكتسبة: +${receipt.loyaltyPointsEarned} نقطة")
        }
        val text = """
            ==============================
            كافيه المستقبل (${receipt.branchName}) — فاتورة #${receipt.orderId}
            التاريخ: $dateStr
            الكاشير: ${receipt.staffName ?: "النظام"}
            الطلب: $typeAr$tablePart
            ------------------------------
            ${receipt.summary}
            ------------------------------
            الإجمالي: ${receipt.totalLyd} د.ل
            طريقة الدفع: $payAr
            $extraInfo==============================
            شكراً لزيارتكم ☕
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الفاتورة"))
    }

    fun addExpense(title: String, amountLyd: Int, category: String = "تشغيل") {
        if (title.isBlank() || amountLyd <= 0) return
        viewModelScope.launch {
            repository.addExpense(title, amountLyd, category)
            _statusToast.value = "تم تسجيل مصروف: $title ($amountLyd د.ل)"
        }
    }

    fun addWithdrawal(personName: String, note: String, amountLyd: Int) {
        if (amountLyd <= 0) return
        viewModelScope.launch {
            val cleanPerson = personName.trim().ifBlank { "صاحب المقهى" }
            val cleanNote = note.trim().ifBlank { "مسحوب شخصي" }
            repository.addWithdrawal(cleanPerson, cleanNote, amountLyd)
            _statusToast.value = "تم تسجيل مسحوب شخصي: $amountLyd د.ل ($cleanPerson)"
        }
    }

    fun addCustomer(name: String, phone: String, initialDebtLyd: Double = 0.0) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.addOrUpdateCustomer(name, phone, initialDebtLyd)
            repository.getCustomersSnapshot().firstOrNull { it.id == id }?.let {
                cloudSync.syncCustomer(it)
            }
            _statusToast.value = "تم حفظ حساب العميل: $name"
        }
    }

    fun payDebt(customerId: Long, amountLyd: Double, note: String = "دفعة نقدية") {
        if (amountLyd <= 0.0) return
        viewModelScope.launch {
            repository.recordDebtPayment(customerId, amountLyd, note)
            repository.getCustomersSnapshot().firstOrNull { it.id == customerId }?.let {
                cloudSync.syncCustomer(it)
            }
            _statusToast.value = "تم سداد ${amountLyd.roundToInt()} د.ل بنجاح"
        }
    }

    fun analyzeShelfOrInvoice(bitmap: Bitmap) {
        viewModelScope.launch {
            _visionState.value = VisionUiState.Analyzing
            try {
                val inv = repository.getInventorySnapshot()
                val result = aiService.analyzeInventoryOrInvoice(bitmap, inv)
                _visionState.value = VisionUiState.Preview(result, bitmap)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Vision scan timed out", e)
                _visionState.value = VisionUiState.Error("انتهت مهلة تحليل الصورة. تأكد من الاتصال وحاول مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vision scan failed", e)
                _visionState.value = VisionUiState.Error(
                    "فشل تحليل الصورة عبر Gemini Vision: ${e.localizedMessage ?: "خطأ غير معروف"}"
                )
            }
        }
    }

    fun applyVisionUpdates(items: List<VisionDetectedItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val updates = items.map {
                Triple(it.inventoryKey, it.quantityInBaseUnit, it.mode == "SET")
            }
            repository.applyInventoryUpdates(updates)
            _visionState.value = VisionUiState.Idle
            _statusToast.value = "تم تحديث ${items.size} أصناف في المخزون بضغطة واحدة"
            val branchId = _activeBranch.value.id.ifBlank { "main_branch" }
            cloudSync.syncInventorySnapshot(branchId, repository.getInventorySnapshot())
            refreshAdvisorInsights(silent = true)
        }
    }

    fun resetVisionState() {
        _visionState.value = VisionUiState.Idle
    }

    fun startVoiceListening() {
        _voiceState.value = VoiceUiState.Listening
        voiceController.startListening(
            onFinalResult = { transcript ->
                executeVoiceTextCommand(transcript)
            },
            onError = { errorMsg ->
                _voiceState.value = VoiceUiState.Error(errorMsg)
            }
        )
    }

    fun stopVoiceListening() {
        voiceController.stopListening()
        if (_voiceState.value is VoiceUiState.Listening) {
            _voiceState.value = VoiceUiState.Idle
        }
    }

    fun resetVoiceState() {
        voiceController.stopListening()
        _voiceState.value = VoiceUiState.Idle
    }

    fun executeVoiceTextCommand(transcript: String) {
        val clean = transcript.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _voiceState.value = VoiceUiState.Processing(clean)
            try {
                val menu = repository.getMenuItemsSnapshot()
                val inv = repository.getInventorySnapshot()
                val custs = repository.getCustomersSnapshot()
                val metrics = hudMetrics.value

                val aiResult = aiService.processVoiceCommand(
                    transcript = clean,
                    menu = menu,
                    inventory = inv,
                    customers = custs,
                    todaySalesLyd = metrics.todaySalesLyd,
                    todayProfitLyd = metrics.todayNetProfitLyd,
                    todayExpensesLyd = metrics.todayExpensesLyd,
                    todayWithdrawalsLyd = metrics.todayWithdrawalsLyd,
                    totalDebtLyd = metrics.totalDebtLyd.toDouble()
                )

                var actionBadge = "استفسار ذكي"
                when (aiResult.action) {
                    "CREATE_ORDER" -> {
                        val lines = aiResult.orderLines.mapNotNull { line ->
                            val matched = menu.firstOrNull {
                                it.name.equals(line.menuItemName, ignoreCase = true)
                            } ?: menu.firstOrNull {
                                it.name.contains(line.menuItemName, ignoreCase = true) ||
                                    line.menuItemName.contains(it.name, ignoreCase = true)
                            }
                            matched?.let { CartLine(it, line.quantity) }
                        }
                        if (lines.isNotEmpty()) {
                            val method = if (aiResult.paymentMethod == "CREDIT" && !aiResult.customerName.isNullOrBlank()) {
                                "CREDIT"
                            } else {
                                "CASH"
                            }
                            val orderRes = repository.placeOrder(
                                lines = lines,
                                paymentMethod = method,
                                staff = _activeStaff.value,
                                customerName = aiResult.customerName,
                                branchName = _activeBranch.value.name
                            )
                            syncOrderAndCustomer(orderRes)
                            actionBadge = if (method == "CREDIT") {
                                "آجل • ${aiResult.customerName} (${orderRes.totalLyd} د.ل)"
                            } else {
                                "طلب نقدي • ${orderRes.totalLyd} د.ل"
                            }
                        }
                    }

                    "ADD_EXPENSE" -> {
                        if (aiResult.expenseAmountLyd > 0) {
                            val title = aiResult.expenseTitle?.ifBlank { "مصروف عام" } ?: "مصروف عام"
                            repository.addExpense(title, aiResult.expenseAmountLyd)
                            actionBadge = "مصروف • ${aiResult.expenseAmountLyd} د.ل ($title)"
                        }
                    }

                    "ADD_WITHDRAWAL" -> {
                        if (aiResult.expenseAmountLyd > 0) {
                            val person = aiResult.customerName?.ifBlank { "صاحب المقهى" } ?: "صاحب المقهى"
                            val note = aiResult.expenseTitle?.ifBlank { "مسحوب شخصي" } ?: "مسحوب شخصي"
                            repository.addWithdrawal(person, note, aiResult.expenseAmountLyd)
                            actionBadge = "مسحوب شخصي • ${aiResult.expenseAmountLyd} د.ل ($person)"
                        }
                    }

                    "RECORD_PAYMENT" -> {
                        val name = aiResult.customerName.orEmpty()
                        val target = custs.firstOrNull {
                            it.name.contains(name, ignoreCase = true) || name.contains(it.name, ignoreCase = true)
                        }
                        if (target != null && aiResult.paymentAmountLyd > 0) {
                            repository.recordDebtPayment(
                                customerId = target.id,
                                amountLyd = aiResult.paymentAmountLyd.toDouble(),
                                note = "سداد عبر المساعد الصوتي"
                            )
                            actionBadge = "سداد دين • ${target.name} (${aiResult.paymentAmountLyd} د.ل)"
                        }
                    }
                }

                voiceController.speakArabic(aiResult.spokenReplyArabic)
                _voiceState.value = VoiceUiState.Success(
                    transcript = clean,
                    replyArabic = aiResult.spokenReplyArabic,
                    actionLabel = actionBadge
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice AI timed out", e)
                _voiceState.value = VoiceUiState.Error("انتهت مهلة الاتصال بالمساعد الذكي. حاول مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice AI command failed", e)
                _voiceState.value = VoiceUiState.Error(
                    "تعذر تنفيذ الأمر الصوتي: ${e.localizedMessage ?: "خطأ في الاتصال"}"
                )
            }
        }
    }

    fun refreshAdvisorInsights(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _advisorState.value = AdvisorUiState.Loading
            try {
                val inv = repository.getInventorySnapshot()
                val startToday = CafeRepository.startOfTodayMillis()
                val todayOrders = repository.getOrdersSince(startToday)
                val todayExpenses = repository.getExpensesSince(startToday)
                val sales = todayOrders.sumOf { it.totalLyd }
                val cogs = todayOrders.sumOf { it.costLyd }.roundToInt()
                val exp = todayExpenses.sumOf { it.amountLyd }
                val netProfit = sales - cogs - exp

                val insight = aiService.generateProactiveAdvice(
                    inventory = inv,
                    todayOrders = todayOrders,
                    todaySalesLyd = sales,
                    todayProfitLyd = netProfit,
                    todayExpensesLyd = exp
                )
                _advisorState.value = AdvisorUiState.Ready(insight)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Proactive advisor failed", e)
                if (!silent) {
                    _advisorState.value = AdvisorUiState.Error(
                        "تعذر تحديث مستشار الذكاء الاصطناعي: ${e.localizedMessage ?: "خطأ"}"
                    )
                }
            }
        }
    }

    fun openWhatsAppStatement(context: Context, customer: CustomerEntity) {
        viewModelScope.launch {
            val txs = repository.getCustomerTransactionsSnapshot(customer.id)
            val dateFmt = SimpleDateFormat("MM/dd HH:mm", Locale("ar"))
            val sb = StringBuilder()
            sb.appendLine("*كشف حساب عميل — كافيه المستقبل*")
            sb.appendLine("العميل: ${customer.name} (${customer.vipTierArabic()})")
            sb.appendLine("نقاط الولاء: *${customer.loyaltyPoints} نقطة*")
            sb.appendLine("إجمالي المستحق: *${customer.debtBalanceLyd.roundToInt()} د.ل*")
            if (txs.isNotEmpty()) {
                sb.appendLine("----------------")
                sb.appendLine("آخر الحركات:")
                txs.take(8).forEach { tx ->
                    val kind = if (tx.type == "DEBT") "سحب" else "سداد"
                    sb.appendLine("• ${dateFmt.format(Date(tx.timestamp))} [$kind] ${tx.amountLyd.roundToInt()} د.ل (${tx.note})")
                }
            }
            sb.appendLine("----------------")
            sb.appendLine("شكراً لزيارتكم كافيه المستقبل ☕")

            val encodedMsg = URLEncoder.encode(sb.toString(), "UTF-8")
            val digits = customer.phone.filter { it.isDigit() }
            val intlPhone = when {
                digits.startsWith("218") -> digits
                digits.startsWith("09") -> "218" + digits.drop(1)
                digits.startsWith("9") && digits.length == 9 -> "218$digits"
                else -> digits
            }
            val url = if (intlPhone.isNotBlank()) {
                "https://wa.me/$intlPhone?text=$encodedMsg"
            } else {
                "https://wa.me/?text=$encodedMsg"
            }
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                _statusToast.value = "تعذر فتح واتساب على هذا الجهاز"
            }
        }
    }

    fun exportReport(context: Context, isMonthly: Boolean, isPdf: Boolean) {
        viewModelScope.launch {
            try {
                val since = if (isMonthly) CafeRepository.startOfMonthMillis() else CafeRepository.startOfTodayMillis()
                val periodLabel = if (isMonthly) "التقرير الشهري" else "التقرير اليومي"
                val reportOrders = repository.getOrdersSince(since)
                val reportExpenses = repository.getExpensesSince(since)
                val reportWithdrawals = repository.getWithdrawalsSince(since)
                val allCustomers = repository.getCustomersSnapshot()

                val uri = withContext(Dispatchers.IO) {
                    if (isPdf) {
                        ReportExporter.exportPdfReport(
                            context,
                            periodLabel,
                            reportOrders,
                            reportExpenses,
                            reportWithdrawals,
                            allCustomers
                        )
                    } else {
                        ReportExporter.exportExcelCsvReport(
                            context,
                            periodLabel,
                            reportOrders,
                            reportExpenses,
                            reportWithdrawals,
                            allCustomers
                        )
                    }
                }
                val mime = if (isPdf) "application/pdf" else "text/csv"
                val title = if (isPdf) "مشاركة $periodLabel (PDF)" else "مشاركة $periodLabel (Excel CSV)"
                ReportExporter.shareExportedFile(context, uri, mime, title)
            } catch (e: Exception) {
                Log.e(TAG, "Export failed", e)
                _statusToast.value = "تعذر تصدير التقرير: ${e.localizedMessage ?: "خطأ"}"
            }
        }
    }

    fun toggleKdsSound() {
        _kdsSoundEnabled.value = !_kdsSoundEnabled.value
        if (_kdsSoundEnabled.value) {
            playNewOrderChime()
        }
    }

    fun playNewOrderChime() {
        if (!_kdsSoundEnabled.value) return
        viewModelScope.launch(Dispatchers.Default) {
            runCatching {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
            }
        }
    }

    fun updateOrderKdsStatus(orderId: Long, status: KdsStatus) {
        viewModelScope.launch {
            repository.updateKdsStatus(orderId, status.name)
            val target = orders.value.firstOrNull { it.id == orderId }
            if (target != null) {
                val branch = _activeBranch.value
                cloudSync.syncOrder(
                    branchId = branch.id.ifBlank { "main_branch" },
                    branchName = branch.name,
                    localOrderId = target.id,
                    itemsSummary = target.summaryText,
                    totalLyd = target.totalLyd,
                    paymentMethod = target.paymentMethod,
                    orderType = target.orderType,
                    kdsStatus = status.name,
                    staffName = target.staffName ?: "المالك"
                )
            }
            if (status == KdsStatus.READY) {
                _statusToast.value = "الطلب #$orderId أصبح جاهزاً للتسليم"
            }
        }
    }

    fun setColorPreset(preset: AppColorPreset) {
        viewModelScope.launch { themePrefs.updateColorPreset(preset) }
    }

    fun setBackgroundStyle(style: AppBackgroundStyle) {
        viewModelScope.launch { themePrefs.updateBackgroundStyle(style) }
    }

    fun setIconShapeStyle(shapeStyle: AppIconShapeStyle) {
        viewModelScope.launch { themePrefs.updateIconShapeStyle(shapeStyle) }
    }

    fun setIconVariant(variant: AppIconVariant) {
        viewModelScope.launch { themePrefs.updateIconVariant(variant) }
    }

    fun setGlassIntensity(intensity: AppGlassIntensity) {
        viewModelScope.launch { themePrefs.updateGlassIntensity(intensity) }
    }

    fun clearStatusToast() {
        _statusToast.value = null
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
