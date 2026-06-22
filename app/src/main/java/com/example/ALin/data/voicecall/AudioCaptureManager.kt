package com.example.ALin.data.voicecall

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 音频采集管理器
 * 负责从麦克风采集 PCM 音频数据并分发给 VAD 处理
 */
class AudioCaptureManager(private val context: Context) {

    companion object {
        private const val TAG = "AudioCaptureManager"

        fun shortToFloat(input: ShortArray): FloatArray {
            return FloatArray(input.size) { i ->
                input[i].toFloat() / 32768.0f
            }
        }

        fun floatToShort(input: FloatArray): ShortArray {
            return ShortArray(input.size) { i ->
                (input[i] * 32768.0f).toInt().coerceIn(-32768, 32767).toShort()
            }
        }

        fun bytesToShort(bytes: ByteArray): ShortArray {
            val shorts = ShortArray(bytes.size / 2)
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
            return shorts
        }
    }

    private var audioRecord: AudioRecord? = null
    private var captureJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // 音频数据流
    private val _audioFlow = MutableSharedFlow<ShortArray>(replay = 0, extraBufferCapacity = 64)
    val audioFlow: SharedFlow<ShortArray> = _audioFlow.asSharedFlow()

    // 状态
    private val _isRecording = MutableSharedFlow<Boolean>(replay = 1)
    val isRecording: SharedFlow<Boolean> = _isRecording.asSharedFlow()

    // 缓冲区大小
    val bufferSize: Int by lazy {
        val minSize = AudioRecord.getMinBufferSize(
            VoiceCallConfig.SAMPLE_RATE,
            VoiceCallConfig.CHANNEL_CONFIG,
            VoiceCallConfig.AUDIO_FORMAT
        )
        // 确保缓冲区足够大
        maxOf(minSize, VoiceCallConfig.SAMPLE_RATE * VoiceCallConfig.BUFFER_SIZE_MS / 1000 * 2)
    }

    /**
     * 检查是否有录音权限
     */
    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * 开始录音
     */
    fun startRecording() {
        if (!hasPermission()) {
            Log.e(TAG, "No RECORD_AUDIO permission")
            return
        }

        if (audioRecord != null) {
            Log.w(TAG, "Already recording")
            return
        }

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                VoiceCallConfig.SAMPLE_RATE,
                VoiceCallConfig.CHANNEL_CONFIG,
                VoiceCallConfig.AUDIO_FORMAT,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord initialization failed")
                audioRecord?.release()
                audioRecord = null
                return
            }

            audioRecord?.startRecording()
            _isRecording.tryEmit(true)

            // 启动采集协程
            captureJob = scope.launch {
                val buffer = ShortArray(VoiceCallConfig.VAD_WINDOW_SIZE)
                Log.d(TAG, "Recording started, buffer size: ${buffer.size}")

                while (isActive && audioRecord != null) {
                    val readSize = audioRecord?.read(buffer, 0, buffer.size) ?: -1
                    if (readSize > 0) {
                        val frame = if (readSize == buffer.size) {
                            buffer.copyOf()
                        } else {
                            buffer.copyOf(readSize)
                        }
                        _audioFlow.emit(frame)
                    } else if (readSize < 0) {
                        Log.e(TAG, "AudioRecord read error: $readSize")
                        break
                    }
                }

                Log.d(TAG, "Recording loop ended")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            release()
        }
    }

    /**
     * 停止录音
     */
    fun stopRecording() {
        captureJob?.cancel()
        captureJob = null

        try {
            audioRecord?.stop()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping AudioRecord", e)
        }

        audioRecord?.release()
        audioRecord = null

        _isRecording.tryEmit(false)
        Log.d(TAG, "Recording stopped")
    }

    /**
     * 释放资源
     */
    fun release() {
        stopRecording()
        scope.cancel()
    }
}
