package com.example.ALin.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.ALin.ui.components.DynamicThemeBackground

data class ThemeColors(
    val bubbleGradientStart: androidx.compose.ui.graphics.Color,
    val bubbleGradientEnd: androidx.compose.ui.graphics.Color,
    val particleColor: androidx.compose.ui.graphics.Color,
    val currentPreset: ThemePreset
)

val LocalThemeColors = staticCompositionLocalOf {
    ThemeColors(
        bubbleGradientStart = androidx.compose.ui.graphics.Color(0xFF95EC69),
        bubbleGradientEnd = androidx.compose.ui.graphics.Color(0xFF7ED957),
        particleColor = androidx.compose.ui.graphics.Color(0xFFF48FB1),
        currentPreset = themePresets[0]
    )
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(DesignTokens.radiusXs),
    small = RoundedCornerShape(DesignTokens.radiusSm),
    medium = RoundedCornerShape(DesignTokens.radiusMd),
    large = RoundedCornerShape(DesignTokens.radiusLg),
    extraLarge = RoundedCornerShape(DesignTokens.radiusXl)
)

@Composable
fun ALinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    themeId: Int = 0,
    darkMode: Int = 0, // 0=跟随系统, 1=浅色, 2=深色
    isVip: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (darkMode) {
        1 -> false
        2 -> true
        else -> darkTheme // 跟随系统
    }
    val preset = themePresets.getOrNull(themeId) ?: themePresets[0]
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> preset.toDarkColorScheme()
        else -> preset.toLightColorScheme()
    }

    val themeColors = ThemeColors(
        bubbleGradientStart = preset.bubbleGradientStart,
        bubbleGradientEnd = preset.bubbleGradientEnd,
        particleColor = preset.particleColor,
        currentPreset = preset
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalThemeColors provides themeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (isVip && preset.isPremiumOnly) {
                    DynamicThemeBackground(
                        preset = preset,
                        modifier = Modifier.matchParentSize(),
                        intensity = 0.7f
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = if (isVip && preset.isPremiumOnly)
                        colorScheme.background.copy(alpha = 0.85f) 
                    else 
                        colorScheme.background,
                    content = content
                )
            }
        }
    }
}
