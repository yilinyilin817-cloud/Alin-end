package com.example.ALin.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * 开机广播接收器
 * 负责在手机重启后自动启动微信同步服务（如果之前是登录状态）
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("BootReceiver", "Boot completed, starting WeixinSyncService...")
            
            val prefs = context.getSharedPreferences("weixin_ilink_prefs", Context.MODE_PRIVATE)
            val botToken = prefs.getString("bot_token", "") ?: ""
            val userId = prefs.getString("ilink_user_id", "") ?: ""
            
            // 如果之前已登录，则自动启动保活服务
            if (botToken.isNotEmpty() && userId.isNotEmpty()) {
                WeixinSyncService.start(context)
            }
        }
    }
}
