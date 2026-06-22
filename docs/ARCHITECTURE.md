# ALin 项目开发文档

## 文档信息
- **项目名称**: ALin (艾琳)
- **版本**: 4.6
- **最后更新**: 2026-06-14
- **技术栈**: Android (Kotlin + Jetpack Compose) / PC (Python + PyQt6) / Web (React + TypeScript)

---

## 1. 项目概述

### 1.1 项目简介

ALin 是一个跨平台的AI陪伴助手应用，支持Android、iOS、Web和PC多端运行。应用提供虚拟角色聊天、语音通话、TTS语音合成、微信互联、专注模式、睡前故事等功能。

### 1.2 多端架构概览

```
┌─────────────────────────────────────────────────────────┐
│                     ALin Ecosystem                       │
├─────────────┬─────────────────┬─────────────────────────┤
│   Android   │       PC        │         Web            │
│   (Kotlin)  │    (PyQt6)      │      (React)           │
├─────────────┼─────────────────┼─────────────────────────┤
│  Compose UI │   Python UI     │    Tailwind CSS        │
│  Room DB    │   SQLite        │    IndexedDB (Zustand) │
│  Retrofit   │   HTTP Client   │    Fetch API           │
│  WorkManager│   Background    │    Service Workers    │
└─────────────┴─────────────────┴─────────────────────────┘
                          │
                    Backend API
                https://api.cnmv.top/
```

### 1.3 技术选型

| 平台 | 语言 | UI框架 | 架构 | 数据库 | 网络 |
|------|------|--------|------|--------|------|
| Android | Kotlin 2.2.10 | Jetpack Compose | MVVM + Clean Arch | Room 2.7.0 | Retrofit 2.12.0 |
| PC | Python 3.11 | PyQt6 | MVC | SQLite | requests |
| Web | TypeScript | React 18 | Component-based | IndexedDB | Fetch API |

---

## 2. Android 应用架构

### 2.1 架构模式: MVVM + Clean Architecture

```
┌─────────────────────────────────────────────────────────┐
│                      UI Layer                            │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐    │
│  │   Screens   │  │ Components  │  │   Theme     │    │
│  └─────────────┘  └─────────────┘  └─────────────┘    │
├─────────────────────────────────────────────────────────┤
│                   ViewModel Layer                        │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐    │
│  │ ChatViewModel│  │CharacterVM  │  │  UserVM     │    │
│  └─────────────┘  └─────────────┘  └─────────────┘    │
├─────────────────────────────────────────────────────────┤
│                  Repository Layer                        │
│  ┌─────────────────────────────────────────────────┐    │
│  │              AlinRepository                      │    │
│  │  (统一数据入口,协调各DataSource)                  │    │
│  └─────────────────────────────────────────────────┘    │
├─────────────────────────────────────────────────────────┤
│                    Data Layer                            │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐  │
│  │   Room    │ │ Retrofit │ │ Local TTS │ │WeChat API│  │
│  │ Database  │ │   API    │ │  Engine  │ │  Client  │  │
│  └──────────┘ └──────────┘ └──────────┘ └──────────┘  │
└─────────────────────────────────────────────────────────┘
```

### 2.2 目录结构

```
app/src/main/java/com/example/ALin/
├── MainActivity.kt              # 应用入口
├── AlinApplication.kt           # Application类,全局初始化
│
├── data/                        # 数据层
│   ├── AlinRepository.kt        # 核心仓库,统一数据入口
│   ├── api/                     # Retrofit API定义
│   │   ├── Apis.kt             # 所有API接口声明
│   │   └── Models.kt           # API请求/响应模型
│   ├── db/                      # Room数据库
│   │   ├── AppDatabase.kt      # 数据库实例
│   │   ├── Entities.kt         # 数据实体(30+表)
│   │   ├── Daos.kt             # Data Access Objects
│   │   └── DatabaseMigrations.kt
│   ├── tts/                     # TTS语音合成系统
│   │   ├── TtsEngine.kt        # TTS引擎接口
│   │   ├── TtsEngineRouter.kt  # 引擎路由(默认关闭)
│   │   ├── TtsEngineRegistry.kt# 引擎注册表
│   │   ├── engines/            # 引擎实现
│   │   │   ├── SystemTtsEngine.kt
│   │   │   ├── OpenAiCompatTtsEngine.kt
│   │   │   ├── FishTtsEngine.kt
│   │   │   ├── SiliconTtsEngine.kt
│   │   │   ├── WushengTtsEngine.kt
│   │   │   └── LocalOnnxTtsEngine.kt
│   │   ├── SherpaOnnxTtsService.kt
│   │   ├── LocalChatterboxService.kt
│   │   └── VoiceProfileManager.kt
│   ├── voicecall/               # 语音通话管道
│   │   ├── VoiceCallPipeline.kt
│   │   ├── AudioCaptureManager.kt
│   │   ├── AsrEngine.kt        # 自动语音识别
│   │   ├── VadEngine.kt        # 语音活动检测
│   │   ├── EmotionEngine.kt    # 情感识别
│   │   └── StreamingAudioPlayer.kt
│   ├── weixin/                  # 微信互联
│   │   ├── WeixinILinkService.kt
│   │   ├── WeixinApiRepository.kt
│   │   ├── WeixinSyncService.kt
│   │   ├── MessageManager.kt
│   │   ├── MediaManager.kt
│   │   ├── LoginManager.kt
│   │   ├── CryptoUtils.kt      # 微信加解密
│   │   └── SessionStateManager.kt
│   ├── command/                  # 微信指令处理
│   │   ├── CommandParser.kt
│   │   ├── SettingCommandRegistry.kt
│   │   └── WeixinCommandProcessor.kt
│   ├── LocalModelManager.kt      # 本地模型管理
│   ├── GemmaLocalService.kt     # Gemma本地推理
│   └── *.kt                      # 其他服务
│
├── ui/                          # UI层
│   ├── MainScreen.kt           # 主导航屏幕
│   ├── screens/               # 页面
│   │   ├── AuthScreens.kt     # 登录/注册
│   │   ├── ChatScreens.kt     # 聊天
│   │   ├── CompanionScreens.kt # 伴侣中心
│   │   ├── CharacterScreens.kt# 角色管理
│   │   ├── MomentScreens.kt   # 朋友圈
│   │   ├── VoiceCallScreen.kt # 语音通话
│   │   ├── FocusScreens.kt    # 专注模式
│   │   ├── SleepScreens.kt    # 睡眠模式
│   │   ├── FeatureScreens.kt  # 功能设置
│   │   └── *.kt
│   ├── components/            # 复用组件
│   │   ├── AlinCard.kt       # 卡片组件
│   │   ├── AlinButton.kt     # 按钮组件
│   │   ├── AlinAnimations.kt # 动画组件
│   │   ├── Decorations.kt    # 装饰组件
│   │   ├── ThemeSelector.kt  # 主题选择
│   │   └── *.kt
│   ├── theme/                 # 主题系统
│   │   ├── Theme.kt          # MaterialTheme配置
│   │   ├── Color.kt          # 颜色定义
│   │   ├── Type.kt           # 字体排版
│   │   └── DesignTokens.kt   # 设计令牌
│   └── viewmodels/           # ViewModels
│       ├── ChatViewModel.kt
│       ├── CharacterViewModel.kt
│       ├── CompanionViewModel.kt
│       └── *.kt
│
├── utils/                      # 工具类
│   ├── SyncManager.kt         # 同步管理
│   ├── ImageUtils.kt
│   ├── MoodUtils.kt
│   └── *.kt
│
└── worker/                    # 后台任务
    ├── ProactiveMessageWorker.kt  # 主动消息
    ├── ScheduleSyncWorker.kt      # 作息同步
    └── MemoryWorker.kt            # 记忆整理
```

### 2.3 核心数据流

```
用户输入 → ChatViewModel → AlinRepository
                              │
              ┌───────────────┼───────────────┐
              ▼               ▼               ▼
        Retrofit API    WeixinApi      Local TTS
              │               │               │
              ▼               ▼               ▼
        AI Response    微信消息处理    语音合成播放
              │               │
              ▼               ▼
        表情/贴纸匹配   微信消息发送
              │
              ▼
        UI更新(Compose)
```

---

## 3. 数据库设计

### 3.1 实体关系图

```
ProviderEntity (AI服务商)
     │
     ▼ (1:N)
AIModelEntity (AI模型)

CharacterEntity (角色)
     │
     ├──── (1:N) ChatMessageEntity (聊天记录)
     ├──── (1:N) MomentEntity (朋友圈)
     ├──── (1:N) RelationshipEventEntity (关系事件)
     ├──── (1:N) SharedDiaryEntity (共同日记)
     ├──── (1:N) ScenarioProgressEntity (剧本进度)
     ├──── (1:N) CharacterDiaryEntity (角色日记)
     ├──── (1:N) CohabitLogEntity (共处记录)
     ├──── (1:N) FocusSessionEntity (专注记录)
     ├──── (1:N) CharacterSkillEntity (技能)
     ├──── (1:N) PersonalityTagEntity (性格标签)
     └──── (1:N) CharacterOutfitEntity (服装)

TtsProviderEntity (TTS服务商)
```

### 3.2 主要数据表

| 表名 | 用途 | 关键字段 |
|------|------|----------|
| providers | AI服务商配置 | name, baseUrl, apiKey |
| characters | 角色配置 | name, personality, systemPrompt, affinity |
| chat_messages | 聊天记录 | characterId, role, content, stickerUrl |
| moments | 朋友圈 | characterId, content, imageUrls |
| tts_providers | TTS配置 | name, providerType, voiceId |
| habits | 习惯追踪 | name, frequency, targetCount |
| emotion_weather | 情绪天气 | moodScore, emotion, weather |
| focus_sessions | 专注记录 | startTime, plannedMinutes, completed |
| media_items | 共读/共影 | kind, title, progress, status |
| character_skills | 角色技能 | name, category, level, xp |

---

## 4. API 接口设计

### 4.1 API 服务分类

| API | 用途 | 基础URL |
|-----|------|---------|
| ChatApi | AI对话 | Provider配置URL |
| ModelApi | 模型列表 | Provider配置URL |
| TtsApi/TtsStreamApi | 语音合成 | Provider配置URL |
| AlinBackendApi | 后端业务 | https://api.cnmv.top/ |
| WeatherApi | 天气查询 | OpenWeatherMap |
| StickerApi | 表情贴纸 | https://api.cnmv.top/ |

### 4.2 核心API端点 (AlinBackendApi)

```
认证:
POST /api/app/register        # 用户注册
POST /api/app/login           # 用户登录
POST /api/app/send_email_code # 发送验证码

VIP与积分:
POST /api/app/redeem          # 兑换VIP码
GET  /api/user/{username}/vip # VIP状态
GET  /api/user/{username}/points # 积分查询

签到:
POST /api/checkin             # 签到
GET  /api/checkin/status/{username} # 签到状态

任务:
GET  /api/tasks/{username}    # 每日任务
POST /api/tasks/complete      # 完成任务
POST /api/tasks/claim         # 领取奖励

同步:
POST /api/sync/upload         # 上传聊天记录
GET  /api/sync/download/{user_id} # 下载聊天记录
POST /api/sync/moments/upload # 上传朋友圈
```

---

## 5. TTS 语音合成系统

### 5.1 架构图

```
┌─────────────────────────────────────────────────────────┐
│                    TtsEngineRouter                       │
│              (默认关闭,v4.6通过AlinRepository调用)         │
└─────────────────────────────────────────────────────────┘
                          │
            ┌─────────────┼─────────────┐
            ▼             ▼             ▼
    ┌───────────┐  ┌───────────┐  ┌───────────┐
    │  System   │  │  Cloud    │  │  Local    │
    │   TTS     │  │  Engines  │  │   ONNX    │
    │ (Always)  │  │  (4种)    │  │  (3种)    │
    └───────────┘  └───────────┘  └───────────┘
```

### 5.2 引擎类型

| 引擎 | 类型 | 说明 |
|------|------|------|
| SystemTtsEngine | 系统 | Android TTS,永远可用 |
| OpenAiCompatTtsEngine | 云端 | OpenAI兼容API |
| FishTtsEngine | 云端 | Fish Audio |
| SiliconTtsEngine | 云端 | SiliconFlow |
| WushengTtsEngine | 云端 | 悟声TTS |
| LocalOnnxTtsEngine | 本地 | Sherpa-ONNX |

### 5.3 本地TTS (Sprint 1.D)

- **模型格式**: ONNX
- **支持模型**: Kokoro, Chatterbox, Qwen3-TTS
- **下载**: GitHub Releases自动下载sherpa-onnx.aar
- **解压**: tar.bz2格式 (apache commons compress)

---

## 6. 语音通话管道

### 6.1 流程图

```
┌──────────────────────────────────────────────────────────┐
│                    VoiceCallPipeline                      │
├──────────────────────────────────────────────────────────┤
│                                                          │
│  麦克风 ──► AudioCapture ──► VadEngine ──► AsrEngine    │
│                            │                             │
│                            ▼                             │
│                     EmotionEngine                        │
│                            │                             │
│                            ▼                             │
│                   VoiceCallPromptBuilder                 │
│                            │                             │
│                            ▼                             │
│                     ChatApi (AI)                         │
│                            │                             │
│                            ▼                             │
│                   TtsEngine (语音合成)                   │
│                            │                             │
│                            ▼                             │
│                   StreamingAudioPlayer ──► 扬声器       │
│                                                          │
└──────────────────────────────────────────────────────────┘
```

### 6.2 模块职责

| 模块 | 职责 |
|------|------|
| AudioCaptureManager | 音频采集,VAD前处理 |
| VadEngine | 语音活动检测,判断说话起止 |
| AsrEngine | 语音转文字 |
| EmotionEngine | 情感识别 |
| VoiceCallPromptBuilder | 构建发送给AI的提示词 |
| StreamingAudioPlayer | 流式音频播放 |

---

## 7. 微信互联

### 7.1 架构

```
┌─────────────────────────────────────────────────────────┐
│                   WeixinILinkService                     │
├─────────────────────────────────────────────────────────┤
│                                                          │
│  ┌──────────┐   ┌──────────┐   ┌──────────┐            │
│  │  Login   │   │ Message  │   │  Media   │            │
│  │ Manager  │   │ Manager  │   │ Manager  │            │
│  └──────────┘   └──────────┘   └──────────┘            │
│                                                          │
│  ┌──────────┐   ┌──────────┐   ┌──────────┐            │
│  │ Session  │   │  Crypto  │   │  Weixin  │            │
│  │ Manager  │   │  Utils   │   │   API    │            │
│  └──────────┘   └──────────┘   └──────────┘            │
│                                                          │
│  ┌──────────────────────────────────────┐               │
│  │      WeixinCommandProcessor          │               │
│  │  (解析"设置xxx"等指令,修改应用配置)   │               │
│  └──────────────────────────────────────┘               │
└─────────────────────────────────────────────────────────┘
```

### 7.2 功能

- 微信登录授权
- 消息双向同步 (微信 ↔ 应用)
- 媒体文件传输
- 指令解析 (如"设置专注模式25分钟")
- 后台保活同步

---

## 8. 后台任务系统

### 8.1 WorkManager 任务

| Worker | 用途 | 调度策略 |
|--------|------|----------|
| ProactiveMessageWorker | 主动消息推送 | 随机间隔 |
| ScheduleSyncWorker | 作息数据同步 | 每12小时 |
| MemoryWorker | 记忆整理 | 定期 |

### 8.2 应用保活

- 微信登录状态下启动 WeixinSyncService
- 使用前台Service保持后台运行
- 定时同步消息防止登录态失效

---

## 9. PC 应用架构

### 9.1 技术栈

- **UI**: PyQt6
- **HTTP**: requests库
- **配置**: QSettings (注册表持久化)
- **安全**: 自定义保护器 (anti_debug, integrity)

### 9.2 目录结构

```
pc/
├── main.py                 # 入口,初始化安全保护
├── config.py               # ConfigManager配置管理
├── api_client.py           # 后端API客户端
├── tts_client.py           # TTS客户端
├── local_model_manager.py  # 本地模型管理
├── models.py               # 数据模型
│
├── security/               # 安全模块
│   ├── protector.py
│   ├── anti_debug.py
│   ├── integrity.py
│   └── str_crypto.py
│
├── ui/                     # PyQt6界面
│   ├── main_window.py
│   ├── splash_screen.py
│   ├── chat_page.py
│   ├── settings_page.py
│   └── *.py
│
└── html/                   # 内嵌Web组件
    └── src/
```

### 9.3 配置管理

```python
class ConfigManager:
    # API配置
    get_api_base_url() / set_api_base_url()
    
    # AI Provider配置
    get_current_ai_provider() / set_current_ai_provider()
    get_saved_ai_providers() / add_ai_provider()
    
    # TTS配置
    get_tts_provider() / set_tts_provider()
    
    # 用户信息
    get_username() / set_username()
    get_user_id() / set_user_id()
    
    # 主题/语言
    get_theme() / set_theme()
```

---

## 10. Web 前端架构

### 10.1 技术栈

- **框架**: React 18 + TypeScript
- **路由**: React Router v7
- **状态管理**: Zustand
- **样式**: Tailwind CSS
- **构建**: Vite 6
- **图标**: Lucide React

### 10.2 目录结构

```
html/src/
├── App.tsx                 # 根组件
├── main.tsx               # 入口
├── index.css              # 全局样式
│
├── components/            # 组件
│   ├── Navbar.tsx
│   ├── Hero.tsx
│   ├── Features.tsx
│   ├── Comparison.tsx
│   ├── Performance.tsx
│   ├── Download.tsx
│   ├── Footer.tsx
│   └── StarField.tsx
│
├── pages/
│   └── Home.tsx
│
├── hooks/
│   ├── useInView.ts
│   └── useTilt.ts
│
└── assets/
```

---

## 11. 主题系统

### 11.1 设计令牌 (DesignTokens.kt)

```kotlin
object DesignTokens {
    // 阴影
    val shadowXSmall = 2.dp
    val shadowSmall = 4.dp
    val shadowMedium = 8.dp
    val shadowLarge = 16.dp
    
    // 圆角
    val radiusXSmall = 4.dp
    val radiusSmall = 8.dp
    val radiusMedium = 12.dp
    val radiusLarge = 16.dp
    val radiusXLarge = 24.dp
    
    // 动画
    val durationFast = 150.ms
    val durationMedium = 300.ms
    val durationSlow = 500.ms
}
```

### 11.2 主题预设

- **ALin Pink**: 主品牌粉
- **Mint Green**: 薄荷绿
- **Ocean Blue**: 海洋蓝
- **Sunset Orange**: 日落橙
- **Lavender Purple**: 薰衣草紫

---

## 12. 模块依赖关系

```
AlinApplication
     │
     ├── AppDatabase (Room)
     │        └── Daos (30+ DAO)
     │
     ├── AlinRepository
     │        ├── Retrofit (ChatApi, TtsApi, AlinBackendApi)
     │        ├── WeixinILinkService
     │        └── Local TTS Engines
     │
     ├── WeixinILinkService
     │        └── WeixinApiRepository
     │
     └── WorkManager
              ├── ProactiveMessageWorker
              ├── ScheduleSyncWorker
              └── MemoryWorker
```

---

## 13. 版本演进

| 版本 | 主要功能 |
|------|----------|
| 4.6 | TTS引擎架构重构,本地ONNX支持 |
| 4.4 | UI细节美化,动画优化 |
| 3.0 | 本地TTS (Kokoro/Chatterbox/Qwen3-TTS) |
| 2.1 | TTS引擎注册机制 |
| 2.0 | 微信OpeniLink集成 |
| 1.0 | 基础聊天功能 |

---

## 14. 开发规范

### 14.1 ViewModel规范

```kotlin
// ✅ 正确: 使用viewModelScope.launch调用suspend方法
class ChatViewModel(...) : ViewModel() {
    fun sendMessage(text: String) {
        viewModelScope.launch {
            repository.sendMessage(text)
        }
    }
}

// ❌ 错误: 不要暴露suspend函数给UI
class ChatViewModel(...) : ViewModel() {
    suspend fun sendMessage(text: String) { ... }
}
```

### 14.2 Repository规范

```kotlin
// ✅ 正确: AlinRepository需要传入所有DAO
class AlinRepository(
    context: Context,
    weixinILinkService: WeixinILinkService,
    notificationDao: NotificationDao,  // 必须传入
    // ... 其他DAO
)
```

### 14.3 Gradle配置

```kotlin
// Android Gradle配置
android.enableJetifier=false  // 使用false避免deprecation警告

// Room schema导出
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
```

---

## 15. 关键文件索引

| 文件 | 用途 |
|------|------|
| [MainActivity.kt](app/src/main/java/com/example/ALin/MainActivity.kt) | Android入口 |
| [AlinApplication.kt](app/src/main/java/com/example/ALin/AlinApplication.kt) | 全局初始化 |
| [AlinRepository.kt](app/src/main/java/com/example/ALin/data/AlinRepository.kt) | 核心数据仓库 |
| [AppDatabase.kt](app/src/main/java/com/example/ALin/data/db/AppDatabase.kt) | 数据库定义 |
| [Entities.kt](app/src/main/java/com/example/ALin/data/db/Entities.kt) | 数据实体(1077行) |
| [Apis.kt](app/src/main/java/com/example/ALin/data/api/Apis.kt) | API接口定义 |
| [MainScreen.kt](app/src/main/java/com/example/ALin/ui/MainScreen.kt) | 主导航 |
| [Theme.kt](app/src/main/java/com/example/ALin/ui/theme/Theme.kt) | 主题配置 |
| [DesignTokens.kt](app/src/main/java/com/example/ALin/ui/theme/DesignTokens.kt) | 设计令牌 |
| [TtsEngineRegistry.kt](app/src/main/java/com/example/ALin/data/tts/TtsEngineRegistry.kt) | TTS引擎注册 |
| [VoiceCallPipeline.kt](app/src/main/java/com/example/ALin/data/voicecall/VoiceCallPipeline.kt) | 语音通话管道 |
| [WeixinILinkService.kt](app/src/main/java/com/example/ALin/data/WeixinILinkService.kt) | 微信互联 |
