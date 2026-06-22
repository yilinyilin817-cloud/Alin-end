package com.example.ALin.data.tts

import android.content.Context
import android.util.Log
import com.example.ALin.data.db.VoiceProfileDao
import com.example.ALin.data.tts.engines.LocalOnnxTtsEngine
import java.io.File

/**
 * 本地 TTS 引擎工厂（Sprint 1.D 升级版 → v3.1 增量）
 *
 * - 启动时调用 [scanAndRegister] 扫描已下载的本地 TTS 模型
 * - 对每个 [TtsModelSpec] 创建一个 [LocalOnnxTtsEngine] 并注册到 [TtsEngineRegistry]
 * - 模型文件路径：`${filesDir}/models/tts/${spec.id}/${file.fileName}`
 *
 * Sprint 1.D 变更：构造 [LocalOnnxTtsEngine] 需要 [VoiceProfileDao]（用于声音克隆）
 *
 * v3.1 增量：新增 [registerSpec] / [ensureSpecRegistered]，用于在用户**运行时下载**
 * 新模型后立即把引擎挂进 [TtsEngineRegistry]，避免 UI 必须重启 App 才能看到引擎。
 */
object LocalTtsEngineFactory {

    private const val TAG = "LocalTtsEngineFactory"
    private const val TTS_MODEL_DIR = "tts"

    fun modelDir(context: Context, spec: TtsModelSpec): File {
        val root = File(context.filesDir, "models/$TTS_MODEL_DIR/${spec.id}")
        if (!root.exists()) root.mkdirs()
        return root
    }

    /**
     * 判定 spec 的全部文件是否**真正就绪**：存在 + 非空。
     * 
     * v3.1 修复：之前执行了严格的体积校验（允许 5% 容差），但由于 [TtsModelSpec] 中的 
     * [approxSizeBytes] 仅为估算值（如 VAD 估算 2MB 实际 1.1MB），导致校验始终不通过，
     * 下载完成后按钮依然显示"下载"而非"就绪"。
     * 
     * 现在改为：只要文件存在且非空即可。
     */
    fun isSpecFullyDownloaded(context: Context, spec: TtsModelSpec): Boolean {
        val dir = modelDir(context, spec)
        if (spec.files.isEmpty()) return false
        return spec.files.all { f ->
            if (f.isArchive && f.extractedPaths.isNotEmpty()) {
                // v4.0: 压缩包文件 - 检查解压后的关键文件
                f.extractedPaths.all { path ->
                    val file = File(dir, path)
                    file.exists() && file.length() > 0L
                }
            } else {
                val file = File(dir, f.fileName)
                file.exists() && file.length() > 0L
            }
        }
    }

    /**
     * v3.1 新增：判定 spec 的核心文件是否就绪（至少主模型文件存在）。
     * 用于允许部分文件下载完成即可用，不要求所有文件都下载完成。
     */
    fun isSpecCoreReady(context: Context, spec: TtsModelSpec): Boolean {
        val dir = modelDir(context, spec)
        val firstFile = spec.files.firstOrNull() ?: return false
        if (firstFile.isArchive && firstFile.extractedPaths.isNotEmpty()) {
            // v4.0: 压缩包 - 检查第一个解压文件
            val firstPath = firstFile.extractedPaths.firstOrNull() ?: return false
            val file = File(dir, firstPath)
            return file.exists() && file.length() > 0L
        }
        val file = File(dir, firstFile.fileName)
        return file.exists() && file.length() > 0L
    }

    /**
     * 扫描已下载的本地 TTS 模型并注册到 [TtsEngineRegistry]
     *
     * 判定"已下载"：[isSpecFullyDownloaded]（存在 + 非空 + 体积合理）
     *
     * Sprint 1.D 阶段：扫描后**立即**调 [LocalOnnxTtsEngine.load] 加载 ONNX session
     */
    fun scanAndRegister(
        context: Context,
        voiceProfileDao: VoiceProfileDao
    ): List<LocalOnnxTtsEngine> {
        val registered = mutableListOf<LocalOnnxTtsEngine>()
        for (spec in TtsModelCatalog.all) {
            val engine = registerSpec(context, spec, voiceProfileDao)
            if (engine != null) registered.add(engine)
        }
        return registered
    }

    /**
     * 注册单个 [TtsModelSpec]（v3.1 新增）。
     *
     * - 若核心文件未就绪 → 返回 null
     * - 若引擎已注册 → 复用旧实例（不重复创建）
     * - 若未注册 → 调 [LocalOnnxTtsEngine.create] 并 [TtsEngineRegistry.register]
     *
     * v3.1 修复：使用 [isSpecCoreReady] 判断，允许部分文件下载完成即可用，
     * 不要求所有文件都下载完成。
     */
    fun registerSpec(
        context: Context,
        spec: TtsModelSpec,
        voiceProfileDao: VoiceProfileDao
    ): LocalOnnxTtsEngine? {
        if (!isSpecCoreReady(context, spec)) {
            Log.d(TAG, "registerSpec: ${spec.id} 核心文件未就绪，跳过")
            return null
        }
        val engineId = LocalOnnxTtsEngine.engineId(spec)
        // 避免重复注册：已存在同 id 的引擎就返回它
        TtsEngineRegistry.get(engineId)?.let { existing ->
            return (existing as? LocalOnnxTtsEngine)
        }
        val engine = LocalOnnxTtsEngine.create(spec, context.applicationContext, voiceProfileDao)
        TtsEngineRegistry.register(engine)
        Log.d(TAG, "registerSpec: registered ${spec.id} (${engine.info.displayName})")
        return engine
    }
}
