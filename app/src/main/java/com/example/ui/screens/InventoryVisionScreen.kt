package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.VisionDetectedItem
import com.example.data.local.InventoryItemEntity
import com.example.ui.VisionUiState
import com.example.ui.components.GlassCard
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.BorderGold
import com.example.ui.theme.CoffeeGold
import com.example.ui.theme.CoffeeGoldBright
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun InventoryVisionScreen(
    inventoryItems: List<InventoryItemEntity>,
    visionState: VisionUiState,
    onOpenLiveCamera: () -> Unit,
    onAnalyzeBitmap: (Bitmap) -> Unit,
    onApplyVisionUpdates: (List<VisionDetectedItem>) -> Unit,
    onResetVision: () -> Unit,
    onManualAddStock: (String, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onOpenLiveCamera()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bitmap = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
            }.getOrNull()
            if (bitmap != null) {
                onAnalyzeBitmap(bitmap)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI Vision Scanner Command Deck
        item {
            GlassCard(
                borderColor = NeonCyan.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(NeonCyan.copy(alpha = 0.25f), CoffeeGold.copy(alpha = 0.25f))
                                )
                            )
                            .border(1.dp, NeonCyan, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "ماسح الرؤية الذكية",
                            tint = NeonCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ماسح المخزون والفواتير (Gemini Vision)",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "وجّه الكاميرا نحو رفوف الحليب والبن والأكواب أو فاتورة المورد للتعرف التلقائي والتحديث بضغطة واحدة",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                onOpenLiveCamera()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = OledBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("vision_camera_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مسح بالكاميرا", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.dp, CoffeeGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoffeeGoldBright),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("vision_gallery_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("صورة فاتورة", fontWeight = FontWeight.Bold)
                    }
                }

                if (visionState is VisionUiState.Analyzing) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = NeonCyan,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = "جاري تحليل الصورة وحساب الكميات عبر Gemini Vision...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = NeonCyan)
                        )
                    }
                } else if (visionState is VisionUiState.Error) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = visionState.message,
                        style = MaterialTheme.typography.bodyMedium.copy(color = NeonCoral)
                    )
                }
            }
        }

        // Inventory List Header
        item {
            Text(
                text = "المخزون الحي (يُخصم تلقائياً مع كل طلب)",
                style = MaterialTheme.typography.titleMedium.copy(color = CoffeeGoldBright)
            )
        }

        items(inventoryItems, key = { it.key }) { item ->
            InventoryStockCard(
                item = item,
                onQuickRestock = {
                    val step = if (item.displayDivisor > 1.0) item.displayDivisor else 10.0
                    onManualAddStock(item.key, step)
                }
            )
        }
    }

    if (visionState is VisionUiState.Preview) {
        VisionResultDialog(
            state = visionState,
            onConfirmApply = { onApplyVisionUpdates(visionState.result.items) },
            onDismiss = onResetVision
        )
    }
}

@Composable
private fun InventoryStockCard(
    item: InventoryItemEntity,
    onQuickRestock: () -> Unit
) {
    val ratio = if (item.capacityQuantity > 0) {
        (item.currentQuantity / item.capacityQuantity).toFloat().coerceIn(0f, 1f)
    } else 1f
    val isLow = item.currentQuantity <= item.minAlertThreshold
    val statusColor = when {
        isLow -> NeonCoral
        ratio < 0.45f -> NeonAmber
        else -> NeonEmerald
    }

    val formattedQty = if (item.displayDivisor > 1.0) {
        val v = item.currentQuantity / item.displayDivisor
        String.format("%.1f %s", v, item.displayUnit)
    } else {
        "${item.currentQuantity.toInt()} ${item.displayUnit}"
    }

    val stepLabel = if (item.displayDivisor > 1.0) "+1 ${item.displayUnit}" else "+10"

    GlassCard(
        borderColor = if (isLow) NeonCoral.copy(alpha = 0.7f) else BorderGold,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isLow) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = "مخزون منخفض",
                        tint = NeonCoral,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = item.arabicName,
                        style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                    )
                    Text(
                        text = "المتبقي: $formattedQty",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            OutlinedButton(
                onClick = onQuickRestock,
                border = BorderStroke(1.dp, BorderGlass),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stepLabel, style = MaterialTheme.typography.labelLarge.copy(color = NeonCyan))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { ratio },
            color = statusColor,
            trackColor = DeepSpaceSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun VisionResultDialog(
    state: VisionUiState.Preview,
    onConfirmApply: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = {
            Text(
                text = if (state.result.sourceType == "INVOICE") "نتائج قراءة الفاتورة" else "نتائج مسح الرفوف",
                style = MaterialTheme.typography.titleLarge.copy(color = NeonCyan)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    bitmap = state.capturedBitmap.asImageBitmap(),
                    contentDescription = "الصورة الممسوحة",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, BorderGlass, RoundedCornerShape(12.dp))
                )
                Text(
                    text = state.result.summaryArabic,
                    style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary)
                )
                if (state.result.items.isEmpty()) {
                    Text(
                        text = "لم يتم التعرف على أصناف مخزون مطابقة في الصورة.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = NeonAmber)
                    )
                } else {
                    state.result.items.forEach { detected ->
                        val modeLabel = if (detected.mode == "ADD") "إضافة (+)" else "تعيين الجرد (=)"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(OledBlack.copy(alpha = 0.6f))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = detected.arabicName,
                                    style = MaterialTheme.typography.labelLarge.copy(color = CoffeeGoldBright)
                                )
                                Text(
                                    text = "${detected.detectedDescription} • $modeLabel",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Text(
                                text = detected.displayAmountText,
                                style = MaterialTheme.typography.titleMedium.copy(color = NeonEmerald)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (state.result.items.isNotEmpty()) {
                Button(
                    onClick = onConfirmApply,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = OledBlack),
                    modifier = Modifier.testTag("vision_apply_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تحديث المخزون الآن", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = TextSecondary)
            }
        }
    )
}
