package com.example.ALin.ui.components.examples

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ALin.ui.components.*
import com.example.ALin.ui.theme.ThemePreset
import com.example.ALin.ui.theme.themePresets

@Composable
fun DynamicThemeExample() {
    var selectedPresetIndex by remember { mutableIntStateOf(8) }
    val selectedPreset = themePresets[selectedPresetIndex]
    
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        DynamicThemeBackground(
            preset = selectedPreset,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            intensity = 0.8f
        )
        
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "专属动态主题效果",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            AnimatedBorder(
                preset = selectedPreset,
                modifier = Modifier.size(200.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "动态边框",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            PulseRing(
                preset = selectedPreset,
                modifier = Modifier.size(150.dp),
                intensity = 0.7f
            )
        }
        
        Surface(
            modifier = Modifier.fillMaxWidth(),
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "选择主题预览",
                    style = MaterialTheme.typography.titleMedium
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    themePresets.filter { it.isPremiumOnly }.take(4).forEachIndexed { index: Int, preset: ThemePreset ->
                        FilterChip(
                            selected = selectedPresetIndex == themePresets.indexOf(preset),
                            onClick = { selectedPresetIndex = themePresets.indexOf(preset) },
                            label = { Text(preset.name) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DecorationsExample() {
    val preset = themePresets[8]
    
    Box(modifier = Modifier.fillMaxSize()) {
        DynamicThemeBackground(
            preset = preset,
            modifier = Modifier.fillMaxSize(),
            intensity = 0.9f
        )
        
        CornerDecorations(
            preset = preset,
            modifier = Modifier.fillMaxSize(),
            intensity = 0.8f
        )
        
        FloatingParticles(
            preset = preset,
            modifier = Modifier.fillMaxSize(),
            particleCount = 20,
            intensity = 0.6f
        )
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            WavingBanner(
                preset = preset,
                text = "✨ 专属特效 ✨",
                intensity = 1f
            )
            
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(3) {
                    DiamondDecoration(
                        preset = preset,
                        size = 32.dp,
                        intensity = 1f
                    )
                }
            }
            
            Badge(
                preset = preset,
                modifier = Modifier.size(60.dp)
            ) {
                Text(
                    text = "Plus",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun DynamicCardExample() {
    val preset = themePresets[4]
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "专属动态卡片",
            style = MaterialTheme.typography.headlineSmall
        )
        
        DynamicCard(
            preset = preset,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            intensity = 0.9f
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column {
                    Text(
                        text = "专属会员",
                        style = MaterialTheme.typography.titleMedium,
                        color = preset.primaryLight
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "解锁全部主题和特效",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        
        DynamicCard(
            preset = preset,
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            intensity = 0.7f
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DiamondDecoration(
                        preset = preset,
                        size = 24.dp,
                        intensity = 0.8f
                    )
                    Text(
                        text = "限定版主题",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

@Composable
fun ThemeSelectorExample() {
    var currentThemeId by remember { mutableIntStateOf(0) }
    var isPremium by remember { mutableStateOf(true) }
    var userLevel by remember { mutableIntStateOf(50) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = isPremium,
                onClick = { isPremium = !isPremium },
                label = { Text(if (isPremium) "高级用户" else "标准用户") }
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        DynamicThemeSelector(
            currentThemeId = currentThemeId,
            userLevel = userLevel,
            onThemeSelected = { newId -> currentThemeId = newId },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        val currentPreset = themePresets.getOrNull(currentThemeId) ?: themePresets[0]
        
        if (currentPreset.isPremiumOnly) {
            Text(
                text = "当前使用: ${currentPreset.name}",
                style = MaterialTheme.typography.titleMedium,
                color = currentPreset.primaryLight
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            DynamicThemeBackground(
                preset = currentPreset,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                intensity = 0.6f
            )
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "主题预览",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}
