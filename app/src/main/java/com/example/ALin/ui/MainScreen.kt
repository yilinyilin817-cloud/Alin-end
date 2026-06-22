package com.example.ALin.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MicNone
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ALin.AlinApplication
import com.example.ALin.R
import com.example.ALin.data.FocusModeService
import com.example.ALin.ui.components.GlassmorphicSurface
import com.example.ALin.ui.screens.AddEditCharacterScreen
import com.example.ALin.ui.screens.CompanionHubScreen
import com.example.ALin.ui.screens.CompanionTogetherScreen
import com.example.ALin.ui.screens.AddEditProviderScreen
import com.example.ALin.ui.screens.FocusHubScreen
import com.example.ALin.ui.screens.FocusTimerScreen
import com.example.ALin.ui.screens.FocusHistoryScreen
import com.example.ALin.ui.screens.MediaHubScreen
import com.example.ALin.ui.screens.MediaReaderScreen
import com.example.ALin.ui.screens.CharacterListScreen
import com.example.ALin.ui.screens.CharacterDetailScreen
import com.example.ALin.ui.screens.CharacterTemplateScreen
import com.example.ALin.ui.screens.PromptEditorScreen
import com.example.ALin.ui.screens.ChatScreen
import com.example.ALin.ui.screens.LoginScreen
import com.example.ALin.ui.screens.PersonalCenterScreen
import com.example.ALin.ui.screens.MomentScreen
import com.example.ALin.ui.screens.ProviderListScreen
import com.example.ALin.ui.screens.RegisterScreen
import com.example.ALin.ui.screens.VoiceCallScreen
import com.example.ALin.ui.screens.AnniversaryScreen
import com.example.ALin.ui.screens.CharacterDiaryScreen
import com.example.ALin.ui.screens.CompatibilityQuizScreen
import com.example.ALin.ui.screens.LoveTokenScreen
import com.example.ALin.ui.screens.ScheduleConfigScreen
import com.example.ALin.ui.screens.SleepPlaybackScreen
import com.example.ALin.ui.screens.SleepThemeChooserScreen
import com.example.ALin.ui.screens.HabitTrackerScreen
import com.example.ALin.ui.screens.EmotionWeatherScreen
import com.example.ALin.ui.screens.PinnedMessagesScreen
import com.example.ALin.ui.screens.FavoriteMessagesScreen
import com.example.ALin.ui.screens.EnhancedInteractionScreen
import com.example.ALin.ui.screens.TodoScreen
import com.example.ALin.ui.screens.BedtimeStoryScreen
import com.example.ALin.ui.screens.TtsEngineHubScreen
import com.example.ALin.ui.screens.TtsEnginePickerSheet
import com.example.ALin.ui.screens.LocalTtsSettingsScreen
import com.example.ALin.ui.screens.VoiceCloneScreen
import com.example.ALin.ui.screens.WeixinILinkLoginScreen
import com.example.ALin.ui.screens.WeixinILinkSettingsScreen
import com.example.ALin.ui.viewmodels.WeixinILinkViewModel
import com.example.ALin.ui.viewmodels.CharacterViewModel
import com.example.ALin.ui.viewmodels.ChatViewModel
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.MomentViewModel
import com.example.ALin.ui.viewmodels.ProviderViewModel
import com.example.ALin.ui.viewmodels.TtsProviderViewModel
import com.example.ALin.ui.viewmodels.UserViewModel
import com.example.ALin.ui.viewmodels.VoiceCallViewModel
import com.example.ALin.ui.viewmodels.CompanionViewModel
import com.example.ALin.ui.viewmodels.EmotionViewModel
import com.example.ALin.ui.viewmodels.LifeAssistantViewModel
import com.example.ALin.ui.viewmodels.ChatEnhanceViewModel
import com.example.ALin.ui.viewmodels.EntertainmentViewModel
import com.example.ALin.ui.viewmodels.BedtimeStoryViewModel
import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ALin.ui.theme.DesignTokens
import java.io.File

private fun androidx.navigation.NavHostController.safeNavigate(
    route: String,
    builder: androidx.navigation.NavOptionsBuilder.() -> Unit = {}
) {
    try {
        if (currentDestination?.route != route) {
            navigate(route, builder)
        }
    } catch (e: IllegalStateException) {
        Log.w("MainScreen", "Navigation skipped: ${e.message}")
    }
}

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val repository = (context.applicationContext as AlinApplication).repository

    val providerViewModel: ProviderViewModel = viewModel(factory = ProviderViewModel.Factory(context.applicationContext as Application, repository))
    val characterViewModel: CharacterViewModel = viewModel(factory = CharacterViewModel.Factory(repository))
    val chatViewModel: ChatViewModel = viewModel(factory = ChatViewModel.Factory(repository))
    val momentViewModel: MomentViewModel = viewModel(factory = MomentViewModel.Factory(repository))
    val userViewModel: UserViewModel = viewModel(factory = UserViewModel.Factory(repository))
    val ttsProviderViewModel: TtsProviderViewModel = viewModel(factory = TtsProviderViewModel.Factory(repository))
    val voiceCallViewModel: VoiceCallViewModel = viewModel(factory = VoiceCallViewModel.Factory(repository, context.applicationContext))
    val companionViewModel: CompanionViewModel = viewModel(factory = CompanionViewModel.Factory(repository))
    val weixinILinkViewModel: WeixinILinkViewModel = viewModel(factory = WeixinILinkViewModel.Factory((context.applicationContext as AlinApplication).weixinILinkService))

    val emotionViewModel: EmotionViewModel = viewModel(factory = EmotionViewModel.Factory(repository))
    val lifeAssistantViewModel: LifeAssistantViewModel = viewModel(factory = LifeAssistantViewModel.Factory(repository))
    val chatEnhanceViewModel: ChatEnhanceViewModel = viewModel(factory = ChatEnhanceViewModel.Factory(repository))
    val entertainmentViewModel: EntertainmentViewModel = viewModel(factory = EntertainmentViewModel.Factory(repository))
    val bedtimeStoryViewModel: BedtimeStoryViewModel = viewModel(factory = BedtimeStoryViewModel.Factory(repository))

    val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(context.applicationContext as Application, repository))

    val isLoggedIn by userViewModel.isLoggedIn.collectAsState()
    val isVip = true
    val splashPath = mainViewModel.splashBackgroundPath.value

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val keyboardController = LocalSoftwareKeyboardController.current

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(currentRoute) {
        if (drawerState.isOpen) {
            drawerState.close()
        }
    }

    val isChatRoute = currentRoute == "chat_home" || currentRoute?.startsWith("chat/") == true
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isChatRoute,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        drawerContent = {
            if (isLoggedIn && currentRoute != "splash" && currentRoute != "login" && currentRoute != "register") {
                ModalDrawerSheet(
                    drawerContainerColor = Color.Transparent,
                    drawerTonalElevation = 0.dp,
                    windowInsets = WindowInsets(0),
                    modifier = Modifier.width(150.dp)
                ) {
                    GlassmorphicSurface(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 12.dp, horizontal = 12.dp),
                        shape = RoundedCornerShape(32.dp),
                        blurRadius = com.example.ALin.ui.components.DefaultGlassBlur,
                        backgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        edgeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        elevation = 4.dp
                    ) {
                        val appMode by mainViewModel.appMode
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 8.dp)
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.15f)
                                            )
                                        )
                                    )
                                    .padding(5.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val modes = listOf(
                                    Triple(0, Icons.Default.Favorite, "伴侣"),
                                    Triple(2, Icons.Default.AutoAwesome, "专家")
                                )
                                modes.forEach { (mode, icon, label) ->
                                    val isSelected = appMode == mode
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .then(
                                                if (isSelected) Modifier.shadow(
                                                    elevation = 3.dp,
                                                    shape = CircleShape,
                                                    clip = false,
                                                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                ) else Modifier
                                            )
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) Brush.linearGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.primary,
                                                        MaterialTheme.colorScheme.tertiary
                                                    )
                                                ) else Brush.linearGradient(
                                                    listOf(Color.Transparent, Color.Transparent)
                                                )
                                            )
                                            .clickable { mainViewModel.setAppMode(mode) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            modifier = Modifier.size(15.dp),
                                            tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .shadow(
                                        elevation = 4.dp,
                                        shape = CircleShape,
                                        ambientColor = DesignTokens.shadowAmbientLight,
                                        spotColor = DesignTokens.shadowSpotLight
                                    )
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)))
                                    .clickable {
                                        scope.launch { drawerState.close() }
                                        navController.navigate("personal_center") {
                                            popUpTo("chat_home") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Favorite, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("ALin", fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary)

                            Spacer(modifier = Modifier.height(40.dp))

                            SideBarItem(
                                icon = Icons.Default.Home, label = stringResource(R.string.nav_home), selected = currentRoute == "chat_home",
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate("chat_home") {
                                        popUpTo("chat_home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )

                            if (appMode == 0) {
                                Spacer(modifier = Modifier.height(24.dp))

                                SideBarItem(
                                    icon = Icons.Default.Explore, label = "朋友圈", selected = currentRoute == "moments",
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navController.navigate("moments") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                    }
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                SideBarItem(
                                    icon = Icons.Default.CloudSync, label = "微信同步", selected = currentRoute == "weixin_ilink_login",
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navController.navigate("weixin_ilink_login") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                    }
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                SideBarItem(
                                    icon = Icons.Default.FavoriteBorder, label = "心动空间", selected = currentRoute == "companion_hub",
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navController.navigate("companion_hub") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                    }
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                SideBarItem(
                                    icon = Icons.Default.List, label = "待办清单", selected = currentRoute == "todo_list",
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navController.navigate("todo_list") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                    }
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                SideBarItem(
                                    icon = Icons.Default.Psychology, label = "陪伴专注", selected = currentRoute == "focus_hub",
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navController.navigate("focus_hub") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                    }
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                SideBarItem(
                                    icon = Icons.Default.AutoStories, label = "共读·共影", selected = currentRoute == "media_hub",
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navController.navigate("media_hub") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(24.dp))
                            SideBarItem(
                                icon = Icons.Default.Bedtime, label = "睡前故事", selected = currentRoute == "bedtime_story",
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate("bedtime_story") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                }
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            SideBarItem(
                                icon = Icons.Default.Settings, label = "设置", selected = currentRoute == "provider_list",
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate("provider_list") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                }
                            )

                            Spacer(modifier = Modifier.weight(1f))


                            SideBarItem(
                                icon = Icons.Default.ExitToApp, label = "登出", selected = false,
                                onClick = { 
                                    scope.launch { 
                                        drawerState.close()
                                        userViewModel.logout()
                                        navController.navigate("login") {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    } 
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    ) {
        BackHandler(enabled = drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
        
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = Color(0xFFF2F3F7)
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "splash",
                modifier = Modifier
                    .padding(innerPadding)
                    .background(Color(0xFFF2F3F7))
            ) {
                composable("splash") {
                    LaunchedEffect(isLoggedIn) {
                        delay(1200)
                        if (isLoggedIn) {
                            navController.navigate("chat_home") { popUpTo("splash") { inclusive = true } }
                        } else {
                            navController.navigate("login") { popUpTo("splash") { inclusive = true } }
                        }
                    }

                    var logoVisible by remember { mutableStateOf(false) }
                    var subtitleVisible by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        logoVisible = true
                        delay(400)
                        subtitleVisible = true
                    }
                    val logoScale by animateFloatAsState(
                        targetValue = if (logoVisible) 1f else 0.3f,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow), label = "logoScale"
                    )
                    val logoAlpha by animateFloatAsState(
                        targetValue = if (logoVisible) 1f else 0f,
                        animationSpec = tween(600), label = "logoAlpha"
                    )
                    val subtitleAlpha by animateFloatAsState(
                        targetValue = if (subtitleVisible) 1f else 0f,
                        animationSpec = tween(500), label = "subtitleAlpha"
                    )
                    val offsetY by animateFloatAsState(
                        targetValue = if (logoVisible) 0f else 60f,
                        animationSpec = spring(dampingRatio = 0.6f), label = "offsetY"
                    )

                    val infiniteBg = rememberInfiniteTransition(label = "bgFlow")
                    val bgOffset by infiniteBg.animateFloat(
                        initialValue = 0f, targetValue = 800f,
                        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart), label = "bgOffset"
                    )

                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (isVip && splashPath != null) {
                            val model = if (splashPath.startsWith("/")) File(splashPath) else splashPath
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(model).crossfade(true).build(),
                                contentDescription = "Splash Background",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
                        } else {
                            Box(modifier = Modifier.fillMaxSize().background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF4A90E2), Color(0xFF50E3C2), Color(0xFF4A90E2)),
                                    start = Offset(bgOffset, 0f),
                                    end = Offset(bgOffset + 500f, 800f)
                                )
                            ))
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.graphicsLayer {
                                translationY = offsetY
                            }) {
                            Text(
                                text = "ALin",
                                color = Color.White.copy(alpha = logoAlpha),
                                fontSize = 64.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 4.sp,
                                modifier = Modifier.scale(logoScale)
                            )
                        }
                    }
                }

                composable("login") { 
                    LoginScreen(
                        viewModel = userViewModel, 
                        mainViewModel = mainViewModel,
                        onNavigateToRegister = { navController.navigate("register") },
                        onLoginSuccess = {
                            navController.navigate("chat_home") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                    ) 
                }
                composable("register") { 
                    RegisterScreen(
                        viewModel = userViewModel, 
                        mainViewModel = mainViewModel,
                        onBackToLogin = { navController.popBackStack() }
                    ) 
                }

                composable("chat_home") {
                    val activeCharacter by characterViewModel.allCharacters.collectAsState()
                    val targetCharacter = activeCharacter.find { it.isActive } ?: activeCharacter.firstOrNull()

                    if (targetCharacter == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                    ChatScreen(
                        viewModel = chatViewModel,
                        mainViewModel = mainViewModel,
                        userViewModel = userViewModel,
                        characterId = targetCharacter.id,
                        isHomeScreen = true,
                        onMenuClick = {
                            keyboardController?.hide()
                            scope.launch { drawerState.open() }
                        },
                        onBack = { },
                        onNavigateToFavorites = { navController.navigate("favorite_messages") { launchSingleTop = true } },
                        onNavigate = { route -> navController.navigate(route) }
                    )
                    }
                }

                composable("moments") { 
                    MomentScreen(
                        viewModel = momentViewModel, 
                        mainViewModel = mainViewModel,
                        onBack = { navController.popBackStack() }
                    ) 
                }
                composable("companion_hub") {
                    val activeCharacter by characterViewModel.allCharacters.collectAsState()
                    val target = activeCharacter.find { it.isActive } ?: activeCharacter.firstOrNull()
                    LaunchedEffect(target?.id) {
                        target?.id?.let { companionViewModel.setCharacter(it) }
                    }
                    if (activeCharacter.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        CompanionHubScreen(
                            viewModel = companionViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenChat = {
                                navController.navigate("chat_home") {
                                    popUpTo("chat_home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenInteraction = {
                                target?.id?.let {
                                    navController.navigate("character_interaction/$it")
                                }
                            },
                            onOpenSchedule = { navController.navigate("schedule_config") },
                            onOpenSleep = { navController.navigate("sleep_theme_chooser") },
                            onOpenFocus = { navController.navigate("focus_hub") },
                            onOpenMedia = { navController.navigate("media_hub") }
                        )
                    }
                }

                // ======== 陪伴中心(独立屏) ========
                composable("companion_together") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    LaunchedEffect(target?.id) {
                        target?.id?.let { companionViewModel.setCharacter(it) }
                    }
                    if (activeChar.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        CompanionTogetherScreen(
                            character = target,
                            overlapMinutes = target?.let { companionViewModel.overlapMinutes() } ?: 0,
                            isSleeping = com.example.ALin.data.SleepSessionService.state.value != null,
                            onBack = { navController.popBackStack() },
                            onOpenSchedule = { navController.navigate("schedule_config") },
                            onOpenSleep = { navController.navigate("sleep_theme_chooser") },
                            onOpenFocus = { navController.navigate("focus_hub") },
                            onOpenMedia = { navController.navigate("media_hub") }
                        )
                    }
                }
                composable("character_interaction/{characterId}", arguments = listOf(navArgument("characterId") { type = NavType.LongType })) { backStackEntry ->
                    val charId = backStackEntry.arguments?.getLong("characterId") ?: 0L
                    val charList by characterViewModel.allCharacters.collectAsState()
                    val char = charList.find { it.id == charId }
                    if (char != null) {
                        EnhancedInteractionScreen(
                            character = char,
                            entertainmentViewModel = entertainmentViewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateToVip = { navController.navigate("personal_center") { launchSingleTop = true } }
                        )
                    } else {
                        Box(Modifier.fillMaxSize().background(Color(0xFFF2F3F7)), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                composable("personal_center") {
                    val memberCharacters by characterViewModel.allCharacters.collectAsState()
                    val memberTarget = memberCharacters.find { it.isActive } ?: memberCharacters.firstOrNull()
                    PersonalCenterScreen(
                        mainViewModel = mainViewModel,
                        viewModel = userViewModel,
                        characterViewModel = characterViewModel,
                        onBack = { navController.popBackStack() },
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onOpenCompanionHub = {
                            memberTarget?.id?.let { companionViewModel.setCharacter(it) }
                            navController.navigate("companion_hub") {
                                popUpTo("chat_home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable("provider_list") { ProviderListScreen(mainViewModel = mainViewModel, viewModel = providerViewModel, characterViewModel = characterViewModel, ttsProviderViewModel = ttsProviderViewModel, onAddProvider = { navController.navigate("add_provider") }, onEditProvider = { provider -> navController.navigate("edit_provider/${provider.id}") }, onManageCharacters = { navController.navigate("character_list") }, onMenuClick = { scope.launch { drawerState.open() } }, onOpenTtsEngineHub = { navController.navigate("tts_engine_hub") }) }

                // ================ v2.1 Sprint 1.E/F: TTS 引擎中枢 ================
                composable("tts_engine_hub") {
                    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as android.app.Application
                    TtsEngineHubScreen(
                        activeEngineId = mainViewModel.activeTtsEngineId,
                        onSwitchEngine = { mainViewModel.showTtsEnginePicker() },
                        onOpenLocalModel = { specId -> navController.navigate("local_tts_settings/$specId") },
                        onOpenCloudProviders = { navController.navigate("provider_list") },
                        onOpenVoiceClone = { navController.navigate("voice_clone") },
                        onBack = { navController.popBackStack() }
                    )
                    // TTS 引擎切换弹层（覆盖显示）
                    if (mainViewModel.isTtsPickerVisible) {
                        TtsEnginePickerSheet(
                            currentEngineId = mainViewModel.activeTtsEngineId,
                            onPick = { id -> mainViewModel.setActiveTtsEngine(id) },
                            onUseLegacyDefault = { mainViewModel.setActiveTtsEngine(null) },
                            onDismiss = { mainViewModel.hideTtsEnginePicker() }
                        )
                    }
                }
                composable("local_tts_settings/{specId}", arguments = listOf(navArgument("specId") { type = NavType.StringType })) { backStackEntry ->
                    val specId = backStackEntry.arguments?.getString("specId") ?: return@composable
                    val spec = com.example.ALin.data.tts.TtsModelCatalog.get(specId) ?: return@composable
                    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                    LocalTtsSettingsScreen(
                        spec = spec,
                        appContext = app,
                        onBack = { navController.popBackStack() },
                        onOpenVoiceClone = { navController.navigate("voice_clone") }
                    )
                }
                composable("voice_clone") {
                    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                    val engine = com.example.ALin.data.tts.TtsEngineRegistry
                        .all()
                        .firstOrNull { it.info.id.contains("chatterbox") } as? com.example.ALin.data.tts.engines.LocalOnnxTtsEngine
                    val voiceProfileDao = com.example.ALin.data.db.AppDatabase.getDatabase(app).voiceProfileDao()
                    val chatterboxService = engine?.let { _ ->
                        com.example.ALin.data.tts.LocalChatterboxService(
                            ttsModelPath = java.io.File(app.filesDir, "models/tts/chatterbox-0.5b-v1/${com.example.ALin.data.tts.LocalChatterboxService.CHATTERBOX_TTS}"),
                            vocoderModelPath = java.io.File(app.filesDir, "models/tts/chatterbox-0.5b-v1/${com.example.ALin.data.tts.LocalChatterboxService.CHATTERBOX_VOCODER}"),
                            conditionalModelPath = java.io.File(app.filesDir, "models/tts/chatterbox-0.5b-v1/${com.example.ALin.data.tts.LocalChatterboxService.CHATTERBOX_CONDITIONAL}")
                        )
                    }
                    if (engine != null && chatterboxService != null) {
                        val voiceProfileManager = com.example.ALin.data.tts.VoiceProfileManager(
                            appContext = app,
                            voiceProfileDao = voiceProfileDao,
                            chatterboxService = chatterboxService
                        )
                        VoiceCloneScreen(
                            voiceProfileManager = voiceProfileManager,
                            localEngine = engine,
                            onClose = { navController.popBackStack() }
                        )
                    } else {
                        EngineNotReadyScreen(
                            title = "Chatterbox 引擎未就绪",
                            description = "请先在「本地语音引擎」页下载 Chatterbox 模型，下载并加载后才能使用声音克隆。",
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable("character_list") { CharacterListScreen(viewModel = characterViewModel, onAddCharacter = { navController.navigate("add_character") }, onEditCharacter = { character -> navController.navigate("edit_character/${character.id}") }, onChat = { character -> navController.navigate("chat/${character.id}") }, onDetail = { character -> navController.navigate("character_detail/${character.id}") }, onTemplates = { navController.navigate("character_templates") }, onBack = { navController.popBackStack() }) }

                // 角色详情页
                composable("character_detail/{characterId}", arguments = listOf(navArgument("characterId") { type = NavType.LongType })) { backStackEntry ->
                    val characterId = backStackEntry.arguments?.getLong("characterId") ?: 0L
                    val characterList by characterViewModel.allCharacters.collectAsState()
                    val character = characterList.find { it.id == characterId }
                    if (character != null) {
                        CharacterDetailScreen(
                            viewModel = characterViewModel,
                            character = character,
                            onBack = { navController.popBackStack() },
                            onEditCharacter = { navController.navigate("edit_character/${it.id}") },
                            onOpenPromptEditor = { navController.navigate("prompt_editor/${it.id}") }
                        )
                    }
                }

                // 提示词编辑器
                composable("prompt_editor/{characterId}", arguments = listOf(navArgument("characterId") { type = NavType.LongType })) { backStackEntry ->
                    val characterId = backStackEntry.arguments?.getLong("characterId") ?: 0L
                    val characterList by characterViewModel.allCharacters.collectAsState()
                    val character = characterList.find { it.id == characterId }
                    if (character != null) {
                        PromptEditorScreen(
                            viewModel = characterViewModel,
                            character = character,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                // 角色模板选择
                composable("character_templates") {
                    CharacterTemplateScreen(
                        viewModel = characterViewModel,
                        onSelectTemplate = { template ->
                            navController.navigate("add_character_from_template/${template.id}")
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("chat/{characterId}", arguments = listOf(navArgument("characterId") { type = NavType.LongType })) { backStackEntry ->
                    val characterId = backStackEntry.arguments?.getLong("characterId") ?: 0L
                    ChatScreen(
                        viewModel = chatViewModel,
                        mainViewModel = mainViewModel,
                        userViewModel = userViewModel,
                        characterId = characterId,
                        onBack = { navController.popBackStack() },
                        onNavigateToFavorites = { navController.navigate("favorite_messages") { launchSingleTop = true } },
                        onNavigate = { route -> navController.navigate(route) }
                    )
                }

                composable("voice_call/{characterId}", arguments = listOf(navArgument("characterId") { type = NavType.LongType })) { backStackEntry ->
                    val characterId = backStackEntry.arguments?.getLong("characterId") ?: 0L
                    VoiceCallScreen(
                        characterId = characterId,
                        repository = repository,
                        mainViewModel = mainViewModel,
                        viewModel = voiceCallViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("edit_character/{characterId}", arguments = listOf(navArgument("characterId") { type = NavType.LongType })) { backStackEntry ->
                    val characterId = backStackEntry.arguments?.getLong("characterId") ?: 0L
                    val characterList by characterViewModel.allCharacters.collectAsState()
                    val character = characterList.find { it.id == characterId }
                    AddEditCharacterScreen(viewModel = characterViewModel, character = character, onSave = { navController.popBackStack() }, onBack = { navController.popBackStack() })
                }
                composable("add_character") { AddEditCharacterScreen(viewModel = characterViewModel, character = null, onSave = { navController.popBackStack() }, onBack = { navController.popBackStack() }) }
                composable("edit_provider/{providerId}", arguments = listOf(navArgument("providerId") { type = NavType.LongType })) { backStackEntry ->
                    val providerId = backStackEntry.arguments?.getLong("providerId") ?: 0L
                    val providerList by providerViewModel.allProviders.collectAsState()
                    val provider = providerList.find { it.id == providerId }
                    AddEditProviderScreen(viewModel = providerViewModel, provider = provider, onSave = { navController.popBackStack() }, onBack = { navController.popBackStack() })
                }
                composable("add_provider") { AddEditProviderScreen(viewModel = providerViewModel, provider = null, onSave = { navController.popBackStack() }, onBack = { navController.popBackStack() }) }

                composable("anniversaries") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    LaunchedEffect(target?.id) { target?.id?.let { emotionViewModel.setCharacter(it) } }
                    AnniversaryScreen(viewModel = emotionViewModel, characterName = target?.name ?: "", onBack = { navController.popBackStack() })
                }
                composable("character_diary") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    LaunchedEffect(target?.id) { target?.id?.let { emotionViewModel.setCharacter(it) } }
                    CharacterDiaryScreen(viewModel = emotionViewModel, characterName = target?.name ?: "", onBack = { navController.popBackStack() })
                }
                composable("compatibility_quiz") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    LaunchedEffect(target?.id) { target?.id?.let { emotionViewModel.setCharacter(it) } }
                    CompatibilityQuizScreen(viewModel = emotionViewModel, characterName = target?.name ?: "", onBack = { navController.popBackStack() })
                }

                // ======== A1 同步作息 ========
                composable("schedule_config") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    LaunchedEffect(target?.id) { target?.id?.let { companionViewModel.setCharacter(it) } }
                    ScheduleConfigScreen(
                        viewModel = companionViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // ======== A2 共眠模式 ========
                composable("sleep_theme_chooser") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    LaunchedEffect(target?.id) { target?.id?.let { companionViewModel.setCharacter(it) } }
                    SleepThemeChooserScreen(
                        viewModel = companionViewModel,
                        onBack = { navController.popBackStack() },
                        onEnter = { navController.navigate("sleep_playback") }
                    )
                }
                composable("sleep_playback") {
                    SleepPlaybackScreen(
                        viewModel = companionViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // ======== A3 陪伴专注 ========
                composable("focus_hub") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    val characterId = target?.id ?: 0L
                    val todayMinutes by remember(characterId) {
                        repository.getTodayFocusMinutes(characterId)
                    }.collectAsState(initial = 0)
                    val todaySessions by remember(characterId) {
                        repository.getTodayFocusSessions(characterId)
                    }.collectAsState(initial = emptyList())
                    val recentSessions by remember(characterId) {
                        repository.getRecentFocusSessions(characterId, 7)
                    }.collectAsState(initial = emptyList())
                    var weekMinutes by remember { mutableStateOf(0) }
                    var streakDays by remember { mutableStateOf(0) }
                    LaunchedEffect(characterId) {
                        weekMinutes = repository.getFocusWeekMinutes(characterId, 7)
                        streakDays = repository.getFocusStreakDays(characterId)
                    }
                    FocusHubScreen(
                        character = target,
                        todayMinutes = todayMinutes,
                        todaySessions = todaySessions,
                        weekMinutes = weekMinutes,
                        streakDays = streakDays,
                        onStart = { plannedMinutes, type ->
                            scope.launch {
                                val sessionId = repository.startFocusSession(characterId, plannedMinutes, type)
                                target?.let { c ->
                                    FocusModeService.start(
                                        context = context,
                                        character = c,
                                        sessionId = sessionId,
                                        plannedMinutes = plannedMinutes,
                                        type = type
                                    )
                                }
                                navController.navigate("focus_timer")
                            }
                        },
                        onOpenHistory = { navController.navigate("focus_history") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("focus_timer") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    val state by FocusModeService.state.collectAsState()
                    FocusTimerScreen(
                        character = target,
                        state = state,
                        onCancel = { FocusModeService.stop(context) },
                        onFinish = { actual, completed ->
                            scope.launch {
                                state?.let { s ->
                                    repository.finishFocusSession(s.sessionId, actual, completed)
                                }
                                FocusModeService.stop(context)
                                navController.popBackStack()
                            }
                        },
                        onBack = {
                            FocusModeService.stop(context)
                            navController.popBackStack()
                        }
                    )
                }

                composable("focus_history") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    val characterId = target?.id ?: 0L
                    val sessions by remember(characterId) {
                        repository.getRecentFocusSessions(characterId, 30)
                    }.collectAsState(initial = emptyList())
                    val todayMinutes by remember(characterId) {
                        repository.getTodayFocusMinutes(characterId)
                    }.collectAsState(initial = 0)
                    var weekMinutes by remember { mutableStateOf(0) }
                    LaunchedEffect(characterId) {
                        weekMinutes = repository.getFocusWeekMinutes(characterId, 7)
                    }
                    FocusHistoryScreen(
                        sessions = sessions,
                        weekMinutes = weekMinutes,
                        todayMinutes = todayMinutes,
                        onBack = { navController.popBackStack() }
                    )
                }

                // ======== A4 共读/共影 ========
                composable("media_hub") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    val characterId = target?.id ?: 0L
                    val books by remember(characterId) {
                        repository.getMediaItems("book", characterId)
                    }.collectAsState(initial = emptyList())
                    val movies by remember(characterId) {
                        repository.getMediaItems("movie", characterId)
                    }.collectAsState(initial = emptyList())
                    val totalMinutes by remember(characterId) {
                        repository.getTotalMediaMinutes(characterId)
                    }.collectAsState(initial = 0)

                    MediaHubScreen(
                        character = target,
                        books = books,
                        movies = movies,
                        totalMinutes = totalMinutes,
                        onAdd = { kind ->
                            scope.launch {
                                // 简化添加 - 弹窗已处理,这里用 Repository 直接加
                                val title = if (kind == "book") "新书" else "新影"
                                val id = repository.addMediaItem(
                                    com.example.ALin.data.db.MediaItemEntity(
                                        characterId = characterId,
                                        kind = kind,
                                        title = title,
                                        status = "want"
                                    )
                                )
                                val newItem = repository.getMediaItem(id) ?: return@launch
                                navController.navigate("media_reader/${newItem.id}")
                            }
                        },
                        onOpenItem = { item ->
                            navController.navigate("media_reader/${item.id}")
                        },
                        onOpenSessions = { /* TODO: 跳转到会话历史 */ },
                        onOpenSharedMemories = { /* TODO: 跳转到共同回忆 */ },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("bedtime_story") {
                    BedtimeStoryScreen(
                        viewModel = bedtimeStoryViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("media_reader/{itemId}", arguments = listOf(navArgument("itemId") { type = NavType.LongType })) { backStackEntry ->
                    val itemId = backStackEntry.arguments?.getLong("itemId") ?: 0L
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    val characterId = target?.id ?: 0L
                    var item by remember { mutableStateOf<com.example.ALin.data.db.MediaItemEntity?>(null) }
                    LaunchedEffect(itemId) {
                        item = repository.getMediaItem(itemId)
                    }
                    val current = item
                    if (current == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val sessions by remember(itemId) {
                            repository.getMediaSessions(itemId)
                        }.collectAsState(initial = emptyList())
                        val notes by remember(itemId) {
                            repository.getMediaNotes(itemId)
                        }.collectAsState(initial = emptyList())
                        MediaReaderScreen(
                            character = target,
                            item = current,
                            sessions = sessions,
                            notes = notes,
                            onUpdateProgress = { unit ->
                                scope.launch {
                                    val status = if (current.totalUnits > 0 && unit >= current.totalUnits) "done"
                                    else if (unit > 0) "doing" else current.status
                                    repository.updateMediaProgress(itemId, unit, status)
                                    item = repository.getMediaItem(itemId)
                                }
                            },
                            onFinishSession = { mood, note, duration ->
                                scope.launch {
                                    repository.finishMediaSession(
                                        characterId = characterId,
                                        itemId = itemId,
                                        startUnit = sessions.firstOrNull()?.endUnit ?: 0,
                                        endUnit = current.currentUnit,
                                        mood = mood,
                                        note = note,
                                        durationMinutes = duration
                                    )
                                }
                            },
                            onAddNote = { unit, content ->
                                scope.launch {
                                    repository.addMediaNote(itemId, characterId, unit, content, "user")
                                    // 给 TA 模拟一句回应
                                    if (target != null) {
                                        repository.addMediaNote(itemId, characterId, unit,
                                            "${target.name} 也在认真看呢", "character")
                                    }
                                }
                            },
                            onRate = { rating ->
                                scope.launch {
                                    repository.rateMediaItem(itemId, rating)
                                    item = repository.getMediaItem(itemId)
                                }
                            },
                            onDelete = {
                                scope.launch {
                                    repository.deleteMediaItem(current)
                                    navController.popBackStack()
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable("weixin_ilink_login") {
                    val loginState by weixinILinkViewModel.loginState.collectAsState()
                    val connState by weixinILinkViewModel.connectionState.collectAsState()
                    WeixinILinkLoginScreen(
                        loginState = loginState,
                        connectionState = connState,
                        baseUrl = weixinILinkViewModel.baseUrl,
                        onStartLogin = { weixinILinkViewModel.startLogin() },
                        onLogout = { weixinILinkViewModel.logout() },
                        onNavigateToSettings = { navController.navigate("weixin_ilink_settings") },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("weixin_ilink_settings") {
                    WeixinILinkSettingsScreen(
                        currentBaseUrl = weixinILinkViewModel.baseUrl,
                        onSaveBaseUrl = { 
                            weixinILinkViewModel.baseUrl = it
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("love_tokens") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    LaunchedEffect(target?.id) { target?.id?.let { emotionViewModel.setCharacter(it) } }
                    LoveTokenScreen(viewModel = emotionViewModel, characterName = target?.name ?: "", onBack = { navController.popBackStack() })
                }

                composable("habit_tracker") {
                    HabitTrackerScreen(viewModel = lifeAssistantViewModel, onBack = { navController.popBackStack() })
                }
                composable("todo_list") {
                    TodoScreen(repository = repository, onBack = { navController.popBackStack() })
                }
                composable("emotion_weather") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    LaunchedEffect(target?.id) { target?.id?.let { lifeAssistantViewModel.setCharacter(it) } }
                    EmotionWeatherScreen(viewModel = lifeAssistantViewModel, characterName = target?.name ?: "", onBack = { navController.popBackStack() })
                }

                composable("pinned_messages") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    LaunchedEffect(target?.id) { target?.id?.let { chatEnhanceViewModel.setCharacter(it) } }
                    PinnedMessagesScreen(viewModel = chatEnhanceViewModel, characterName = target?.name ?: "", onBack = { navController.popBackStack() })
                }
                composable("favorite_messages") {
                    val activeChar by characterViewModel.allCharacters.collectAsState()
                    val target = activeChar.find { it.isActive } ?: activeChar.firstOrNull()
                    if (target != null) {
                        FavoriteMessagesScreen(
                            characterId = target.id,
                            repository = repository,
                            onBack = { navController.popBackStack() }
                        )
                    } else {
                        Box(Modifier.fillMaxSize().background(Color(0xFFF2F3F7)), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }

                composable("enhanced_interaction/{characterId}", arguments = listOf(navArgument("characterId") { type = NavType.LongType })) { backStackEntry ->
                    val charId = backStackEntry.arguments?.getLong("characterId") ?: 0L
                    val charList by characterViewModel.allCharacters.collectAsState()
                    val char = charList.find { it.id == charId }
                    if (char != null) {
                        EnhancedInteractionScreen(
                            character = char,
                            entertainmentViewModel = entertainmentViewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateToVip = { navController.navigate("personal_center") { launchSingleTop = true } }
                        )
                    } else {
                        Box(Modifier.fillMaxSize().background(Color(0xFFF2F3F7)), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SideBarItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else if (selected) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "sidebar_item_scale"
    )
    val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val containerBrush = if (selected) {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
            )
        )
    } else {
        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                onClick = onClick,
                interactionSource = interactionSource,
                indication = null
            )
            .padding(vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .then(
                    if (selected) Modifier.shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(20.dp),
                        clip = false,
                        ambientColor = DesignTokens.shadowAmbientLight,
                        spotColor = DesignTokens.shadowSpotLight
                    ) else Modifier
                )
                .clip(RoundedCornerShape(20.dp))
                .background(containerBrush)
                .then(
                    if (selected) Modifier.border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f)
                            )
                        ),
                        RoundedCornerShape(20.dp)
                    ) else Modifier
                )
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(26.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            modifier = Modifier.padding(top = 6.dp),
            fontSize = 11.sp
        )
    }
}

/* =====================================================================
 * 引擎未就绪空状态（统一外观）
 * ===================================================================== */

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun EngineNotReadyScreen(
    title: String,
    description: String,
    onBack: () -> Unit
) {
    androidx.compose.material3.Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            androidx.compose.material3.CenterAlignedTopAppBar(
                title = {
                    Text(
                        "声音克隆",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(32.dp),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            androidx.compose.foundation.layout.Column(
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFB74D).copy(alpha = 0.18f)),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.MicNone,
                        contentDescription = null,
                        tint = Color(0xFFE65100),
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                androidx.compose.material3.OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("返回")
                }
            }
        }
    }
}
