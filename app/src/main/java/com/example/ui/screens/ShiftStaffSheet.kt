package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.ShiftEntity
import com.example.data.local.StaffMemberEntity
import com.example.data.local.StaffRole
import com.example.data.repository.ShiftSummaryStats
import com.example.ui.components.GlassCard
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CoffeeGold
import com.example.ui.theme.CoffeeGoldBright
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftStaffSheet(
    staffMembers: List<StaffMemberEntity>,
    activeStaff: StaffMemberEntity?,
    openShift: ShiftEntity?,
    activeShiftStats: ShiftSummaryStats?,
    recentShifts: List<ShiftEntity>,
    isClosingShift: Boolean,
    onSwitchStaffWithPin: (StaffMemberEntity, String) -> Boolean,
    onAddStaff: (String, StaffRole, String) -> Unit,
    onOpenShift: (Int) -> Unit,
    onCloseShift: (Int) -> Unit,
    onPrintShiftReport: (ShiftSummaryStats) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var openingCashText by remember { mutableStateOf("200") }
    var actualCashText by remember { mutableStateOf("") }
    var showCloseDialog by remember { mutableStateOf(false) }
    var pinTargetStaff by remember { mutableStateOf<StaffMemberEntity?>(null) }
    var showAddStaffDialog by remember { mutableStateOf(false) }

    val isOwner = activeStaff?.role == StaffRole.OWNER.name
    val dateFmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale("ar")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepSpaceSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Badge, contentDescription = null, tint = CoffeeGoldBright)
                    Text(
                        text = "الورديات والموظفون والصلاحيات",
                        style = MaterialTheme.typography.titleLarge.copy(color = CoffeeGoldBright)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = TextSecondary)
                }
            }

            // Active Staff Switcher
            GlassCard(borderColor = NeonCyan.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("المستخدم النشط حالياً", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = "${activeStaff?.name ?: "المالك"} (${roleLabel(activeStaff?.role)})",
                            style = MaterialTheme.typography.titleMedium.copy(color = NeonCyan, fontWeight = FontWeight.Bold)
                        )
                    }
                    if (isOwner) {
                        OutlinedButton(
                            onClick = { showAddStaffDialog = true },
                            border = BorderStroke(1.dp, CoffeeGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoffeeGoldBright),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("موظف", style = MaterialTheme.typography.labelLarge.copy(color = CoffeeGoldBright))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "اضغط لتبديل الموظف (الرموز الافتراضية: المالك 0000 • الكاشير 1111 • الباريستا 2222):",
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(modifier = Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    staffMembers.forEach { member ->
                        val current = member.id == activeStaff?.id
                        Surface(
                            onClick = { if (!current) pinTargetStaff = member },
                            shape = RoundedCornerShape(12.dp),
                            color = if (current) NeonCyan.copy(alpha = 0.16f) else OledBlack.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (current) NeonCyan else BorderGlass),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (current) NeonCyan else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(member.name, style = MaterialTheme.typography.labelLarge)
                                }
                                Text(
                                    text = if (current) "نشط الآن" else roleLabel(member.role),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (current) NeonEmerald else CoffeeGoldBright
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Active Shift / Cash Drawer Z-Report Card
            GlassCard(
                borderColor = if (openShift != null) NeonEmerald.copy(alpha = 0.65f) else NeonAmber.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (openShift == null) {
                    Text(
                        text = "لا توجد وردية مفتوحة حالياً",
                        style = MaterialTheme.typography.titleMedium.copy(color = NeonAmber)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = openingCashText,
                        onValueChange = { openingCashText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("العهدة الافتتاحية بالدرج (د.ل)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onOpenShift(openingCashText.toIntOrNull() ?: 0) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = OledBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_shift_button")
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بدء الوردية الآن", fontWeight = FontWeight.Bold)
                    }
                } else {
                    val stats = activeShiftStats
                    Text(
                        text = "وردية مفتوحة • ${openShift.staffName}",
                        style = MaterialTheme.typography.titleMedium.copy(color = NeonEmerald, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "بدأت: ${dateFmt.format(Date(openShift.openedAt))} | عهدة: ${openShift.openingCashLyd} د.ل",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (stats != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(OledBlack.copy(alpha = 0.55f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ShiftRow("الطلبات في الوردية", "${stats.orderCount}")
                            ShiftRow("مبيعات نقدية (كاش)", "${stats.cashSalesLyd} د.ل")
                            ShiftRow("مبيعات بطاقة / مصرفي", "${stats.cardSalesLyd} د.ل")
                            ShiftRow("مبيعات آجل", "${stats.creditSalesLyd} د.ل")
                            ShiftRow("المصروفات والمسحوبات", "-${stats.expensesLyd + stats.withdrawalsLyd} د.ل")
                            ShiftRow("النقد المتوقع بالدرج", "${stats.expectedDrawerCashLyd} د.ل", highlight = true)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (stats != null) {
                            OutlinedButton(
                                onClick = { onPrintShiftReport(stats) },
                                border = BorderStroke(1.dp, NeonCyan),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("print_shift_z_report_button")
                            ) {
                                Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Z-Report", fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = {
                                actualCashText = (stats?.expectedDrawerCashLyd ?: openShift.openingCashLyd).toString()
                                showCloseDialog = true
                            },
                            enabled = !isClosingShift,
                            colors = ButtonDefaults.buttonColors(containerColor = CoffeeGold, contentColor = OledBlack),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("close_shift_button")
                        ) {
                            if (isClosingShift) {
                                CircularProgressIndicator(color = OledBlack, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Filled.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إغلاق الوردية", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Closed Shifts Z-Report Archive
            val closedList = recentShifts.filter { it.status == "CLOSED" }.take(5)
            if (closedList.isNotEmpty()) {
                Text("سجل الورديات المغلقة (Z-Reports)", style = MaterialTheme.typography.titleMedium.copy(color = CoffeeGoldBright))
                closedList.forEach { sh ->
                    val variance = sh.varianceLyd ?: 0
                    val varColor = when {
                        variance == 0 -> NeonEmerald
                        variance > 0 -> NeonCyan
                        else -> NeonCoral
                    }
                    GlassCard(borderColor = varColor.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(sh.staffName, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = when {
                                    variance == 0 -> "مطابق (0 د.ل)"
                                    variance > 0 -> "فائض +$variance د.ل"
                                    else -> "عجز $variance د.ل"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(color = varColor)
                            )
                        }
                        sh.aiHandoverSummary?.let { summary ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(summary, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                        }
                    }
                }
            }
        }
    }

    pinTargetStaff?.let { target ->
        PinSwitchDialog(
            target = target,
            onDismiss = { pinTargetStaff = null },
            onConfirmPin = { pin ->
                val ok = onSwitchStaffWithPin(target, pin)
                if (ok) pinTargetStaff = null
                ok
            }
        )
    }

    if (showCloseDialog && activeShiftStats != null) {
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            containerColor = DeepSpaceSurface,
            title = { Text("جرد الدرج وإغلاق الوردية", color = CoffeeGoldBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "النقد المتوقع بالدرج: ${activeShiftStats.expectedDrawerCashLyd} د.ل",
                        style = MaterialTheme.typography.bodyLarge.copy(color = NeonCyan)
                    )
                    OutlinedTextField(
                        value = actualCashText,
                        onValueChange = { actualCashText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("المبلغ الفعلي المعدود بالدرج (د.ل)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCloseDialog = false
                        onCloseShift(actualCashText.toIntOrNull() ?: 0)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoffeeGold, contentColor = OledBlack)
                ) {
                    Text("اعتماد وإغلاق", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseDialog = false }) { Text("إلغاء", color = TextSecondary) }
            }
        )
    }

    if (showAddStaffDialog) {
        AddStaffDialog(
            onDismiss = { showAddStaffDialog = false },
            onSave = { name, role, pin ->
                showAddStaffDialog = false
                onAddStaff(name, role, pin)
            }
        )
    }
}

@Composable
private fun ShiftRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                color = if (highlight) NeonCyan else TextPrimary,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

@Composable
private fun PinSwitchDialog(
    target: StaffMemberEntity,
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("أدخل رمز PIN — ${target.name}", color = NeonCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { ch -> ch.isDigit() }.take(6)
                        wrongPin = false
                    },
                    label = { Text("رمز الدخول (PIN)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (wrongPin) {
                    Text("رمز PIN غير صحيح", color = NeonCoral, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (!onConfirmPin(pin)) wrongPin = true },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = OledBlack)
            ) {
                Text("دخول", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = TextSecondary) }
        }
    )
}

@Composable
private fun AddStaffDialog(
    onDismiss: () -> Unit,
    onSave: (String, StaffRole, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(StaffRole.CASHIER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("إضافة موظف جديد", color = CoffeeGoldBright) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الموظف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(StaffRole.CASHIER, StaffRole.BARISTA, StaffRole.OWNER).forEach { role ->
                        Surface(
                            onClick = { selectedRole = role },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedRole == role) CoffeeGold.copy(alpha = 0.22f) else GlassCardSurface,
                            border = BorderStroke(1.dp, if (selectedRole == role) CoffeeGold else BorderGlass)
                        ) {
                            Text(
                                text = role.arabicTitle,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = if (selectedRole == role) CoffeeGoldBright else TextSecondary
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("رمز PIN (4 أرقام على الأقل)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank() && pin.length >= 4) onSave(name, selectedRole, pin) },
                enabled = name.isNotBlank() && pin.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = CoffeeGold, contentColor = OledBlack)
            ) {
                Text("حفظ الموظف", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = TextSecondary) }
        }
    )
}

private fun roleLabel(role: String?): String =
    StaffRole.entries.firstOrNull { it.name == role }?.arabicTitle ?: "المالك"
