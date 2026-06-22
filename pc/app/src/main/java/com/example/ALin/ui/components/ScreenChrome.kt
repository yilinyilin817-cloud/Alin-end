package com.example.ALin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.ui.viewmodels.UserViewModel
import com.example.ALin.utils.MoodUtils

/** 聊天页紧凑顶栏：固定高度，避免信息堆叠撑破布局 */
@Composable
fun ChatCompactTopBar(
    title: String,
    onMenuClick: () -> Unit,
    onMoreClick: () -> Unit,
    showMenu: Boolean,
    character: CharacterEntity?,
    appMode: Int,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    GlassmorphicSurface(
        modifier = modifier.fillMaxWidth(),
        blurRadius = DefaultGlassBlur,
        backgroundColor = glassBackgroundColor(),
        edgeColor = glassEdgeColor(),
        elevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 0.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showMenu) {
                    IconButton(onClick = onMenuClick, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Menu, contentDescription = "菜单")
                    }
                } else {
                    IconButton(onClick = onMenuClick, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
                
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    if (character != null && appMode == 0) {
                        val mood = MoodUtils.moodFrom(character.moodScore, character.lastMoodEmotion)
                        
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill("${mood.emoji} ${mood.label}", mood.color.copy(alpha = 0.14f), mood.color)
                    }
                }

                IconButton(onClick = onMoreClick, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.MoreHoriz, contentDescription = "更多", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (isLoading && character != null && appMode == 0) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(1.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    trackColor = Color.Transparent
                )
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(20.dp)) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}

/** 子页面统一顶栏（朋友圈 / 心动空间） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccentScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    GlassmorphicSurface(
        modifier = Modifier.fillMaxWidth(),
        blurRadius = DefaultGlassBlur,
        backgroundColor = glassBackgroundColor(),
        edgeColor = glassEdgeColor(),
        elevation = 4.dp
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )
    }
}


