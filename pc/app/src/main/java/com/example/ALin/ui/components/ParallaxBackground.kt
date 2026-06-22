package com.example.ALin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/**
 * 独立视差背景层：仅本 Composable 随 [parallax] 重组，不拖累聊天列表。
 */
@Composable
fun ParallaxChatBackground(
    backgroundModel: Any?,
    opacity: Float,
    parallax: SmoothedParallaxState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (backgroundModel != null) {
            AsyncImage(
                model = remember(backgroundModel) { backgroundModel },
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.08f)
                    .offset(parallax.offset.x.dp, parallax.offset.y.dp),
                contentScale = ContentScale.Crop,
                alpha = opacity
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset((parallax.offset.x * 0.25f).dp, (parallax.offset.y * 0.25f).dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.05f),
                            Color.Transparent,
                            Color(0xFFF2F3F7).copy(alpha = 0.12f)
                        )
                    )
                )
        )
    }
}
