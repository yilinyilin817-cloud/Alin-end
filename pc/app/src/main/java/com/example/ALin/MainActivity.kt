package com.example.ALin

import android.Manifest
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ALin.ui.MainScreen
import com.example.ALin.ui.theme.ALinTheme
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.UserViewModel

/**
 * 主活动类
 * 应用的入口 Activity，负责初始化 UI 和请求必要权限
 */
class MainActivity : ComponentActivity() {

    /** 权限请求启动器 */
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // 启用边缘到边缘显示
        enableEdgeToEdge()

        // 设置软键盘调整模式
        @Suppress("DEPRECATION")
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        // 请求系统权限
        requestSystemPermissions()

        // 设置 Compose 内容
        setContent {
            val context = LocalContext.current
            val repository = (context.applicationContext as AlinApplication).repository
            val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(context.applicationContext as Application, repository))
            val userViewModel: UserViewModel = viewModel(factory = UserViewModel.Factory(repository))
            val themeId = mainViewModel.themeId.value
            val darkMode = mainViewModel.darkMode.value
            val isVip = true
            
            // 应用主题并显示主屏幕
            ALinTheme(
                themeId = themeId, 
                darkMode = darkMode,
                isVip = isVip
            ) {
                MainScreen()
            }
        }
    }

    /**
     * 请求系统权限
     * 根据 Android 版本请求不同的权限
     */
    private fun requestSystemPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        requestPermissionLauncher.launch(permissions.toTypedArray())
    }
}