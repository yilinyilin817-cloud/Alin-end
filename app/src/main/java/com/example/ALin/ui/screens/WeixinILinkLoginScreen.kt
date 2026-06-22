package com.example.ALin.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.ALin.data.WeixinILinkService
import com.example.ALin.ui.components.*
import com.example.ALin.ui.theme.DesignTokens
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeixinILinkLoginScreen(
    loginState: WeixinILinkService.LoginState,
    connectionState: WeixinILinkService.ConnectionState,
    baseUrl: String,
    onStartLogin: () -> Unit,
    onLogout: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("微信同步机器人", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "设置")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(DesignTokens.spaceMd),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceMd)
            ) {
                ServerInfoCard(baseUrl = baseUrl)
                ConnectionStatusCard(connectionState)

                if (loginState is WeixinILinkService.LoginState.LoggedIn) {
                    BackgroundRunGuideCard()
                }

                when (loginState) {
                    is WeixinILinkService.LoginState.Idle -> {
                        IdleLoginCard(onStartLogin = onStartLogin)
                    }
                    is WeixinILinkService.LoginState.LoggedIn -> {
                        LoggedInCard(
                            botId = loginState.botId,
                            userId = loginState.userId,
                            nickname = loginState.nickname,
                            onLogout = onLogout
                        )
                    }
                    is WeixinILinkService.LoginState.WaitingForScan -> {
                        QrCodeCard(
                            qrCode = loginState.qrCode,
                            message = "请使用微信扫码登录",
                            onRetry = onStartLogin
                        )
                    }
                    is WeixinILinkService.LoginState.Scaned -> {
                        QrCodeCard(
                            qrCode = "",
                            message = "已扫码，请在微信中确认登录"
                        )
                    }
                    is WeixinILinkService.LoginState.ReLoginRequired -> {
                        AutoReLoginCard(
                            reason = loginState.reason,
                            attempt = loginState.attempt,
                            nextRetryInMs = loginState.nextRetryInMs,
                            onManualLogin = onStartLogin,
                            onLogout = onLogout
                        )
                    }
                    is WeixinILinkService.LoginState.Error -> {
                        ErrorCard(
                            message = loginState.message,
                            onRetry = onStartLogin
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectionStatusCard(connectionState: WeixinILinkService.ConnectionState) {
    val (statusText, statusColor, statusIcon) = when (connectionState) {
        is WeixinILinkService.ConnectionState.Connected -> Triple(
            "已连接私有服务器",
            Color(0xFF4CAF50),
            Icons.Default.CheckCircle
        )
        is WeixinILinkService.ConnectionState.Connecting -> Triple(
            "连接中...",
            Color(0xFFFFC107),
            Icons.Default.Sync
        )
        is WeixinILinkService.ConnectionState.Disconnected -> Triple(
            "未连接",
            Color(0xFF9E9E9E),
            Icons.Default.CloudOff
        )
        is WeixinILinkService.ConnectionState.Error -> Triple(
            "连接错误: ${connectionState.message}",
            Color(0xFFF44336),
            Icons.Default.Error
        )
    }

    AlinInfoCard(
        icon = statusIcon,
        iconTint = statusColor,
        backgroundColor = statusColor.copy(alpha = 0.08f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BreathingLight(color = statusColor, size = 8.dp)
            Spacer(Modifier.width(8.dp))
            Text(statusText, style = MaterialTheme.typography.bodyLarge.copy(fontSize = DesignTokens.body), color = statusColor, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun ServerInfoCard(baseUrl: String) {
    AlinListItem(
        title = baseUrl,
        subtitle = "私有服务器地址",
        icon = Icons.Default.Dns,
        iconTint = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun IdleLoginCard(onStartLogin: () -> Unit) {
    AlinCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DesignTokens.spaceLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceMd)
        ) {
            Icon(Icons.Default.QrCodeScanner, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text("接入微信 ClawBot", style = MaterialTheme.typography.titleLarge.copy(fontSize = DesignTokens.headline), fontWeight = FontWeight.Bold)
            Text("通过私有服务器同步消息，让 AI 在微信中为您服务", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium.copy(fontSize = DesignTokens.caption), color = MaterialTheme.colorScheme.onSurfaceVariant)
            AlinButton(onClick = onStartLogin, modifier = Modifier.fillMaxWidth(), size = ButtonSize.Large) {
                Text("获取登录二维码")
            }
        }
    }
}

@Composable
fun LoggedInCard(botId: String, userId: String, nickname: String?, onLogout: () -> Unit) {
    AlinCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DesignTokens.spaceLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceMd)
        ) {
            Icon(Icons.Default.AccountCircle, null, modifier = Modifier.size(64.dp), tint = Color(0xFF4CAF50))
            Text("微信机器人已登录", style = MaterialTheme.typography.titleLarge.copy(fontSize = DesignTokens.headline), fontWeight = FontWeight.Bold)
            if (!nickname.isNullOrBlank()) {
                Text(nickname, fontWeight = FontWeight.Bold, fontSize = DesignTokens.body)
            }
            Text("User ID: $userId", style = MaterialTheme.typography.bodySmall.copy(fontSize = DesignTokens.caption), color = MaterialTheme.colorScheme.onSurfaceVariant)
            AlinButton(onClick = onLogout, variant = ButtonVariant.Outlined, modifier = Modifier.fillMaxWidth()) {
                Text("退出登录")
            }
        }
    }
}

@Composable
fun QrCodeCard(qrCode: String, message: String, onRetry: (() -> Unit)? = null) {
    AlinCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DesignTokens.spaceLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceMd)
        ) {
            Text(message, style = MaterialTheme.typography.titleMedium.copy(fontSize = DesignTokens.title), fontWeight = FontWeight.Bold)

            if (qrCode.isEmpty()) {
                Box(modifier = Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp)
                }
                Text("正在获取二维码...", style = MaterialTheme.typography.bodySmall.copy(fontSize = DesignTokens.caption), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (qrCode.startsWith("http") || qrCode.startsWith("qrc_")) {
                val qrImageUrl = remember(qrCode) {
                    if (qrCode.startsWith("http") && (qrCode.contains("weixin.qq.com") || !qrCode.endsWith(".png") && !qrCode.endsWith(".jpg"))) {
                        "https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=${java.net.URLEncoder.encode(qrCode, "UTF-8")}"
                    } else if (qrCode.startsWith("qrc_")) {
                        "https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=${java.net.URLEncoder.encode(qrCode, "UTF-8")}"
                    } else {
                        qrCode
                    }
                }

                SubcomposeAsyncImage(
                    model = qrImageUrl,
                    contentDescription = "QR Code",
                    modifier = Modifier.size(200.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                ) {
                    val state = painter.state
                    if (state is coil.compose.AsyncImagePainter.State.Loading || state is coil.compose.AsyncImagePainter.State.Empty) {
                        Box(modifier = Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp)
                        }
                        Text("加载中...", style = MaterialTheme.typography.bodySmall.copy(fontSize = DesignTokens.caption), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (state is coil.compose.AsyncImagePainter.State.Error) {
                        val error = (state.result.throwable as? java.io.IOException)?.message ?: "网络错误"
                        android.util.Log.e("QrCodeCard", "Failed to load QR image: $error", state.result.throwable)

                        AlinErrorState(message = "二维码加载失败: ${error.take(50)}", onRetry = onRetry)
                    } else {
                        Image(
                            painter = painter,
                            contentDescription = "QR Code",
                            modifier = Modifier.size(200.dp),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit
                        )
                        Text("请使用微信扫描上方二维码", style = MaterialTheme.typography.bodySmall.copy(fontSize = DesignTokens.caption), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                val bitmap = remember(qrCode) {
                    try {
                        val base64Data = when {
                            qrCode.contains("base64,") -> qrCode.substringAfter("base64,")
                            qrCode.contains("data:image") -> qrCode.substringAfter(",")
                            else -> qrCode
                        }
                        val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } catch (e: Exception) {
                        android.util.Log.e("QrCodeCard", "Failed to decode QR code", e)
                        null
                    }
                }

                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "QR Code",
                        modifier = Modifier.size(200.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                    Text("请使用微信扫描上方二维码", style = MaterialTheme.typography.bodySmall.copy(fontSize = DesignTokens.caption), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    AlinErrorState(message = "二维码解码失败", onRetry = onRetry)
                }
            }
        }
    }
}

@Composable
fun ErrorCard(message: String, onRetry: () -> Unit) {
    AlinErrorState(message = message, onRetry = onRetry)
}

@Composable
fun AutoReLoginCard(
    reason: String,
    attempt: Int,
    nextRetryInMs: Long,
    onManualLogin: () -> Unit,
    onLogout: () -> Unit
) {
    // 倒计时：每秒更新一次提示文案
    var remaining by remember(nextRetryInMs) { mutableStateOf(nextRetryInMs) }
    LaunchedEffect(nextRetryInMs) {
        val start = System.currentTimeMillis()
        while (true) {
            val left = nextRetryInMs - (System.currentTimeMillis() - start)
            remaining = if (left < 0) 0 else left
            if (left <= 0) break
            delay(500)
        }
    }
    val seconds = (remaining / 1000L).coerceAtLeast(0L)

    AlinCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DesignTokens.spaceLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceMd)
        ) {
            Icon(
                Icons.Default.Autorenew,
                null,
                modifier = Modifier.size(64.dp),
                tint = Color(0xFFFFA000)
            )
            Text(
                "正在自动重新登录",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = DesignTokens.headline),
                fontWeight = FontWeight.Bold
            )
            Text(
                "原因：$reason",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = DesignTokens.caption),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                "第 $attempt 次尝试 · 下一轮 ${seconds}s 后",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = DesignTokens.caption),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFFFFA000), strokeWidth = 3.dp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceSm)
            ) {
                AlinButton(
                    onClick = onManualLogin,
                    modifier = Modifier.weight(1f),
                    size = ButtonSize.Medium
                ) {
                    Text("手动重新登录")
                }
                AlinButton(
                    onClick = onLogout,
                    modifier = Modifier.weight(1f),
                    variant = ButtonVariant.Outlined,
                    size = ButtonSize.Medium
                ) {
                    Text("退出登录")
                }
            }
        }
    }
}

@Composable
fun BackgroundRunGuideCard() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isIgnoringBattery = com.example.ALin.utils.KeepAliveUtils.isIgnoringBatteryOptimizations(context)

    if (!isIgnoringBattery) {
        AlinInfoCard(
            title = "稳定运行提示",
            icon = Icons.Default.Info,
            iconTint = MaterialTheme.colorScheme.tertiary,
            backgroundColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.1f)
        ) {
            Text(
                "检测到尚未忽略电池优化，微信同步可能在锁屏后中断。",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = DesignTokens.caption)
            )
            Spacer(Modifier.height(8.dp))
            AlinButton(
                onClick = { com.example.ALin.utils.KeepAliveUtils.requestIgnoreBatteryOptimizations(context) },
                size = ButtonSize.Small,
                variant = ButtonVariant.Glass
            ) {
                Text("立即配置")
            }
        }
    }
}
