package com.example.ALin.data

import android.content.Context
import android.util.Log
import com.google.ai.edge.litertlm.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Gemma 本地推理服务
 * 使用 Google AI Edge SDK (LiteRT-LM) 实现
 */
class GemmaLocalService(
    private val context: Context,
    private val modelManager: LocalModelManager
) {
    private var engine: Engine? = null
    private var conversation: Conversation? = null

    /**
     * 初始化推理引擎
     */
    suspend fun initialize() = withContext(Dispatchers.IO) {
        if (engine != null) return@withContext
        
        val modelFile = modelManager.getModelFile()
        if (!modelFile.exists()) {
            Log.e("GemmaLocalService", "模型文件不存在: ${modelFile.absolutePath}")
            return@withContext
        }

        try {
            // 1. 配置引擎
            val engineConfig = EngineConfig(
                modelPath = modelFile.absolutePath,
                backend = Backend.GPU(), // 优先使用 GPU 加速
                maxNumTokens = 2048
            )
            
            // 2. 初始化引擎
            val newEngine = Engine(engineConfig)
            newEngine.initialize()
            engine = newEngine
            
            // 3. 创建对话会话
            val samplerConfig = SamplerConfig(
                topK = 40,
                topP = 1.0,
                temperature = 0.7,
                seed = 42
            )
            
            conversation = newEngine.createConversation(
                ConversationConfig(
                    samplerConfig = samplerConfig,
                    systemInstruction = Contents.of("你是一个贴心、温柔的 AI 助手。你正在本地运行，旨在保护隐私并提供流畅体验。")
                )
            )
            
            Log.d("GemmaLocalService", "本地 LLM 引擎初始化成功")
        } catch (e: Exception) {
            Log.e("GemmaLocalService", "本地 LLM 初始化失败", e)
        }
    }

    /**
     * 同步生成回复
     */
    suspend fun generateResponse(prompt: String): String = withContext(Dispatchers.IO) {
        if (conversation == null) {
            initialize()
        }
        
        return@withContext try {
            val responseMessage = conversation?.sendMessage(prompt)
            responseMessage?.contents?.contents?.filterIsInstance<Content.Text>()?.joinToString("") { it.text } 
                ?: "本地推理引擎未就绪"
        } catch (e: Exception) {
            Log.e("GemmaLocalService", "推理出错", e)
            "本地推理出错: ${e.message}"
        }
    }

    /**
     * 流式生成回复
     */
    fun generateResponseStream(prompt: String): Flow<String> {
        val session = conversation ?: return emptyFlow()
        return try {
            session.sendMessageAsync(prompt).map { message ->
                message.contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text }
            }
        } catch (e: Exception) {
            Log.e("GemmaLocalService", "流式推理启动失败", e)
            emptyFlow()
        }
    }

    /**
     * 释放资源
     */
    fun close() {
        conversation?.close()
        engine?.close()
        conversation = null
        engine = null
    }
}
