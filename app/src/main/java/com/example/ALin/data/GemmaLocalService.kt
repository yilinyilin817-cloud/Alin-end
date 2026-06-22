package com.example.ALin.data

import android.content.Context
import android.util.Log
import com.google.ai.edge.litertlm.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

enum class EngineStatus {
    NOT_INITIALIZED,
    INITIALIZING,
    READY,
    ERROR
}

class GemmaLocalService(
    private val context: Context,
    private val modelManager: LocalModelManager
) {
    private var engine: Engine? = null
    /** 按角色ID维护独立的会话，避免切换角色或模式时历史丢失 */
    private val conversations = mutableMapOf<Long, Conversation>()
    private val currentSystemInstructions = mutableMapOf<Long, String>()
    private var currentCharacterId: Long? = null
    private var currentLoadedFile: String? = null

    private val _engineStatus = MutableStateFlow(EngineStatus.NOT_INITIALIZED)
    val engineStatus: StateFlow<EngineStatus> = _engineStatus

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    /**
     * 初始化推理引擎 (仅加载模型)
     *
     * 如果之前加载的模型文件与当前选中的不同，会先关闭旧引擎再重新加载。
     */
    suspend fun initialize() = withContext(Dispatchers.IO) {
        val modelFile = modelManager.getModelFile()
        val targetPath = modelFile.absolutePath

        // 已经为同一文件加载好了，直接就绪
        if (engine != null && currentLoadedFile == targetPath) {
            _engineStatus.value = EngineStatus.READY
            return@withContext
        }

        // 文件路径变了，关闭旧引擎以便重新加载
        if (engine != null && currentLoadedFile != targetPath) {
            Log.d("GemmaLocalService", "Model file changed: $currentLoadedFile -> $targetPath, reloading")
            closeInternal()
        }

        if (!modelFile.exists()) {
            Log.e("GemmaLocalService", "模型文件不存在: ${modelFile.absolutePath}")
            _engineStatus.value = EngineStatus.ERROR
            _errorMessage.value = "模型文件不存在"
            return@withContext
        }

        _engineStatus.value = EngineStatus.INITIALIZING
        var initializationError: Exception? = null

        // 1. 尝试使用 GPU 初始化
        try {
            Log.d("GemmaLocalService", "尝试使用 GPU 后端初始化...")
            val engineConfig = EngineConfig(
                modelPath = modelFile.absolutePath,
                backend = Backend.GPU(),
                maxNumTokens = 2048
            )
            val newEngine = Engine(engineConfig)
            newEngine.initialize()
            engine = newEngine
            Log.d("GemmaLocalService", "GPU 初始化成功")
        } catch (e: Exception) {
            Log.w("GemmaLocalService", "GPU 初始化失败: ${e.message}，尝试回退到 CPU", e)
            initializationError = e
        }

        // 2. 如果 GPU 失败，回退到 CPU
        if (engine == null) {
            try {
                Log.d("GemmaLocalService", "尝试使用 CPU 后端初始化...")
                val engineConfig = EngineConfig(
                    modelPath = modelFile.absolutePath,
                    backend = Backend.CPU(),
                    maxNumTokens = 2048
                )
                val newEngine = Engine(engineConfig)
                newEngine.initialize()
                engine = newEngine
                Log.d("GemmaLocalService", "CPU 初始化成功 (兼容模式)")
            } catch (e: Exception) {
                Log.e("GemmaLocalService", "CPU 初始化也失败了", e)
                initializationError = e
            }
        }

        if (engine != null) {
            currentLoadedFile = targetPath
            _engineStatus.value = EngineStatus.READY
            _errorMessage.value = null
        } else {
            currentLoadedFile = null
            _engineStatus.value = EngineStatus.ERROR
            _errorMessage.value = initializationError?.localizedMessage ?: "初始化失败"
        }
    }

    /**
     * 确保指定角色的会话已根据角色指令创建
     * 每个角色拥有独立的 conversation，切换角色不会丢失各自的历史上下文
     */
    private fun ensureConversation(characterId: Long?, systemInstruction: String): Conversation? {
        val currentEngine = engine ?: return null
        val key = characterId ?: -1L

        val existing = conversations[key]
        val existingInstr = currentSystemInstructions[key]

        // 如果该角色还没有会话，或系统指令发生变化，则重新创建会话
        if (existing == null || existingInstr != systemInstruction) {
            Log.d("GemmaLocalService", "创建/更新会话, 角色ID: $characterId")
            existing?.close()

            val samplerConfig = SamplerConfig(
                topK = 40,
                topP = 1.0,
                temperature = 0.7,
                seed = 42
            )

            val newConversation = currentEngine.createConversation(
                ConversationConfig(
                    samplerConfig = samplerConfig,
                    systemInstruction = Contents.of(systemInstruction)
                )
            )
            conversations[key] = newConversation
            currentSystemInstructions[key] = systemInstruction
        }

        currentCharacterId = characterId
        return conversations[key]
    }

    /**
     * 同步生成回复
     */
    suspend fun generateResponse(prompt: String, characterId: Long? = null, systemInstruction: String? = null): String = withContext(Dispatchers.IO) {
        if (engine == null) {
            initialize()
        }

        if (engine == null) return@withContext "本地推理引擎未就绪"

        val instruction = systemInstruction ?: "你是一个贴心、温柔的 AI 助手。你正在本地运行，旨在保护隐私并提供流畅体验。"
        val session = ensureConversation(characterId, instruction) ?: return@withContext "本地推理会话未就绪"

        return@withContext try {
            val responseMessage = session.sendMessage(prompt)
            responseMessage?.contents?.contents?.filterIsInstance<Content.Text>()?.joinToString("") { it.text }
                ?: "本地推理无响应"
        } catch (e: Exception) {
            Log.e("GemmaLocalService", "推理出错", e)
            _errorMessage.value = e.localizedMessage
            "本地推理出错: ${e.message}"
        }
    }

    /**
     * 流式生成回复
     */
    fun generateResponseStream(prompt: String, characterId: Long? = null, systemInstruction: String? = null): Flow<String> {
        if (engine == null) return emptyFlow()

        val instruction = systemInstruction ?: "你是一个贴心、温柔的 AI 助手。你正在本地运行，旨在保护隐私并提供流畅体验。"
        val session = ensureConversation(characterId, instruction) ?: return emptyFlow()

        return try {
            session.sendMessageAsync(prompt).map { message ->
                message.contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text }
            }
        } catch (e: Exception) {
            Log.e("GemmaLocalService", "流式推理启动失败", e)
            _errorMessage.value = e.localizedMessage
            emptyFlow()
        }
    }

    fun close() {
        closeInternal()
        _engineStatus.value = EngineStatus.NOT_INITIALIZED
        _errorMessage.value = null
    }

    private fun closeInternal() {
        conversations.values.forEach { it.close() }
        conversations.clear()
        currentSystemInstructions.clear()
        engine?.close()
        engine = null
        currentCharacterId = null
        currentLoadedFile = null
    }

    fun getStatusText(): String {
        return when (_engineStatus.value) {
            EngineStatus.NOT_INITIALIZED -> "引擎未初始化"
            EngineStatus.INITIALIZING -> "引擎初始化中..."
            EngineStatus.READY -> "引擎已就绪"
            EngineStatus.ERROR -> _errorMessage.value ?: "引擎错误"
        }
    }
}
