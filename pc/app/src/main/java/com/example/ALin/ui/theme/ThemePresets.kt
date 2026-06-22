package com.example.ALin.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

data class ThemePreset(
    val id: Int,
    val name: String,
    val nameEn: String,
    val isPremiumOnly: Boolean = false,
    val primaryLight: Color,
    val primaryDark: Color,
    val secondaryLight: Color,
    val secondaryDark: Color,
    val tertiaryLight: Color,
    val tertiaryDark: Color,
    val backgroundLight: Color,
    val backgroundDark: Color,
    val surfaceLight: Color,
    val surfaceDark: Color,
    val bubbleGradientStart: Color,
    val bubbleGradientEnd: Color,
    val particleColor: Color,
    val errorLight: Color = Color(0xFFBA1A1A),
    val errorDark: Color = Color(0xFFFFB4AB),
    val onErrorLight: Color = Color.White,
    val onErrorDark: Color = Color(0xFF690005),
    val surfaceVariantLight: Color = Color(0xFFE7E0EC),
    val surfaceVariantDark: Color = Color(0xFF49454F),
    val onSurfaceVariantLight: Color = Color(0xFF49454F),
    val onSurfaceVariantDark: Color = Color(0xFFCAC4D0),
    val outlineLight: Color = Color(0xFF79747E),
    val outlineDark: Color = Color(0xFF938F99),
    val outlineVariantLight: Color = Color(0xFFCAC4D0),
    val outlineVariantDark: Color = Color(0xFF49454F)
)

val themePresets = listOf(
    // 0 - Default Sakura
    ThemePreset(
        id = 0, name = "樱花粉", nameEn = "Sakura",
        primaryLight = Color(0xFFF48FB1), primaryDark = Color(0xFFFF80AB),
        secondaryLight = Color(0xFF90CAF9), secondaryDark = Color(0xFF81D4FA),
        tertiaryLight = Color(0xFFCE93D8), tertiaryDark = Color(0xFFCACA93),
        backgroundLight = Color(0xFFFFF8FA), backgroundDark = Color(0xFF1A1C1E),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF2A2D31),
        bubbleGradientStart = Color(0xFF95EC69), bubbleGradientEnd = Color(0xFF7ED957),
        particleColor = Color(0xFFF48FB1)
    ),
    // 1 - Ocean Blue
    ThemePreset(
        id = 1, name = "海洋蓝", nameEn = "Ocean",
        primaryLight = Color(0xFF42A5F5), primaryDark = Color(0xFF64B5F6),
        secondaryLight = Color(0xFF80DEEA), secondaryDark = Color(0xFF4DD0E1),
        tertiaryLight = Color(0xFF7986CB), tertiaryDark = Color(0xFF9FA8DA),
        backgroundLight = Color(0xFFF0F7FF), backgroundDark = Color(0xFF0D1B2A),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF1B2838),
        bubbleGradientStart = Color(0xFF64B5F6), bubbleGradientEnd = Color(0xFF42A5F5),
        particleColor = Color(0xFF80DEEA)
    ),
    // 2 - Sunset Orange (VIP)
    ThemePreset(
        id = 2, name = "日落橙", nameEn = "Sunset", isPremiumOnly = true,
        primaryLight = Color(0xFFFF7043), primaryDark = Color(0xFFFF8A65),
        secondaryLight = Color(0xFFFFB74D), secondaryDark = Color(0xFFFFCC02),
        tertiaryLight = Color(0xFFEF5350), tertiaryDark = Color(0xFFE57373),
        backgroundLight = Color(0xFFFFF8F0), backgroundDark = Color(0xFF1A1008),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF2D2015),
        bubbleGradientStart = Color(0xFFFFB74D), bubbleGradientEnd = Color(0xFFFF8A65),
        particleColor = Color(0xFFFFCC02)
    ),
    // 3 - Forest Green (VIP)
    ThemePreset(
        id = 3, name = "森林绿", nameEn = "Forest", isPremiumOnly = true,
        primaryLight = Color(0xFF66BB6A), primaryDark = Color(0xFF81C784),
        secondaryLight = Color(0xFFA5D6A7), secondaryDark = Color(0xFFA5D6A7),
        tertiaryLight = Color(0xFF8D6E63), tertiaryDark = Color(0xFFBCAAA4),
        backgroundLight = Color(0xFFF1F8E9), backgroundDark = Color(0xFF0A1A08),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF1A2D15),
        bubbleGradientStart = Color(0xFF81C784), bubbleGradientEnd = Color(0xFF66BB6A),
        particleColor = Color(0xFFA5D6A7)
    ),
    // 4 - Midnight Purple (VIP)
    ThemePreset(
        id = 4, name = "午夜紫", nameEn = "Midnight", isPremiumOnly = true,
        primaryLight = Color(0xFFAB47BC), primaryDark = Color(0xFFCE93D8),
        secondaryLight = Color(0xFF7E57C2), secondaryDark = Color(0xFF9575CD),
        tertiaryLight = Color(0xFFEC407A), tertiaryDark = Color(0xFFF48FB1),
        backgroundLight = Color(0xFFF5F0FF), backgroundDark = Color(0xFF0D0A1A),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF1A1525),
        bubbleGradientStart = Color(0xFFCE93D8), bubbleGradientEnd = Color(0xFFAB47BC),
        particleColor = Color(0xFFEC407A)
    ),
    // 5 - Cherry Blossom (VIP)
    ThemePreset(
        id = 5, name = "樱花季", nameEn = "Cherry Blossom", isPremiumOnly = true,
        primaryLight = Color(0xFFE91E63), primaryDark = Color(0xFFF48FB1),
        secondaryLight = Color(0xFFF8BBD0), secondaryDark = Color(0xFFF48FB1),
        tertiaryLight = Color(0xFFFF80AB), tertiaryDark = Color(0xFFFF80AB),
        backgroundLight = Color(0xFFFFF0F3), backgroundDark = Color(0xFF1A0A10),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF2D1520),
        bubbleGradientStart = Color(0xFFF48FB1), bubbleGradientEnd = Color(0xFFE91E63),
        particleColor = Color(0xFFF8BBD0)
    ),
    // 6 - Mint Fresh (VIP)
    ThemePreset(
        id = 6, name = "薄荷清新", nameEn = "Mint", isPremiumOnly = true,
        primaryLight = Color(0xFF26A69A), primaryDark = Color(0xFF4DB6AC),
        secondaryLight = Color(0xFF80CBC4), secondaryDark = Color(0xFF80CBC4),
        tertiaryLight = Color(0xFF66BB6A), tertiaryDark = Color(0xFF81C784),
        backgroundLight = Color(0xFFF0FFF8), backgroundDark = Color(0xFF081A15),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF152D25),
        bubbleGradientStart = Color(0xFF4DB6AC), bubbleGradientEnd = Color(0xFF26A69A),
        particleColor = Color(0xFF80CBC4)
    ),
    // 7 - Starry Night (VIP)
    ThemePreset(
        id = 7, name = "星空夜", nameEn = "Starry Night", isPremiumOnly = true,
        primaryLight = Color(0xFF5C6BC0), primaryDark = Color(0xFF7986CB),
        secondaryLight = Color(0xFF42A5F5), secondaryDark = Color(0xFF64B5F6),
        tertiaryLight = Color(0xFFFFD54F), tertiaryDark = Color(0xFFFFE082),
        backgroundLight = Color(0xFFF0F2FF), backgroundDark = Color(0xFF050A1A),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF0A1530),
        bubbleGradientStart = Color(0xFF7986CB), bubbleGradientEnd = Color(0xFF5C6BC0),
        particleColor = Color(0xFFFFD54F)
    ),
    // 8 - Aurora (VIP)
    ThemePreset(
        id = 8, name = "极光幻彩", nameEn = "Aurora", isPremiumOnly = true,
        primaryLight = Color(0xFF00BFA5), primaryDark = Color(0xFF64FFDA),
        secondaryLight = Color(0xFF7C4DFF), secondaryDark = Color(0xFFB388FF),
        tertiaryLight = Color(0xFF18FFFF), tertiaryDark = Color(0xFF84FFFF),
        backgroundLight = Color(0xFFF0FFFE), backgroundDark = Color(0xFF051A1A),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF0A2525),
        bubbleGradientStart = Color(0xFF64FFDA), bubbleGradientEnd = Color(0xFF7C4DFF),
        particleColor = Color(0xFF18FFFF)
    ),
    // 9 - Latte (VIP)
    ThemePreset(
        id = 9, name = "奶油拿铁", nameEn = "Latte", isPremiumOnly = true,
        primaryLight = Color(0xFFA1887F), primaryDark = Color(0xFFBCAAA4),
        secondaryLight = Color(0xFFFFCC80), secondaryDark = Color(0xFFFFE0B2),
        tertiaryLight = Color(0xFFD7CCC8), tertiaryDark = Color(0xFFEFEBE9),
        backgroundLight = Color(0xFFFFF8F0), backgroundDark = Color(0xFF1A1510),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF2D251A),
        bubbleGradientStart = Color(0xFFFFE0B2), bubbleGradientEnd = Color(0xFFBCAAA4),
        particleColor = Color(0xFFFFCC80)
    ),
    // 10 - Glacier (VIP)
    ThemePreset(
        id = 10, name = "冰川蓝", nameEn = "Glacier", isPremiumOnly = true,
        primaryLight = Color(0xFF4FC3F7), primaryDark = Color(0xFF81D4FA),
        secondaryLight = Color(0xFFE0E0E0), secondaryDark = Color(0xFFBDBDBD),
        tertiaryLight = Color(0xFF80DEEA), tertiaryDark = Color(0xFFB2EBF2),
        backgroundLight = Color(0xFFF5F9FF), backgroundDark = Color(0xFF0A1520),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF152535),
        bubbleGradientStart = Color(0xFF81D4FA), bubbleGradientEnd = Color(0xFF4FC3F7),
        particleColor = Color(0xFFB2EBF2)
    ),
    // 11 - Firefly (VIP)
    ThemePreset(
        id = 11, name = "萤火虫夏夜", nameEn = "Firefly", isPremiumOnly = true,
        primaryLight = Color(0xFF8BC34A), primaryDark = Color(0xFFAED581),
        secondaryLight = Color(0xFFFFEB3B), secondaryDark = Color(0xFFFFF176),
        tertiaryLight = Color(0xFF689F38), tertiaryDark = Color(0xFF9CCC65),
        backgroundLight = Color(0xFFF1F8E9), backgroundDark = Color(0xFF0A1A08),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF152D10),
        bubbleGradientStart = Color(0xFFAED581), bubbleGradientEnd = Color(0xFF8BC34A),
        particleColor = Color(0xFFFFEB3B)
    ),
    // 12 - Cyberpunk (VIP)
    ThemePreset(
        id = 12, name = "赛博朋克", nameEn = "Cyberpunk", isPremiumOnly = true,
        primaryLight = Color(0xFFE040FB), primaryDark = Color(0xFFEA80FC),
        secondaryLight = Color(0xFF00E5FF), secondaryDark = Color(0xFF18FFFF),
        tertiaryLight = Color(0xFFFF4081), tertiaryDark = Color(0xFFFF80AB),
        backgroundLight = Color(0xFFFFF0FF), backgroundDark = Color(0xFF0D0A1A),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF1A1030),
        bubbleGradientStart = Color(0xFFEA80FC), bubbleGradientEnd = Color(0xFF00E5FF),
        particleColor = Color(0xFFFF4081)
    ),
    // 13 - Cherry Cola (VIP)
    ThemePreset(
        id = 13, name = "樱桃可乐", nameEn = "Cherry Cola", isPremiumOnly = true,
        primaryLight = Color(0xFFD32F2F), primaryDark = Color(0xFFEF5350),
        secondaryLight = Color(0xFF5D4037), secondaryDark = Color(0xFF8D6E63),
        tertiaryLight = Color(0xFFFF5252), tertiaryDark = Color(0xFFFF8A80),
        backgroundLight = Color(0xFFFFF5F5), backgroundDark = Color(0xFF1A0A0A),
        surfaceLight = Color(0xFFFFFFFF), surfaceDark = Color(0xFF2D1515),
        bubbleGradientStart = Color(0xFFEF5350), bubbleGradientEnd = Color(0xFFD32F2F),
        particleColor = Color(0xFFFF5252)
    )
)

fun ThemePreset.toLightColorScheme() = lightColorScheme(
    primary = primaryLight,
    onPrimary = Color.White,
    primaryContainer = primaryLight.copy(alpha = 0.15f),
    onPrimaryContainer = primaryLight,
    secondary = secondaryLight,
    onSecondary = Color.White,
    secondaryContainer = secondaryLight.copy(alpha = 0.15f),
    onSecondaryContainer = secondaryLight,
    tertiary = tertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = tertiaryLight.copy(alpha = 0.15f),
    onTertiaryContainer = tertiaryLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorLight.copy(alpha = 0.15f),
    onErrorContainer = errorLight,
    background = backgroundLight,
    onBackground = Color(0xFF201B17),
    surface = surfaceLight,
    onSurface = Color(0xFF333333),
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight,
    outline = outlineLight,
    outlineVariant = outlineVariantLight
)

fun ThemePreset.toDarkColorScheme() = darkColorScheme(
    primary = primaryDark,
    onPrimary = Color(0xFF1A1C1E),
    primaryContainer = primaryDark.copy(alpha = 0.2f),
    onPrimaryContainer = primaryDark,
    secondary = secondaryDark,
    onSecondary = Color(0xFF1A1C1E),
    secondaryContainer = secondaryDark.copy(alpha = 0.2f),
    onSecondaryContainer = secondaryDark,
    tertiary = tertiaryDark,
    onTertiary = Color(0xFF1A1C1E),
    tertiaryContainer = tertiaryDark.copy(alpha = 0.2f),
    onTertiaryContainer = tertiaryDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorDark.copy(alpha = 0.2f),
    onErrorContainer = errorDark,
    background = backgroundDark,
    onBackground = Color(0xFFE2E2E6),
    surface = surfaceDark,
    onSurface = Color(0xFFE2E2E6),
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark
)
