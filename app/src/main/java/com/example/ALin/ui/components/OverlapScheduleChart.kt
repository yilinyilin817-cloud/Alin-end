package com.example.ALin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A1 同步作息 - 24 小时作息重叠图
 * 用横向时间条可视化"用户/角色/重叠"三个区间
 */
@Composable
fun OverlapScheduleChart(
    userWakeMin: Int,
    userSleepMin: Int,
    charWakeMin: Int,
    charSleepMin: Int,
    overlapMinutes: Int,
    characterName: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "24h 作息图谱",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "共处 $overlapMinutes 分钟/天",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(Modifier.height(12.dp))

        // 时间刻度: 0 6 12 18 24
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 70.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("0", "6", "12", "18", "24").forEach {
                Text(it, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        }

        Spacer(Modifier.height(4.dp))

        // 用户行
        ScheduleBar(label = "你", wakeMin = userWakeMin, sleepMin = userSleepMin,
            color = MaterialTheme.colorScheme.tertiary)

        Spacer(Modifier.height(8.dp))

        // 角色行
        ScheduleBar(label = characterName, wakeMin = charWakeMin, sleepMin = charSleepMin,
            color = MaterialTheme.colorScheme.primary)

        Spacer(Modifier.height(12.dp))

        // 统计文字
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TimeLabel("你起床", userWakeMin)
            TimeLabel("TA 起床", charWakeMin)
            TimeLabel("你睡", userSleepMin)
            TimeLabel("TA 睡", charSleepMin)
        }
    }
}

@Composable
private fun ScheduleBar(
    label: String,
    wakeMin: Int,
    sleepMin: Int,
    color: Color
) {
    val w = ((wakeMin % 1440) + 1440) % 1440
    val s = ((sleepMin % 1440) + 1440) % 1440
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(60.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
        ) {
            // 觉醒区间
            if (w < s) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(s / 1440f - w / 1440f)
                        .padding(start = 0.dp)
                        .offset(x = (w / 1440f * 0).dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val startX = size.width * (w / 1440f)
                        val endX = size.width * (s / 1440f)
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(color.copy(alpha = 0.85f), color.copy(alpha = 0.6f)),
                                startX = startX, endX = endX
                            ),
                            topLeft = Offset(startX, 0f),
                            size = Size(endX - startX, size.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx())
                        )
                    }
                }
            } else {
                // 跨天: w->1440 + 0->s
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val startX = size.width * (w / 1440f)
                    val endX = size.width
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(color.copy(alpha = 0.85f), color.copy(alpha = 0.6f)),
                            startX = startX, endX = endX
                        ),
                        topLeft = Offset(startX, 0f),
                        size = Size(endX - startX, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx())
                    )
                    val startX2 = 0f
                    val endX2 = size.width * (s / 1440f)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(color.copy(alpha = 0.85f), color.copy(alpha = 0.6f)),
                            startX = startX2, endX = endX2
                        ),
                        topLeft = Offset(startX2, 0f),
                        size = Size(endX2 - startX2, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeLabel(prefix: String, minutes: Int) {
    val h = (minutes / 60) % 24
    val m = minutes % 60
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(prefix, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
        Text(String.format("%02d:%02d", h, m), fontSize = 11.sp, fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * 作息圆环图——24小时密度可视化
 */
@Composable
fun ScheduleClockChart(
    activeMinutes: List<Int>,
    color: Color,
    modifier: Modifier = Modifier,
    label: String = ""
) {
    Box(modifier = modifier.size(120.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f - 8f
            val center = Offset(size.width / 2f, size.height / 2f)

            // 底圈
            drawCircle(
                color = color.copy(alpha = 0.08f),
                radius = radius,
                center = center,
                style = Stroke(width = 14.dp.toPx())
            )

            // 活跃弧段
            activeMinutes.forEach { min ->
                val startAngle = -90f + (min % 1440) / 1440f * 360f
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = 1.5f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = 14.dp.toPx())
                )
            }
        }
        if (label.isNotEmpty()) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        }
    }
}
