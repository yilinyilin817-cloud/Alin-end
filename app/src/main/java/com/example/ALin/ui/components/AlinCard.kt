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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ALin.ui.theme.DesignTokens

@Composable
fun AlinCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(DesignTokens.radiusLg),
    elevation: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessHigh),
        label = "card_scale"
    )
    val animatedElevation by animateDpAsState(
        targetValue = if (isPressed && onClick != null) 1.dp else elevation,
        animationSpec = tween(150),
        label = "card_elevation"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .then(
                if (animatedElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = animatedElevation,
                        shape = shape,
                        clip = false,
                        ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                        spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    )
                } else Modifier
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
    ) {
        GlassmorphicSurface(
            shape = shape,
            backgroundColor = glassCardColor(),
            edgeColor = glassCardEdgeColor(),
            elevation = 0.dp
        ) {
            content()
        }
    }
}

@Composable
fun AlinListItem(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconBgColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(DesignTokens.radiusLg)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessHigh),
        label = "list_item_scale"
    )
    val borderAlpha by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "border_alpha"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .then(
                if (borderAlpha > 0.01f) Modifier.border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f * borderAlpha),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f * borderAlpha)
                        )
                    ),
                    shape = shape
                ) else Modifier
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
    ) {
        GlassmorphicSurface(
            shape = shape,
            backgroundColor = glassCardColor(),
            edgeColor = glassCardEdgeColor(),
            elevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(DesignTokens.radiusMd))
                            .background(iconBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, modifier = Modifier.size(22.dp), tint = iconTint)
                    }
                    Spacer(Modifier.width(14.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = DesignTokens.body),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = DesignTokens.caption),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp))
                    trailing()
                }
            }
        }
    }
}

@Composable
fun AlinInfoCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
    content: @Composable ColumnScope.() -> Unit
) {
    GlassmorphicSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DesignTokens.radiusLg),
        backgroundColor = backgroundColor,
        edgeColor = iconTint.copy(alpha = 0.18f),
        elevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Icon(icon, null, modifier = Modifier.size(20.dp), tint = iconTint)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = DesignTokens.caption),
                        fontWeight = FontWeight.SemiBold,
                        color = iconTint
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
fun AlinBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = color.copy(alpha = 0.12f),
    shape: Shape = RoundedCornerShape(DesignTokens.radiusSm)
) {
    GlassmorphicSurface(
        modifier = modifier,
        shape = shape,
        backgroundColor = containerColor,
        edgeColor = color.copy(alpha = 0.08f),
        elevation = 0.dp
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = DesignTokens.label),
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}
