package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.AdvisorUiState
import com.example.ui.VoiceUiState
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
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceManagerSheet(
    voiceState: VoiceUiState,
    rmsLevel: Float,
    partialText: String,
    onStartMic: () -> Unit,
    onStopMic: () -> Unit,
    onSubmitTextCommand: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var manualInput by remember { mutableStateOf("") }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartMic()
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepSpaceSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المدير الصوتي الذكي (فصحى + ليبي)",
                    style = MaterialTheme.typography.titleLarge.copy(color = NeonCyan)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = TextSecondary)
                }
            }

            // Live 3D Sound Wave Visualizer Box
            WideVoiceWaveVisualizer(
                isListening = voiceState is VoiceUiState.Listening,
                isProcessing = voiceState is VoiceUiState.Processing,
                rmsLevel = rmsLevel
            )

            // Status / Live Transcript / Reply Card
            when (voiceState) {
                is VoiceUiState.Idle -> {
                    Text(
                        text = "تحدث باللهجة الليبية أو العربية الفصحى، أو اضغط أحد الأوامر السريعة بالأسفل.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                is VoiceUiState.Listening -> {
                    Text(
                        text = if (partialText.isNotBlank()) "أسمعك: \"$partialText\"" else "جاري الاستماع الآن... تفضل بالكلام",
                        style = MaterialTheme.typography.titleMedium.copy(color = NeonCyan)
                    )
                }

                is VoiceUiState.Processing -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = CoffeeGoldBright, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = "جاري تنفيذ: \"${voiceState.transcript}\"",
                            style = MaterialTheme.typography.bodyLarge.copy(color = CoffeeGoldBright)
                        )
                    }
                }

                is VoiceUiState.Success -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = OledBlack.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NeonEmerald.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = voiceState.actionLabel,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelLarge.copy(color = NeonEmerald)
                                )
                            }
                            Text(
                                text = "الأمر: ${voiceState.transcript}",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = voiceState.replyArabic,
                                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                            )
                        }
                    }
                }

                is VoiceUiState.Error -> {
                    Text(
                        text = voiceState.message,
                        style = MaterialTheme.typography.bodyMedium.copy(color = NeonCoral)
                    )
                }
            }

            // Mic Control Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                val listening = voiceState is VoiceUiState.Listening
                Button(
                    onClick = {
                        if (listening) {
                            onStopMic()
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                onStartMic()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (listening) NeonCoral else NeonCyan,
                        contentColor = OledBlack
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("voice_mic_action_button")
                ) {
                    Icon(
                        imageVector = if (listening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (listening) "إيقاف الاستماع" else "اضغط وتحدث بالعربية / الليبية",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Quick Libyan Dialect Examples (clickable real Gemini commands)
            val quickExamples = listOf(
                "سجل 2 كابتشينو و1 إسبريسو دبل على حساب أحمد",
                "كم تبقى من الحليب والبن؟",
                "كم ربحي الصافي اليوم؟",
                "أضف مصروف 30 دينار ثلج",
                "سجل مسحوب شخصي 50 دينار"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickExamples.forEach { sample ->
                    Surface(
                        onClick = { onSubmitTextCommand(sample) },
                        shape = RoundedCornerShape(12.dp),
                        color = GlassCardSurface,
                        border = BorderStroke(1.dp, CoffeeGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = sample,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelLarge.copy(color = CoffeeGoldBright)
                        )
                    }
                }
            }

            // Direct Arabic / Libyan Text Input Fallback
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualInput,
                    onValueChange = { manualInput = it },
                    placeholder = { Text("أو اكتب الأمر الصوتي هنا...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (manualInput.isNotBlank()) {
                            onSubmitTextCommand(manualInput)
                            manualInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CoffeeGold)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "تنفيذ الأمر",
                        tint = OledBlack
                    )
                }
            }
        }
    }
}

@Composable
private fun WideVoiceWaveVisualizer(
    isListening: Boolean,
    isProcessing: Boolean,
    rmsLevel: Float
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wideWave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "widePhase"
    )
    val amp = when {
        isListening -> (0.35f + rmsLevel * 0.65f).coerceIn(0.25f, 1f)
        isProcessing -> 0.5f
        else -> 0.14f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(OledBlack)
            .border(1.dp, BorderGlass, RoundedCornerShape(18.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            val w = size.width
            val h = size.height
            val midY = h / 2f
            val ribbons = listOf(
                Triple(NeonCyan, 1.0f, 0f),
                Triple(CoffeeGoldBright, 0.72f, 1.1f),
                Triple(NeonEmerald, 0.48f, 2.2f)
            )
            ribbons.forEach { (color, scale, shift) ->
                val path = Path()
                val steps = 48
                for (i in 0..steps) {
                    val x = (i.toFloat() / steps) * w
                    val norm = (i.toFloat() / steps) * 2f - 1f
                    val env = (1f - norm * norm).coerceAtLeast(0f)
                    val y = midY + sin(norm * 6f + phase + shift) * (h * 0.42f * amp * scale * env)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun ProactiveAdvisorDialog(
    advisorState: AdvisorUiState,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSpaceSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NeonCyan)
                Text("مستشار الأعمال الاستباقي (Gemini)", color = NeonCyan)
            }
        },
        text = {
            when (advisorState) {
                is AdvisorUiState.Idle, is AdvisorUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(24.dp))
                        Text("جاري استخلاص التوقعات الذكية...", color = TextPrimary)
                    }
                }

                is AdvisorUiState.Ready -> {
                    val insight = advisorState.insight
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = OledBlack.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, CoffeeGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "توقعات النفاد الدقيقة:",
                                    style = MaterialTheme.typography.labelLarge.copy(color = CoffeeGoldBright)
                                )
                                Text("• الحليب الطازج: يكفي قرابة ${insight.milkHoursRemaining}", color = TextPrimary)
                                Text("• بن الإسبريسو: يكفي قرابة ${insight.beansHoursRemaining}", color = TextPrimary)
                            }
                        }

                        if (insight.wasteAnomalyAlertArabic.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = OledBlack.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "حارس الهدر والشذوذ الذكي:",
                                        style = MaterialTheme.typography.labelLarge.copy(color = NeonAmber)
                                    )
                                    Text(insight.wasteAnomalyAlertArabic, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                                }
                            }
                        }

                        if (insight.dynamicPromoSuggestionArabic.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = OledBlack.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "التسعير والعرض الذكي (Dynamic Promo):",
                                        style = MaterialTheme.typography.labelLarge.copy(color = NeonEmerald)
                                    )
                                    Text(insight.dynamicPromoSuggestionArabic, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                                }
                            }
                        }

                        Text(
                            text = "توصيات الذكاء الاصطناعي:",
                            style = MaterialTheme.typography.labelLarge.copy(color = NeonCyan)
                        )
                        insight.tips.forEach { tip ->
                            Text("• $tip", style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                        }
                    }
                }

                is AdvisorUiState.Error -> {
                    Text(advisorState.message, color = NeonCoral)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onRefresh,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = OledBlack)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تحديث التحليل", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = TextSecondary)
            }
        }
    )
}

@Composable
fun LiveCameraScannerOverlay(
    onBitmapCaptured: (Bitmap) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().apply {
                    setSurfaceProvider(previewView.surfaceProvider)
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
            } catch (e: Exception) {
                Log.e("CameraScanner", "Camera bind failed", e)
                cameraError = "تعذر تشغيل الكاميرا على هذا الجهاز: ${e.localizedMessage ?: ""}"
            }
        }, executor)

        onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Futuristic HUD Scanning Reticle
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rectW = size.width * 0.78f
            val rectH = size.height * 0.44f
            val left = (size.width - rectW) / 2f
            val top = (size.height - rectH) / 2f
            drawRect(
                color = NeonCyan.copy(alpha = 0.8f),
                topLeft = Offset(left, top),
                size = Size(rectW, rectH),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OledBlack.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "وجّه الكاميرا نحو الرفوف أو فاتورة المورد",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge.copy(color = NeonCyan)
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(OledBlack.copy(alpha = 0.75f))
            ) {
                Icon(Icons.Filled.Close, contentDescription = "إغلاق الكاميرا", tint = TextPrimary)
            }
        }

        cameraError?.let { err ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DeepSpaceSurface,
                border = BorderStroke(1.dp, NeonAmber),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = err,
                    modifier = Modifier.padding(16.dp),
                    color = NeonAmber
                )
            }
        }

        // Capture Button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            Button(
                onClick = {
                    if (isCapturing) return@Button
                    isCapturing = true
                    imageCapture.takePicture(
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                val bmp = imageProxyToBitmap(image)
                                image.close()
                                isCapturing = false
                                if (bmp != null) {
                                    onBitmapCaptured(bmp)
                                } else {
                                    cameraError = "تعذر معالجة الصورة الملتقطة"
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                isCapturing = false
                                cameraError = "فشل الالتقاط: ${exception.localizedMessage ?: "خطأ"}"
                            }
                        }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = OledBlack),
                shape = CircleShape,
                modifier = Modifier
                    .height(58.dp)
                    .testTag("camera_capture_button")
            ) {
                if (isCapturing) {
                    CircularProgressIndicator(color = OledBlack, modifier = Modifier.size(22.dp))
                } else {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("التقاط وتحليل بـ Gemini", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val buffer = image.planes.firstOrNull()?.buffer ?: return null
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val rotation = image.imageInfo.rotationDegrees
    if (rotation == 0) return raw
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
}
