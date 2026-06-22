package com.example.ALin.data.voicecall

import android.content.Context
import android.util.Log
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.CharacterEntity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/**
 * 语音通话管线状态
 */
enum class PipelineState {
    IDLE,           // 空闲
    LISTENING,      // 聆听中（VAD 活跃）
    PROCESSING,     // 处理中（ASR + 情感识别）
    THINKING,       // 思考中（LLM 生成）
    SPEAKING,       // 说话中（TTS 播放）
    ERROR           // 错误
}

/**
 * 语音通话管线事件
 */
sealed class PipelineEvent {
    data class StateChanged(val state: PipelineState) : PipelineEvent()
    data class VadProbability(val probability: Float) : PipelineEvent()
    data class PartialResult(val text: String) : PipelineEvent()
    data class Recognized(val text: String) : PipelineEvent()
    data class EmotionDetected(val emotion: EmotionResult) : PipelineEvent()
    data class AiResponseChunk(val chunk: String) : PipelineEvent()
    data class AiResponseComplete(val fullText: String) : PipelineEvent()
    data class TtsPlaybackStarted(val text: String) : PipelineEvent()
    object TtsPlaybackFinished : PipelineEvent()
    data class Error(val message: String) : PipelineEvent()
    object SpeechStart : PipelineEvent()
    object SpeechEnd : PipelineEvent()
}

/**
 * 语音通话主管道
 * 串联 VAD → ASR → Emotion → LLM → TTS
 */
class VoiceCallPipeline(
    private val context: Context,
    private val repository: AlinRepository
) {
    companion object {
        private const val TAG = "VoiceCallPipeline"
    }

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // 组件
    private var audioCapture: AudioCaptureManager? = null
    private var energyVad: EnergyVadEngine? = null
    private var sileroVad: SileroVadEngine? = null
    private var emotionEngine: EmotionEngine? = null
    private var asrEngine: SystemAsrEngine? = null
    private var onnxAsrEngine: OnnxAsrEngine? = null
    private var sherpaAsrService: SherpaOnnxAsrService? = null
    private var audioPlayer: StreamingAudioPlayer? = null

    // 状态
    private val _state = MutableStateFlow(PipelineState.IDLE)
    val state: StateFlow<PipelineState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<PipelineEvent>(replay = 0, extraBufferCapacity = 64)
    val events: SharedFlow<PipelineEvent> = _events.asSharedFlow()

    // 当前角色
    private var currentCharacter: CharacterEntity? = null
    private var currentCharacterId: Long = 0L

    // 是否使用 Silero VAD（需要模型文件）
    private var useSileroVad = false

    // 是否使用 Emotion2Vec（需要模型文件）
    private var useEmotion2Vec = false

    // ASR 引擎类型
    private var asrEngineType: VoiceCallConfig.AsrEngineType = VoiceCallConfig.AsrEngineType.SYSTEM

    /**
     * 初始化管线
     */
    suspend fun initialize(characterId: Long): Boolean {
        currentCharacterId = characterId
        currentCharacter = repository.getCharacterById(characterId)

        if (currentCharacter == null) {
            Log.e(TAG, "Character not found: $characterId")
            return false
        }

        // 初始化音频采集
        audioCapture = AudioCaptureManager(context)

        // 初始化 VAD（优先使用 Silero，否则使用能量阈值）
        useSileroVad = VoiceCallConfig.isVadModelReady(context)
        if (useSileroVad) {
            sileroVad = SileroVadEngine(context, createVadListener())
            val initialized = sileroVad?.initialize() ?: false
            if (!initialized) {
                Log.w(TAG, "Silero VAD init failed, falling back to energy VAD")
                useSileroVad = false
                sileroVad?.release()
                sileroVad = null
            }
        }
        if (!useSileroVad) {
            energyVad = EnergyVadEngine(createVadListener())
        }

        // 初始化情感识别引擎
        useEmotion2Vec = VoiceCallConfig.isEmotionModelReady(context)
        emotionEngine = EmotionEngine(context)
        if (useEmotion2Vec) {
            emotionEngine?.initialize()
        }

        // 初始化 ASR (v4.1 改进：三级回退策略)
        asrEngineType = VoiceCallConfig.selectAsrEngineType(context)
        Log.d(TAG, "Selected ASR engine: $asrEngineType")

        when (asrEngineType) {
            VoiceCallConfig.AsrEngineType.SHERPA_ONNX -> {
                // 1) sherpa-onnx 离线 ASR (推荐)
                val modelDir = VoiceCallConfig.getSherpaAsrModelDir(context)
                sherpaAsrService = SherpaOnnxAsrService(modelDir)
                val loaded = sherpaAsrService?.load() ?: false
                if (!loaded) {
                    Log.w(TAG, "sherpa-onnx ASR load failed, falling back to next")
                    sherpaAsrService?.release()
                    sherpaAsrService = null
                    asrEngineType = VoiceCallConfig.AsrEngineType.ONNX_QWEN3
                } else {
                    Log.d(TAG, "sherpa-onnx ASR ready: family=${sherpaAsrService?.activeModelFamily}")
                }
            }
            else -> { /* handled below */ }
        }

        if (asrEngineType == VoiceCallConfig.AsrEngineType.ONNX_QWEN3) {
            // 2) Qwen3-ASR 三段式 (实验性)
            onnxAsrEngine = OnnxAsrEngine(context, createAsrListener())
            val onnxAsrInit = onnxAsrEngine?.initialize() ?: false
            if (!onnxAsrInit) {
                Log.w(TAG, "OnnxAsrEngine init failed, falling back to System ASR")
                onnxAsrEngine?.release()
                onnxAsrEngine = null
                asrEngineType = VoiceCallConfig.AsrEngineType.SYSTEM
            }
        }

        if (asrEngineType == VoiceCallConfig.AsrEngineType.SYSTEM) {
            // 3) 系统 SpeechRecognizer (回退)
            asrEngine = SystemAsrEngine(context, createAsrListener())
            val asrInitialized = asrEngine?.initialize() ?: false
            if (!asrInitialized) {
                Log.e(TAG, "All ASR engines failed to initialize")
                return false
            }
        }

        // 初始化音频播放器
        audioPlayer = StreamingAudioPlayer()
        audioPlayer?.onPlaybackFinished = {
            _events.tryEmit(PipelineEvent.TtsPlaybackFinished)
            // TTS 播放完成，回到聆听状态
            _state.value = PipelineState.LISTENING
            _events.tryEmit(PipelineEvent.StateChanged(PipelineState.LISTENING))
        }

        Log.d(TAG, "VoiceCallPipeline initialized, Silero=$useSileroVad, Emotion2Vec=$useEmotion2Vec, AsrEngine=$asrEngineType")
        return true
    }

    /**
     * 开始通话
     */
    fun startCall() {
        if (_state.value != PipelineState.IDLE) {
            Log.w(TAG, "Pipeline not idle, current state: ${_state.value}")
            return
        }

        audioCapture?.startRecording()
        _state.value = PipelineState.LISTENING
        _events.tryEmit(PipelineEvent.StateChanged(PipelineState.LISTENING))

        // 启动音频处理协程
        scope.launch {
            audioCapture?.audioFlow?.collect { frame ->
                processAudioFrame(frame)
            }
        }

        Log.d(TAG, "Call started")
    }

    /**
     * 结束通话
     */
    fun endCall() {
        audioCapture?.stopRecording()
        audioPlayer?.stop()
        energyVad?.reset()
        sileroVad?.reset()
        asrEngine?.cancel()
        onnxAsrEngine?.stopListening()

        _state.value = PipelineState.IDLE
        _events.tryEmit(PipelineEvent.StateChanged(PipelineState.IDLE))

        Log.d(TAG, "Call ended")
    }

    /**
     * 处理音频帧
     */
    private fun processAudioFrame(frame: ShortArray) {
        if (_state.value != PipelineState.LISTENING) return

        if (useSileroVad) {
            sileroVad?.processFrame(frame)
        } else {
            energyVad?.processFrame(frame)
        }
    }

    /**
     * 创建 VAD 监听器
     */
    private fun createVadListener(): VadListener {
        return object : VadListener {
            override fun onSpeechStart() {
                _events.tryEmit(PipelineEvent.SpeechStart)
            }

            override fun onSpeechEnd(audioData: List<ShortArray>) {
                _events.tryEmit(PipelineEvent.SpeechEnd)
                onVadSpeechEnd(audioData)
            }

            override fun onVadProbability(probability: Float) {
                _events.tryEmit(PipelineEvent.VadProbability(probability))
            }
        }
    }

    /**
     * VAD 检测到语音结束
     */
    private fun onVadSpeechEnd(audioData: List<ShortArray>) {
        scope.launch {
            _state.value = PipelineState.PROCESSING
            _events.tryEmit(PipelineEvent.StateChanged(PipelineState.PROCESSING))

            // 并行执行：1. 情感识别； 2. ASR (sherpa-onnx / Qwen3-ASR / 系统 ASR)
            val emotionDeferred = async {
                emotionEngine?.recognizeEmotion(audioData) ?: EmotionResult.NEUTRAL
            }

            when (asrEngineType) {
                VoiceCallConfig.AsrEngineType.SHERPA_ONNX -> {
                    // 1) sherpa-onnx 离线 ASR
                    val text = sherpaAsrService?.transcribe(
                        audioData.flatMap { it.toList() }.map { it.toFloat() / 32768.0f }
                            .toFloatArray()
                    ) ?: ""
                    val emotion = emotionDeferred.await()
                    _events.tryEmit(PipelineEvent.EmotionDetected(emotion))
                    _events.tryEmit(PipelineEvent.Recognized(text))
                    onAsrComplete(text)
                }
                VoiceCallConfig.AsrEngineType.ONNX_QWEN3 -> {
                    // 2) Qwen3-ASR 离线 ASR
                    val text = onnxAsrEngine?.transcribe(audioData) ?: ""
                    val emotion = emotionDeferred.await()
                    _events.tryEmit(PipelineEvent.EmotionDetected(emotion))
                    _events.tryEmit(PipelineEvent.Recognized(text))
                    onAsrComplete(text)
                }
                VoiceCallConfig.AsrEngineType.SYSTEM -> {
                    // 3) 系统 ASR
                    withContext(Dispatchers.Main) {
                        asrEngine?.startListening()
                    }
                    // 等待情感识别完成
                    val emotion = emotionDeferred.await()
                    _events.tryEmit(PipelineEvent.EmotionDetected(emotion))
                }
            }
        }
    }

    /**
     * 创建 ASR 监听器
     */
    private fun createAsrListener(): AsrListener {
        return object : AsrListener {
            override fun onAsrResult(text: String) {
                _events.tryEmit(PipelineEvent.Recognized(text))
                onAsrComplete(text)
            }

            override fun onAsrPartialResult(text: String) {
                _events.tryEmit(PipelineEvent.PartialResult(text))
            }

            override fun onAsrError(error: String) {
                Log.e(TAG, "ASR error: $error")
                // ASR 错误时继续聆听
                _state.value = PipelineState.LISTENING
                _events.tryEmit(PipelineEvent.StateChanged(PipelineState.LISTENING))
            }

            override fun onAsrReady() {
                Log.d(TAG, "ASR ready")
            }

            override fun onAsrBeginningOfSpeech() {
                Log.d(TAG, "ASR beginning of speech")
            }

            override fun onAsrEndOfSpeech() {
                Log.d(TAG, "ASR end of speech")
            }
        }
    }

    /**
     * ASR 识别完成
     */
    private fun onAsrComplete(text: String) {
        scope.launch {
            _state.value = PipelineState.THINKING
            _events.tryEmit(PipelineEvent.StateChanged(PipelineState.THINKING))

            val character = currentCharacter ?: return@launch

            // 构建语音通话专用提示词
            val systemPrompt = VoiceCallPromptBuilder.buildSystemPrompt(character)
            val timePrefix = VoiceCallPromptBuilder.buildTimePrefix()
            val fullContent = "$timePrefix $text"

            // 调用 LLM（使用自定义 prompt）
            val responseBuilder = StringBuilder()
            repository.sendVoiceCallMessage(
                characterId = currentCharacterId,
                content = fullContent,
                customSystemPrompt = systemPrompt,
                channel = "voice_call"
            ) { chunk ->
                responseBuilder.append(chunk)
                _events.tryEmit(PipelineEvent.AiResponseChunk(chunk))
            }

            val fullResponse = responseBuilder.toString()
            if (fullResponse.isNotEmpty()) {
                _events.tryEmit(PipelineEvent.AiResponseComplete(fullResponse))

                // TTS 播放
                _state.value = PipelineState.SPEAKING
                _events.tryEmit(PipelineEvent.StateChanged(PipelineState.SPEAKING))
                _events.tryEmit(PipelineEvent.TtsPlaybackStarted(fullResponse))

                try {
                    // 清理文本用于 TTS
                    val cleanText = VoiceCallPromptBuilder.cleanResponseForVoice(fullResponse)
                    val ttsFile = repository.generateSpeechSmart(cleanText, currentCharacterId)
                    if (ttsFile != null && ttsFile.exists()) {
                        audioPlayer?.playFile(ttsFile)
                        // 播放完成后删除临时文件
                        audioPlayer?.onPlaybackFinished = {
                            ttsFile.delete()
                            _events.tryEmit(PipelineEvent.TtsPlaybackFinished)
                            _state.value = PipelineState.LISTENING
                            _events.tryEmit(PipelineEvent.StateChanged(PipelineState.LISTENING))
                        }
                    } else {
                        // TTS 失败，直接回到聆听状态
                        _state.value = PipelineState.LISTENING
                        _events.tryEmit(PipelineEvent.StateChanged(PipelineState.LISTENING))
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "TTS playback failed", e)
                    _state.value = PipelineState.LISTENING
                    _events.tryEmit(PipelineEvent.StateChanged(PipelineState.LISTENING))
                }
            } else {
                // LLM 无响应，回到聆听状态
                _state.value = PipelineState.LISTENING
                _events.tryEmit(PipelineEvent.StateChanged(PipelineState.LISTENING))
            }
        }
    }

    /**
     * 停止当前 TTS 播放（用于用户打断）
     */
    fun stopTtsPlayback() {
        audioPlayer?.stop()
    }

    /**
     * 释放资源
     */
    fun release() {
        endCall()
        scope.cancel()
        audioCapture?.release()
        audioPlayer?.release()
        sileroVad?.release()
        emotionEngine?.release()
        asrEngine?.release()
        onnxAsrEngine?.release()
        sherpaAsrService?.release()
        audioCapture = null
        audioPlayer = null
        energyVad = null
        sileroVad = null
        emotionEngine = null
        asrEngine = null
        onnxAsrEngine = null
        sherpaAsrService = null
        currentCharacter = null
        _state.value = PipelineState.IDLE
    }
}
