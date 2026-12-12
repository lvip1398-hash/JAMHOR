package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PersonalWithdrawalEntity
import com.example.data.repository.CafeRepository
import com.example.ui.components.GlassCard
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.BorderGold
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
import kotlin.math.roundToInt

@Composable
fun ReportsScreen(
    orders: List<OrderEntity>,
    expenses: List<ExpenseEntity>,
    withdrawals: List<PersonalWithdrawalEntity>,
    onAddExpense: (String, Int) -> Unit,
    onAddWithdrawal: (personName: String, note: String, amountLyd: Int) -> Unit,
    onExportReport: (isMonthly: Boolean, isPdf: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var isMonthly by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showWithdrawalDialog by remember { mutableStateOf(false) }

    val since = remember(isMonthly) {
        if (isMonthly) CafeRepository.startOfMonthMillis() else CafeRepository.startOfTodayMillis()
    }
    val filteredOrders = remember(orders, since) { orders.filter { it.timestamp >= since } }
    val filteredExpenses = remember(expenses, since) { expenses.filter { it.timestamp >= since } }
    val filteredWithdrawals = remember(withdrawals, since) { withdrawals.filter { it.timestamp >= since } }

    val totalSales = filteredOrders.sumOf { it.totalLyd }
    val totalCogs = filteredOrders.sumOf { it.costLyd }.roundToInt()
    val totalExp = filteredExpenses.sumOf { it.amountLyd }
    val totalWithdrawals = filteredWithdrawals.sumOf { it.amountLyd }
    val netProfit = totalSales - totalCogs - totalExp
    val netRemaining = netProfit - totalWithdrawals
    val dateFmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale("ar")) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Period toggle + Financial KPIs + One-Click Export Deck
        item {
            GlassCard(
                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PeriodToggleChip(
                        label = "تقرير اليوم",
                        selected = !isMonthly,
                        onClick = { isMonthly = false },
                        modifier = Modifier.weight(1f)
                    )
                    PeriodToggleChip(
                        label = "التقرير الشهري",
                        selected = isMonthly,
                        onClick = { isMonthly = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatBox("المبيعات", "$totalSales د.ل", CoffeeGoldBright, Modifier.weight(1f))
                    SummaryStatBox("التكلفة", "$totalCogs د.ل", NeonAmber, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatBox("المصروفات", "$totalExp د.ل", NeonCoral, Modifier.weight(1f))
                    SummaryStatBox(
                        "صافي ربح المقهى",
                        "$netProfit د.ل",
                        if (netProfit >= 0) NeonEmerald else NeonCoral,
                        Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatBox("المسحوبات الشخصية", "$totalWithdrawals د.ل", Color(0xFFBB86FC), Modifier.weight(1f))
                    SummaryStatBox(
                        "المتبقي بعد المسحوبات",
                        "$netRemaining د.ل",
                        if (netRemaining >= 0) NeonCyan else NeonCoral,
                        Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onExportReport(isMonthly, true) },
                        colors = ButtonDefaults.buttonColors(containerColor = CoffeeGold, contentColor = OledBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تصدير PDF", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onExportReport(isMonthly, false) },
                        border = BorderStroke(1.dp, NeonCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("export_excel_button")
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تصدير Excel", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Personal Withdrawals Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "المسحوبات الشخصية (${filteredWithdrawals.size})",
                    style = MaterialTheme.typography.titleMedium.copy(color = Color(0xFFE0B0FF))
                )
                OutlinedButton(
                    onClick = { showWithdrawalDialog = true },
                    border = BorderStroke(1.dp, Color(0xFFBB86FC).copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE0B0FF)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("add_withdrawal_button")
                ) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("مسحوب شخصي")
                }
            }
        }

        if (filteredWithdrawals.isEmpty()) {
            item {
                GlassCard(borderColor = BorderGlass, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "لا توجد مسحوبات شخصية في هذه الفترة (تُخصم من الخزينة دون التأثير على حساب ربح المقهى، أو قل للمساعد الصوتي: سجل مسحوب شخصي 50 دينار)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(filteredWithdrawals, key = { "wd_${it.id}" }) { wd ->
                GlassCard(borderColor = Color(0xFFBB86FC).copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${wd.personName} • ${wd.note}",
                                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                            )
                            Text(dateFmt.format(Date(wd.timestamp)), style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            text = "-${wd.amountLyd} د.ل",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color(0xFFE0B0FF),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Expenses Header + Add button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "المصروفات التشغيلية (${filteredExpenses.size})",
                    style = MaterialTheme.typography.titleMedium.copy(color = CoffeeGoldBright)
                )
                OutlinedButton(
                    onClick = { showExpenseDialog = true },
                    border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCoral),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("add_expense_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة مصروف")
                }
            }
        }

        if (filteredExpenses.isEmpty()) {
            item {
                GlassCard(borderColor = BorderGlass, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "لا توجد مصروفات مسجلة في هذه الفترة (أو قل للمساعد الصوتي: أضف مصروف 30 دينار ثلج)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(filteredExpenses, key = { "exp_${it.id}" }) { exp ->
                GlassCard(borderColor = NeonCoral.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(exp.title, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                            Text(dateFmt.format(Date(exp.timestamp)), style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            text = "-${exp.amountLyd} د.ل",
                            style = MaterialTheme.typography.titleMedium.copy(color = NeonCoral, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // Recent Orders Header
        item {
            Text(
                text = "سجل الطلبات (${filteredOrders.size})",
                style = MaterialTheme.typography.titleMedium.copy(color = NeonCyan)
            )
        }

        if (filteredOrders.isEmpty()) {
            item {
                GlassCard(borderColor = BorderGlass, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = TextSecondary)
                        Text("لا توجد طلبات في هذه الفترة بعد.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            items(filteredOrders.take(30), key = { "ord_${it.id}" }) { order ->
                val isCredit = order.paymentMethod == "CREDIT"
                GlassCard(borderColor = BorderGold, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = order.summaryText,
                                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                            )
                            Text(
                                text = "${dateFmt.format(Date(order.timestamp))} • " +
                                    if (isCredit) "آجل (${order.customerName ?: "عميل"})" else "نقدي",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isCredit) NeonAmber else NeonEmerald
                                )
                            )
                        }
                        Text(
                            text = "${order.totalLyd} د.ل",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = CoffeeGoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        AddExpenseDialog(
            onDismiss = { showExpenseDialog = false },
            onConfirm = { title, amt ->
                showExpenseDialog = false
                onAddExpense(title, amt)
            }
        )
    }

    if (showWithdrawalDialog) {
        AddWithdrawalDialog(
            onDismiss = { showWithdrawalDialog = false },
            onConfirm = { person, note, amt ->
                showWithdrawalDialog = false
                onAddWithdrawal(person, note, amt)
            }
        )
    }
}

@Composable
private fun PeriodToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) NeonCyan.copy(alpha = 0.2f) else GlassCardSurface,
        border = BorderStroke(1.dp, if (selected) NeonCyan else BorderGlass),
        modifier = modifier.height(40.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Description,
                contentDescription = null,
                tint = if (selected) NeonCyan else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) NeonCyan else TextSecondary
                )
            )
        }
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = OledBlack.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(color = color, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("تسجيل مصروف تشغيلي", color = CoffeeGoldBright) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("بيان المصروف (مثل: ثلج، صيانة)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
                    label = { Text("المبلغ (د.ل)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toIntOrNull() ?: 0
                    if (title.isNotBlank() && amt > 0) onConfirm(title, amt)
                },
                enabled = title.isNotBlank() && (amount.toIntOrNull() ?: 0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = CoffeeGold, contentColor = OledBlack)
            ) {
                Text("حفظ المصروف", fontWeight = FontWeight.Bold)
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
private fun AddWithdrawalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int) -> Unit
) {
    var personName by remember { mutableStateOf("صاحب المقهى") }
    var note by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("تسجيل مسحوب شخصي", color = Color(0xFFE0B0FF)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    label = { Text("اسم الساحب (المالك / الشريك)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("البيان (مثل: سحب نقدي، مصروف عائلي)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
                    label = { Text("المبلغ المسحوب (د.ل)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toIntOrNull() ?: 0
                    if (amt > 0) onConfirm(personName, note, amt)
                },
                enabled = (amount.toIntOrNull() ?: 0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBB86FC), contentColor = OledBlack)
            ) {
                Text("تسجيل المسحوب", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}
