package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CafeDao {
    // Staff
    @Query("SELECT * FROM staff_members WHERE isActive = 1 ORDER BY id ASC")
    fun observeStaff(): Flow<List<StaffMemberEntity>>

    @Query("SELECT COUNT(*) FROM staff_members")
    suspend fun getStaffCount(): Int

    @Query("SELECT * FROM staff_members WHERE id = :id LIMIT 1")
    suspend fun getStaffById(id: Long): StaffMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(staff: StaffMemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffList(staff: List<StaffMemberEntity>)

    // Shifts
    @Query("SELECT * FROM shifts ORDER BY openedAt DESC")
    fun observeShifts(): Flow<List<ShiftEntity>>

    @Query("SELECT * FROM shifts WHERE status = 'OPEN' ORDER BY openedAt DESC LIMIT 1")
    fun observeOpenShift(): Flow<ShiftEntity?>

    @Query("SELECT * FROM shifts WHERE status = 'OPEN' ORDER BY openedAt DESC LIMIT 1")
    suspend fun getOpenShiftSnapshot(): ShiftEntity?

    @Insert
    suspend fun insertShift(shift: ShiftEntity): Long

    @Update
    suspend fun updateShift(shift: ShiftEntity)

    // Held Orders
    @Query("SELECT * FROM held_orders ORDER BY createdAt DESC")
    fun observeHeldOrders(): Flow<List<HeldOrderEntity>>

    @Insert
    suspend fun insertHeldOrder(held: HeldOrderEntity): Long

    @Query("DELETE FROM held_orders WHERE id = :id")
    suspend fun deleteHeldOrder(id: Long)

    // Menu & Inventory
    @Query("SELECT * FROM menu_items ORDER BY id ASC")
    fun observeMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT * FROM menu_items ORDER BY id ASC")
    suspend fun getMenuItemsSnapshot(): List<MenuItemEntity>

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun getMenuCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItem(item: MenuItemEntity): Long

    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)

    @Query("UPDATE menu_items SET isAvailable = :available WHERE id = :id")
    suspend fun setMenuItemAvailability(id: Long, available: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryItems(items: List<InventoryItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipes(recipes: List<RecipeIngredientEntity>)

    @Query("SELECT * FROM inventory_items ORDER BY arabicName ASC")
    fun observeInventory(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_items")
    suspend fun getInventorySnapshot(): List<InventoryItemEntity>

    @Query(
        """
        SELECT r.menuItemId, r.inventoryKey, r.quantityPerServing, i.costPerUnitLyd, i.arabicName
        FROM recipes r
        INNER JOIN inventory_items i ON r.inventoryKey = i.`key`
        """
    )
    suspend fun getAllRecipeDetails(): List<RecipeIngredientWithStock>

    @Query("UPDATE inventory_items SET currentQuantity = MAX(0.0, currentQuantity - :delta), lastUpdated = :now WHERE `key` = :key")
    suspend fun deductInventory(key: String, delta: Double, now: Long = System.currentTimeMillis())

    @Query("UPDATE inventory_items SET currentQuantity = currentQuantity + :delta, capacityQuantity = MAX(capacityQuantity, currentQuantity + :delta), lastUpdated = :now WHERE `key` = :key")
    suspend fun addInventoryStock(key: String, delta: Double, now: Long = System.currentTimeMillis())

    @Query("UPDATE inventory_items SET currentQuantity = :quantity, capacityQuantity = MAX(capacityQuantity, :quantity), lastUpdated = :now WHERE `key` = :key")
    suspend fun setInventoryQuantity(key: String, quantity: Double, now: Long = System.currentTimeMillis())

    // Orders
    @Query("SELECT * FROM orders ORDER BY timestamp DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE timestamp >= :since ORDER BY timestamp DESC")
    suspend fun getOrdersSinceSnapshot(since: Long): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE shiftId = :shiftId ORDER BY timestamp DESC")
    suspend fun getOrdersForShift(shiftId: Long): List<OrderEntity>

    @Query("SELECT * FROM order_items WHERE orderId IN (SELECT id FROM orders WHERE timestamp >= :since)")
    suspend fun getOrderItemsSince(since: Long): List<OrderItemEntity>

    @Insert
    suspend fun insertOrder(order: OrderEntity): Long

    @Query("UPDATE orders SET kdsStatus = :status WHERE id = :orderId")
    suspend fun updateOrderKdsStatus(orderId: Long, status: String)

    @Insert
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    // Expenses & Personal Withdrawals
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE timestamp >= :since ORDER BY timestamp DESC")
    suspend fun getExpensesSinceSnapshot(since: Long): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE shiftId = :shiftId")
    suspend fun getExpensesForShift(shiftId: Long): List<ExpenseEntity>

    @Insert
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Query("SELECT * FROM personal_withdrawals ORDER BY timestamp DESC")
    fun observeWithdrawals(): Flow<List<PersonalWithdrawalEntity>>

    @Query("SELECT * FROM personal_withdrawals WHERE timestamp >= :since ORDER BY timestamp DESC")
    suspend fun getWithdrawalsSinceSnapshot(since: Long): List<PersonalWithdrawalEntity>

    @Query("SELECT * FROM personal_withdrawals WHERE shiftId = :shiftId")
    suspend fun getWithdrawalsForShift(shiftId: Long): List<PersonalWithdrawalEntity>

    @Insert
    suspend fun insertWithdrawal(withdrawal: PersonalWithdrawalEntity): Long

    // Customers & Credit
    @Query("SELECT * FROM customers ORDER BY debtBalanceLyd DESC, updatedAt DESC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers")
    suspend fun getCustomersSnapshot(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE name = :name LIMIT 1")
    suspend fun getCustomerByName(name: String): CustomerEntity?

    @Insert
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Insert
    suspend fun insertCreditTransaction(tx: CreditTransactionEntity)

    @Query("SELECT * FROM credit_transactions WHERE customerId = :customerId ORDER BY timestamp DESC")
    fun observeCreditTransactions(customerId: Long): Flow<List<CreditTransactionEntity>>

    @Query("SELECT * FROM credit_transactions WHERE customerId = :customerId ORDER BY timestamp DESC")
    suspend fun getCreditTransactionsSnapshot(customerId: Long): List<CreditTransactionEntity>

    @Transaction
    suspend fun seedInitialCafeData(
        inventory: List<InventoryItemEntity>,
        menuAndRecipes: List<Pair<MenuItemEntity, List<Pair<String, Double>>>>,
        defaultStaff: List<StaffMemberEntity>
    ) {
        if (getStaffCount() == 0) {
            insertStaffList(defaultStaff)
        }
        if (getMenuCount() > 0) return
        insertInventoryItems(inventory)
        menuAndRecipes.forEach { (menuItem, ingredients) ->
            val menuId = insertMenuItem(menuItem)
            val recipeRows = ingredients.map { (invKey, qty) ->
                RecipeIngredientEntity(
                    menuItemId = menuId,
                    inventoryKey = invKey,
                    quantityPerServing = qty
                )
            }
            insertRecipes(recipeRows)
        }
    }
}
