package com.example.ALin.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.ui.theme.DesignTokens

enum class ButtonVariant {
    Filled, Outlined, Text, Glass
}

enum class ButtonSize {
    Small, Medium, Large
}

@Composable
fun AlinButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    variant: ButtonVariant = ButtonVariant.Filled,
    size: ButtonSize = ButtonSize.Medium,
    shape: Shape = RoundedCornerShape(DesignTokens.radiusMd),
    icon: ImageVector? = null,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !loading) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessHigh),
        label = "btn_scale"
    )

    val (height, hPadding, vPadding, fontSize, iconSize) = when (size) {
        ButtonSize.Small -> listOf(32.dp, 12.dp, 6.dp, 13.sp, 16.dp)
        ButtonSize.Medium -> listOf(44.dp, 20.dp, 10.dp, 15.sp, 20.dp)
        ButtonSize.Large -> listOf(52.dp, 28.dp, 14.dp, 16.sp, 24.dp)
    }

    val bgColor = when (variant) {
        ButtonVariant.Filled -> Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
            )
        )
        ButtonVariant.Outlined -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        ButtonVariant.Text -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        ButtonVariant.Glass -> Brush.verticalGradient(
            listOf(
                glassCardColor().copy(alpha = (glassCardColor().alpha + 0.05f).coerceAtMost(1f)),
                glassCardColor(),
                glassCardColor().copy(alpha = (glassCardColor().alpha - 0.05f).coerceAtLeast(0.3f))
            )
        )
    }

    val contentColor = when (variant) {
        ButtonVariant.Filled -> MaterialTheme.colorScheme.onPrimary
        ButtonVariant.Outlined -> MaterialTheme.colorScheme.primary
        ButtonVariant.Text -> MaterialTheme.colorScheme.primary
        ButtonVariant.Glass -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .scale(scale)
            .then(
                if (variant == ButtonVariant.Filled) Modifier.shadow(
                    elevation = 6.dp,
                    shape = shape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                ) else Modifier
            )
            .clip(shape)
            .background(if (enabled) bgColor else Brush.linearGradient(listOf(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))))
            .then(
                if (variant == ButtonVariant.Outlined) {
                    Modifier.border(1.5.dp, if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), shape)
                } else Modifier
            )
            .clickable(
                enabled = enabled && !loading,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .heightIn(min = height as Dp)
            .padding(horizontal = hPadding as Dp, vertical = vPadding as Dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(iconSize as Dp),
                    color = contentColor,
                    strokeWidth = 2.dp
                )
            } else if (icon != null) {
                Icon(icon, null, modifier = Modifier.size(iconSize as Dp), tint = contentColor)
                Spacer(Modifier.width(6.dp))
            }
            Row(content = content)
        }
    }
}

@Composable
fun AlinIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    shape: Shape = RoundedCornerShape(DesignTokens.radiusMd)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessHigh),
        label = "icon_btn_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .clip(shape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.3f))
            .border(
                width = 0.5.dp,
                color = if (enabled) MaterialTheme.colorScheme.outline.copy(alpha = 0.08f) else Color.Transparent,
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, modifier = Modifier.size(iconSize), tint = if (enabled) contentColor else contentColor.copy(alpha = 0.4f))
    }
}
