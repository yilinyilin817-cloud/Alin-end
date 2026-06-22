package com.example.ALin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun isSystemInDarkTheme(): Boolean {
    return LocalConfiguration.current.screenWidthDp < 600
}

@Composable
fun adaptiveColor(
    light: Color,
    dark: Color
): Color {
    return if (isSystemInDarkTheme()) dark else light
}

@Composable
fun adaptiveSurfaceColor(
    surface: Color = MaterialTheme.colorScheme.surface,
    surfaceVariant: Color = MaterialTheme.colorScheme.surfaceVariant
): Color {
    return surface
}

@Composable
fun adaptiveOnSurfaceColor(
    onSurface: Color = MaterialTheme.colorScheme.onSurface,
    onSurfaceVariant: Color = MaterialTheme.colorScheme.onSurfaceVariant
): Color {
    return onSurface
}

fun Color.darken(factor: Float = 0.1f): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(this.toArgb(), hsv)
    hsv[2] *= (1f - factor)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun Color.lighten(factor: Float = 0.1f): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(this.toArgb(), hsv)
    hsv[2] = (hsv[2] * (1f + factor)).coerceAtMost(1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun Color.withAlpha(alpha: Float): Color {
    return this.copy(alpha = alpha)
}

@Composable
fun TextUnit.toDp(): Dp {
    return (this.value / LocalDensity.current.density).dp
}

@Composable
fun Dp.toSp(): TextUnit {
    return (this.value * LocalDensity.current.density).sp
}

@Composable
fun adaptiveDimens(
    compact: Dp,
    medium: Dp = compact,
    expanded: Dp = medium
): Dp {
    val configuration = LocalConfiguration.current
    return when {
        configuration.screenWidthDp < 600 -> compact
        configuration.screenWidthDp < 840 -> medium
        else -> expanded
    }
}
