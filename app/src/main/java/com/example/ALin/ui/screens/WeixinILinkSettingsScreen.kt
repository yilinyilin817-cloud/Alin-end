package com.example.ALin.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ALin.ui.components.*
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.utils.KeepAliveUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeixinILinkSettingsScreen(
    currentBaseUrl: String,
    onSaveBaseUrl: (String) -> Unit,
    onBack: () -> Unit
) {
    var baseUrl by remember { mutableStateOf(currentBaseUrl) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("微信同步设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { onSaveBaseUrl(baseUrl) }) {
                        Icon(Icons.Default.Save, contentDescription = "保存")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("私有服务器配置", style = MaterialTheme.typography.titleMedium)
            
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("服务器地址") },
                placeholder = { Text("https://your-private-hub.com/") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Dns, null) },
                shape = RoundedCornerShape(12.dp)
            )

            Text("后台稳定运行 (保活配置)", style = MaterialTheme.typography.titleMedium)

            val context = androidx.compose.ui.platform.LocalContext.current
            var isIgnoringBattery by remember { mutableStateOf(KeepAliveUtils.isIgnoringBatteryOptimizations(context)) }

            AlinCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("忽略电池优化", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            Text("防止系统锁屏后为了省电断开网络连接", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = isIgnoringBattery,
                            onCheckedChange = {
                                KeepAliveUtils.requestIgnoreBatteryOptimizations(context)
                                isIgnoringBattery = KeepAliveUtils.isIgnoringBatteryOptimizations(context)
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp)

                    AlinButton(
                        onClick = { KeepAliveUtils.openAutoStartSettings(context) },
                        modifier = Modifier.fillMaxWidth(),
                        variant = ButtonVariant.Text,
                        icon = Icons.AutoMirrored.Filled.Launch
                    ) {
                        Text("去开启自启动/后台锁定")
                    }
                }
            }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("提示", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("• 确保您的 OpeniLink Hub 运行在受信任的网络中。\n" +
                         "• 默认使用私有直连，不经过 ALin 云端。\n" +
                         "• 地址需以 / 结尾。", style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            AlinButton(
                onClick = { onSaveBaseUrl(baseUrl) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Save, null, tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("保存配置")
            }
        }
    }
}
