package com.mohamed.dynamicisland

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * ثيم شاشة الإعدادات: حسب النظام / فاتح / غامق / أسود AMOLED
 * + Material You (ألوان من الخلفية) أو لون تختاره.
 */
object ThemeMode {
    const val SYSTEM = 0
    const val LIGHT = 1
    const val DARK = 2
    const val AMOLED = 3
}

/** ألوان جاهزة للتطبيق. */
val AppAccents = listOf(
    0xFF0A84FF, // أزرق
    0xFF30D158, // أخضر
    0xFFBF5AF2, // بنفسجي
    0xFFFF9F0A, // برتقالي
    0xFFFF375F, // وردي
    0xFF64D2FF, // سماوي
)

/** ألوان جاهزة لخلفية الجزيرة. */
val IslandBackgrounds = listOf(
    0xFF000000, // أسود (الأصلي)
    0xFF1C1C1E, // جرافيت
    0xFF0B1A33, // كحلي
    0xFF1E0B33, // بنفسجي غامق
    0xFF0B2A1F, // أخضر غامق
    0xFF2A0B0B, // نبيتي
)

/** ألوان Material You موجودة من أندرويد 12. */
val supportsDynamicColor: Boolean
    get() = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val mode = IslandSettings.themeMode
    val dark = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        else -> isSystemInDarkTheme()
    }
    val accent = Color(IslandSettings.appAccent)

    var scheme: ColorScheme = when {
        supportsDynamicColor && IslandSettings.dynamicColor && dark -> dynamicDarkColorScheme(ctx)
        supportsDynamicColor && IslandSettings.dynamicColor -> dynamicLightColorScheme(ctx)
        dark -> darkColorScheme(
            primary = accent,
            secondary = accent,
            tertiary = accent,
            background = Color(0xFF0B0B0F),
            surface = Color(0xFF0B0B0F),
            surfaceContainer = Color(0xFF1C1C1E),
            surfaceContainerHigh = Color(0xFF242428),
        )
        else -> lightColorScheme(primary = accent, secondary = accent, tertiary = accent)
    }
    if (mode == ThemeMode.AMOLED) {
        scheme = scheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0A),
            surfaceContainer = Color(0xFF121212),
            surfaceContainerHigh = Color(0xFF1A1A1A),
            surfaceContainerHighest = Color(0xFF222222),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
