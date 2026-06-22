package com.example.ALin.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.rememberSmoothedParallax
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.UserViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import com.example.ALin.ui.theme.DesignTokens

@Composable
fun LoginScreen(
    viewModel: UserViewModel,
    mainViewModel: MainViewModel,
    onNavigateToRegister: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    
    // 陀螺仪视差
    val sensorX by mainViewModel.sensorX
    val sensorY by mainViewModel.sensorY
    val parallaxEnabled by mainViewModel.parallaxEnabled
    val parallax = rememberSmoothedParallax(sensorX, sensorY, enabled = parallaxEnabled)

    // 登录状态监听：一旦为 true 立即跳转
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            onLoginSuccess()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.message.collectLatest {
            snackbarHostState.showSnackbar(it)
        }
    }

    AuthBackground(mainViewModel = mainViewModel) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Logo
                EntranceAnimation(delayMillis = 100) {
                    LogoWithGlow(parallax.offset)
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                EntranceAnimation(delayMillis = 200) {
                    Text("ALin", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                }

                Spacer(modifier = Modifier.height(40.dp))

                EntranceAnimation(delayMillis = 300) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = parallax.offset.x * 0.5f
                                translationY = parallax.offset.y * 0.5f
                            },
                        shape = RoundedCornerShape(28.dp),
                        elevation = 8.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("欢迎回来", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                            Spacer(modifier = Modifier.height(24.dp))

                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("用户名") },
                                leadingIcon = { Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                    focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                                )
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("密码") },
                                leadingIcon = { Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary) },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                    focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                                )
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // 忘记密码
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Text(
                                    "忘记密码？",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable { showForgotDialog = true }
                                )
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // 登录按钮
                            val btnScale by animateFloatAsState(
                                targetValue = if (isLoading) 0.95f else 1f,
                                animationSpec = spring(dampingRatio = 0.5f), label = "btnScale"
                            )
                            Button(
                                onClick = { viewModel.login(username, password) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .scale(btnScale)
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = RoundedCornerShape(16.dp),
                                        ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                        spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    ),
                                enabled = !isLoading && username.isNotBlank() && password.isNotBlank(),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(listOf(Color(0xFF667EEA), Color(0xFF764BA2))),
                                            RoundedCornerShape(16.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Text("登 录", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // 分隔线
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                Text("  或  ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            TextButton(
                                onClick = onNavigateToRegister,
                                modifier = Modifier.animateContentSize()
                            ) {
                                Text("没有账号？", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("立即注册", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            viewModel = viewModel,
            onDismiss = { showForgotDialog = false }
        )
    }
}

@Composable
fun ForgotPasswordDialog(
    viewModel: UserViewModel,
    onDismiss: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var step by remember { mutableIntStateOf(1) } // 1: Email, 2: Code & New Password
    val isLoading by viewModel.isLoading.collectAsState()
    val countdown by viewModel.countdown.collectAsState()
    val isSendingCode by viewModel.isSendingCode.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (step == 1) "找回密码" else "重置密码", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step == 1) {
                    Text("请输入您的注册邮箱，我们将向您发送验证码。", fontSize = 14.sp)
                    OutlinedTextField(
                        value = email, onValueChange = { email = it },
                        label = { Text("邮箱地址") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                } else {
                    Text("请检查您的邮箱并输入验证码，以及新密码。", fontSize = 14.sp)
                    OutlinedTextField(
                        value = code, onValueChange = { code = it },
                        label = { Text("验证码") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = newPassword, onValueChange = { newPassword = it },
                        label = { Text("新密码") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (countdown > 0) {
                        Text("重发等待: ${countdown}s", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        TextButton(onClick = { viewModel.sendResetPasswordCode(email) {} }) {
                            Text("重新获取验证码", fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (step == 1) {
                        viewModel.sendResetPasswordCode(email) { step = 2 }
                    } else {
                        viewModel.resetPassword(email, code, newPassword) { onDismiss() }
                    }
                },
                enabled = !isLoading && !isSendingCode && (if (step == 1) email.isNotBlank() else code.isNotBlank() && newPassword.isNotBlank()),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading || isSendingCode) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text(if (step == 1) "发送验证码" else "重置密码")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
    )
}

@Composable
fun RegisterScreen(
    viewModel: UserViewModel,
    mainViewModel: MainViewModel,
    onBackToLogin: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val isLoading by viewModel.isLoading.collectAsState()
    val countdown by viewModel.countdown.collectAsState()
    val isSendingCode by viewModel.isSendingCode.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // 陀螺仪视差
    val sensorX by mainViewModel.sensorX
    val sensorY by mainViewModel.sensorY
    val parallaxEnabled by mainViewModel.parallaxEnabled
    val parallax = rememberSmoothedParallax(sensorX, sensorY, enabled = parallaxEnabled)

    LaunchedEffect(Unit) {
        viewModel.message.collectLatest {
            snackbarHostState.showSnackbar(it)
        }
    }

    AuthBackground(mainViewModel = mainViewModel) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                EntranceAnimation(delayMillis = 100) {
                    LogoWithGlow(parallax.offset)
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                EntranceAnimation(delayMillis = 200) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ALin", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                        Text("创建新账号", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                EntranceAnimation(delayMillis = 300) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = parallax.offset.x * 0.5f
                                translationY = parallax.offset.y * 0.5f
                            },
                        shape = RoundedCornerShape(28.dp),
                        elevation = 8.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("注册", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                            Spacer(modifier = Modifier.height(24.dp))

                            val fieldColors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                            )
                            val fieldShape = RoundedCornerShape(16.dp)

                            OutlinedTextField(
                                value = username, onValueChange = { username = it },
                                label = { Text("用户名") },
                                leadingIcon = { Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary) },
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                shape = fieldShape, colors = fieldColors
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = email, onValueChange = { email = it },
                                label = { Text("邮箱") },
                                leadingIcon = { Icon(Icons.Default.Email, null, tint = MaterialTheme.colorScheme.primary) },
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                shape = fieldShape, colors = fieldColors,
                                trailingIcon = {
                                    Box(modifier = Modifier.padding(end = 8.dp)) {
                                        TextButton(
                                            onClick = { viewModel.sendVerificationCode(email) },
                                            enabled = countdown == 0 && !isSendingCode && email.isNotBlank() && android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches(),
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.primary,
                                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            if (isSendingCode) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                                            } else {
                                                Text(
                                                    if (countdown > 0) "${countdown}s" else "获取验证码",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = code, onValueChange = { code = it },
                                label = { Text("验证码") },
                                leadingIcon = { Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary) },
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                shape = fieldShape, colors = fieldColors
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = password, onValueChange = { password = it },
                                label = { Text("密码") },
                                leadingIcon = { Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary) },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                shape = fieldShape, colors = fieldColors
                            )
                            Spacer(modifier = Modifier.height(28.dp))

                            Button(
                                onClick = { viewModel.register(username, password, email, code) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = RoundedCornerShape(16.dp),
                                        ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                        spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    ),
                                enabled = !isLoading && username.isNotBlank() && password.isNotBlank() && email.isNotBlank() && code.isNotBlank(),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(
                                        Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)),
                                        RoundedCornerShape(16.dp)
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Text("注 册", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            TextButton(onClick = onBackToLogin) {
                                Text("已有账号？", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("返回登录", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EntranceAnimation(
    delayMillis: Int,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMillis.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(1000)) + slideInVertically(tween(800, easing = FastOutSlowInEasing)) { it / 2 },
        exit = fadeOut(tween(800))
    ) {
        content()
    }
}

@Composable
fun LogoWithGlow(parallaxOffset: Offset) {
    val infiniteTransition = rememberInfiniteTransition(label = "logoGlow")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowScale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowAlpha"
    )

    Box(contentAlignment = Alignment.Center) {
        // Glow layer
        Box(
            modifier = Modifier
                .size(90.dp)
                .scale(glowScale)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = glowAlpha), Color.Transparent)
                    )
                )
        )
        
        // Logo layer
        Box(
            modifier = Modifier
                .size(85.dp)
                .graphicsLayer {
                    translationX = parallaxOffset.x
                    translationY = parallaxOffset.y
                }
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = DesignTokens.shadowAmbientLight,
                    spotColor = DesignTokens.shadowSpotLight
                )
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f))
                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.WorkspacePremium,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

@Composable
fun AuthBackground(
    mainViewModel: MainViewModel,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "authBg")
    val bgOffset by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Restart),
        label = "bgOffset"
    )

    val sensorX by mainViewModel.sensorX
    val sensorY by mainViewModel.sensorY
    val parallaxEnabled by mainViewModel.parallaxEnabled
    val parallax = rememberSmoothedParallax(sensorX, sensorY, enabled = parallaxEnabled)

    Box(modifier = Modifier.fillMaxSize()) {
        // Multi-layered gradient
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Main Linear Gradient
            drawRect(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF667EEA), Color(0xFF764BA2), Color(0xFFF093FB)),
                    start = Offset(bgOffset, 0f),
                    end = Offset(bgOffset + 800f, size.height)
                )
            )
            // Radial Highlight
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(size.width * 0.2f + parallax.offset.x * 2f, size.height * 0.2f + parallax.offset.y * 2f),
                    radius = size.width * 0.8f
                )
            )
            // Bottom glow
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF764BA2).copy(alpha = 0.3f), Color.Transparent),
                    center = Offset(size.width * 0.8f - parallax.offset.x, size.height * 0.8f - parallax.offset.y),
                    radius = size.width
                )
            )
        }

        if (mainViewModel.enableParticles.value) {
            AuthParticleEffectCanvas(modifier = Modifier.fillMaxSize())
        }

        content()
    }
}

class AuthParticle {
    var x = 0f; var y = 0f; var radius = (2..8).random().toFloat(); var alpha = Math.random().toFloat() * 0.4f + 0.1f; var speedX = (Math.random().toFloat() - 0.5f) * 0.5f; var speedY = -Math.random().toFloat() * 0.8f - 0.2f; private var initialized = false
    fun update(width: Float, height: Float) {
        if (!initialized) { x = Math.random().toFloat() * width; y = Math.random().toFloat() * height; initialized = true }
        x += speedX
        y += speedY
        if (y < -20f) { y = height + 20f; x = Math.random().toFloat() * width; alpha = Math.random().toFloat() * 0.4f + 0.1f }
        if (x < -20f) x = width + 20f
        if (x > width + 20f) x = -20f
    }
}

@Composable
fun AuthParticleEffectCanvas(modifier: Modifier = Modifier) {
    val particles = remember { List(40) { AuthParticle() } }
    val infiniteTransition = rememberInfiniteTransition(label = "authParticles")
    val tick by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "tick"
    )

    Canvas(modifier = modifier) {
        tick.hashCode() // Trigger recomposition
        particles.forEach { p ->
            p.update(size.width, size.height)
            drawCircle(
                color = Color.White.copy(alpha = p.alpha),
                radius = p.radius,
                center = Offset(p.x, p.y)
            )
        }
    }
}
