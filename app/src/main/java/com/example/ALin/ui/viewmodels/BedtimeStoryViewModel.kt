package com.example.ALin.ui.viewmodels

import android.media.MediaPlayer
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ALin.data.AlinRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class BedtimeStoryViewModel(private val repository: AlinRepository) : ViewModel() {

    // ===== 故事主题 =====
    data class StoryTheme(
        val key: String,
        val label: String,
        val emoji: String,
        val promptHint: String
    )

    val themes = listOf(
        StoryTheme("fairy_tale", "童话王国", "\uD83C\uDFF0", "经典童话风格，有公主、王子、魔法森林"),
        StoryTheme("scifi", "星际冒险", "\uD83D\uDE80", "太空探险、星球旅行、未来科技"),
        StoryTheme("ocean", "海洋奇遇", "\uD83C\uDF0A", "深海世界、美人鱼、神秘海底"),
        StoryTheme("warm", "温馨日常", "\uD83C\uDF38", "平凡生活中的温暖小事、家庭、友情"),
        StoryTheme("adventure", "奇幻冒险", "\u2694\uFE0F", "勇敢的冒险者、神秘的遗迹、宝藏"),
        StoryTheme("ancient", "古风仙侠", "\uD83C\uDFEF", "仙侠世界、修炼、御剑飞行"),
        StoryTheme("animal", "森林物语", "\uD83C\uDF32", "可爱的小动物、森林奇遇、自然之美"),
        StoryTheme("random", "随心故事", "\uD83C\uDFB2", "随机创意故事，充满惊喜")
    )

    // ===== UI 状态 =====
    private val _selectedTheme = MutableStateFlow(themes[0])
    val selectedTheme: StateFlow<StoryTheme> = _selectedTheme.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _storyText = MutableStateFlow("")
    val storyText: StateFlow<String> = _storyText.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _segments = MutableStateFlow<List<StorySegment>>(emptyList())
    val segments: StateFlow<List<StorySegment>> = _segments.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentSegmentIndex = MutableStateFlow(-1)
    val currentSegmentIndex: StateFlow<Int> = _currentSegmentIndex.asStateFlow()

    private val _playSpeed = MutableStateFlow(1.0f)
    val playSpeed: StateFlow<Float> = _playSpeed.asStateFlow()

    private val _timerMinutes = MutableStateFlow<Int?>(null)
    val timerMinutes: StateFlow<Int?> = _timerMinutes.asStateFlow()

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message.asSharedFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var playbackJob: Job? = null
    private var timerJob: Job? = null
    private var audioFiles = mutableListOf<File>()
    private val preloadedAudios = mutableMapOf<Int, File>()
    private val preloadJobs = mutableListOf<Job>()

    // 持久化故事相关
    private var currentStoryId: Long? = null
    private val savedAudios = mutableMapOf<Int, File>()

    // ===== 故事段落数据 =====
    data class StorySegment(
        val text: String,
        val emotion: String = "gentle",
        val pauseAfterMs: Long = 1500L
    )

    init {
        viewModelScope.launch {
            val latest = withContext(Dispatchers.IO) {
                repository.getLatestStoryRecord()
            }
            if (latest != null) {
                currentStoryId = latest.id
                _storyText.value = latest.storyText
                _selectedTheme.value = themes.find { it.key == latest.themeKey } ?: themes[0]
                val parsed = parseStory(latest.storyText)
                _segments.value = parsed
                // 加载已保存的音频
                val audios = withContext(Dispatchers.IO) {
                    repository.getStoryAudios(latest.id)
                }
                audios.forEach { audio ->
                    val file = repository.getStoryAudioFile(audio.audioFileName)
                    if (file.exists()) {
                        savedAudios[audio.segmentIndex] = file
                    }
                }
                Log.d("BedtimeStoryVM", "恢复最近故事 id=${latest.id}, 段落=${parsed.size}, 已保存音频=${savedAudios.size}")
            }
        }
    }

    // ===== 主题选择 =====
    fun selectTheme(theme: StoryTheme) {
        _selectedTheme.value = theme
    }

    // ===== 故事生成 =====
    fun generateStory() {
        val theme = _selectedTheme.value
        if (_isGenerating.value) return

        viewModelScope.launch {
            _isGenerating.value = true
            _storyText.value = ""
            _streamingText.value = ""
            _segments.value = emptyList()
            stopPlayback()

            val systemPrompt = """你是一位才华横溢的睡前故事讲述者，声音温柔而富有感染力。
请根据用户选择的主题创作一个完整的睡前故事。

严格要求：
1. 故事长度在 500-1500 字之间，不可过短或过长
2. 每个自然段结束后，必须另起一行标注停顿：
   - 短停顿用 [pause:short]
   - 长停顿（用于场景转换或情感转折）用 [pause:long]
3. 在需要表达特定情感的段落前，标注情绪标签：
   - [emotion:gentle] 温柔舒缓（默认）
   - [emotion:cheerful] 欢快活泼
   - [emotion:mysterious] 神秘好奇
   - [emotion:tender] 深情感动
   - [emotion:hopeful] 温暖希望
4. 故事结尾必须有一段温馨的晚安祝福
5. 语言优美、节奏舒缓，适合入睡前聆听
6. 直接输出故事内容，不要加标题或解释说明

示例格式：
[emotion:gentle]
从前，在一个被薄雾笼罩的小村庄里，住着一个叫小月的女孩。
[pause:short]
她有一双明亮的眼睛，总是充满了对世界的好奇。
[pause:long]
[emotion:mysterious]
有一天，她在森林深处发现了一扇会发光的小门..."""

            val userPrompt = "请给我讲一个「${theme.label}」主题的睡前故事。${theme.promptHint}。故事要温馨治愈，适合在夜晚安静地聆听。"

            val result = repository.generateStandaloneCompletion(
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                onStreamChunk = { chunk ->
                    _streamingText.value += chunk
                }
            )

            _isGenerating.value = false

            if (result.isNullOrBlank()) {
                _message.emit("故事生成失败，请检查网络或 API 设置后重试")
                return@launch
            }

            _storyText.value = result
            val parsed = parseStory(result)
            _segments.value = parsed

            // 保存故事记录到数据库
            savedAudios.clear()
            val storyId = withContext(Dispatchers.IO) {
                repository.saveStoryRecord(theme.key, theme.label, result)
            }
            currentStoryId = storyId
            Log.d("BedtimeStoryVM", "新故事已保存 id=$storyId")
        }
    }

    // ===== 解析故事标记 =====
    private fun parseStory(raw: String): List<StorySegment> {
        val segments = mutableListOf<StorySegment>()
        val emotionRegex = Regex("\\[emotion:(\\w+)]")
        val pauseRegex = Regex("\\[pause:(short|long)]")

        var currentEmotion = "gentle"
        val buffer = StringBuilder()

        raw.lines().forEach { line ->
            val trimmed = line.trim()

            // 检测情绪标记
            val emotionMatch = emotionRegex.find(trimmed)
            if (emotionMatch != null) {
                // 先把之前缓冲的内容作为一个段落
                flushBuffer(buffer, currentEmotion, segments)
                currentEmotion = emotionMatch.groupValues[1]
                // 移除标记后检查是否还有文本内容
                val remaining = emotionRegex.replace(trimmed, "").trim()
                if (remaining.isNotBlank()) {
                    buffer.appendLine(remaining)
                }
                return@forEach
            }

            // 检测停顿标记
            val pauseMatch = pauseRegex.find(trimmed)
            if (pauseMatch != null) {
                flushBuffer(buffer, currentEmotion, segments, if (pauseMatch.groupValues[1] == "long") 3000L else 1500L)
                return@forEach
            }

            // 普通文本行
            if (trimmed.isNotBlank()) {
                if (buffer.isNotEmpty()) buffer.appendLine()
                buffer.append(trimmed)
            }
        }

        // 最后一段
        flushBuffer(buffer, currentEmotion, segments)
        return segments
    }

    private fun flushBuffer(
        buffer: StringBuilder,
        emotion: String,
        segments: MutableList<StorySegment>,
        pauseMs: Long = 1500L
    ) {
        if (buffer.isNotBlank()) {
            segments.add(StorySegment(text = buffer.toString().trim(), emotion = emotion, pauseAfterMs = pauseMs))
            buffer.clear()
        }
    }

    // ===== TTS 播放控制 =====
    private var audioCompletionSignal: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    /**
     * 异步预生成后面两段的音频，在当前段落播放时提前准备。
     */
    private fun preloadUpcomingSegments(currentIndex: Int) {
        val segs = _segments.value
        // 清理已完成的预生成任务，避免列表无限增长
        preloadJobs.removeAll { it.isCompleted }

        for (offset in 1..2) {
            val targetIndex = currentIndex + offset
            if (targetIndex >= segs.size) break
            if (preloadedAudios.containsKey(targetIndex) || savedAudios.containsKey(targetIndex)) continue

            val job = viewModelScope.launch(Dispatchers.IO) {
                try {
                    val audioFile = repository.generateSpeechSmart(segs[targetIndex].text)
                    if (audioFile != null) {
                        preloadedAudios[targetIndex] = audioFile
                        // 同时保存到持久化目录
                        val sid = currentStoryId
                        if (sid != null) {
                            repository.saveStorySegmentAudio(
                                sid, targetIndex, audioFile,
                                segs[targetIndex].emotion,
                                segs[targetIndex].pauseAfterMs
                            )
                        }
                    }
                } catch (e: Exception) {
                    Log.w("BedtimeStoryVM", "预生成音频失败，段落 $targetIndex", e)
                }
            }
            preloadJobs.add(job)
        }
    }

    fun startPlayback() {
        val segs = _segments.value
        if (segs.isEmpty()) return

        stopPlayback()

        playbackJob = viewModelScope.launch {
            _isPlaying.value = true
            var i = if (_currentSegmentIndex.value >= 0) _currentSegmentIndex.value else 0
            _currentSegmentIndex.value = i

            while (i < segs.size) {
                if (playbackJob?.isCancelled == true) break
                _currentSegmentIndex.value = i
                val segment = segs[i]

                // 优先使用已持久化的音频，其次预加载，最后同步生成
                val saved = savedAudios[i]
                val preloaded = preloadedAudios.remove(i)
                val audioFile = when {
                    saved != null -> saved
                    preloaded != null -> preloaded
                    else -> withContext(Dispatchers.IO) {
                        repository.generateSpeechSmart(segment.text)
                    }
                }

                if (audioFile == null) {
                    Log.w("BedtimeStoryVM", "TTS 生成失败，跳过段落 $i")
                    i++
                    continue
                }

                // 只有临时文件才需要加入清理列表
                if (saved == null) {
                    audioFiles.add(audioFile)
                }

                // 新生成的音频保存到持久化目录
                if (saved == null && preloaded == null) {
                    val sid = currentStoryId
                    if (sid != null) {
                        withContext(Dispatchers.IO) {
                            repository.saveStorySegmentAudio(
                                sid, i, audioFile, segment.emotion, segment.pauseAfterMs
                            )
                        }
                    }
                }

                // 开始播放当前段时，异步预生成后面两段
                preloadUpcomingSegments(i)

                // 更新故事最后播放时间
                currentStoryId?.let { sid ->
                    viewModelScope.launch(Dispatchers.IO) {
                        repository.updateStoryLastPlayed(sid)
                    }
                }

                // 播放音频并等待完成
                try {
                    audioCompletionSignal = kotlinx.coroutines.CompletableDeferred()
                    withContext(Dispatchers.IO) {
                        val mp = MediaPlayer().apply {
                            setDataSource(audioFile.absolutePath)
                            try {
                                setPlaybackParams(playbackParams.setSpeed(_playSpeed.value))
                            } catch (_: Exception) {}
                            prepare()
                            start()
                            mediaPlayer = this
                            setOnCompletionListener {
                                it.release()
                                if (mediaPlayer == it) mediaPlayer = null
                                audioCompletionSignal?.complete(Unit)
                            }
                            setOnErrorListener { mp2, _, _ ->
                                mp2.release()
                                if (mediaPlayer == mp2) mediaPlayer = null
                                audioCompletionSignal?.complete(Unit)
                                true
                            }
                        }
                    }
                    // 等待音频播放完成（支持取消）
                    audioCompletionSignal?.await()
                } catch (e: Exception) {
                    Log.e("BedtimeStoryVM", "播放失败", e)
                }

                // 如果已停止，退出
                if (!_isPlaying.value) break

                // 段间停顿
                if (i < segs.size - 1) {
                    try {
                        delay(segment.pauseAfterMs)
                    } catch (_: Exception) { break }
                }
                i++
            }
            _isPlaying.value = false
            _currentSegmentIndex.value = -1
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
        try {
            mediaPlayer?.pause()
        } catch (_: Exception) {}
    }

    fun resumePlayback() {
        val mp = mediaPlayer
        if (mp != null) {
            try {
                _isPlaying.value = true
                mp.start()
                return
            } catch (_: Exception) {}
        }
        // 没有暂停中的播放器，从当前段落重新开始
        _isPlaying.value = true
        startPlayback()
    }

    fun stopPlayback() {
        _isPlaying.value = false
        _currentSegmentIndex.value = -1
        playbackJob?.cancel()
        playbackJob = null
        audioCompletionSignal?.complete(Unit)
        audioCompletionSignal = null
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        // 取消所有预生成任务
        preloadJobs.forEach { it.cancel() }
        preloadJobs.clear()
        // 清理临时音频文件（已播放的和预加载的）
        audioFiles.forEach { it.delete() }
        audioFiles.clear()
        preloadedAudios.values.forEach { it.delete() }
        preloadedAudios.clear()
        // savedAudios 是持久化文件，不删除
    }

    fun togglePlayPause() {
        if (_isPlaying.value) {
            pausePlayback()
        } else {
            if (_currentSegmentIndex.value >= 0) resumePlayback() else startPlayback()
        }
    }

    // ===== 语速调节 =====
    fun setPlaySpeed(speed: Float) {
        _playSpeed.value = speed
        // 如果正在播放，MediaPlayer 的播放速率需要在播放时设置
    }

    fun cyclePlaySpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val current = _playSpeed.value
        val nextIndex = (speeds.indexOfFirst { it >= current } + 1) % speeds.size
        _playSpeed.value = speeds[nextIndex]
    }

    // ===== 定时关闭 =====
    fun setTimer(minutes: Int?) {
        _timerMinutes.value = minutes
        timerJob?.cancel()
        if (minutes != null && minutes > 0) {
            timerJob = viewModelScope.launch {
                delay(minutes * 60 * 1000L)
                stopPlayback()
                _message.emit("定时关闭：故事播放已结束，晚安好梦")
                _timerMinutes.value = null
            }
        }
    }

    // ===== 清理 =====
    override fun onCleared() {
        super.onCleared()
        stopPlayback()
        timerJob?.cancel()
    }

    // ===== ViewModel Factory =====
    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(BedtimeStoryViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return BedtimeStoryViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
