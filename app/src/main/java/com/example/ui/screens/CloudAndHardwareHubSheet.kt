package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.cloud.CafeBranch
import com.example.data.cloud.CloudOrderRecord
import com.example.data.local.MenuCategory
import com.example.data.local.MenuItemEntity
import com.example.printer.PairedPrinterInfo
import com.example.printer.ThermalPrinterManager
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
import com.example.util.QrGenerator
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudAndHardwareHubSheet(
    branches: List<CafeBranch>,
    activeBranch: CafeBranch,
    cloudOrders: List<CloudOrderRecord>,
    isSyncing: Boolean,
    pairedPrinters: List<PairedPrinterInfo>,
    selectedPrinterAddress: String?,
    menuItems: List<MenuItemEntity>,
    onSelectBranch: (CafeBranch) -> Unit,
    onAddBranch: (String, String) -> Unit,
    onSyncNow: () -> Unit,
    onRefreshPrinters: () -> Unit,
    onSelectPrinter: (String) -> Unit,
    onSaveMenuItem: (Long?, String, MenuCategory, Int) -> Unit,
    onToggleMenuAvailability: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showAddBranchDialog by remember { mutableStateOf(false) }
    var showQrMenuDialog by remember { mutableStateOf(false) }
    var showMenuEditorDialog by remember { mutableStateOf(false) }

    val btPermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshPrinters()
    }

    val userEmail = Firebase.auth.currentUser?.email ?: "حساب Google موثق"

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
                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = NeonCyan)
                    Text(
                        text = "مركز السحابة والفروع والطابعات وQR",
                        style = MaterialTheme.typography.titleLarge.copy(color = NeonCyan)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = TextSecondary)
                }
            }

            // 1. Cloud Multi-Branch Sync Section
            GlassCard(borderColor = NeonCyan.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("المزامنة السحابية بين الأجهزة والفروع", style = MaterialTheme.typography.titleMedium.copy(color = NeonCyan))
                        Text("الحساب: $userEmail", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(
                        onClick = {
                            onDismiss()
                            signOutGoogle(credentialManager, scope)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "تسجيل الخروج", tint = NeonCoral)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val branchList = branches.ifEmpty { listOf(activeBranch) }
                    branchList.forEach { br ->
                        val selected = br.id == activeBranch.id
                        Surface(
                            onClick = { onSelectBranch(br) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) CoffeeGold.copy(alpha = 0.22f) else GlassCardSurface,
                            border = BorderStroke(1.dp, if (selected) CoffeeGoldBright else BorderGlass)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Filled.Storefront, contentDescription = null, tint = if (selected) CoffeeGoldBright else TextSecondary, modifier = Modifier.size(15.dp))
                                Text("${br.name} (${br.city})", style = MaterialTheme.typography.labelLarge.copy(color = if (selected) CoffeeGoldBright else TextPrimary))
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showAddBranchDialog = true },
                        border = BorderStroke(1.dp, NeonCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("فرع جديد", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الطلبات المتزامنة سحابياً: ${cloudOrders.size}",
                        style = MaterialTheme.typography.bodyMedium.copy(color = NeonEmerald)
                    )
                    Button(
                        onClick = onSyncNow,
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = OledBlack),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(40.dp).testTag("sync_now_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(color = OledBlack, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("مزامنة فورية", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. Bluetooth ESC/POS Thermal Printer Section
            GlassCard(borderColor = CoffeeGold.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, tint = CoffeeGoldBright)
                        Text("طابعة بلوتوث حرارية (ESC/POS)", style = MaterialTheme.typography.titleMedium.copy(color = CoffeeGoldBright))
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !ThermalPrinterManager.hasBluetoothPermission(context)) {
                                btPermissionsLauncher.launch(
                                    arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
                                )
                            } else {
                                onRefreshPrinters()
                            }
                        },
                        border = BorderStroke(1.dp, CoffeeGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoffeeGoldBright),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Filled.Bluetooth, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("فحص الطابعات", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                if (pairedPrinters.isEmpty()) {
                    Text(
                        text = "لا توجد طابعات بلوتوث مقترنة حالياً. أقرن الطابعة من إعدادات البلوتوث ثم اضغط فحص، أو استخدم الطباعة النظامية PDF عند إصدار الفاتورة.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        pairedPrinters.forEach { dev ->
                            val selected = dev.address == selectedPrinterAddress
                            Surface(
                                onClick = { onSelectPrinter(dev.address) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CoffeeGold.copy(alpha = 0.2f) else OledBlack.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (selected) CoffeeGoldBright else BorderGlass),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${dev.name} (${dev.address})", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = if (selected) "محددة ✓" else "تحديد",
                                        style = MaterialTheme.typography.labelSmall.copy(color = if (selected) NeonEmerald else TextSecondary)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Quick Tools: QR Table Menu & Menu Price Editor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showQrMenuDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = OledBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("open_qr_menu_button")
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("منيو QR للطاولات", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { showMenuEditorDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CoffeeGoldBright, contentColor = OledBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("open_menu_editor_button")
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إدارة المنيو", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAddBranchDialog) {
        var bName by remember { mutableStateOf("") }
        var bCity by remember { mutableStateOf("طرابلس") }
        AlertDialog(
            onDismissRequest = { showAddBranchDialog = false },
            containerColor = DeepSpaceSurface,
            title = { Text("إضافة فرع جديد للمزامنة", color = NeonCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bName, onValueChange = { bName = it }, label = { Text("اسم الفرع") }, singleLine = true)
                    OutlinedTextField(value = bCity, onValueChange = { bCity = it }, label = { Text("المدينة") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (bName.isNotBlank()) {
                            onAddBranch(bName, bCity)
                            showAddBranchDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = OledBlack)
                ) { Text("حفظ الفرع", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddBranchDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showQrMenuDialog) {
        QrTableMenuDialog(
            branchName = activeBranch.name,
            menuItems = menuItems,
            onDismiss = { showQrMenuDialog = false }
        )
    }

    if (showMenuEditorDialog) {
        MenuEditorDialog(
            menuItems = menuItems,
            onSaveItem = onSaveMenuItem,
            onToggleAvailability = onToggleMenuAvailability,
            onDismiss = { showMenuEditorDialog = false }
        )
    }
}

@Composable
private fun QrTableMenuDialog(
    branchName: String,
    menuItems: List<MenuItemEntity>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTable by remember { mutableIntStateOf(1) }
    val payload = remember(branchName, selectedTable) {
        "futurecafe://order?t=$selectedTable&b=${branchName.take(12)}"
    }
    val qrBitmap = remember(payload) {
        QrGenerator.generateQrBitmap(payload, sizePx = 420)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("بطاقة QR للطاولة $selectedTable", color = NeonEmerald) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..8).forEach { tbl ->
                        Surface(
                            onClick = { selectedTable = tbl },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedTable == tbl) NeonEmerald else GlassCardSurface,
                            border = BorderStroke(1.dp, if (selectedTable == tbl) NeonEmerald else BorderGlass)
                        ) {
                            Text(
                                text = "طاولة $tbl",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = if (selectedTable == tbl) OledBlack else TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "رمز QR للطاولة $selectedTable",
                        modifier = Modifier.size(180.dp)
                    )
                }
                Text(
                    text = "امسح الرمز لفتح المنيو الرقمي الخاص بـ $branchName (طاولة $selectedTable)",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val menuText = buildString {
                        appendLine("☕ منيو كافيه المستقبل ($branchName) — طاولة $selectedTable")
                        appendLine("-------------------------")
                        menuItems.filter { it.isAvailable }.forEach {
                            appendLine("• ${it.name}: ${it.priceLyd} د.ل")
                        }
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, menuText)
                    }
                    context.startActivity(Intent.createChooser(intent, "مشاركة المنيو الرقمي"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = OledBlack)
            ) {
                Text("مشاركة المنيو", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}

@Composable
private fun MenuEditorDialog(
    menuItems: List<MenuItemEntity>,
    onSaveItem: (Long?, String, MenuCategory, Int) -> Unit,
    onToggleAvailability: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MenuCategory.MILK_DRINKS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = { Text("إدارة المنيو والأسعار", color = CoffeeGoldBright) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("إضافة صنف جديد:", style = MaterialTheme.typography.labelLarge.copy(color = NeonCyan))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الصنف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("السعر (د.ل)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MenuCategory.entries.forEach { cat ->
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedCategory == cat) CoffeeGold.copy(alpha = 0.25f) else GlassCardSurface,
                            border = BorderStroke(1.dp, if (selectedCategory == cat) CoffeeGold else BorderGlass)
                        ) {
                            Text(
                                text = cat.arabicTitle,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        val p = priceText.toIntOrNull() ?: 0
                        if (name.isNotBlank() && p > 0) {
                            onSaveItem(null, name, selectedCategory, p)
                            name = ""
                            priceText = ""
                        }
                    },
                    enabled = name.isNotBlank() && (priceText.toIntOrNull() ?: 0) > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = CoffeeGoldBright, contentColor = OledBlack),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إضافة للمنيو", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text("تفعيل / إيقاف الأصناف الحالية:", style = MaterialTheme.typography.labelLarge.copy(color = CoffeeGoldBright))
                menuItems.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${item.name} (${item.priceLyd} د.ل)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = item.isAvailable,
                            onCheckedChange = { onToggleAvailability(item.id, it) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("تم", color = NeonCyan) }
        }
    )
}
