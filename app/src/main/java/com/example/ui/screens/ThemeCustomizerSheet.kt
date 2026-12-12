package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AppBackgroundStyle
import com.example.ui.theme.AppColorPreset
import com.example.ui.theme.AppGlassIntensity
import com.example.ui.theme.AppIconShapeStyle
import com.example.ui.theme.AppIconVariant
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThemeSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeCustomizerSheet(
    settings: ThemeSettings,
    onSelectColor: (AppColorPreset) -> Unit,
    onSelectBackground: (AppBackgroundStyle) -> Unit,
    onSelectIconShape: (AppIconShapeStyle) -> Unit,
    onSelectIconVariant: (AppIconVariant) -> Unit,
    onSelectGlassIntensity: (AppGlassIntensity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accentPrimary = MaterialTheme.colorScheme.primary
    val accentSecondary = MaterialTheme.colorScheme.secondary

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = accentSecondary)
                    Text(
                        text = "استوديو المظهر الفاخر والأيقونات",
                        style = MaterialTheme.typography.titleLarge.copy(color = accentSecondary)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = TextSecondary)
                }
            }

            // 1. Luxury Color Palettes (6 presets)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ألوان الواجهة والتوهج الملكي",
                    style = MaterialTheme.typography.titleMedium.copy(color = accentPrimary)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppColorPreset.entries.forEach { preset ->
                        val selected = settings.colorPreset == preset
                        Surface(
                            onClick = { onSelectColor(preset) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) preset.primary.copy(alpha = 0.18f) else GlassCardSurface,
                            border = BorderStroke(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) preset.secondary else BorderGlass
                            ),
                            modifier = Modifier.testTag("theme_color_${preset.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(preset.primaryBright, preset.secondary))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = OledBlack,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = preset.arabicTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected) preset.primaryBright else TextPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Luxury Wallpaper & Dynamic Background Previews (7 styles)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "الخلفيات الفاخرة والأنماط الحية",
                    style = MaterialTheme.typography.titleMedium.copy(color = accentPrimary)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppBackgroundStyle.entries.forEach { bg ->
                        val selected = settings.backgroundStyle == bg
                        val previewRes: Int? = when (bg) {
                            AppBackgroundStyle.ROYAL_OBSIDIAN -> R.drawable.img_luxury_royal_gold_1797045379607
                            AppBackgroundStyle.CYBER_CARBON -> R.drawable.img_luxury_cyber_emerald_1797045379559
                            AppBackgroundStyle.VELVET_MOCHA -> R.drawable.img_luxury_velvet_mocha_1797045380279
                            AppBackgroundStyle.HOLOGRAM_OLED -> R.drawable.img_cafe_hud_bg_1797044116130
                            else -> null
                        }
                        Surface(
                            onClick = { onSelectBackground(bg) },
                            shape = RoundedCornerShape(16.dp),
                            color = OledBlack,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) accentSecondary else BorderGlass
                            ),
                            modifier = Modifier
                                .width(114.dp)
                                .height(86.dp)
                                .testTag("theme_bg_${bg.name.lowercase()}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (previewRes != null) {
                                    Image(
                                        painter = painterResource(id = previewRes),
                                        contentDescription = bg.arabicTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .alpha(0.75f)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                when (bg) {
                                                    AppBackgroundStyle.DEEP_NEBULA -> Brush.verticalGradient(
                                                        listOf(accentPrimary.copy(alpha = 0.4f), OledBlack)
                                                    )
                                                    AppBackgroundStyle.CYBER_GRID -> Brush.linearGradient(
                                                        listOf(accentSecondary.copy(alpha = 0.25f), OledBlack)
                                                    )
                                                    else -> Brush.verticalGradient(listOf(OledBlack, OledBlack))
                                                }
                                            )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(OledBlack.copy(alpha = 0.1f), OledBlack.copy(alpha = 0.85f))
                                            )
                                        )
                                        .padding(8.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Text(
                                        text = bg.arabicTitle,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) accentSecondary else TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Glass Sheen Intensity
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "كثافة ولمعان البطاقات الزجاجية",
                    style = MaterialTheme.typography.titleMedium.copy(color = accentPrimary)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppGlassIntensity.entries.forEach { glass ->
                        val selected = settings.glassIntensity == glass
                        Surface(
                            onClick = { onSelectGlassIntensity(glass) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) accentSecondary.copy(alpha = 0.2f) else GlassCardSurface,
                            border = BorderStroke(1.dp, if (selected) accentSecondary else BorderGlass),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = glass.arabicTitle,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected) accentSecondary else TextSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                        }
                    }
                }
            }

            // 4. Icon Container Shape (4 shapes)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "شكل إطارات الأيقونات",
                    style = MaterialTheme.typography.titleMedium.copy(color = accentPrimary)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppIconShapeStyle.entries.forEach { shapeStyle ->
                        val selected = settings.iconShapeStyle == shapeStyle
                        val previewShape = when (shapeStyle) {
                            AppIconShapeStyle.CIRCLE -> CircleShape
                            AppIconShapeStyle.ROUNDED_SQUARE -> RoundedCornerShape(10.dp)
                            AppIconShapeStyle.CUT_HEX -> CutCornerShape(8.dp)
                            AppIconShapeStyle.ROYAL_PILL -> RoundedCornerShape(topStart = 14.dp, bottomEnd = 14.dp, topEnd = 4.dp, bottomStart = 4.dp)
                        }
                        Surface(
                            onClick = { onSelectIconShape(shapeStyle) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) accentPrimary.copy(alpha = 0.18f) else GlassCardSurface,
                            border = BorderStroke(1.dp, if (selected) accentPrimary else BorderGlass),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_icon_shape_${shapeStyle.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(previewShape)
                                        .background(accentPrimary.copy(alpha = 0.2f))
                                        .border(1.dp, accentPrimary, previewShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (settings.iconVariant == AppIconVariant.FILLED) {
                                            Icons.Filled.LocalCafe
                                        } else {
                                            Icons.Outlined.LocalCafe
                                        },
                                        contentDescription = null,
                                        tint = accentPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = shapeStyle.arabicTitle,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) accentPrimary else TextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 5. Icon Variant (Filled vs Outlined)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "نمط رسم الأيقونات",
                    style = MaterialTheme.typography.titleMedium.copy(color = accentPrimary)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppIconVariant.entries.forEach { variant ->
                        val selected = settings.iconVariant == variant
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) accentSecondary else GlassCardSurface)
                                .border(1.dp, if (selected) accentSecondary else BorderGlass, RoundedCornerShape(14.dp))
                                .clickable { onSelectIconVariant(variant) }
                                .testTag("theme_icon_variant_${variant.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (variant == AppIconVariant.FILLED) Icons.Filled.LocalCafe else Icons.Outlined.LocalCafe,
                                contentDescription = null,
                                tint = if (selected) OledBlack else TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = variant.arabicTitle,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) OledBlack else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
