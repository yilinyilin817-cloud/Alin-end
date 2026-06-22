package com.example.ALin.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.ui.theme.DesignTokens
import com.example.ALin.ui.theme.ThemePreset
import com.example.ALin.ui.theme.themePresets

@Composable
fun ThemePreviewCard(
    preset: ThemePreset,
    isSelected: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(enabled = !isLocked) { onClick() }
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .then(
                    if (isSelected) {
                        Modifier.shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = DesignTokens.shadowAmbientLight,
                            spotColor = DesignTokens.shadowSpotLight
                        )
                    } else {
                        Modifier.shadow(
                            elevation = 2.dp,
                            shape = CircleShape,
                            ambientColor = DesignTokens.shadowAmbientLight,
                            spotColor = DesignTokens.shadowSpotLight
                        )
                    }
                )
                .clip(CircleShape)
                .then(
                    if (preset.isPremiumOnly) {
                        Modifier.background(Color.Transparent)
                    } else {
                        Modifier.background(
                            Brush.linearGradient(
                                listOf(
                                    preset.primaryLight,
                                    if (isLocked) Color.Gray.copy(alpha = 0.3f) else preset.secondaryLight
                                )
                            )
                        )
                    }
                )
                .border(
                    width = if (isSelected) 3.dp else 0.dp,
                    color = if (isSelected) preset.primaryLight else Color.Transparent,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (preset.isPremiumOnly) {
                ThemeMiniEffect(preset, Modifier.size(56.dp))
            }
            
            if (isLocked) {
                Icon(
                    Icons.Default.Lock,
                    null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            } else if (isSelected) {
                Icon(
                    Icons.Default.Check,
                    null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(6.dp))
        
        Text(
            preset.name,
            fontSize = 11.sp,
            color = when {
                isSelected -> preset.primaryLight
                isLocked -> Color.Gray
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal
        )
    }
}

@Composable
fun ThemeMiniEffect(
    preset: ThemePreset,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mini_effect")
    
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2
            val centerY = size.height / 2
            val radius = size.minDimension / 2
            
            for (i in 0..5) {
                val angle = Math.toRadians((rotation + i * 60).toDouble())
                val particleX = centerX + (radius * 0.6f * kotlin.math.cos(angle)).toFloat()
                val particleY = centerY + (radius * 0.6f * kotlin.math.sin(angle)).toFloat()
                
                val color = when(i % 3) {
                    0 -> preset.primaryLight
                    1 -> preset.secondaryLight
                    else -> preset.tertiaryLight
                }
                
                drawCircle(
                    color = color.copy(alpha = 0.6f * pulseScale),
                    radius = 4f * pulseScale,
                    center = Offset(particleX, particleY)
                )
            }
        }
        
        Canvas(modifier = Modifier.fillMaxSize().scale(pulseScale)) {
            val gradientBrush = Brush.linearGradient(
                colors = listOf(
                    preset.primaryLight.copy(alpha = 0.3f),
                    preset.secondaryLight.copy(alpha = 0.2f),
                    preset.tertiaryLight.copy(alpha = 0.1f)
                )
            )
            
            drawCircle(
                brush = gradientBrush,
                radius = size.minDimension / 2
            )
        }
    }
}

@Composable
fun DynamicThemeSelector(
    currentThemeId: Int,
    userLevel: Int,
    onThemeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val currentPreset = themePresets.getOrNull(currentThemeId) ?: themePresets[0]
    
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Icon(
                Icons.Default.Palette,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "主题风格",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            
            IconButton(
                onClick = { isExpanded = !isExpanded },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 2.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = DesignTokens.shadowAmbientLight,
                    spotColor = DesignTokens.shadowSpotLight
                )
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            ambientColor = DesignTokens.shadowAmbientLight,
                            spotColor = DesignTokens.shadowSpotLight
                        )
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ThemeMiniEffect(currentPreset, Modifier.size(48.dp))
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            currentPreset.name,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Text(
                        currentPreset.nameEn,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Icon(
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
            
            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    
                    themePresets.chunked(4).forEach { rowThemes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowThemes.forEach { preset ->
                                val isSelected = preset.id == currentThemeId
                                val isLocked = preset.id == 14 && userLevel < 50
                                
                                ThemePreviewCard(
                                    preset = preset,
                                    isSelected = isSelected,
                                    isLocked = isLocked,
                                    onClick = { onThemeSelected(preset.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            
                            repeat(4 - rowThemes.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
