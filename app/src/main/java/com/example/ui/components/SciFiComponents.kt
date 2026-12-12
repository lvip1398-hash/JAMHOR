package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.HudMetrics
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
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderGold,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassAlpha = com.example.ui.theme.LocalThemeSettings.current.glassIntensity.cardAlpha
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    GlassCardSurface.copy(alpha = glassAlpha),
                    DeepSpaceSurface.copy(alpha = (glassAlpha + 0.08f).coerceAtMost(0.98f))
                )
            )
        )
        .border(
            BorderStroke(
                1.dp,
                Brush.linearGradient(
                    colors = listOf(
                        borderColor.copy(alpha = 0.9f),
                        borderColor.copy(alpha = 0.28f),
                        borderColor.copy(alpha = 0.75f)
                    )
                )
            ),
            shape
        )
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Column(
        modifier = baseModifier.padding(14.dp),
        content = content
    )
}

@Composable
fun LiveHudBar(
    metrics: HudMetrics,
    isAdvisorLoading: Boolean,
    onAdvisorClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedSales by animateIntAsState(
        targetValue = metrics.todaySalesLyd,
        animationSpec = tween(500),
        label = "salesAnim"
    )
    val animatedProfit by animateIntAsState(
        targetValue = metrics.todayNetProfitLyd,
        animationSpec = tween(500),
        label = "profitAnim"
    )
    val animatedHealth by animateIntAsState(
        targetValue = metrics.inventoryHealthPercent,
        animationSpec = tween(500),
        label = "healthAnim"
    )

    val healthColor = when {
        animatedHealth >= 60 -> NeonEmerald
        animatedHealth >= 30 -> NeonAmber
        else -> NeonCoral
    }

    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 3 Live Digital HUD Counters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudMetricChip(
                label = "مبيعات اليوم",
                valueText = "$animatedSales د.ل",
                accent = primaryAccent,
                modifier = Modifier.weight(1f)
            )
            HudMetricChip(
                label = "صافي الربح",
                valueText = "$animatedProfit د.ل",
                accent = if (animatedProfit >= 0) secondaryAccent else NeonCoral,
                modifier = Modifier.weight(1f)
            )
            HudMetricChip(
                label = "صحة المخزون",
                valueText = "$animatedHealth%",
                accent = healthColor,
                modifier = Modifier.weight(1f)
            )
        }

        // Live Proactive AI Advisor Ticker
        Surface(
            onClick = onAdvisorClick,
            shape = RoundedCornerShape(14.dp),
            color = DeepSpaceSurface.copy(alpha = 0.88f),
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(listOf(secondaryAccent.copy(alpha = 0.65f), primaryAccent.copy(alpha = 0.65f)))
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hud_ai_advisor_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "المستشار الذكي",
                    tint = if (isAdvisorLoading) primaryAccent else secondaryAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isAdvisorLoading) "جاري تحليل المبيعات والمخزون بالذكاء الاصطناعي..." else metrics.proactiveBannerText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "التحليل",
                    style = MaterialTheme.typography.labelSmall.copy(color = secondaryAccent)
                )
            }
        }
    }
}

@Composable
private fun HudMetricChip(
    label: String,
    valueText: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GlassCardSurface)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleMedium.copy(
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
fun FloatingVoiceWaveButton(
    isListening: Boolean,
    isProcessing: Boolean,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "voiceWave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val activeAmplitude = when {
        isListening -> (0.35f + rmsLevel * 0.65f).coerceIn(0.25f, 1f)
        isProcessing -> 0.55f
        else -> 0.16f
    }
    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary
    val tertiaryAccent = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .size(72.dp)
            .drawBehind {
                val radius = size.minDimension / 2f
                val glowRadius = radius * (if (isListening) pulse * 1.25f else 1.12f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (isListening) secondaryAccent.copy(alpha = 0.45f) else primaryAccent.copy(alpha = 0.30f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = glowRadius
                    ),
                    radius = glowRadius
                )
            }
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = if (isListening) {
                        listOf(secondaryAccent.copy(alpha = 0.28f), DeepSpaceSurface)
                    } else {
                        listOf(primaryAccent.copy(alpha = 0.18f), DeepSpaceSurface)
                    }
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.sweepGradient(
                    colors = listOf(secondaryAccent, primaryAccent, secondaryAccent, primaryAccent, secondaryAccent)
                ),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag("floating_voice_wave_button"),
        contentAlignment = Alignment.Center
    ) {
        // Live 3D-layered animated wave ribbons
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val w = size.width
            val h = size.height
            val midY = h / 2f
            val waves = listOf(
                Triple(secondaryAccent, 1.0f, 0f),
                Triple(primaryAccent, 0.72f, 1.2f),
                Triple(tertiaryAccent.copy(alpha = 0.7f), 0.5f, 2.4f)
            )
            waves.forEach { (color, scale, offsetPhase) ->
                val path = Path()
                val steps = 28
                for (i in 0..steps) {
                    val x = (i.toFloat() / steps) * w
                    val normX = (i.toFloat() / steps) * 2f - 1f
                    val envelope = (1f - normX * normX).coerceAtLeast(0f)
                    val y = midY + sin(normX * 4.5f + phase + offsetPhase) * (h * 0.34f * activeAmplitude * scale * envelope)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = if (isListening || isProcessing) Icons.Filled.GraphicEq else Icons.Filled.Mic,
            contentDescription = "المساعد الصوتي الذكي",
            tint = if (isListening) secondaryAccent else primaryAccent,
            modifier = Modifier.size(26.dp)
        )
    }
}
