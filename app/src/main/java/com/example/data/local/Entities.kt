package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MenuCategory(val arabicTitle: String) {
    ESPRESSO("إسبريسو"),
    MILK_DRINKS("مشروبات الحليب"),
    COLD_EXTRAS("بارد وإضافات")
}

enum class StaffRole(val arabicTitle: String) {
    OWNER("المالك"),
    CASHIER("كاشير"),
    BARISTA("باريستا")
}

enum class OrderType(val arabicTitle: String) {
    TAKEAWAY("سفري"),
    DINE_IN("صالة"),
    DELIVERY("توصيل")
}

@Entity(tableName = "staff_members")
data class StaffMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String, // StaffRole.name
    val pinCode: String,
    val isActive: Boolean = true
)

@Entity(tableName = "shifts")
data class ShiftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val staffId: Long,
    val staffName: String,
    val openedAt: Long = System.currentTimeMillis(),
    val closedAt: Long? = null,
    val openingCashLyd: Int,
    val expectedCashLyd: Int = openingCashLyd,
    val actualCashLyd: Int? = null,
    val varianceLyd: Int? = null,
    val status: String = "OPEN", // "OPEN" or "CLOSED"
    val aiHandoverSummary: String? = null
)

@Entity(tableName = "held_orders")
data class HeldOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val itemsJson: String,
    val orderType: String = OrderType.TAKEAWAY.name,
    val tableNumber: Int? = null,
    val discountLyd: Int = 0,
    val totalLyd: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // MenuCategory.name
    val priceLyd: Int,
    val iconKey: String,
    val isAvailable: Boolean = true
)

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
    @PrimaryKey val key: String,
    val arabicName: String,
    val unit: String,
    val displayUnit: String,
    val displayDivisor: Double,
    val currentQuantity: Double,
    val capacityQuantity: Double,
    val minAlertThreshold: Double,
    val costPerUnitLyd: Double,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recipes",
    primaryKeys = ["menuItemId", "inventoryKey"],
    foreignKeys = [
        ForeignKey(
            entity = MenuItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = InventoryItemEntity::class,
            parentColumns = ["key"],
            childColumns = ["inventoryKey"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("inventoryKey")]
)
data class RecipeIngredientEntity(
    val menuItemId: Long,
    val inventoryKey: String,
    val quantityPerServing: Double
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val debtBalanceLyd: Double = 0.0,
    val loyaltyPoints: Int = 0,
    val totalSpentLyd: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun vipTierArabic(): String = when {
        totalSpentLyd >= 1200 -> "بلاتيني 👑"
        totalSpentLyd >= 500 -> "ذهبي ★"
        totalSpentLyd >= 150 -> "فضي ◆"
        else -> "برونزي"
    }
}

enum class KdsStatus(val arabicLabel: String) {
    PENDING("قيد الانتظار"),
    PREPARING("قيد التحضير"),
    READY("جاهز")
}

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val totalLyd: Int,
    val discountLyd: Int = 0,
    val costLyd: Double,
    val paymentMethod: String, // "CASH", "CARD", "CREDIT", or "SPLIT"
    val cashAmountLyd: Int = 0,
    val cardAmountLyd: Int = 0,
    val splitCount: Int = 1,
    val paymentBreakdown: String = "",
    val loyaltyPointsEarned: Int = 0,
    val loyaltyPointsRedeemed: Int = 0,
    val orderType: String = OrderType.TAKEAWAY.name,
    val tableNumber: Int? = null,
    val branchName: String = "الفرع الرئيسي",
    val staffId: Long? = null,
    val staffName: String? = null,
    val shiftId: Long? = null,
    val customerId: Long? = null,
    val customerName: String? = null,
    val summaryText: String,
    val kdsStatus: String = KdsStatus.PENDING.name,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderId")]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val menuItemId: Long,
    val itemName: String,
    val quantity: Int,
    val unitPriceLyd: Int,
    val unitCostLyd: Double
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountLyd: Int,
    val category: String = "تشغيل",
    val shiftId: Long? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "personal_withdrawals")
data class PersonalWithdrawalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String = "صاحب المقهى",
    val note: String,
    val amountLyd: Int,
    val shiftId: Long? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "credit_transactions")
data class CreditTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val type: String, // "DEBT" or "PAYMENT"
    val amountLyd: Double,
    val note: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class RecipeIngredientWithStock(
    val menuItemId: Long,
    val inventoryKey: String,
    val quantityPerServing: Double,
    val costPerUnitLyd: Double,
    val arabicName: String
)
