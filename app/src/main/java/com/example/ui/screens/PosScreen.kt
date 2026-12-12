package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Loyalty
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CustomerEntity
import com.example.data.local.HeldOrderEntity
import com.example.data.local.MenuCategory
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderType
import com.example.data.repository.CheckoutResult
import com.example.ui.CartEntry
import com.example.ui.theme.AppIconVariant
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CoffeeGold
import com.example.ui.theme.CoffeeGoldBright
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.LocalThemeSettings
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PosScreen(
    menuItems: List<MenuItemEntity>,
    customers: List<CustomerEntity>,
    heldOrders: List<HeldOrderEntity>,
    selectedCategory: MenuCategory?,
    cartEntries: List<CartEntry>,
    orderType: OrderType,
    selectedTable: Int?,
    discountLyd: Int,
    selectedCustomer: CustomerEntity? = null,
    redeemPoints: Int = 0,
    lastReceipt: CheckoutResult?,
    onSelectCategory: (MenuCategory?) -> Unit,
    onSelectOrderType: (OrderType, Int?) -> Unit,
    onSetDiscount: (Int) -> Unit,
    onSelectCustomer: (CustomerEntity?, Int) -> Unit = { _, _ -> },
    onAddToCart: (Long, Int, String) -> Unit,
    onDecrementSimple: (Long) -> Unit,
    onClearCart: () -> Unit,
    onHoldCart: () -> Unit,
    onResumeHeldOrder: (HeldOrderEntity) -> Unit,
    onDeleteHeldOrder: (Long) -> Unit,
    onCheckoutCash: () -> Unit,
    onCheckoutCard: (String) -> Unit,
    onCheckoutCredit: (String, String) -> Unit,
    onCheckoutSplit: (Int, Int, Int, Int, String, String?, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onDismissReceipt: () -> Unit,
    onShareReceipt: (CheckoutResult) -> Unit,
    onPrintBluetooth: (CheckoutResult) -> Unit = {},
    onPrintSystem: (CheckoutResult) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showCreditDialog by remember { mutableStateOf(false) }
    var showHeldOrdersDialog by remember { mutableStateOf(false) }
    var showDiscountDialog by remember { mutableStateOf(false) }
    var showLoyaltyDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var showCardTerminalDialog by remember { mutableStateOf(false) }
    var modifierTargetItem by remember { mutableStateOf<MenuItemEntity?>(null) }

    val filteredMenu = remember(menuItems, selectedCategory) {
        if (selectedCategory == null) menuItems
        else menuItems.filter { it.category == selectedCategory.name }
    }

    val menuMap = remember(menuItems) { menuItems.associateBy { it.id } }

    val qtyByItemId = remember(cartEntries) {
        cartEntries.groupBy { it.menuItemId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
    }

    val subtotalLyd = remember(cartEntries, menuMap) {
        cartEntries.sumOf { entry ->
            val basePrice = menuMap[entry.menuItemId]?.priceLyd ?: 0
            (basePrice + entry.extraPriceLyd) * entry.quantity
        }
    }
    val appliedDiscount = discountLyd.coerceIn(0, subtotalLyd)
    val pointsDiscount = (redeemPoints / 10).coerceAtMost((subtotalLyd - appliedDiscount).coerceAtLeast(0))
    val finalTotalLyd = (subtotalLyd - appliedDiscount - pointsDiscount).coerceAtLeast(0)
    val totalQty = remember(cartEntries) { cartEntries.sumOf { it.quantity } }

    Column(modifier = modifier.fillMaxSize()) {
        // Order Type + Tables + Held Orders Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OrderTypeChip(
                label = "سفري",
                icon = Icons.Filled.ShoppingBag,
                selected = orderType == OrderType.TAKEAWAY,
                onClick = { onSelectOrderType(OrderType.TAKEAWAY, null) }
            )
            OrderTypeChip(
                label = if (orderType == OrderType.DINE_IN && selectedTable != null) "طاولة $selectedTable" else "صالة",
                icon = Icons.Filled.TableRestaurant,
                selected = orderType == OrderType.DINE_IN,
                onClick = {
                    val nextTable = if (orderType == OrderType.DINE_IN) ((selectedTable ?: 1) % 8) + 1 else 1
                    onSelectOrderType(OrderType.DINE_IN, nextTable)
                }
            )
            OrderTypeChip(
                label = "توصيل",
                icon = Icons.Filled.DeliveryDining,
                selected = orderType == OrderType.DELIVERY,
                onClick = { onSelectOrderType(OrderType.DELIVERY, null) }
            )

            if (heldOrders.isNotEmpty()) {
                Surface(
                    onClick = { showHeldOrdersDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    color = NeonAmber.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, NeonAmber),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("held_orders_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.PauseCircle, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                        Text(
                            text = "معلقة (${heldOrders.size})",
                            style = MaterialTheme.typography.labelLarge.copy(color = NeonAmber, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // Category Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CategoryPill(
                label = "الكل (${menuItems.size})",
                selected = selectedCategory == null,
                onClick = { onSelectCategory(null) },
                testTag = "category_all"
            )
            MenuCategory.entries.forEach { cat ->
                CategoryPill(
                    label = cat.arabicTitle,
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    testTag = "category_${cat.name.lowercase()}"
                )
            }
        }

        // Menu Grid + Floating Cart Bar
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val columns = if (maxWidth >= 600.dp) 3 else 2
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 6.dp,
                    bottom = if (cartEntries.isNotEmpty()) 165.dp else 96.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredMenu, key = { it.id }) { item ->
                    val qty = qtyByItemId[item.id] ?: 0
                    PosMenuItemCard(
                        item = item,
                        quantityInCart = qty,
                        onAdd = { if (item.isAvailable) onAddToCart(item.id, 0, "") },
                        onDecrement = { onDecrementSimple(item.id) },
                        onOpenModifiers = { if (item.isAvailable) modifierTargetItem = item }
                    )
                }
            }

            // Floating Checkout Cart Bar
            androidx.compose.animation.AnimatedVisibility(
                visible = cartEntries.isNotEmpty(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                val primaryAccent = MaterialTheme.colorScheme.primary
                val secondaryAccent = MaterialTheme.colorScheme.secondary

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = GlassCardElevated,
                    border = BorderStroke(
                        1.5.dp,
                        Brush.horizontalGradient(listOf(primaryAccent, secondaryAccent))
                    ),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { showLoyaltyDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedCustomer != null) primaryAccent.copy(alpha = 0.2f) else GlassCardSurface,
                                border = BorderStroke(1.dp, if (selectedCustomer != null) primaryAccent else BorderGlass),
                                modifier = Modifier.testTag("loyalty_picker_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Loyalty, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = selectedCustomer?.let {
                                            if (pointsDiscount > 0) "${it.name} (-$pointsDiscount د.ل)" else "${it.name} (${it.loyaltyPoints} ن)"
                                        } ?: "ولاء / عميل",
                                        style = MaterialTheme.typography.labelSmall.copy(color = primaryAccent)
                                    )
                                }
                            }

                            Surface(
                                onClick = { showDiscountDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                color = if (appliedDiscount > 0) NeonAmber.copy(alpha = 0.2f) else GlassCardSurface,
                                border = BorderStroke(1.dp, if (appliedDiscount > 0) NeonAmber else BorderGlass)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = if (appliedDiscount > 0) "خصم -$appliedDiscount" else "خصم",
                                        style = MaterialTheme.typography.labelSmall.copy(color = NeonAmber)
                                    )
                                }
                            }

                            Surface(
                                onClick = { showSplitDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                color = GlassCardSurface,
                                border = BorderStroke(1.dp, secondaryAccent.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("split_bill_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Filled.CallSplit, contentDescription = null, tint = secondaryAccent, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "تقسيم / مختلط",
                                        style = MaterialTheme.typography.labelSmall.copy(color = secondaryAccent)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "الفاتورة ($totalQty)",
                                    style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary)
                                )
                                IconButton(
                                    onClick = onHoldCart,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PauseCircle,
                                        contentDescription = "تعليق الطلب",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onClearCart,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "تفريغ السلة",
                                        tint = Color(0xFFFF4D6D),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Text(
                                text = "$finalTotalLyd د.ل",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = primaryAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = onCheckoutCash,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonEmerald,
                                    contentColor = OledBlack
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(46.dp)
                                    .testTag("checkout_cash_button")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("كاش", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { showCardTerminalDialog = true },
                                border = BorderStroke(1.2.dp, secondaryAccent),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = secondaryAccent),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("checkout_card_button")
                            ) {
                                Icon(Icons.Filled.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("بطاقة", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { showCreditDialog = true },
                                border = BorderStroke(1.2.dp, CoffeeGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoffeeGoldBright),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("checkout_credit_button")
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("آجل", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    modifierTargetItem?.let { target ->
        DrinkModifiersDialog(
            item = target,
            onDismiss = { modifierTargetItem = null },
            onAddWithModifiers = { extra, note ->
                modifierTargetItem = null
                onAddToCart(target.id, extra, note)
            }
        )
    }

    if (showDiscountDialog) {
        DiscountDialog(
            currentDiscount = appliedDiscount,
            maxTotal = subtotalLyd,
            onDismiss = { showDiscountDialog = false },
            onApply = { disc ->
                showDiscountDialog = false
                onSetDiscount(disc)
            }
        )
    }

    if (showHeldOrdersDialog) {
        HeldOrdersDialog(
            heldOrders = heldOrders,
            onResume = {
                showHeldOrdersDialog = false
                onResumeHeldOrder(it)
            },
            onDelete = onDeleteHeldOrder,
            onDismiss = { showHeldOrdersDialog = false }
        )
    }

    if (showCreditDialog) {
        CreditCheckoutDialog(
            totalLyd = finalTotalLyd,
            existingCustomers = customers,
            onDismiss = { showCreditDialog = false },
            onConfirm = { name, phone ->
                showCreditDialog = false
                onCheckoutCredit(name, phone)
            }
        )
    }

    if (showLoyaltyDialog) {
        LoyaltyCustomerPickerDialog(
            customers = customers,
            selectedCustomer = selectedCustomer,
            currentRedeemPoints = redeemPoints,
            maxDiscountLyd = (subtotalLyd - appliedDiscount).coerceAtLeast(0),
            onDismiss = { showLoyaltyDialog = false },
            onApply = { cust, pts ->
                showLoyaltyDialog = false
                onSelectCustomer(cust, pts)
            }
        )
    }

    if (showSplitDialog) {
        SplitBillDialog(
            totalLyd = finalTotalLyd,
            existingCustomers = customers,
            onDismiss = { showSplitDialog = false },
            onConfirmSplit = { cash, card, credit, splitCount, breakdown, custName, custPhone ->
                showSplitDialog = false
                onCheckoutSplit(cash, card, credit, splitCount, breakdown, custName, custPhone)
            }
        )
    }

    if (showCardTerminalDialog) {
        CardTerminalDialog(
            totalLyd = finalTotalLyd,
            onDismiss = { showCardTerminalDialog = false },
            onConfirm = { label ->
                showCardTerminalDialog = false
                onCheckoutCard(label)
            }
        )
    }

    lastReceipt?.let { receipt ->
        ThermalReceiptDialog(
            receipt = receipt,
            onPrintBluetooth = { onPrintBluetooth(receipt) },
            onPrintSystem = { onPrintSystem(receipt) },
            onShare = { onShareReceipt(receipt) },
            onDismiss = onDismissReceipt
        )
    }
}

@Composable
private fun OrderTypeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val secondary = MaterialTheme.colorScheme.secondary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) secondary.copy(alpha = 0.2f) else GlassCardSurface,
        border = BorderStroke(1.dp, if (selected) secondary else BorderGlass),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) secondary else TextSecondary, modifier = Modifier.size(15.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(color = if (selected) secondary else TextSecondary)
            )
        }
    }
}

@Composable
private fun CategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) primary.copy(alpha = 0.22f) else GlassCardSurface,
        border = BorderStroke(1.dp, if (selected) primary else BorderGlass),
        modifier = Modifier
            .height(38.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) primary else TextSecondary
                )
            )
        }
    }
}

@Composable
private fun PosMenuItemCard(
    item: MenuItemEntity,
    quantityInCart: Int,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    onOpenModifiers: () -> Unit
) {
    val themeSettings = LocalThemeSettings.current
    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary
    val iconShape = themeSettings.resolveIconContainerShape()
    val outlined = themeSettings.iconVariant == AppIconVariant.OUTLINED

    val available = item.isAvailable
    val active = quantityInCart > 0 && available
    val borderColor = if (active) secondaryAccent else primaryAccent.copy(alpha = if (available) 0.45f else 0.18f)
    val icon = iconForMenuKey(item.iconKey, outlined)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (available) 1f else 0.48f)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (active) {
                    Brush.verticalGradient(listOf(secondaryAccent.copy(alpha = 0.14f), GlassCardSurface))
                } else {
                    Brush.verticalGradient(listOf(GlassCardSurface, DeepSpaceSurface))
                }
            )
            .border(BorderStroke(if (active) 1.5.dp else 1.dp, borderColor), RoundedCornerShape(18.dp))
            .clickable(enabled = available, onClick = onAdd)
            .padding(12.dp)
            .testTag("menu_item_${item.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(iconShape)
                    .background(primaryAccent.copy(alpha = 0.16f))
                    .border(1.dp, primaryAccent.copy(alpha = 0.55f), iconShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = item.name,
                    tint = primaryAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (available) {
                    IconButton(
                        onClick = onOpenModifiers,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "إضافات وتخصيص",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (!available) {
                    Text(
                        text = "نفد",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color(0xFFFF4D6D),
                            fontWeight = FontWeight.Bold
                        )
                    )
                } else if (active) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(secondaryAccent)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$quantityInCart×",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = OledBlack,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                } else {
                    Text(
                        text = "${item.priceLyd} د.ل",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = primaryAccent,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium.copy(
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        if (active) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.priceLyd * quantityInCart} د.ل",
                    style = MaterialTheme.typography.labelLarge.copy(color = secondaryAccent)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1B2436))
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "إنقاص", tint = TextPrimary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = onAdd,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(secondaryAccent.copy(alpha = 0.2f))
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "زيادة", tint = secondaryAccent, modifier = Modifier.size(16.dp))
                    }
                }
            }
        } else {
            Text(
                text = categoryLabel(item.category),
                style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DrinkModifiersDialog(
    item: MenuItemEntity,
    onDismiss: () -> Unit,
    onAddWithModifiers: (Int, String) -> Unit
) {
    var extraShot by remember { mutableStateOf(false) }
    var oatMilk by remember { mutableStateOf(false) }
    var caramelSyrup by remember { mutableStateOf(false) }
    var sugarLevel by remember { mutableStateOf("وسط") }

    val extraCost = (if (extraShot) 2 else 0) + (if (oatMilk) 2 else 0) + (if (caramelSyrup) 2 else 0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("تخصيص: ${item.name}", color = MaterialTheme.colorScheme.primary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModifierToggleRow("إكسترا شوت إسبريسو (+2 د.ل)", extraShot) { extraShot = !extraShot }
                ModifierToggleRow("حليب شوفان / لوز (+2 د.ل)", oatMilk) { oatMilk = !oatMilk }
                ModifierToggleRow("نكهة فانيليا / كراميل (+2 د.ل)", caramelSyrup) { caramelSyrup = !caramelSyrup }
                Text("مستوى السكر:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("بدون", "وسط", "زيادة").forEach { lvl ->
                        Surface(
                            onClick = { sugarLevel = lvl },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sugarLevel == lvl) NeonCyan.copy(alpha = 0.22f) else GlassCardSurface,
                            border = BorderStroke(1.dp, if (sugarLevel == lvl) NeonCyan else BorderGlass)
                        ) {
                            Text(
                                text = lvl,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = if (sugarLevel == lvl) NeonCyan else TextSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parts = buildList {
                        if (extraShot) add("إكسترا شوت")
                        if (oatMilk) add("حليب نباتي")
                        if (caramelSyrup) add("نكهة")
                        if (sugarLevel != "وسط") add("سكر $sugarLevel")
                    }
                    onAddWithModifiers(extraCost, parts.joinToString(" + "))
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = OledBlack)
            ) {
                Text("إضافة (${item.priceLyd + extraCost} د.ل)", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = TextSecondary) }
        }
    )
}

@Composable
private fun ModifierToggleRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(12.dp),
        color = if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else GlassCardSurface,
        border = BorderStroke(1.dp, if (checked) MaterialTheme.colorScheme.primary else BorderGlass),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = if (checked) "✓ $label" else label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = if (checked) MaterialTheme.colorScheme.primary else TextPrimary
            )
        )
    }
}

@Composable
private fun DiscountDialog(
    currentDiscount: Int,
    maxTotal: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    var discText by remember { mutableStateOf(if (currentDiscount > 0) currentDiscount.toString() else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("تطبيق خصم على الفاتورة", color = NeonAmber) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الإجمالي قبل الخصم: $maxTotal د.ل", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 15, 20).forEach { pct ->
                        val amt = (maxTotal * pct) / 100
                        OutlinedButton(onClick = { discText = amt.toString() }) {
                            Text("$pct%")
                        }
                    }
                }
                OutlinedTextField(
                    value = discText,
                    onValueChange = { discText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("قيمة الخصم (د.ل)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply((discText.toIntOrNull() ?: 0).coerceIn(0, maxTotal)) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = OledBlack)
            ) {
                Text("تطبيق", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = TextSecondary) }
        }
    )
}

@Composable
private fun HeldOrdersDialog(
    heldOrders: List<HeldOrderEntity>,
    onResume: (HeldOrderEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("الطلبات المعلقة", color = NeonAmber) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                heldOrders.forEach { held ->
                    Surface(
                        onClick = { onResume(held) },
                        shape = RoundedCornerShape(12.dp),
                        color = GlassCardSurface,
                        border = BorderStroke(1.dp, BorderGlass),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(held.label, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                                Text("${held.totalLyd} د.ل • اضغط للاستئناف", style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan))
                            }
                            IconButton(onClick = { onDelete(held.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف", tint = Color(0xFFFF4D6D))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق", color = TextSecondary) }
        }
    )
}

@Composable
private fun ThermalReceiptDialog(
    receipt: CheckoutResult,
    onPrintBluetooth: () -> Unit,
    onPrintSystem: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val payAr = when (receipt.paymentMethod) {
        "CARD" -> "بطاقة / مصرفي"
        "CREDIT" -> "آجل (على الحساب)"
        "SPLIT" -> "دفع مقسم / مختلط"
        else -> "نقدي"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = NeonEmerald)
                Text("إيصال رقم #${receipt.orderId}", color = NeonEmerald)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OledBlack.copy(alpha = 0.7f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("كافيه المستقبل (${receipt.branchName})", style = MaterialTheme.typography.titleMedium.copy(color = CoffeeGoldBright))
                    Text("الكاشير: ${receipt.staffName ?: "النظام"}", style = MaterialTheme.typography.labelSmall)
                    Text("الطلبات: ${receipt.summary}", style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                    Text("الإجمالي المدفوع: ${receipt.totalLyd} د.ل ($payAr)", style = MaterialTheme.typography.titleMedium.copy(color = NeonCyan))
                    if (receipt.paymentBreakdown.isNotBlank()) {
                        Text("التفاصيل: ${receipt.paymentBreakdown}", style = MaterialTheme.typography.labelSmall.copy(color = NeonAmber))
                    }
                    if (receipt.loyaltyPointsEarned > 0) {
                        Text("★ نقاط الولاء المكتسبة: +${receipt.loyaltyPointsEarned} نقطة", style = MaterialTheme.typography.labelSmall.copy(color = NeonEmerald))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onPrintBluetooth,
                        colors = ButtonDefaults.buttonColors(containerColor = CoffeeGoldBright, contentColor = OledBlack),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).height(42.dp).testTag("print_bluetooth_button")
                    ) {
                        Icon(Icons.Filled.Bluetooth, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("بلوتوث", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onPrintSystem,
                        border = BorderStroke(1.dp, NeonCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).height(42.dp).testTag("print_pdf_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onShare,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = OledBlack)
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("مشاركة", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق", color = TextSecondary) }
        }
    )
}

@Composable
private fun CreditCheckoutDialog(
    totalLyd: Int,
    existingCustomers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = {
            Text(
                text = "تسجيل فاتورة آجل ($totalLyd د.ل)",
                style = MaterialTheme.typography.titleLarge.copy(color = CoffeeGoldBright)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (existingCustomers.isNotEmpty()) {
                    Text(
                        text = "اختر عميلاً سابقاً أو أدخل اسماً جديداً:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingCustomers.take(6).forEach { cust ->
                            Surface(
                                onClick = {
                                    name = cust.name
                                    phone = cust.phone
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = GlassCardSurface,
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = cust.name,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelLarge.copy(color = NeonCyan)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم العميل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف (للـ WhatsApp)") },
                    placeholder = { Text("091xxxxxxx") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, phone) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CoffeeGold, contentColor = OledBlack)
            ) {
                Text("تأكيد القيد", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun LoyaltyCustomerPickerDialog(
    customers: List<CustomerEntity>,
    selectedCustomer: CustomerEntity?,
    currentRedeemPoints: Int,
    maxDiscountLyd: Int,
    onDismiss: () -> Unit,
    onApply: (CustomerEntity?, Int) -> Unit
) {
    var picked by remember { mutableStateOf(selectedCustomer) }
    var redeemChecked by remember { mutableStateOf(currentRedeemPoints > 0) }
    val redeemablePts = picked?.loyaltyPoints?.coerceAtMost(maxDiscountLyd * 10) ?: 0
    val redeemableDiscount = redeemablePts / 10

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("عميل VIP ونقاط الولاء", color = CoffeeGoldBright) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("يكسب العميل نقطة واحدة لكل 1 د.ل (كل 10 نقاط = خصم 1 د.ل).", style = MaterialTheme.typography.labelSmall)
                if (customers.isEmpty()) {
                    Text("لا يوجد عملاء مسجلون بعد. يمكنك إضافة عميل من تبويب الآجل.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customers.forEach { cust ->
                            val isSel = picked?.id == cust.id
                            Surface(
                                onClick = { picked = if (isSel) null else cust },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) CoffeeGold.copy(alpha = 0.25f) else GlassCardSurface,
                                border = BorderStroke(1.dp, if (isSel) CoffeeGoldBright else BorderGlass)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                    Text("${cust.name} • ${cust.vipTierArabic()}", style = MaterialTheme.typography.labelLarge.copy(color = CoffeeGoldBright))
                                    Text("${cust.loyaltyPoints} نقطة", style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan))
                                }
                            }
                        }
                    }
                }
                picked?.let { cust ->
                    if (redeemableDiscount > 0) {
                        ModifierToggleRow(
                            label = "استبدال ${redeemableDiscount * 10} نقطة بخصم $redeemableDiscount د.ل (الرصيد: ${cust.loyaltyPoints})",
                            checked = redeemChecked,
                            onToggle = { redeemChecked = !redeemChecked }
                        )
                    } else {
                        Text("رصيد النقاط الحالي: ${cust.loyaltyPoints} (يلزم 10 نقاط على الأقل للخصم)", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(picked, if (redeemChecked && picked != null) redeemableDiscount * 10 else 0) },
                colors = ButtonDefaults.buttonColors(containerColor = CoffeeGoldBright, contentColor = OledBlack)
            ) {
                Text("اعتماد", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = { onApply(null, 0) }) { Text("بدون عميل", color = TextSecondary) }
        }
    )
}

@Composable
private fun CardTerminalDialog(
    totalLyd: Int,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val terminals = listOf("تداول (بطاقة)", "موبي كاش", "سداد", "POS مصرفي", "يسر باي")
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("الدفع الإلكتروني ($totalLyd د.ل)", color = NeonCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اختر وسيلة الدفع الإلكتروني أو البطاقة:", style = MaterialTheme.typography.bodyMedium)
                terminals.forEach { term ->
                    Surface(
                        onClick = { onConfirm(term) },
                        shape = RoundedCornerShape(12.dp),
                        color = GlassCardSurface,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(term, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                            Icon(Icons.Filled.CreditCard, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء", color = TextSecondary) } }
    )
}

@Composable
private fun SplitBillDialog(
    totalLyd: Int,
    existingCustomers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onConfirmSplit: (Int, Int, Int, Int, String, String?, String) -> Unit
) {
    var splitCount by remember { mutableIntStateOf(2) }
    var cashText by remember { mutableStateOf((totalLyd / 2).toString()) }
    var cardText by remember { mutableStateOf((totalLyd - (totalLyd / 2)).toString()) }
    var creditText by remember { mutableStateOf("0") }
    var custName by remember { mutableStateOf("") }
    var custPhone by remember { mutableStateOf("") }

    val cash = cashText.toIntOrNull() ?: 0
    val card = cardText.toIntOrNull() ?: 0
    val credit = creditText.toIntOrNull() ?: 0
    val enteredSum = cash + card + credit
    val perPerson = if (splitCount > 0) (totalLyd + splitCount - 1) / splitCount else totalLyd
    val valid = enteredSum == totalLyd && (credit == 0 || custName.isNotBlank())

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("تقسيم الفاتورة والدفع المختلط ($totalLyd د.ل)", color = NeonCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تقسيم على الأشخاص (متساوي):", style = MaterialTheme.typography.labelLarge.copy(color = CoffeeGoldBright))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (2..6).forEach { count ->
                        Surface(
                            onClick = { splitCount = count },
                            shape = RoundedCornerShape(10.dp),
                            color = if (splitCount == count) NeonCyan.copy(alpha = 0.22f) else GlassCardSurface,
                            border = BorderStroke(1.dp, if (splitCount == count) NeonCyan else BorderGlass)
                        ) {
                            Text(
                                text = "$count أشخاص",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = if (splitCount == count) NeonCyan else TextPrimary
                            )
                        }
                    }
                }
                Text("حصة الفرد التقريبية: $perPerson د.ل", style = MaterialTheme.typography.labelSmall.copy(color = NeonEmerald))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = cashText,
                        onValueChange = { cashText = it.filter(Char::isDigit) },
                        label = { Text("كاش") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cardText,
                        onValueChange = { cardText = it.filter(Char::isDigit) },
                        label = { Text("بطاقة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = creditText,
                        onValueChange = { creditText = it.filter(Char::isDigit) },
                        label = { Text("آجل") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (credit > 0) {
                    if (existingCustomers.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            existingCustomers.take(5).forEach { c ->
                                Surface(
                                    onClick = { custName = c.name; custPhone = c.phone },
                                    shape = RoundedCornerShape(10.dp),
                                    color = GlassCardSurface,
                                    border = BorderStroke(1.dp, CoffeeGold.copy(alpha = 0.5f))
                                ) {
                                    Text(c.name, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = custName,
                        onValueChange = { custName = it },
                        label = { Text("اسم عميل الآجل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val diff = totalLyd - enteredSum
                Text(
                    text = if (diff == 0) "المجموع متطابق ($totalLyd د.ل)" else "المتبقي للتطابق: $diff د.ل",
                    style = MaterialTheme.typography.labelSmall.copy(color = if (diff == 0) NeonEmerald else NeonAmber)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val breakdown = buildList {
                        if (cash > 0) add("نقدي $cash")
                        if (card > 0) add("بطاقة $card")
                        if (credit > 0) add("آجل $credit")
                    }.joinToString(" + ") + " (تقسيم على $splitCount)"
                    onConfirmSplit(cash, card, credit, splitCount, breakdown, custName.ifBlank { null }, custPhone)
                },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = OledBlack)
            ) {
                Text("اعتماد التقسيم", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء", color = TextSecondary) } }
    )
}

private fun categoryLabel(category: String): String =
    MenuCategory.entries.firstOrNull { it.name == category }?.arabicTitle ?: "مشروبات"

private fun iconForMenuKey(key: String, outlined: Boolean): ImageVector = when {
    key.contains("iced") -> if (outlined) Icons.Outlined.AcUnit else Icons.Filled.AcUnit
    key.contains("mojito") -> if (outlined) Icons.Outlined.LocalBar else Icons.Filled.LocalBar
    key.contains("croissant") -> if (outlined) Icons.Outlined.BakeryDining else Icons.Filled.BakeryDining
    key.contains("espresso") || key.contains("americano") -> if (outlined) Icons.Outlined.Coffee else Icons.Filled.Coffee
    else -> if (outlined) Icons.Outlined.LocalCafe else Icons.Filled.LocalCafe
}
