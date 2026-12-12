package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.CafeDao
import com.example.data.local.CafeDatabase
import com.example.data.local.CreditTransactionEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.HeldOrderEntity
import com.example.data.local.InventoryItemEntity
import com.example.data.local.MenuCategory
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderItemEntity
import com.example.data.local.OrderType
import com.example.data.local.PersonalWithdrawalEntity
import com.example.data.local.ShiftEntity
import com.example.data.local.StaffMemberEntity
import com.example.data.local.StaffRole
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.roundToInt

data class CartLine(
    val menuItem: MenuItemEntity,
    val quantity: Int,
    val extraPriceLyd: Int = 0,
    val modifiersNote: String = ""
)

data class CheckoutResult(
    val orderId: Long,
    val totalLyd: Int,
    val estimatedProfitLyd: Int,
    val summary: String,
    val paymentMethod: String,
    val paymentBreakdown: String = "",
    val splitCount: Int = 1,
    val loyaltyPointsEarned: Int = 0,
    val orderType: String,
    val tableNumber: Int?,
    val staffName: String?,
    val branchName: String = "الفرع الرئيسي",
    val customerEntitySnapshot: CustomerEntity? = null
)

data class ShiftSummaryStats(
    val shift: ShiftEntity,
    val cashSalesLyd: Int,
    val cardSalesLyd: Int,
    val creditSalesLyd: Int,
    val expensesLyd: Int,
    val withdrawalsLyd: Int,
    val expectedDrawerCashLyd: Int,
    val orderCount: Int
)

class CafeRepository(
    private val db: CafeDatabase,
    private val dao: CafeDao = db.cafeDao()
) {
    val staffMembers: Flow<List<StaffMemberEntity>> = dao.observeStaff()
    val shifts: Flow<List<ShiftEntity>> = dao.observeShifts()
    val openShift: Flow<ShiftEntity?> = dao.observeOpenShift()
    val heldOrders: Flow<List<HeldOrderEntity>> = dao.observeHeldOrders()
    val menuItems: Flow<List<MenuItemEntity>> = dao.observeMenuItems()
    val inventoryItems: Flow<List<InventoryItemEntity>> = dao.observeInventory()
    val orders: Flow<List<OrderEntity>> = dao.observeOrders()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()
    val withdrawals: Flow<List<PersonalWithdrawalEntity>> = dao.observeWithdrawals()
    val customers: Flow<List<CustomerEntity>> = dao.observeCustomers()

    fun observeCustomerTransactions(customerId: Long): Flow<List<CreditTransactionEntity>> =
        dao.observeCreditTransactions(customerId)

    suspend fun getCustomerTransactionsSnapshot(customerId: Long): List<CreditTransactionEntity> =
        dao.getCreditTransactionsSnapshot(customerId)

    suspend fun ensureSeeded() {
        val defaultStaff = listOf(
            StaffMemberEntity(name = "المالك (المدير)", role = StaffRole.OWNER.name, pinCode = "0000"),
            StaffMemberEntity(name = "كاشير الصالة", role = StaffRole.CASHIER.name, pinCode = "1111"),
            StaffMemberEntity(name = "الباريستا", role = StaffRole.BARISTA.name, pinCode = "2222")
        )

        val inventory = listOf(
            InventoryItemEntity(
                key = "coffee_beans",
                arabicName = "بن قهوة إسبريسو",
                unit = "جم",
                displayUnit = "كجم",
                displayDivisor = 1000.0,
                currentQuantity = 10_000.0,
                capacityQuantity = 10_000.0,
                minAlertThreshold = 1_500.0,
                costPerUnitLyd = 0.085
            ),
            InventoryItemEntity(
                key = "milk",
                arabicName = "حليب طازج",
                unit = "مل",
                displayUnit = "لتر",
                displayDivisor = 1000.0,
                currentQuantity = 24_000.0,
                capacityQuantity = 24_000.0,
                minAlertThreshold = 4_000.0,
                costPerUnitLyd = 0.006
            ),
            InventoryItemEntity(
                key = "paper_cups",
                arabicName = "أكواب ورقية",
                unit = "كوب",
                displayUnit = "كوب",
                displayDivisor = 1.0,
                currentQuantity = 500.0,
                capacityQuantity = 500.0,
                minAlertThreshold = 80.0,
                costPerUnitLyd = 0.25
            ),
            InventoryItemEntity(
                key = "ice",
                arabicName = "ثلج نقي",
                unit = "جم",
                displayUnit = "كجم",
                displayDivisor = 1000.0,
                currentQuantity = 15_000.0,
                capacityQuantity = 15_000.0,
                minAlertThreshold = 2_000.0,
                costPerUnitLyd = 0.002
            ),
            InventoryItemEntity(
                key = "chocolate_syrup",
                arabicName = "صوص شوكولاتة وموكا",
                unit = "مل",
                displayUnit = "لتر",
                displayDivisor = 1000.0,
                currentQuantity = 2_000.0,
                capacityQuantity = 2_000.0,
                minAlertThreshold = 300.0,
                costPerUnitLyd = 0.025
            ),
            InventoryItemEntity(
                key = "condensed_milk",
                arabicName = "حليب مكثف محلى",
                unit = "مل",
                displayUnit = "لتر",
                displayDivisor = 1000.0,
                currentQuantity = 2_000.0,
                capacityQuantity = 2_000.0,
                minAlertThreshold = 300.0,
                costPerUnitLyd = 0.020
            ),
            InventoryItemEntity(
                key = "mojito_mix",
                arabicName = "سيروب نعناع وليمون",
                unit = "مل",
                displayUnit = "لتر",
                displayDivisor = 1000.0,
                currentQuantity = 3_000.0,
                capacityQuantity = 3_000.0,
                minAlertThreshold = 400.0,
                costPerUnitLyd = 0.020
            ),
            InventoryItemEntity(
                key = "croissant_stock",
                arabicName = "كرواسون طازج",
                unit = "قطعة",
                displayUnit = "قطعة",
                displayDivisor = 1.0,
                currentQuantity = 40.0,
                capacityQuantity = 40.0,
                minAlertThreshold = 8.0,
                costPerUnitLyd = 2.50
            )
        )

        val menuAndRecipes = listOf(
            MenuItemEntity(name = "إسبريسو سنجل", category = MenuCategory.ESPRESSO.name, priceLyd = 3, iconKey = "espresso") to
                listOf("coffee_beans" to 9.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "إسبريسو دبل", category = MenuCategory.ESPRESSO.name, priceLyd = 5, iconKey = "double_espresso") to
                listOf("coffee_beans" to 18.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "ماكياتو", category = MenuCategory.ESPRESSO.name, priceLyd = 4, iconKey = "macchiato") to
                listOf("coffee_beans" to 9.0, "milk" to 40.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "أمريكانو", category = MenuCategory.ESPRESSO.name, priceLyd = 5, iconKey = "americano") to
                listOf("coffee_beans" to 18.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "كابتشينو", category = MenuCategory.MILK_DRINKS.name, priceLyd = 6, iconKey = "cappuccino") to
                listOf("coffee_beans" to 18.0, "milk" to 150.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "لاتيه", category = MenuCategory.MILK_DRINKS.name, priceLyd = 7, iconKey = "latte") to
                listOf("coffee_beans" to 18.0, "milk" to 180.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "فلات وايت", category = MenuCategory.MILK_DRINKS.name, priceLyd = 7, iconKey = "flat_white") to
                listOf("coffee_beans" to 18.0, "milk" to 140.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "موكا", category = MenuCategory.MILK_DRINKS.name, priceLyd = 8, iconKey = "mocha") to
                listOf("coffee_beans" to 18.0, "milk" to 150.0, "chocolate_syrup" to 25.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "سبانيش لاتيه", category = MenuCategory.MILK_DRINKS.name, priceLyd = 9, iconKey = "spanish_latte") to
                listOf("coffee_beans" to 18.0, "milk" to 150.0, "condensed_milk" to 30.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "آيس لاتيه", category = MenuCategory.COLD_EXTRAS.name, priceLyd = 8, iconKey = "iced_latte") to
                listOf("coffee_beans" to 18.0, "milk" to 160.0, "ice" to 100.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "آيس أمريكانو", category = MenuCategory.COLD_EXTRAS.name, priceLyd = 6, iconKey = "iced_americano") to
                listOf("coffee_beans" to 18.0, "ice" to 120.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "موهيتو", category = MenuCategory.COLD_EXTRAS.name, priceLyd = 8, iconKey = "mojito") to
                listOf("mojito_mix" to 40.0, "ice" to 120.0, "paper_cups" to 1.0),
            MenuItemEntity(name = "كرواسون", category = MenuCategory.COLD_EXTRAS.name, priceLyd = 5, iconKey = "croissant") to
                listOf("croissant_stock" to 1.0)
        )

        dao.seedInitialCafeData(inventory, menuAndRecipes, defaultStaff)
    }

    suspend fun addStaffMember(name: String, role: StaffRole, pinCode: String): Long {
        return dao.insertStaff(
            StaffMemberEntity(
                name = name.trim(),
                role = role.name,
                pinCode = pinCode.trim()
            )
        )
    }

    suspend fun openShift(staff: StaffMemberEntity, openingCashLyd: Int): ShiftEntity {
        val existing = dao.getOpenShiftSnapshot()
        if (existing != null) return existing
        val shift = ShiftEntity(
            staffId = staff.id,
            staffName = staff.name,
            openingCashLyd = openingCashLyd.coerceAtLeast(0),
            expectedCashLyd = openingCashLyd.coerceAtLeast(0),
            status = "OPEN"
        )
        val id = dao.insertShift(shift)
        return shift.copy(id = id)
    }

    suspend fun getShiftStats(shift: ShiftEntity): ShiftSummaryStats {
        val shiftOrders = dao.getOrdersForShift(shift.id)
        val shiftExpenses = dao.getExpensesForShift(shift.id)
        val shiftWithdrawals = dao.getWithdrawalsForShift(shift.id)

        val cashSales = shiftOrders.sumOf {
            when (it.paymentMethod) {
                "CASH" -> it.totalLyd
                "SPLIT" -> it.cashAmountLyd
                else -> 0
            }
        }
        val cardSales = shiftOrders.sumOf {
            when (it.paymentMethod) {
                "CARD" -> it.totalLyd
                "SPLIT" -> it.cardAmountLyd
                else -> 0
            }
        }
        val creditSales = shiftOrders.sumOf {
            when (it.paymentMethod) {
                "CREDIT" -> it.totalLyd
                "SPLIT" -> (it.totalLyd - it.cashAmountLyd - it.cardAmountLyd).coerceAtLeast(0)
                else -> 0
            }
        }
        val expTotal = shiftExpenses.sumOf { it.amountLyd }
        val wdTotal = shiftWithdrawals.sumOf { it.amountLyd }
        val expectedDrawer = (shift.openingCashLyd + cashSales - expTotal - wdTotal).coerceAtLeast(0)

        return ShiftSummaryStats(
            shift = shift,
            cashSalesLyd = cashSales,
            cardSalesLyd = cardSales,
            creditSalesLyd = creditSales,
            expensesLyd = expTotal,
            withdrawalsLyd = wdTotal,
            expectedDrawerCashLyd = expectedDrawer,
            orderCount = shiftOrders.size
        )
    }

    suspend fun closeShift(
        shift: ShiftEntity,
        actualCashLyd: Int,
        aiHandoverSummary: String?
    ): ShiftEntity {
        val stats = getShiftStats(shift)
        val variance = actualCashLyd - stats.expectedDrawerCashLyd
        val closed = shift.copy(
            closedAt = System.currentTimeMillis(),
            expectedCashLyd = stats.expectedDrawerCashLyd,
            actualCashLyd = actualCashLyd,
            varianceLyd = variance,
            status = "CLOSED",
            aiHandoverSummary = aiHandoverSummary
        )
        dao.updateShift(closed)
        return closed
    }

    suspend fun holdOrder(
        label: String,
        lines: List<CartLine>,
        orderType: OrderType,
        tableNumber: Int?,
        discountLyd: Int
    ) {
        val arr = JSONArray()
        var subtotal = 0
        lines.forEach { line ->
            val unitPrice = line.menuItem.priceLyd + line.extraPriceLyd
            subtotal += unitPrice * line.quantity
            arr.put(
                JSONObject().apply {
                    put("menuItemId", line.menuItem.id)
                    put("quantity", line.quantity)
                    put("extraPriceLyd", line.extraPriceLyd)
                    put("modifiersNote", line.modifiersNote)
                }
            )
        }
        val finalTotal = (subtotal - discountLyd).coerceAtLeast(0)
        dao.insertHeldOrder(
            HeldOrderEntity(
                label = label,
                itemsJson = arr.toString(),
                orderType = orderType.name,
                tableNumber = tableNumber,
                discountLyd = discountLyd,
                totalLyd = finalTotal
            )
        )
    }

    suspend fun deleteHeldOrder(id: Long) {
        dao.deleteHeldOrder(id)
    }

    suspend fun saveMenuItem(
        id: Long? = null,
        name: String,
        category: MenuCategory,
        priceLyd: Int,
        isAvailable: Boolean = true
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank() || priceLyd <= 0) return
        if (id != null && id > 0) {
            val existing = dao.getMenuItemsSnapshot().firstOrNull { it.id == id }
            if (existing != null) {
                dao.updateMenuItem(
                    existing.copy(
                        name = cleanName,
                        category = category.name,
                        priceLyd = priceLyd,
                        isAvailable = isAvailable
                    )
                )
            }
        } else {
            val newId = dao.insertMenuItem(
                MenuItemEntity(
                    name = cleanName,
                    category = category.name,
                    priceLyd = priceLyd,
                    iconKey = category.name.lowercase(),
                    isAvailable = isAvailable
                )
            )
            // Link default cup + espresso beans recipe so new drinks track stock automatically
            dao.insertRecipes(
                listOf(
                    com.example.data.local.RecipeIngredientEntity(newId, "coffee_beans", 18.0),
                    com.example.data.local.RecipeIngredientEntity(newId, "paper_cups", 1.0)
                )
            )
        }
    }

    suspend fun toggleMenuItemAvailability(id: Long, available: Boolean) {
        dao.setMenuItemAvailability(id, available)
    }

    suspend fun placeOrder(
        lines: List<CartLine>,
        paymentMethod: String,
        orderType: OrderType = OrderType.TAKEAWAY,
        tableNumber: Int? = null,
        discountLyd: Int = 0,
        staff: StaffMemberEntity? = null,
        customerId: Long? = null,
        customerName: String? = null,
        customerPhone: String = "",
        cashAmountLyd: Int = 0,
        cardAmountLyd: Int = 0,
        creditAmountLyd: Int = 0,
        splitCount: Int = 1,
        paymentBreakdown: String = "",
        redeemLoyaltyPoints: Int = 0,
        branchName: String = "الفرع الرئيسي"
    ): CheckoutResult {
        require(lines.isNotEmpty()) { "السلة فارغة" }
        return db.withTransaction {
            val now = System.currentTimeMillis()
            val allRecipes = dao.getAllRecipeDetails().groupBy { it.menuItemId }
            val activeShift = dao.getOpenShiftSnapshot()

            var subtotalLyd = 0
            var totalCost = 0.0
            val orderItemsToInsert = mutableListOf<OrderItemEntity>()

            lines.forEach { line ->
                val unitPrice = line.menuItem.priceLyd + line.extraPriceLyd
                subtotalLyd += unitPrice * line.quantity
                val recipe = allRecipes[line.menuItem.id].orEmpty()
                val unitCost = recipe.sumOf { it.quantityPerServing * it.costPerUnitLyd }
                totalCost += unitCost * line.quantity

                recipe.forEach { ing ->
                    dao.deductInventory(
                        key = ing.inventoryKey,
                        delta = ing.quantityPerServing * line.quantity,
                        now = now
                    )
                }

                val itemLabel = if (line.modifiersNote.isNotBlank()) {
                    "${line.menuItem.name} (${line.modifiersNote})"
                } else {
                    line.menuItem.name
                }

                orderItemsToInsert += OrderItemEntity(
                    orderId = 0L,
                    menuItemId = line.menuItem.id,
                    itemName = itemLabel,
                    quantity = line.quantity,
                    unitPriceLyd = unitPrice,
                    unitCostLyd = unitCost
                )
            }

            val existingCustomer = when {
                customerId != null -> dao.getCustomerById(customerId)
                !customerName.isNullOrBlank() -> dao.getCustomerByName(customerName.trim())
                else -> null
            }

            val usableRedeemPoints = if (existingCustomer != null) {
                redeemLoyaltyPoints.coerceIn(0, existingCustomer.loyaltyPoints)
            } else {
                0
            }
            val loyaltyDiscountLyd = usableRedeemPoints / 10
            val actualPointsRedeemed = loyaltyDiscountLyd * 10
            val appliedDiscount = (discountLyd + loyaltyDiscountLyd).coerceIn(0, subtotalLyd)
            val totalLyd = (subtotalLyd - appliedDiscount).coerceAtLeast(0)

            val summary = lines.joinToString("، ") { line ->
                val mod = if (line.modifiersNote.isNotBlank()) " [${line.modifiersNote}]" else ""
                "${line.quantity}× ${line.menuItem.name}$mod"
            }

            val finalCash = when (paymentMethod) {
                "CASH" -> totalLyd
                "SPLIT" -> cashAmountLyd.coerceIn(0, totalLyd)
                else -> 0
            }
            val finalCard = when (paymentMethod) {
                "CARD" -> totalLyd
                "SPLIT" -> cardAmountLyd.coerceIn(0, totalLyd - finalCash)
                else -> 0
            }
            val finalCredit = when (paymentMethod) {
                "CREDIT" -> totalLyd
                "SPLIT" -> creditAmountLyd.coerceIn(0, totalLyd - finalCash - finalCard)
                else -> 0
            }

            val pointsEarned = totalLyd
            var resolvedCustomer: CustomerEntity? = null

            if (finalCredit > 0 || existingCustomer != null || !customerName.isNullOrBlank()) {
                val cleanName = existingCustomer?.name
                    ?: customerName?.trim().orEmpty().ifEmpty { "عميل آجل" }
                val targetCustomer = if (existingCustomer != null) {
                    val updated = existingCustomer.copy(
                        phone = customerPhone.ifBlank { existingCustomer.phone },
                        debtBalanceLyd = existingCustomer.debtBalanceLyd + finalCredit.toDouble(),
                        loyaltyPoints = (existingCustomer.loyaltyPoints - actualPointsRedeemed + pointsEarned).coerceAtLeast(0),
                        totalSpentLyd = existingCustomer.totalSpentLyd + totalLyd,
                        updatedAt = now
                    )
                    dao.updateCustomer(updated)
                    updated
                } else {
                    val insertedId = dao.insertCustomer(
                        CustomerEntity(
                            name = cleanName,
                            phone = customerPhone.trim(),
                            debtBalanceLyd = finalCredit.toDouble(),
                            loyaltyPoints = pointsEarned,
                            totalSpentLyd = totalLyd,
                            updatedAt = now
                        )
                    )
                    CustomerEntity(
                        id = insertedId,
                        name = cleanName,
                        phone = customerPhone.trim(),
                        debtBalanceLyd = finalCredit.toDouble(),
                        loyaltyPoints = pointsEarned,
                        totalSpentLyd = totalLyd,
                        updatedAt = now
                    )
                }
                resolvedCustomer = targetCustomer

                if (finalCredit > 0) {
                    dao.insertCreditTransaction(
                        CreditTransactionEntity(
                            customerId = targetCustomer.id,
                            type = "DEBT",
                            amountLyd = finalCredit.toDouble(),
                            note = "فاتورة: $summary",
                            timestamp = now
                        )
                    )
                }
            }

            val orderId = dao.insertOrder(
                OrderEntity(
                    totalLyd = totalLyd,
                    discountLyd = appliedDiscount,
                    costLyd = totalCost,
                    paymentMethod = paymentMethod,
                    cashAmountLyd = finalCash,
                    cardAmountLyd = finalCard,
                    splitCount = splitCount.coerceAtLeast(1),
                    paymentBreakdown = paymentBreakdown,
                    loyaltyPointsEarned = if (resolvedCustomer != null) pointsEarned else 0,
                    loyaltyPointsRedeemed = actualPointsRedeemed,
                    orderType = orderType.name,
                    tableNumber = tableNumber,
                    branchName = branchName,
                    staffId = staff?.id,
                    staffName = staff?.name,
                    shiftId = activeShift?.id,
                    customerId = resolvedCustomer?.id,
                    customerName = resolvedCustomer?.name,
                    summaryText = summary,
                    timestamp = now
                )
            )
            dao.insertOrderItems(orderItemsToInsert.map { it.copy(orderId = orderId) })

            CheckoutResult(
                orderId = orderId,
                totalLyd = totalLyd,
                estimatedProfitLyd = (totalLyd - totalCost).roundToInt(),
                summary = summary,
                paymentMethod = paymentMethod,
                paymentBreakdown = paymentBreakdown,
                splitCount = splitCount.coerceAtLeast(1),
                loyaltyPointsEarned = if (resolvedCustomer != null) pointsEarned else 0,
                orderType = orderType.name,
                tableNumber = tableNumber,
                staffName = staff?.name,
                branchName = branchName,
                customerEntitySnapshot = resolvedCustomer
            )
        }
    }

    suspend fun addExpense(title: String, amountLyd: Int, category: String = "تشغيل") {
        val activeShift = dao.getOpenShiftSnapshot()
        dao.insertExpense(
            ExpenseEntity(
                title = title.trim(),
                amountLyd = amountLyd,
                category = category,
                shiftId = activeShift?.id
            )
        )
    }

    suspend fun addWithdrawal(personName: String, note: String, amountLyd: Int) {
        val activeShift = dao.getOpenShiftSnapshot()
        dao.insertWithdrawal(
            PersonalWithdrawalEntity(
                personName = personName.trim().ifBlank { "صاحب المقهى" },
                note = note.trim().ifBlank { "مسحوب شخصي" },
                amountLyd = amountLyd,
                shiftId = activeShift?.id
            )
        )
    }

    suspend fun addOrUpdateCustomer(name: String, phone: String, initialDebtLyd: Double = 0.0): Long {
        val now = System.currentTimeMillis()
        val cleanName = name.trim()
        val existing = dao.getCustomerByName(cleanName)
        return if (existing != null) {
            dao.updateCustomer(
                existing.copy(
                    phone = phone.trim().ifBlank { existing.phone },
                    debtBalanceLyd = existing.debtBalanceLyd + initialDebtLyd,
                    updatedAt = now
                )
            )
            if (initialDebtLyd > 0.0) {
                dao.insertCreditTransaction(
                    CreditTransactionEntity(
                        customerId = existing.id,
                        type = "DEBT",
                        amountLyd = initialDebtLyd,
                        note = "رصيد مضاف",
                        timestamp = now
                    )
                )
            }
            existing.id
        } else {
            val id = dao.insertCustomer(
                CustomerEntity(
                    name = cleanName,
                    phone = phone.trim(),
                    debtBalanceLyd = initialDebtLyd,
                    updatedAt = now
                )
            )
            if (initialDebtLyd > 0.0) {
                dao.insertCreditTransaction(
                    CreditTransactionEntity(
                        customerId = id,
                        type = "DEBT",
                        amountLyd = initialDebtLyd,
                        note = "رصيد افتتاحي",
                        timestamp = now
                    )
                )
            }
            id
        }
    }

    suspend fun recordDebtPayment(customerId: Long, amountLyd: Double, note: String = "دفعة نقدية") {
        db.withTransaction {
            val customer = dao.getCustomerById(customerId) ?: return@withTransaction
            val applied = amountLyd.coerceAtMost(customer.debtBalanceLyd).coerceAtLeast(0.0)
            if (applied <= 0.0) return@withTransaction
            val now = System.currentTimeMillis()
            dao.updateCustomer(
                customer.copy(
                    debtBalanceLyd = (customer.debtBalanceLyd - applied).coerceAtLeast(0.0),
                    updatedAt = now
                )
            )
            dao.insertCreditTransaction(
                CreditTransactionEntity(
                    customerId = customerId,
                    type = "PAYMENT",
                    amountLyd = applied,
                    note = note,
                    timestamp = now
                )
            )
        }
    }

    suspend fun applyInventoryUpdates(updates: List<Triple<String, Double, Boolean>>) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            updates.forEach { (key, amount, isAbsolute) ->
                if (isAbsolute) {
                    dao.setInventoryQuantity(key, amount.coerceAtLeast(0.0), now)
                } else {
                    dao.addInventoryStock(key, amount, now)
                }
            }
        }
    }

    suspend fun updateKdsStatus(orderId: Long, status: String) {
        dao.updateOrderKdsStatus(orderId, status)
    }

    suspend fun getMenuItemsSnapshot(): List<MenuItemEntity> = dao.getMenuItemsSnapshot()
    suspend fun getInventorySnapshot(): List<InventoryItemEntity> = dao.getInventorySnapshot()
    suspend fun getCustomersSnapshot(): List<CustomerEntity> = dao.getCustomersSnapshot()
    suspend fun getOrdersSince(since: Long): List<OrderEntity> = dao.getOrdersSinceSnapshot(since)
    suspend fun getOrderItemsSince(since: Long): List<OrderItemEntity> = dao.getOrderItemsSince(since)
    suspend fun getExpensesSince(since: Long): List<ExpenseEntity> = dao.getExpensesSinceSnapshot(since)
    suspend fun getWithdrawalsSince(since: Long): List<PersonalWithdrawalEntity> = dao.getWithdrawalsSinceSnapshot(since)

    companion object {
        fun startOfTodayMillis(): Long {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

        fun startOfMonthMillis(): Long {
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }
    }
}
