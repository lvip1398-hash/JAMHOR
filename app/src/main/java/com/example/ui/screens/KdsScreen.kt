package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.KdsStatus
import com.example.data.local.OrderEntity
import com.example.data.repository.CafeRepository
import com.example.ui.components.GlassCard
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CoffeeGoldBright
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun KdsScreen(
    orders: List<OrderEntity>,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onTestSound: () -> Unit,
    onUpdateStatus: (Long, KdsStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf<KdsStatus?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val startToday = remember { CafeRepository.startOfTodayMillis() }
    val todayOrders = remember(orders, startToday) {
        orders.filter { it.timestamp >= startToday }
    }

    val pendingCount = todayOrders.count { it.kdsStatus == KdsStatus.PENDING.name }
    val preparingCount = todayOrders.count { it.kdsStatus == KdsStatus.PREPARING.name }
    val readyCount = todayOrders.count { it.kdsStatus == KdsStatus.READY.name }

    val displayedOrders = remember(todayOrders, statusFilter) {
        val list = if (statusFilter == null) todayOrders
        else todayOrders.filter { it.kdsStatus == statusFilter!!.name }
        // Prioritize PENDING & PREPARING at top, oldest first within active statuses so FIFO order is clear
        list.sortedWith(
            compareBy<OrderEntity> {
                when (it.kdsStatus) {
                    KdsStatus.PENDING.name -> 0
                    KdsStatus.PREPARING.name -> 1
                    else -> 2
                }
            }.thenByDescending { it.timestamp }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // KDS Command Header
        GlassCard(
            borderColor = NeonCyan.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestaurantMenu,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "شاشة المطبخ والباريستا (KDS)",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "تحديث فوري للطلبات الواردة من الكاشير والصوت",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onTestSound,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(GlassCardSurface)
                            .testTag("kds_test_sound_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VolumeUp,
                            contentDescription = "اختبار التنبيه الصوتي",
                            tint = CoffeeGoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (soundEnabled) NeonEmerald.copy(alpha = 0.18f) else GlassCardSurface)
                            .testTag("kds_toggle_sound_button")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = if (soundEnabled) "التنبيه الصوتي مفعل" else "التنبيه الصوتي صامت",
                            tint = if (soundEnabled) NeonEmerald else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filter Pills with Live Counts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KdsFilterChip(
                    label = "الكل (${todayOrders.size})",
                    selected = statusFilter == null,
                    accent = CoffeeGoldBright,
                    onClick = { statusFilter = null }
                )
                KdsFilterChip(
                    label = "انتظار ($pendingCount)",
                    selected = statusFilter == KdsStatus.PENDING,
                    accent = NeonAmber,
                    onClick = { statusFilter = KdsStatus.PENDING }
                )
                KdsFilterChip(
                    label = "تحضير ($preparingCount)",
                    selected = statusFilter == KdsStatus.PREPARING,
                    accent = NeonCyan,
                    onClick = { statusFilter = KdsStatus.PREPARING }
                )
                KdsFilterChip(
                    label = "جاهز ($readyCount)",
                    selected = statusFilter == KdsStatus.READY,
                    accent = NeonEmerald,
                    onClick = { statusFilter = KdsStatus.READY }
                )
            }
        }

        if (displayedOrders.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(borderColor = BorderGlass, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HourglassTop,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "لا توجد طلبات في هذه القائمة حالياً",
                            style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                        )
                        Text(
                            text = "أي طلب جديد من الكاشير أو المساعد الصوتي سيظهر هنا فوراً مع تنبيه صوتي.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val cols = when {
                    maxWidth >= 840.dp -> 3
                    maxWidth >= 560.dp -> 2
                    else -> 1
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 104.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(displayedOrders, key = { it.id }) { order ->
                        KdsOrderTicketCard(
                            order = order,
                            nowMillis = nowMillis,
                            onStatusSelected = { newStatus ->
                                onUpdateStatus(order.id, newStatus)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KdsFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else OledBlack.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (selected) accent else BorderGlass),
        modifier = Modifier.height(36.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) accent else TextSecondary
                )
            )
        }
    }
}

@Composable
private fun KdsOrderTicketCard(
    order: OrderEntity,
    nowMillis: Long,
    onStatusSelected: (KdsStatus) -> Unit
) {
    val currentStatus = KdsStatus.entries.firstOrNull { it.name == order.kdsStatus } ?: KdsStatus.PENDING
    val statusColor by animateColorAsState(
        targetValue = when (currentStatus) {
            KdsStatus.PENDING -> NeonAmber
            KdsStatus.PREPARING -> NeonCyan
            KdsStatus.READY -> NeonEmerald
        },
        label = "kdsTicketColor"
    )

    val elapsedSec = ((nowMillis - order.timestamp) / 1000L).coerceAtLeast(0L)
    val mins = elapsedSec / 60L
    val secs = elapsedSec % 60L
    val timerText = String.format("%02d:%02d", mins, secs)

    GlassCard(
        borderColor = statusColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kds_ticket_${order.id}")
    ) {
        // Ticket Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, statusColor)
                ) {
                    Text(
                        text = "#${order.id}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Text(
                    text = if (order.paymentMethod == "CREDIT") {
                        "آجل (${order.customerName ?: "عميل"})"
                    } else {
                        "نقدي"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(color = CoffeeGoldBright)
                )
            }

            Text(
                text = "⏱ $timerText",
                style = MaterialTheme.typography.labelLarge.copy(color = statusColor)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Order Items
        val parts = order.summaryText.split("،").map { it.trim() }.filter { it.isNotEmpty() }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            parts.forEach { itemLine ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = itemLine,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3-State Status Toggle Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(OledBlack.copy(alpha = 0.65f))
                .border(1.dp, BorderGlass, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KdsStatusButton(
                label = "انتظار",
                icon = Icons.Filled.HourglassTop,
                active = currentStatus == KdsStatus.PENDING,
                activeColor = NeonAmber,
                onClick = { onStatusSelected(KdsStatus.PENDING) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("kds_status_pending_${order.id}")
            )
            KdsStatusButton(
                label = "تحضير",
                icon = Icons.Filled.LocalFireDepartment,
                active = currentStatus == KdsStatus.PREPARING,
                activeColor = NeonCyan,
                onClick = { onStatusSelected(KdsStatus.PREPARING) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("kds_status_preparing_${order.id}")
            )
            KdsStatusButton(
                label = "جاهز",
                icon = Icons.Filled.CheckCircle,
                active = currentStatus == KdsStatus.READY,
                activeColor = NeonEmerald,
                onClick = { onStatusSelected(KdsStatus.READY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("kds_status_ready_${order.id}")
            )
        }
    }
}

@Composable
private fun KdsStatusButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) activeColor else Color.Transparent)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) OledBlack else TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                color = if (active) OledBlack else TextSecondary,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}
