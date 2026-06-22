package com.example.ALin.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ALin.data.WeixinILinkService
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * 微信 OpeniLink 视图模型
 * 管理微信连接相关的登录状态和连接状态
 */
class WeixinILinkViewModel(private val service: WeixinILinkService) : ViewModel() {

    /** 登录状态 */
    val loginState: StateFlow<WeixinILinkService.LoginState> = service.loginState
    
    /** 连接状态 */
    val connectionState: StateFlow<WeixinILinkService.ConnectionState> = service.connectionState
    
    /** API基础URL */
    var baseUrl: String
        get() = service.baseUrl
        set(value) { service.baseUrl = value }

    /** 开始登录流程 */
    fun startLogin() {
        service.startLogin()
    }

    /** 登出 */
    fun logout() {
        service.logout()
    }

    class Factory(private val service: WeixinILinkService) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WeixinILinkViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return WeixinILinkViewModel(service) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
