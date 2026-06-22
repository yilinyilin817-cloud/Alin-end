# ALin 本地语音通话完整指南

本指南覆盖所有平台（PC / iOS Web / Android）的本地语音通话功能，
包括模型下载、依赖安装、离线部署和常见问题排查。

## 📑 目录

1. [功能概览](#1-功能概览)
2. [PC 端部署](#2-pc-端部署)
3. [iOS Web 端部署](#3-ios-web-端部署)
4. [Android 端部署](#4-android-端部署)
5. [本地 ASR 模型](#5-本地-asr-模型)
6. [本地 TTS 模型](#6-本地-tts-模型)
7. [常见问题 FAQ](#7-常见问题-faq)

---

## 1. 功能概览

ALin 的"本地语音通话"指**全程在本地设备上完成**语音识别（ASR）、
情感识别、TTS 合成等核心步骤，仅 AI 对话生成依赖用户配置的在线 LLM。

| 平台 | 状态 | ASR | TTS | 完全离线 |
|------|------|-----|-----|---------|
| PC   | ✅ 完整支持 | Vosk / Faster-Whisper / Google | edge-tts / Coqui | 部分（需在线 LLM） |
| iOS Web | ✅ 完整支持 | Web Speech API | 任意在线 TTS | 部分（仅 Safari 完全本地） |
| Android | ✅ 完整支持 | OnnxAsrEngine / SherpaOnnxAsrService | 任意 TTS | 支持（需本地 LLM） |

---

## 2. PC 端部署

### 2.1 运行环境

- Python 3.9-3.12
- Windows 10/11、macOS 12+、Linux（Ubuntu 20.04+）

### 2.2 安装依赖

```bash
# 1. 创建虚拟环境
python -m venv venv
source venv/bin/activate        # Linux/macOS
# venv\Scripts\activate         # Windows

# 2. 安装基础依赖
pip install -r pc/requirements.txt
# 或手动：
pip install PyQt6 requests pygame

# 3. 安装本地语音相关包（推荐）
pip install vosk SpeechRecognition
pip install pyaudio
```

### 2.3 pyaudio 平台差异

| 平台 | 安装方式 |
|------|---------|
| **Windows** | `pip install pyaudio` 经常失败，推荐：<br/>1. `pip install pipwin && pipwin install pyaudio`<br/>2. 下载 wheel: [lfd.uci.edu/~gohlke/pythonlibs/#pyaudio](https://www.lfd.uci.edu/~gohlke/pythonlibs/#pyaudio) |
| **macOS**   | `brew install portaudio && pip install pyaudio` |
| **Linux**   | `sudo apt install portaudio19-dev python3-pyaudio` |

### 2.4 国内镜像加速

```bash
# pip 临时换源
pip install -i https://pypi.tuna.tsinghua.edu.cn/simple vosk

# 永久换源
pip config set global.index-url https://pypi.tuna.tsinghua.edu.cn/simple
```

### 2.5 启动应用

```bash
cd pc
python main.py
# 点击「本地模型」 → 「📖 安装说明」可获取本指南摘要
```

### 2.6 启动语音通话

1. 进入「本地模型」页面，下载至少一个 ASR 模型（推荐 Vosk 中文小模型 42MB）
2. 进入「TTS 设置」，配置好 TTS 提供方（推荐 edge-tts，免费）
3. 进入「语音通话」页面，点击「📞 开始通话」

---

## 3. iOS Web 端部署

### 3.1 浏览器要求

| 浏览器 | ASR 引擎 | TTS 引擎 | 完全本地 |
|--------|---------|---------|---------|
| Chrome 90+ | Google 在线 (Web Speech) | 任意 | ❌ |
| Edge 90+   | Google 在线 (Web Speech) | 任意 | ❌ |
| Safari 14+ | 系统本地识别 | 任意 | ✅ |
| Firefox    | ❌ 不支持 | 任意 | ❌ |

### 3.2 部署步骤

```bash
cd ios
npm install
npm run dev
# 浏览器打开 http://localhost:5173
```

### 3.3 使用语音通话

1. 在「语音设置」配置 TTS 提供方
2. 在「AI 设置」配置 Chat 提供方
3. 点击右上角 📞 按钮进入「语音通话」页
4. 首次使用浏览器会请求麦克风权限，点击「允许」
5. 点击「📞 开始通话」即可

### 3.4 Safari 离线模式

Safari 使用系统内置的语音识别引擎，无需联网即可识别语音：

- macOS：系统设置 → 键盘 → 听写 → 启用
- iOS：设置 → 通用 → 键盘 → 启用听写

---

## 4. Android 端部署

### 4.1 模型放置

ASR 模型（任选其一）放置到 `app/src/main/assets/asr/` 目录下：

#### 方式 A：sherpa-onnx 模型（推荐）

```
app/src/main/assets/asr/
└── sherpa-zipformer/        # 任选名字，建议带 sherpa- 前缀
    ├── tokens.txt
    ├── encoder.onnx
    ├── decoder.onnx
    └── joiner.onnx
```

推荐模型：

- **sherpa-onnx Paraformer 中文** (~150MB)
  下载: https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models
  找到 `sherpa-onnx-streaming-zipformer-bilingual-zh-en-2023-02-20` 之类

- **sherpa-onnx Whisper tiny** (~75MB)
  下载: https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models

- **sherpa-onnx Zipformer 中文** (~100MB)
  下载: https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models

#### 方式 B：Qwen3-ASR 模型（实验性）

```
app/src/main/assets/asr/qwen3-asr/
├── conv_frontend.onnx
├── encoder.int8.onnx
├── decoder.int8.onnx
└── tokenizer/
    ├── vocab.json
    └── merges.txt
```

> ⚠️ Qwen3-ASR 模型结构复杂，本项目使用简化三段式实现，
> 推荐改用 sherpa-onnx 模型获得更好效果。

### 4.2 配置

在 `app/src/main/java/.../data/voicecall/VoiceCallConfig.kt` 中修改：

```kotlin
// 默认使用 sherpa-onnx 模型路径
const val ASR_MODEL_DIR_NAME = "sherpa-zipformer"
```

### 4.3 编译

```bash
cd app
./gradlew :app:assembleDebug
# 生成的 APK 在 app/build/outputs/apk/debug/
```

### 4.4 模型下载脚本

`download_models.sh` (项目根目录)：

```bash
#!/bin/bash
# 下载 sherpa-onnx 中文流式 ASR 模型
MODEL_DIR="app/src/main/assets/asr/sherpa-zipformer"
mkdir -p "$MODEL_DIR"

# 从 GitHub releases 下载
URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-streaming-zipformer-bilingual-zh-en-2023-02-20.tar.bz2"
wget -q --show-progress "$URL" -O /tmp/model.tar.bz2
tar -xjf /tmp/model.tar.bz2 -C /tmp
mv /tmp/sherpa-onnx-streaming-zipformer-bilingual-zh-en-2023-02-20/* "$MODEL_DIR"
rm -rf /tmp/model.tar.bz2 /tmp/sherpa-onnx-streaming-zipformer-bilingual-zh-en-2023-02-20

echo "✅ 模型已下载到 $MODEL_DIR"
ls -lh "$MODEL_DIR"
```

---

## 5. 本地 ASR 模型

### 5.1 Vosk 模型（PC 推荐）

下载页：https://alphacephei.com/vosk/models

| 模型 ID | 大小 | 语言 | 说明 |
|--------|------|------|------|
| `vosk-zh-cn-small` | 42MB | 中文 | 实时性最好 |
| `vosk-zh-cn-big` | 1.3GB | 中文 | 准确率最高 |
| `vosk-en-small` | 40MB | 英文 | 通用英文 |

放置位置：`~/.alin/models/asr/{model_id}/`

#### 5.1.1 国内下载加速

Vosk 模型在国内下载较慢，可手动从 huggingface 镜像下载：

```bash
# 下载小模型（42MB）
wget https://hf-mirror.com/alphacep/vosk-model-small-cn-0.22/resolve/main/vosk-model-small-cn-0.22.zip
unzip vosk-model-small-cn-0.22.zip -d ~/.alin/models/asr/vosk-zh-cn-small/
```

### 5.2 Faster-Whisper 模型

```bash
pip install faster-whisper

# 下载模型（首次运行自动下载 ~150MB）
python -c "from faster_whisper import WhisperModel; m = WhisperModel('base', device='cpu')"
```

支持的模型：`tiny`, `base`, `small`, `medium`, `large-v3`

### 5.3 Silero VAD

```python
# 自动从 torch hub 下载
pip install onnxruntime torchaudio

# 模型在 ~/.cache/torch/hub/ 目录
```

### 5.4 模型文件校验

每个模型下载后建议校验大小和 MD5：

```bash
ls -lh ~/.alin/models/asr/vosk-zh-cn-small/
# 期望看到 am/final.pb、graph/HCLG.fst、ivector/final.dubm 等
```

---

## 6. 本地 TTS 模型

### 6.1 Edge-TTS（在线免费，推荐）

无需下载模型，安装 Python 包即可：

```bash
pip install edge-tts
```

支持 100+ 音色，例如：
- `zh-CN-XiaoxiaoNeural` - 晓晓（女，温柔）
- `zh-CN-YunxiNeural` - 云希（男，阳光）
- `zh-CN-YunjianNeural` - 云健（男，体育）
- `en-US-AriaNeural` - Aria（英，女）

### 6.2 Coqui TTS（完全离线）

```bash
pip install TTS
```

模型在 `~/.local/share/tts/` 目录。

#### 6.2.1 中文模型

```bash
# 下载 Coqui VITS 中文模型 (~115MB)
wget https://github.com/coqui-ai/TTS/releases/download/v0.13.3/vits-zh.tar.bz2
tar -xjf vits-zh.tar.bz2 -C ~/.local/share/tts/
```

使用：
```python
from TTS.api import TTS
tts = TTS(model_name="tts_models/zh-CN/baker/tacotron2-DDC-GST")
tts.tts_to_file(text="你好，这是离线语音合成。", file_path="output.wav")
```

### 6.3 Android sherpa-onnx TTS

模型放置：`app/src/main/assets/tts/`

推荐模型：
- **Kokoro-82M** (~82MB): https://github.com/k2-fsa/sherpa-onnx/releases/tag/tts-models
- **VITS-zh** (~115MB): https://github.com/k2-fsa/sherpa-onnx/releases/tag/tts-models

---

## 7. 常见问题 FAQ

### 7.1 PC 端

#### Q1: pip install pyaudio 报错 "ERROR: Failed building wheel for pyaudio"

**A:** Windows 上推荐：
```bash
pip install pipwin
pipwin install pyaudio
```
或下载预编译 wheel：https://www.lfd.uci.edu/~gohlke/pythonlibs/#pyaudio

#### Q2: 启动应用后报 "ModuleNotFoundError: No module named 'vosk'"

**A:** 执行：
```bash
pip install vosk
```
然后在「本地模型」页下载模型。

#### Q3: 麦克风无输入

**A:**
1. 检查系统设置中是否允许应用访问麦克风
2. Windows: 设置 → 隐私 → 麦克风
3. macOS: 系统设置 → 隐私与安全性 → 麦克风
4. Linux: `pavucontrol` 检查输入设备

#### Q4: TTS 没有声音

**A:**
1. 检查在「TTS 设置」中是否配置了 TTS 提供方
2. 测试 TTS：在设置页点击「试听」
3. 检查系统音量

#### Q5: 下载模型一直失败

**A:**
1. 应用已配置 huggingface 镜像作为回退 URL
2. 手动从 huggingface 下载：
   ```bash
   wget https://hf-mirror.com/alphacep/vosk-model-small-cn-0.22/resolve/main/vosk-model-small-cn-0.22.zip
   unzip vosk-model-small-cn-0.22.zip -d ~/.alin/models/asr/vosk-zh-cn-small/
   ```
3. 重启应用，系统会检测到已有模型

#### Q6: 启动时报 "OSError: [Errno -9996] Invalid input device"

**A:** 没有可用的麦克风设备。检查：
1. 麦克风是否连接
2. 是否有其他程序占用麦克风
3. 重新插拔 USB 麦克风

#### Q7: AI 回复不播放

**A:**
1. 检查 TTS 设置中是否选择了正确的 provider
2. 测试 TTS 是否能生成音频
3. 查看终端日志中的 TTS 错误

### 7.2 iOS Web 端

#### Q1: 浏览器没有反应

**A:** 检查浏览器控制台错误，常见问题：
- 未授予麦克风权限
- 不支持 Web Speech API（换 Chrome/Edge）
- HTTPS 配置错误（Web Speech 必须在 HTTPS 下工作）

#### Q2: Safari 听写功能未启用

**A:**
- macOS: 系统设置 → 键盘 → 听写 → 启用
- iOS: 设置 → 通用 → 键盘 → 启用听写

#### Q3: 中文识别率低

**A:**
1. Chrome/Edge 的 Web Speech 识别中文效果一般
2. Safari + 系统本地识别准确率更高
3. 或改用 PC/Android 端的本地 ASR

### 7.3 Android 端

#### Q1: 应用闪退，报 ASR 初始化失败

**A:**
1. 检查 `assets/asr/` 目录中是否有模型文件
2. 查看 logcat：`adb logcat | grep "VoiceCallPipeline"`
3. 改用 sherpa-onnx 模型（更稳定）

#### Q2: sherpa-onnx 库加载失败

**A:**
1. 检查 `app/libs/sherpa-onnx.aar` 是否存在
2. 运行 `./gradlew downloadSherpaOnnxAar` 重新下载
3. 检查 NDK 配置

#### Q3: 模型能加载但识别乱码

**A:**
1. 检查 `tokens.txt` 是否与模型匹配
2. Zipformer 模型需要 bilingual 或 chinese-only 版本
3. 检查输入采样率是否为 16kHz

### 7.4 通用问题

#### Q1: 完全离线可行吗？

**A:**
- **PC 端**: 可完全离线（需配置本地 LLM + 本地 ASR + Coqui TTS）
- **iOS Web**: Safari + 系统识别可识别离线，TTS 需在线 edge-tts
- **Android**: 可完全离线（需本地 LLM + 本地 ASR + 本地 TTS）

#### Q2: 模型太大，加载慢

**A:**
1. 选小模型：
   - ASR: vosk-zh-cn-small (42MB) > vosk-zh-cn-big (1.3GB)
   - TTS: edge-tts (在线) > Coqui (本地)
   - LLM: qwen2-0.5b > qwen2-7b
2. 使用 int8 量化模型
3. 调整设备线程数

#### Q3: 推荐的最省心方案？

**A:**
- **PC**: edge-tts (TTS) + Vosk 中文小模型 (ASR) + 任意在线 LLM
- **iOS**: Web Speech (Safari) + edge-tts + 任意在线 LLM
- **Android**: sherpa-onnx Zipformer (ASR) + edge-tts (TTS) + 任意在线 LLM

---

## 附录 A: 一键安装脚本

### A.1 PC Linux/macOS

```bash
#!/bin/bash
set -e
echo "🚀 ALin PC 一键安装"

python3 -m venv venv
source venv/bin/activate

pip install --upgrade pip
pip install -r pc/requirements.txt

# 平台特定依赖
if [[ "$OSTYPE" == "linux-gnu"* ]]; then
    sudo apt install -y portaudio19-dev
elif [[ "$OSTYPE" == "darwin"* ]]; then
    brew install portaudio
fi

pip install pyaudio vosk SpeechRecognition edge-tts

# 下载 Vosk 中文小模型
mkdir -p ~/.alin/models/asr
wget -q https://alphacephei.com/vosk/models/vosk-model-small-cn-0.22.zip -O /tmp/vosk.zip
unzip -q /tmp/vosk.zip -d ~/.alin/models/asr/
mv ~/.alin/models/asr/vosk-model-small-cn-0.22 ~/.alin/models/asr/vosk-zh-cn-small
rm /tmp/vosk.zip

echo "✅ 安装完成！"
echo "启动应用: cd pc && python main.py"
```

### A.2 PC Windows (PowerShell)

```powershell
python -m venv venv
.\venv\Scripts\Activate.ps1

pip install --upgrade pip
pip install -r pc\requirements.txt
pip install pipwin
pipwin install pyaudio
pip install vosk SpeechRecognition edge-tts

# 下载 Vosk 模型
$modelDir = "$env:USERPROFILE\.alin\models\asr\vosk-zh-cn-small"
New-Item -ItemType Directory -Force -Path $modelDir
Invoke-WebRequest -Uri "https://alphacephei.com/vosk/models/vosk-model-small-cn-0.22.zip" -OutFile "$env:TEMP\vosk.zip"
Expand-Archive -Path "$env:TEMP\vosk.zip" -DestinationPath "$env:USERPROFILE\.alin\models\asr\"
Rename-Item "$env:USERPROFILE\.alin\models\asr\vosk-model-small-cn-0.22" "$modelDir"
Remove-Item "$env:TEMP\vosk.zip"

Write-Host "✅ 安装完成！" -ForegroundColor Green
Write-Host "启动应用: cd pc; python main.py"
```

---

## 附录 B: 性能基准

在中等配置 PC（i5-8250U）上的测试结果：

| 操作 | 耗时 | 备注 |
|------|------|------|
| Vosk 加载 42MB 模型 | 1.2s | 首次加载 |
| Vosk 识别 5s 音频 | 0.3s | RTF ~0.06 |
| Faster-Whisper base 加载 | 4s | 首次下载 ~150MB |
| Faster-Whisper 识别 5s 音频 | 2s | RTF ~0.4 |
| edge-tts 生成 100 字 | 1.5s | 在线 |
| Coqui VITS 加载 | 3s | |
| Coqui VITS 生成 100 字 | 5s | 离线 |

在 Android（Pixel 6）上：

| 操作 | 耗时 |
|------|------|
| Zipformer 加载 | 0.8s |
| Zipformer 流式识别 | RTF ~0.15 |
| Kokoro TTS 生成 100 字 | 1.2s |

---

## 附录 C: 贡献

欢迎提交 PR 改进本地语音通话功能！

主要改进方向：
- [ ] Whisper.cpp 集成（更小更快）
- [ ] Piper TTS 集成（完全离线小模型）
- [ ] 流式 ASR 集成（更自然的对话体验）
- [ ] 唤醒词检测（"Hey ALin"）
- [ ] 多语言支持

---

**最后更新: 2026-06-14**
