import json
from typing import List, Dict, Any, Optional
from PyQt6.QtCore import QSettings


class ConfigManager:
    """配置管理器，使用QSettings进行持久化存储"""
    
    def __init__(self, organization: str = "ALin", application: str = "ALinPC"):
        self.settings = QSettings(organization, application)
    
    # 后端API配置
    def get_api_base_url(self) -> str:
        """获取后端API基础URL"""
        return self.settings.value("api/base_url", "https://api.cnmv.top/")
    
    def set_api_base_url(self, url: str):
        """设置后端API基础URL"""
        self.settings.setValue("api/base_url", url)
    
    # AI Provider配置
    def get_current_ai_provider(self) -> Dict[str, str]:
        """获取当前AI Provider配置"""
        return {
            "name": self.settings.value("ai_provider/name", ""),
            "base_url": self.settings.value("ai_provider/base_url", ""),
            "api_key": self.settings.value("ai_provider/api_key", ""),
            "model": self.settings.value("ai_provider/model", "")
        }
    
    def set_current_ai_provider(self, name: str, base_url: str, api_key: str, model: str):
        """设置当前AI Provider配置"""
        self.settings.setValue("ai_provider/name", name)
        self.settings.setValue("ai_provider/base_url", base_url)
        self.settings.setValue("ai_provider/api_key", api_key)
        self.settings.setValue("ai_provider/model", model)
    
    def get_saved_ai_providers(self) -> List[Dict[str, Any]]:
        """获取所有保存的AI Provider列表"""
        providers_json = self.settings.value("ai_providers/list", "[]")
        try:
            return json.loads(providers_json)
        except (json.JSONDecodeError, TypeError):
            return []
    
    def save_ai_providers(self, providers: List[Dict[str, Any]]):
        """保存AI Provider列表"""
        self.settings.setValue("ai_providers/list", json.dumps(providers))
    
    def add_ai_provider(self, provider: Dict[str, Any]):
        """添加AI Provider"""
        providers = self.get_saved_ai_providers()
        providers.append(provider)
        self.save_ai_providers(providers)
    
    def update_ai_provider(self, index: int, provider: Dict[str, Any]):
        """更新指定索引的AI Provider"""
        providers = self.get_saved_ai_providers()
        if 0 <= index < len(providers):
            providers[index] = provider
            self.save_ai_providers(providers)
    
    def delete_ai_provider(self, index: int):
        """删除指定索引的AI Provider"""
        providers = self.get_saved_ai_providers()
        if 0 <= index < len(providers):
            providers.pop(index)
            self.save_ai_providers(providers)
    
    # TTS Provider配置
    def get_tts_provider(self) -> Dict[str, str]:
        """获取TTS Provider配置"""
        return {
            "name": self.settings.value("tts_provider/name", ""),
            "base_url": self.settings.value("tts_provider/base_url", ""),
            "api_key": self.settings.value("tts_provider/api_key", "")
        }
    
    def set_tts_provider(self, name: str, base_url: str, api_key: str):
        """设置TTS Provider配置"""
        self.settings.setValue("tts_provider/name", name)
        self.settings.setValue("tts_provider/base_url", base_url)
        self.settings.setValue("tts_provider/api_key", api_key)
    
    # 用户凭证配置
    def get_username(self) -> str:
        """获取用户名"""
        return self.settings.value("user/username", "")
    
    def set_username(self, username: str):
        """设置用户名"""
        self.settings.setValue("user/username", username)
    
    def get_user_id(self) -> str:
        """获取用户ID"""
        return self.settings.value("user/user_id", "")
    
    def set_user_id(self, user_id: str):
        """设置用户ID"""
        self.settings.setValue("user/user_id", user_id)
    
    # 应用偏好设置
    def get_theme(self) -> str:
        """获取主题设置"""
        return self.settings.value("app/theme", "light")
    
    def set_theme(self, theme: str):
        """设置主题"""
        self.settings.setValue("app/theme", theme)
    
    def get_language(self) -> str:
        """获取语言设置"""
        return self.settings.value("app/language", "zh_CN")
    
    def set_language(self, language: str):
        """设置语言"""
        self.settings.setValue("app/language", language)
    
    # 同步密钥
    def get_sync_secret_key(self) -> str:
        """获取同步密钥"""
        return self.settings.value("sync/secret_key", "")
    
    def set_sync_secret_key(self, key: str):
        """设置同步密钥"""
        self.settings.setValue("sync/secret_key", key)
    
    # 通用方法
    def get_value(self, key: str, default: Any = None) -> Any:
        """获取指定键的值"""
        return self.settings.value(key, default)
    
    def set_value(self, key: str, value: Any):
        """设置指定键的值"""
        self.settings.setValue(key, value)
    
    def clear_all(self):
        """清除所有配置"""
        self.settings.clear()
    
    def sync(self):
        """同步配置到磁盘"""
        self.settings.sync()