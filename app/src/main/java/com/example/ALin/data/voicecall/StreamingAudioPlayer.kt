package com.example.ALin.data.voicecall

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.*
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 流式音频播放器
 * 使用 AudioTrack 实现低延迟 PCM 音频播放
 * 支持队列式 chunk 播放，适用于 TTS 流式输出场景
 */
class StreamingAudioPlayer {
    companion object {
        private const val TAG = "StreamingAudioPlayer"
        private const val SAMPLE_RATE = 24000 // CosyVoice 输出采样率
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_OUT_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    private var audioTrack: AudioTrack? = null
    private val audioQueue = ConcurrentLinkedQueue<ByteArray>()
    private val isPlaying = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)
    private var playJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // 回调
    var onPlaybackStarted: (() -> Unit)? = null
    var onPlaybackFinished: (() -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    /**
     * 初始化 AudioTrack
     */
    private fun initAudioTrack(): AudioTrack {
        val bufferSize = AudioTrack.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val audioFormat = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(CHANNEL_CONFIG)
            .setEncoding(AUDIO_FORMAT)
            .build()

        return AudioTrack.Builder()
            .setAudioAttributes(audioAttributes)
            .setAudioFormat(audioFormat)
            .setBufferSizeInBytes(bufferSize * 2) // 双缓冲
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    /**
     * 添加音频 chunk 到播放队列
     */
    fun enqueue(audioChunk: ByteArray) {
        audioQueue.add(audioChunk)
        if (!isPlaying.get() && !isPaused.get()) {
            startPlayback()
        }
    }

    /**
     * 播放音频文件（用于非流式场景）
     */
    fun playFile(file: File) {
        scope.launch {
            try {
                val inputStream = FileInputStream(file)
                val buffer = ByteArray(4096)
                var bytesRead: Int

                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    if (bytesRead > 0) {
                        enqueue(buffer.copyOf(bytesRead))
                    }
                }

                inputStream.close()
            } catch (e: Exception) {
                Log.e(TAG, "Error playing file", e)
                onError?.invoke(e.message ?: "播放失败")
            }
        }
    }

    /**
     * 开始播放
     */
    private fun startPlayback() {
        if (isPlaying.compareAndSet(false, true)) {
            playJob = scope.launch {
                try {
                    audioTrack = initAudioTrack()
                    audioTrack?.play()
                    onPlaybackStarted?.invoke()

                    while (isPlaying.get() || audioQueue.isNotEmpty()) {
                        if (isPaused.get()) {
                            delay(50)
                            continue
                        }

                        val chunk = audioQueue.poll()
                        if (chunk != null) {
                            audioTrack?.write(chunk, 0, chunk.size)
                        } else {
                            if (isPlaying.get()) {
                                delay(10) // 等待更多数据
                            } else {
                                break // 播放完成
                            }
                        }
                    }

                    // 等待最后的数据播放完成
                    delay(100)
                    stopInternal()
                    onPlaybackFinished?.invoke()
                } catch (e: Exception) {
                    Log.e(TAG, "Playback error", e)
                    onError?.invoke(e.message ?: "播放错误")
                    stopInternal()
                }
            }
        }
    }

    /**
     * 暂停播放
     */
    fun pause() {
        isPaused.set(true)
        audioTrack?.pause()
    }

    /**
     * 恢复播放
     */
    fun resume() {
        isPaused.set(false)
        audioTrack?.play()
    }

    /**
     * 停止播放
     */
    fun stop() {
        isPlaying.set(false)
        audioQueue.clear()
        playJob?.cancel()
        stopInternal()
    }

    private fun stopInternal() {
        try {
            audioTrack?.stop()
            audioTrack?.release()
            audioTrack = null
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping AudioTrack", e)
        }
    }

    /**
     * 是否正在播放
     */
    fun isActive(): Boolean = isPlaying.get() || audioQueue.isNotEmpty()

    /**
     * 释放资源
     */
    fun release() {
        stop()
        scope.cancel()
    }
}
