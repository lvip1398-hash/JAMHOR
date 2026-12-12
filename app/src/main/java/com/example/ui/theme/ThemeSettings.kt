package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore by preferencesDataStore(name = "future_cafe_theme_prefs")

enum class AppColorPreset(
    val arabicTitle: String,
    val primary: Color,
    val primaryBright: Color,
    val secondary: Color,
    val tertiary: Color
) {
    GOLD_CYAN(
        arabicTitle = "ذهب ملكي وأوبسيديان",
        primary = Color(0xFFE5A93C),
        primaryBright = Color(0xFFFFD56B),
        secondary = Color(0xFF00E5FF),
        tertiary = Color(0xFF00E676)
    ),
    CYBER_EMERALD(
        arabicTitle = "زمرد وياقوت سايبر",
        primary = Color(0xFF00E676),
        primaryBright = Color(0xFF69F0AE),
        secondary = Color(0xFF00B0FF),
        tertiary = Color(0xFFFFD54F)
    ),
    GALAXY_NEON(
        arabicTitle = "جمشت مجرّي فاخر",
        primary = Color(0xFFC58AF9),
        primaryBright = Color(0xFFE6C6FF),
        secondary = Color(0xFFFF4D8D),
        tertiary = Color(0xFF00E5FF)
    ),
    WARM_AMBER(
        arabicTitle = "برونز محمّص وكهرمان",
        primary = Color(0xFFFF9100),
        primaryBright = Color(0xFFFFCA7A),
        secondary = Color(0xFFFFD740),
        tertiary = Color(0xFF00E676)
    ),
    CRIMSON_VELVET(
        arabicTitle = "مخمل قرمزي وذهب",
        primary = Color(0xFFFF5252),
        primaryBright = Color(0xFFFF8A80),
        secondary = Color(0xFFFFD740),
        tertiary = Color(0xFF80D8FF)
    ),
    TITANIUM_ICE(
        arabicTitle = "تيتانيوم وجليد أزرق",
        primary = Color(0xFF80D8FF),
        primaryBright = Color(0xFFB3E5FC),
        secondary = Color(0xFFFFE57F),
        tertiary = Color(0xFF69F0AE)
    )
}

enum class AppBackgroundStyle(val arabicTitle: String) {
    ROYAL_OBSIDIAN("رخام وذهب 24K"),
    CYBER_CARBON("كاربون سايبر مضيء"),
    VELVET_MOCHA("مخمل الإسبريسو"),
    HOLOGRAM_OLED("هولوجرام كافيه"),
    CYBER_GRID("شبكة سايبر متحركة"),
    DEEP_NEBULA("تدرج سديم عميق"),
    PURE_BLACK("أوبسيديان نقي")
}

enum class AppIconShapeStyle(val arabicTitle: String) {
    CIRCLE("دائري"),
    ROUNDED_SQUARE("مربع ناعم"),
    CUT_HEX("هندسي مقطوع"),
    ROYAL_PILL("حواف فاخرة")
}

enum class AppIconVariant(val arabicTitle: String) {
    FILLED("أيقونات ممتلئة"),
    OUTLINED("أيقونات مفرغة")
}

enum class AppGlassIntensity(val arabicTitle: String, val cardAlpha: Float) {
    CRYSTAL("زجاج شفاف فائق", 0.58f),
    FROSTED("زجاج مصقول متوازن", 0.80f),
    OBSIDIAN("داكن مخملي فخم", 0.94f)
}

data class ThemeSettings(
    val colorPreset: AppColorPreset = AppColorPreset.GOLD_CYAN,
    val backgroundStyle: AppBackgroundStyle = AppBackgroundStyle.ROYAL_OBSIDIAN,
    val iconShapeStyle: AppIconShapeStyle = AppIconShapeStyle.ROUNDED_SQUARE,
    val iconVariant: AppIconVariant = AppIconVariant.FILLED,
    val glassIntensity: AppGlassIntensity = AppGlassIntensity.FROSTED
) {
    fun resolveIconContainerShape(): Shape = when (iconShapeStyle) {
        AppIconShapeStyle.CIRCLE -> CircleShape
        AppIconShapeStyle.ROUNDED_SQUARE -> RoundedCornerShape(12.dp)
        AppIconShapeStyle.CUT_HEX -> CutCornerShape(9.dp)
        AppIconShapeStyle.ROYAL_PILL -> RoundedCornerShape(topStart = 16.dp, bottomEnd = 16.dp, topEnd = 6.dp, bottomStart = 6.dp)
    }
}

val LocalThemeSettings = staticCompositionLocalOf { ThemeSettings() }

class ThemePreferencesRepository(private val context: Context) {
    private object Keys {
        val COLOR_PRESET = stringPreferencesKey("color_preset")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_VARIANT = stringPreferencesKey("icon_variant")
        val GLASS_INTENSITY = stringPreferencesKey("glass_intensity")
    }

    val themeSettings: Flow<ThemeSettings> = context.themeDataStore.data.map { prefs ->
        ThemeSettings(
            colorPreset = prefs[Keys.COLOR_PRESET]
                ?.let { runCatching { AppColorPreset.valueOf(it) }.getOrNull() }
                ?: AppColorPreset.GOLD_CYAN,
            backgroundStyle = prefs[Keys.BACKGROUND_STYLE]
                ?.let { runCatching { AppBackgroundStyle.valueOf(it) }.getOrNull() }
                ?: AppBackgroundStyle.ROYAL_OBSIDIAN,
            iconShapeStyle = prefs[Keys.ICON_SHAPE]
                ?.let { runCatching { AppIconShapeStyle.valueOf(it) }.getOrNull() }
                ?: AppIconShapeStyle.ROUNDED_SQUARE,
            iconVariant = prefs[Keys.ICON_VARIANT]
                ?.let { runCatching { AppIconVariant.valueOf(it) }.getOrNull() }
                ?: AppIconVariant.FILLED,
            glassIntensity = prefs[Keys.GLASS_INTENSITY]
                ?.let { runCatching { AppGlassIntensity.valueOf(it) }.getOrNull() }
                ?: AppGlassIntensity.FROSTED
        )
    }

    suspend fun updateColorPreset(preset: AppColorPreset) {
        context.themeDataStore.edit { it[Keys.COLOR_PRESET] = preset.name }
    }

    suspend fun updateBackgroundStyle(style: AppBackgroundStyle) {
        context.themeDataStore.edit { it[Keys.BACKGROUND_STYLE] = style.name }
    }

    suspend fun updateIconShapeStyle(shape: AppIconShapeStyle) {
        context.themeDataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
    }

    suspend fun updateIconVariant(variant: AppIconVariant) {
        context.themeDataStore.edit { it[Keys.ICON_VARIANT] = variant.name }
    }

    suspend fun updateGlassIntensity(intensity: AppGlassIntensity) {
        context.themeDataStore.edit { it[Keys.GLASS_INTENSITY] = intensity.name }
    }
}
