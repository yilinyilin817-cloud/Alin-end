# 语音通话模型文件

本目录用于存放语音通话功能所需的模型文件。

> 注：本目录仅为说明文档占位。**实际下载与存放路径在应用私有目录**：
> `${context.filesDir}/models/tts/<spec.id>/`
> 例：`/data/data/com.example.ALin/files/models/tts/vc-emotion-2vec/`

## 模型文件说明

### 1. Silero VAD (语音活动检测)
- **文件名**: `silero_vad.onnx`
- **大小**: ~629KB
- **用途**: 检测音频中的人声片段
- **应用内路径**: `models/tts/vc-vad-silero/silero_vad.onnx`
- **下载地址**: https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models
- **直接下载**: https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx

### 2. Emotion2Vec+ Base (情感识别)
- **文件名**: `emotion2vec.onnx` + `labels.txt`
- **大小**: ~373MB（emotion2vec.onnx 实际 373,159,899 字节）
- **用途**: 从语音中识别 9 类情感（angry / disgusted / fearful / happy / neutral / other / sad / surprised / unknown）
- **应用内路径**: `models/tts/vc-emotion-2vec/`
- **下载地址**: https://huggingface.co/ykevinc/emotion2vec-plus-base-onnx
- **说明**:
  - 预导出 ONNX 格式，**应用内自动启用 8 块拆分下载**（50MB × 8），弱网稳定
  - 分块文件：`emotion2vec.onnx.meta` + `emotion2vec.onnx.part00` ~ `emotion2vec.onnx.part07`
  - PC 端可用 `tools/split_emotion2vec.py` 一键产出全部产物

### 3. Qwen3-ASR 0.6B (语音识别)
- **文件名**: 完整多文件结构（约 940MB 解压后）
- **应用内路径**: `models/tts/vc-asr-qwen3-0.6b/`
- **说明**: 应用内自动下载 `sherpa-onnx-qwen3-asr-0.6B-int8-2026-03-25.tar.bz2` 并解压

## 应用内下载（推荐）

在「设置 → 语音通话 → 模型管理」中点击对应模型，下载中心会自动：
- VAD：单文件流式下载
- Emotion2Vec：拆分下载（meta + 8 块）
- Qwen3-ASR：下载 tar.bz2 后自动解压

主源/镜像失败时会自动回退到下一个源，**不必手动干预**。

## 手动放置（兜底）

如应用内多次下载失败，可使用 ADB 推送文件：

```bash
# 1. 创建目标目录
adb shell run-as com.example.ALin mkdir -p files/models/tts/vc-emotion-2vec

# 2a. 推送拆分文件（推荐，需先用 tools/split_emotion2vec.py 产出）
adb push output/emotion2vec.onnx.meta /data/data/com.example.ALin/files/models/tts/vc-emotion-2vec/
for i in 00 01 02 03 04 05 06 07; do
  adb push output/emotion2vec.onnx.part$i /data/data/com.example.ALin/files/models/tts/vc-emotion-2vec/
done
adb push output/labels.txt /data/data/com.example.ALin/files/models/tts/vc-emotion-2vec/

# 2b. 或者直接推送完整 model.onnx（注意：必须叫 emotion2vec.onnx）
adb push model.onnx /data/data/com.example.ALin/files/models/tts/vc-emotion-2vec/emotion2vec.onnx
adb push labels.txt /data/data/com.example.ALin/files/models/tts/vc-emotion-2vec/labels.txt
```

完整流程参见 `tools/split_emotion2vec.py` 末尾的提示。

## 降级策略

如果模型文件不存在，系统会自动降级：
- **VAD**: 使用基于能量阈值的简单检测（无需模型）
- **情感识别**: 使用基于音频能量的简单估计（无需模型）
- **ASR**: 使用 Android 系统 SpeechRecognizer（无需模型）

## 注意事项

1. 模型文件较大，请确保设备有足够的存储空间（emotion2vec 至少 400MB 空闲）
2. 首次加载模型可能需要几秒钟时间
3. 模型文件会被缓存到应用私有目录，卸载应用时会自动删除
4. HuggingFace 链接国内访问可能较慢，应用内默认按 `hf-mirror.com → gh-proxy.com → mirror.ghproxy.com → huggingface.co` 顺序回退
