# ALin (艾琳) - 跨平台AI陪伴助手

<div align="center">

**版本 4.6** | Android · PC · iOS Web · Web

一个功能丰富的跨平台AI陪伴助手应用，支持虚拟角色聊天、语音通话、TTS语音合成、微信互联等功能。

</div>

---

## 项目简介

ALin 是一个跨平台的AI陪伴助手应用，旨在为用户提供智能化、个性化的陪伴体验。应用支持多端运行，包括Android、PC桌面端、iOS Web端和Web端，采用统一的后端API服务。

### 核心特性

- **AI智能聊天** - 支持多种AI模型服务商，提供流畅的对话体验
- **虚拟角色系统** - 可自定义角色性格、技能、服装等属性
- **语音通话** - 实时语音对话，支持ASR语音识别和情感分析
- **TTS语音合成** - 支持系统TTS、云端TTS和本地ONNX模型
- **微信互联** - 通过微信OpeniLink实现消息同步和指令控制
- **专注模式** - 帮助用户提高专注力，记录专注时长
- **睡前故事** - AI生成个性化睡前故事
- **朋友圈** - 与虚拟角色分享生活动态
- **多主题支持** - 5种预设主题，支持个性化定制

---

## 技术架构

```
┌─────────────────────────────────────────────────────────┐
│                     ALin Ecosystem                       │
├─────────────┬─────────────────┬─────────────────────────┤
│   Android   │       PC        │         Web            │
│   (Kotlin)  │    (PyQt6)      │      (React)           │
├─────────────┼─────────────────┼─────────────────────────┤
│  Compose UI │   Python UI     │    Tailwind CSS        │
│  Room DB    │   SQLite        │    Zustand             │
│  Retrofit   │   HTTP Client   │    Fetch API           │
│  WorkManager│   Background    │    Service Workers     │
└─────────────┴─────────────────┴─────────────────────────┘
                          │
                    Backend API
                https://api.cnmv.top/
```

### 技术栈

| 平台 | 语言 | UI框架 | 数据库 | 网络 |
|------|------|--------|--------|------|
| Android | Kotlin 2.2 | Jetpack Compose | Room 2.7 | Retrofit 2.12 |
| PC | Python 3.11 | PyQt6 | SQLite | requests |
| Web/iOS Web | TypeScript | React 18 | Zustand | Fetch API |

---

## 项目结构

```
Alin/
├── app/                    # Android 应用
│   ├── src/main/java/     # Kotlin 源码
│   │   ├── data/          # 数据层 (Repository, API, DB, TTS, VoiceCall)
│   │   ├── ui/            # UI层 (Screens, Components, Theme, ViewModels)
│   │   ├── utils/         # 工具类
│   │   └── worker/        # 后台任务
│   └── build.gradle.kts   # Gradle 配置
│
├── pc/                     # PC 桌面应用
│   ├── main.py            # 入口文件
│   ├── ui/                # PyQt6 界面
│   ├── security/          # 安全模块
│   └── requirements.txt   # Python 依赖
│
├── ios/                    # iOS Web 应用
│   ├── src/               # React 源码
│   │   ├── components/    # UI组件
│   │   ├── pages/         # 页面
│   │   ├── stores/        # Zustand 状态管理
│   │   └── services/      # API服务
│   └── package.json       # Node.js 依赖
│
├── html/                   # 项目官网/下载页
│   └── src/               # React 源码
│
├── tools/                  # 工具脚本
└── docs/                   # 项目文档
```

---

## 快速开始

### Android 应用

**环境要求：**
- Android Studio Hedgehog 或更高版本
- JDK 11+
- Android SDK 35

**构建步骤：**

```bash
# 克隆仓库
git clone https://github.com/yilinyilin817-cloud/Alin-end.git
cd Alin-end

# 使用 Android Studio 打开项目
# 或使用命令行构建
./gradlew assembleDebug
```

**安装 APK：**

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

### PC 桌面应用

**环境要求：**
- Python 3.11+
- pip

**安装步骤：**

```bash
cd pc

# 创建虚拟环境
python -m venv .venv
.venv\Scripts\activate  # Windows
# source .venv/bin/activate  # macOS/Linux

# 安装依赖
pip install -r requirements.txt

# 运行应用
python main.py
```

**打包为可执行文件：**

```bash
pyinstaller ALin.spec
```

### iOS Web / Web 应用

**环境要求：**
- Node.js 18+
- npm 或 yarn

**安装步骤：**

```bash
cd ios  # 或 cd html

# 安装依赖
npm install

# 启动开发服务器
npm run dev

# 构建生产版本
npm run build
```

---

## 功能详解

### AI聊天系统

- 支持多种AI模型服务商（OpenAI、Claude等）
- 可自定义系统提示词和角色设定
- 支持上下文记忆和对话历史
- 表情贴纸智能匹配

### 语音通话

实时语音对话管道：

```
麦克风 → 音频采集 → VAD检测 → ASR识别 → 情感分析 → AI对话 → TTS合成 → 扬声器
```

### TTS语音合成

支持多种TTS引擎：

| 引擎 | 类型 | 说明 |
|------|------|------|
| SystemTtsEngine | 系统 | Android内置TTS |
| OpenAiCompatTtsEngine | 云端 | OpenAI兼容API |
| FishTtsEngine | 云端 | Fish Audio |
| SiliconTtsEngine | 云端 | SiliconFlow |
| LocalOnnxTtsEngine | 本地 | Sherpa-ONNX模型 |

### 微信互联

- 微信登录授权
- 消息双向同步
- 指令控制（如"设置专注模式25分钟"）
- 媒体文件传输
- 后台保活同步

---

## 主题系统

内置5种预设主题：

| 主题名称 | 颜色 | 说明 |
|----------|------|------|
| ALin Pink | 粉色 | 主品牌色 |
| Mint Green | 薄荷绿 | 清新自然 |
| Ocean Blue | 海洋蓝 | 沉稳大气 |
| Sunset Orange | 日落橙 | 温暖活力 |
| Lavender Purple | 薰衣草紫 | 优雅浪漫 |

---

## API 配置

### 后端服务

默认后端地址：`https://api.cnmv.top/`

### 主要API端点

```
认证:
POST /api/app/register        # 用户注册
POST /api/app/login           # 用户登录

VIP与积分:
POST /api/app/redeem          # 兑换VIP码
GET  /api/user/{username}/vip # VIP状态

同步:
POST /api/sync/upload         # 上传聊天记录
GET  /api/sync/download/{id}  # 下载聊天记录
```

---

## 开发规范

### Android (Kotlin)

- 架构模式：MVVM + Clean Architecture
- 异步处理：Kotlin Coroutines + Flow
- 依赖注入：手动注入（AlinApplication）
- 数据持久化：Room Database

### PC (Python)

- UI框架：PyQt6
- 配置管理：QSettings（注册表持久化）
- 安全保护：自定义反调试和完整性校验

### Web (TypeScript)

- 状态管理：Zustand
- 样式方案：Tailwind CSS
- 构建工具：Vite 6

---

## 版本历史

| 版本 | 日期 | 主要更新 |
|------|------|----------|
| 4.6 | 2026-06 | TTS引擎架构重构，本地ONNX支持 |
| 4.4 | 2026-05 | UI细节美化，动画优化 |
| 3.0 | 2026-03 | 本地TTS（Kokoro/Chatterbox/Qwen3-TTS）|
| 2.1 | 2026-02 | TTS引擎注册机制 |
| 2.0 | 2026-01 | 微信OpeniLink集成 |
| 1.0 | 2025-12 | 基础聊天功能 |

---

## 贡献指南

欢迎提交 Issue 和 Pull Request！

1. Fork 本仓库
2. 创建功能分支：`git checkout -b feature/your-feature`
3. 提交更改：`git commit -m 'Add some feature'`
4. 推送分支：`git push origin feature/your-feature`
5. 提交 Pull Request

---

## 许可证

本项目采用 MIT 许可证。详见 [LICENSE](LICENSE) 文件。

---

## 联系方式

- GitHub：[@yilinyilin817-cloud](https://github.com/yilinyilin817-cloud)
- 项目地址：[https://github.com/yilinyilin817-cloud/Alin-end](https://github.com/yilinyilin817-cloud/Alin-end)

---

<div align="center">

**如果觉得项目有帮助，请给个 Star 支持一下！**

</div>
