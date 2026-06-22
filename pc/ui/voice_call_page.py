"""PC 端本地语音通话页面

依赖:
  - PyQt6
  - pygame (语音播放)
  - speech_recognition (Google 在线回退, 可选)
  - vosk (本地离线 ASR, 可选但推荐)
  - pyaudio (麦克风采集)

ASR 引擎优先级: vosk → faster-whisper → google (在线)
TTS 使用用户在 TTS 设置中配置的 provider.
"""

import sys
import os
import time
import json
import tempfile
import threading
import math

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QPushButton,
    QFrame, QGraphicsDropShadowEffect, QSizePolicy, QMessageBox,
)
from PyQt6.QtCore import Qt, QThread, pyqtSignal, QTimer
from PyQt6.QtGui import (
    QFont, QColor, QPainter, QBrush, QPen, QLinearGradient,
)

from config import ConfigManager
from api_client import AlinApiClient
from tts_client import TtsClient
from local_model_manager import LocalModelManager
from local_asr_engine import LocalAsrEngine
from ui.styles import COLORS


_CALL_STATES = {
    "IDLE": 0,
    "LISTENING": 1,
    "THINKING": 2,
    "SPEAKING": 3,
}

_STATE_LABELS = {
    _CALL_STATES["IDLE"]: "等待开始",
    _CALL_STATES["LISTENING"]: "正在聆听...",
    _CALL_STATES["THINKING"]: "AI思考中...",
    _CALL_STATES["SPEAKING"]: "AI回复中...",
}

# 各 Python 包是否安装
_HAS_SPEECH = False
try:
    import speech_recognition as sr  # noqa
    _HAS_SPEECH = True
except ImportError:
    pass

_HAS_VOSK = False
try:
    import vosk  # noqa
    _HAS_VOSK = True
except ImportError:
    pass

_HAS_PYAUDIO = False
try:
    import pyaudio  # noqa
    _HAS_PYAUDIO = True
except ImportError:
    pass

_HAS_PYGAME = False
try:
    import pygame  # noqa
    _HAS_PYGAME = True
except ImportError:
    pass


# ================================================================
# 依赖检测与安装引导
# ================================================================
def get_missing_deps() -> list[str]:
    """返回语音通话所需的缺失依赖。"""
    missing = []
    if not _HAS_PYAUDIO:
        missing.append("pyaudio")
    if not _HAS_PYGAME:
        missing.append("pygame")
    if not _HAS_VOSK and not _HAS_SPEECH:
        missing.append("vosk  (或 SpeechRecognition)")
    return missing


def show_install_guide(parent=None):
    """弹出依赖安装指引对话框。"""
    missing = get_missing_deps()
    if not missing:
        return

    text = (
        "🔧 本地语音通话需要以下 Python 包:\n\n"
        "  • pyaudio  — 麦克风采集\n"
        "  • pygame   — 语音播放\n"
        "  • vosk     — 离线中文识别（推荐）\n"
        "  • speech_recognition — 在线识别回退\n\n"
        "缺失的包: " + ", ".join(missing) + "\n\n"
        "请在项目根目录的 venv 中执行:\n\n"
        "    pip install pyaudio pygame vosk\n"
        "    pip install SpeechRecognition\n\n"
        "Windows 安装 pyaudio 经常失败, 推荐:\n"
        "    pip install pipwin\n"
        "    pipwin install pyaudio\n\n"
        "macOS 可能需要先:\n"
        "    brew install portaudio\n\n"
        "国内用户若下载慢可使用清华源:\n"
        "    pip install -i https://pypi.tuna.tsinghua.edu.cn/simple vosk"
    )
    if parent:
        QMessageBox.information(parent, "本地语音通话依赖", text)
    else:
        print(text)


# ================================================================
# 识别线程：通用，根据可用引擎自动选择
# ================================================================
class _RecognizeThread(QThread):
    text_recognized = pyqtSignal(str)
    listening_started = pyqtSignal()
    error_occurred = pyqtSignal(str)

    def __init__(self, parent=None, engine: str = "auto"):
        super().__init__(parent)
        self._running = False
        self._engine_kind = engine
        self._asr_engine = None
        self._audio_chunks: list[bytes] = []
        self._sample_rate = 16000

    def set_audio_data(self, pcm_chunks: list[bytes], sample_rate: int):
        self._audio_chunks = pcm_chunks
        self._sample_rate = sample_rate

    def run(self):
        self._running = True
        try:
            self.listening_started.emit()

            if self._engine_kind == "auto":
                self._asr_engine = LocalAsrEngine.create(
                    prefer=["vosk", "whisper", "google"]
                )
            else:
                self._asr_engine = LocalAsrEngine.create(
                    prefer=[self._engine_kind]
                )

            if self._asr_engine is None:
                self.error_occurred.emit(
                    "未找到可用的语音识别引擎，请先安装 vosk 或 SpeechRecognition"
                )
                return

            if not self._audio_chunks:
                self.error_occurred.emit("未采集到音频")
                return

            audio_bytes = b"".join(self._audio_chunks)

            # Vosk / Google 接受原始 PCM 16k mono
            if isinstance(self._asr_engine, LocalAsrEngine):
                # 工厂方法返回的实际是底层实例
                pass

            from local_asr_engine import VoskAsrEngine, WhisperAsrEngine, GoogleAsrEngine
            if isinstance(self._asr_engine, (VoskAsrEngine, GoogleAsrEngine)):
                text = self._asr_engine.recognize(audio_bytes, self._sample_rate)
            elif isinstance(self._asr_engine, WhisperAsrEngine):
                text = self._asr_engine.recognize(audio_bytes, self._sample_rate)
            else:
                text = self._asr_engine.recognize(audio_bytes, self._sample_rate)

            if self._running and text:
                self.text_recognized.emit(text)
            elif self._running:
                self.error_occurred.emit("未能识别出有效内容")
        except Exception as e:
            if self._running:
                self.error_occurred.emit(str(e))


class _MicRecordThread(QThread):
    """使用 pyaudio 直接录制音频, 按块回调。"""
    chunk_ready = pyqtSignal(bytes)
    error_occurred = pyqtSignal(str)
    recording_started = pyqtSignal()
    recording_stopped = pyqtSignal()

    def __init__(self, parent=None, sample_rate: int = 16000, chunk_size: int = 4000):
        super().__init__(parent)
        self._running = False
        self._sample_rate = sample_rate
        self._chunk_size = chunk_size
        self._silence_timeout = 1.5  # 秒
        self._max_record = 15  # 秒
        self._energy_threshold = 500

    def set_energy_threshold(self, threshold: int):
        self._energy_threshold = threshold

    def run(self):
        if not _HAS_PYAUDIO:
            self.error_occurred.emit("未安装 pyaudio，无法录制麦克风")
            return
        import pyaudio
        import struct

        self._running = True
        audio = pyaudio.PyAudio()
        stream = None
        try:
            stream = audio.open(
                format=pyaudio.paInt16,
                channels=1,
                rate=self._sample_rate,
                input=True,
                frames_per_buffer=self._chunk_size,
            )
            self.recording_started.emit()
            last_sound_time = time.time()
            start_time = time.time()
            while self._running:
                data = stream.read(self._chunk_size, exception_on_overflow=False)
                # 计算能量
                samples = struct.unpack("<" + "h" * (len(data) // 2), data)
                energy = sum(abs(s) for s in samples) // max(len(samples), 1)
                now = time.time()
                if energy > self._energy_threshold:
                    last_sound_time = now
                self.chunk_ready.emit(data)
                if now - last_sound_time > self._silence_timeout:
                    break
                if now - start_time > self._max_record:
                    break
        except Exception as e:
            self.error_occurred.emit(f"录音失败: {e}")
        finally:
            if stream:
                try:
                    stream.stop_stream()
                    stream.close()
                except Exception:
                    pass
            try:
                audio.terminate()
            except Exception:
                pass
            self.recording_stopped.emit()

    def stop(self):
        self._running = False


class _TtsThread(QThread):
    audio_ready = pyqtSignal(str)
    error_occurred = pyqtSignal(str)

    def __init__(self, tts_client: TtsClient, text: str, parent=None):
        super().__init__(parent)
        self._tts_client = tts_client
        self._text = text

    def run(self):
        try:
            path = self._tts_client.generate_speech(self._text)
            if path:
                self.audio_ready.emit(path)
            else:
                self.error_occurred.emit("TTS 生成失败")
        except Exception as e:
            self.error_occurred.emit(str(e))


class _ChatThread(QThread):
    response_ready = pyqtSignal(str)
    error_occurred = pyqtSignal(str)

    def __init__(
        self,
        messages: list,
        provider: dict,
        parent=None,
    ):
        super().__init__(parent)
        self._messages = messages
        self._provider = provider

    def run(self):
        try:
            import requests as _req

            base_url = self._provider.get("base_url", "").rstrip("/")
            api_key = self._provider.get("api_key", "")
            model = self._provider.get("model", "gpt-4")

            if not base_url or not api_key:
                self.error_occurred.emit("请先在设置中配置 AI 模型")
                return

            url = f"{base_url}/v1/chat/completions"
            headers = {
                "Authorization": f"Bearer {api_key}",
                "Content-Type": "application/json",
            }
            body = {
                "model": model,
                "messages": self._messages,
                "stream": False,
            }

            resp = _req.post(url, headers=headers, json=body, timeout=60)
            resp.raise_for_status()
            data = resp.json()
            content = data["choices"][0]["message"]["content"]
            self.response_ready.emit(content)
        except Exception as e:
            self.error_occurred.emit(str(e))


class _PlaybackThread(QThread):
    playback_finished = pyqtSignal()

    def __init__(self, audio_path: str, parent=None):
        super().__init__(parent)
        self._audio_path = audio_path
        self._running = False

    def run(self):
        self._running = True
        if _HAS_PYGAME:
            self._play_pygame()
        else:
            self._play_winsound()

    def _play_pygame(self):
        try:
            if not pygame.mixer.get_init():
                pygame.mixer.init()
            pygame.mixer.music.load(self._audio_path)
            pygame.mixer.music.play()
            while pygame.mixer.music.get_busy() and self._running:
                time.sleep(0.1)
            pygame.mixer.music.stop()
        except Exception as e:
            print(f"[VoiceCall] pygame playback error: {e}")
        finally:
            if self._running:
                self.playback_finished.emit()

    def _play_winsound(self):
        try:
            import winsound
            winsound.PlaySound(self._audio_path, winsound.SND_FILENAME)
        except Exception as e:
            print(f"[VoiceCall] winsound playback error: {e}")
        finally:
            if self._running:
                self.playback_finished.emit()

    def stop(self):
        self._running = False
        if _HAS_PYGAME:
            try:
                if pygame.mixer.get_init() and pygame.mixer.music.get_busy():
                    pygame.mixer.music.stop()
            except Exception:
                pass
        self.terminate()


class _WaveformWidget(QWidget):
    def __init__(self, parent=None):
        super().__init__(parent)
        self._phase = 0.0
        self._amplitude = 0.0
        self._target_amplitude = 0.0
        self._active = False
        self.setMinimumHeight(60)
        self._timer = QTimer(self)
        self._timer.timeout.connect(self._tick)
        self._timer.start(33)

    def set_active(self, active: bool):
        self._active = active
        self._target_amplitude = 1.0 if active else 0.0
        self.update()

    def _tick(self):
        self._phase += 0.15
        diff = self._target_amplitude - self._amplitude
        self._amplitude += diff * 0.12
        if abs(self._amplitude) < 0.005 and not self._active:
            self._amplitude = 0.0
        self.update()

    def paintEvent(self, event):
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        w = self.width()
        h = self.height()
        mid_y = h / 2

        gradient = QLinearGradient(0, 0, w, 0)
        gradient.setColorAt(0.0, QColor(COLORS["primary"]))
        gradient.setColorAt(0.5, QColor(COLORS["accent"]))
        gradient.setColorAt(1.0, QColor(COLORS["secondary"]))

        pen = QPen(QBrush(gradient), 2.5)
        pen.setCapStyle(Qt.PenCapStyle.RoundCap)
        painter.setPen(pen)

        points = []
        num_points = w
        base_amp = self._amplitude * mid_y * 0.6
        for i in range(num_points):
            x = i
            norm = i / max(w, 1)
            envelope = math.sin(norm * math.pi)
            y = mid_y + base_amp * envelope * math.sin(
                self._phase + norm * 8.0
            )
            points.append((x, y))

        for i in range(len(points) - 1):
            painter.drawLine(
                int(points[i][0]), int(points[i][1]),
                int(points[i + 1][0]), int(points[i + 1][1]),
            )
        painter.end()


class VoiceCallPage(QWidget):
    call_ended = pyqtSignal()
    navigate_back = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._api_client = AlinApiClient()
        self._state = _CALL_STATES["IDLE"]
        self._muted = False
        self._speaker_on = True
        self._call_seconds = 0
        self._messages = []
        self._system_prompt = (
            "你是ALin，一个温柔体贴的AI伴侣。"
            "用温暖、亲切的语气回复用户。"
            "回复要简洁自然，适合语音朗读，不要使用markdown格式。"
        )
        self._char_name = "ALin"

        self._mic_thread: _MicRecordThread | None = None
        self._recognize_thread: _RecognizeThread | None = None
        self._tts_thread: _TtsThread | None = None
        self._chat_thread: _ChatThread | None = None
        self._playback_thread: _PlaybackThread | None = None
        self._audio_chunks: list[bytes] = []

        self._duration_timer = QTimer(self)
        self._duration_timer.timeout.connect(self._update_duration)

        self._init_ui()
        self._load_character()
        self._show_initial_state_hint()

    def _show_initial_state_hint(self):
        """根据当前已安装依赖, 提示用户如何启用。"""
        engines = LocalAsrEngine.get_available_engines()
        model_mgr = LocalModelManager()
        vosk_path = None
        for mid in ("vosk-zh-cn-small", "vosk-zh-cn-big"):
            p = model_mgr.get_installed_path(mid)
            if p:
                vosk_path = p
                break

        msg_parts = []
        if not _HAS_PYAUDIO:
            msg_parts.append("⚠️ 缺少 pyaudio, 无法使用麦克风")
        if not _HAS_PYGAME:
            msg_parts.append("⚠️ 缺少 pygame, 无法播放回复")
        if not _HAS_VOSK and not _HAS_SPEECH:
            msg_parts.append("⚠️ 未检测到 vosk / SpeechRecognition, 无法识别语音")
        elif _HAS_VOSK and not vosk_path:
            msg_parts.append("ℹ️ 已安装 vosk 但未下载模型, 请到「本地模型」下载")

        if not msg_parts and _HAS_VOSK and vosk_path:
            self._user_text_label.setText(
                f"✅ 已就绪 (Vosk 模型: {os.path.basename(vosk_path)})"
            )
            self._state_label.setText("准备就绪")
            self._state_label.setStyleSheet(
                f"color: {COLORS['success']}; background: transparent;"
            )
        elif not msg_parts:
            self._user_text_label.setText("点击下方按钮开始通话")

        if msg_parts:
            self._user_text_label.setText("\n".join(msg_parts))

    def _load_character(self):
        characters_json = self.config.get_value("characters/list", "[]")
        try:
            characters = json.loads(characters_json)
        except (json.JSONDecodeError, TypeError):
            characters = []
        active = next((c for c in characters if c.get("is_active")), None)
        if active:
            self._char_name = active.get("name", "ALin")
            sp = active.get("system_prompt", "")
            if sp:
                self._system_prompt = sp
        self._update_avatar_text()

    def _update_avatar_text(self):
        text = self._char_name[:2] if self._char_name else "AI"
        self._avatar_label.setText(text)

    def _init_ui(self):
        root = QVBoxLayout(self)
        root.setContentsMargins(0, 0, 0, 0)
        root.setSpacing(0)

        top_bar = QFrame()
        top_bar.setFixedHeight(56)
        top_bar.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS['glass_bg']};
                border-bottom: 1px solid {COLORS['border']};
                backdrop-filter: blur(16px);
            }}
        """)
        top_layout = QHBoxLayout(top_bar)
        top_layout.setContentsMargins(16, 0, 16, 0)

        back_btn = QPushButton("←")
        back_btn.setFixedSize(36, 36)
        back_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        back_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS['text_secondary']};
                border: none;
                border-radius: 18px;
                font-size: 18px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS['surface_hover']};
            }}
        """)
        back_btn.clicked.connect(self._on_back)
        top_layout.addWidget(back_btn)

        title_label = QLabel("语音通话")
        title_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        title_label.setStyleSheet(
            f"color: {COLORS['text']}; background: transparent;"
        )
        top_layout.addWidget(title_label)
        top_layout.addStretch()

        # 添加帮助按钮
        help_btn = QPushButton("?")
        help_btn.setFixedSize(32, 32)
        help_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        help_btn.setToolTip("查看依赖与本地部署说明")
        help_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["primary"]};
                color: white;
                border: none;
                border-radius: 16px;
                font-size: 14px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["accent"]};
            }}
        """)
        help_btn.clicked.connect(self._on_help)
        top_layout.addWidget(help_btn)

        self._duration_label = QLabel("00:00")
        self._duration_label.setFont(QFont("Consolas", 14))
        self._duration_label.setStyleSheet(
            f"color: {COLORS['text_secondary']}; background: transparent;"
        )
        self._duration_label.setContentsMargins(12, 0, 0, 0)
        top_layout.addWidget(self._duration_label)

        root.addWidget(top_bar)

        center_container = QWidget()
        center_container.setStyleSheet(
            f"background-color: {COLORS['bg']};"
        )
        center_layout = QVBoxLayout(center_container)
        center_layout.setContentsMargins(0, 20, 0, 0)
        center_layout.setSpacing(12)
        center_layout.setAlignment(Qt.AlignmentFlag.AlignHCenter)

        self._glow_frame = QFrame()
        self._glow_frame.setFixedSize(140, 140)
        self._glow_frame.setStyleSheet("""
            QFrame {
                background-color: transparent;
            }
        """)
        glow_layout = QVBoxLayout(self._glow_frame)
        glow_layout.setContentsMargins(0, 0, 0, 0)
        glow_layout.setAlignment(Qt.AlignmentFlag.AlignCenter)

        self._avatar_label = QLabel("AI")
        self._avatar_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._avatar_label.setFixedSize(120, 120)
        self._avatar_label.setFont(
            QFont("Microsoft YaHei UI", 36, QFont.Weight.Bold)
        )
        self._avatar_label.setStyleSheet(f"""
            QLabel {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                color: white;
                border-radius: 60px;
            }}
        """)
        glow_layout.addWidget(
            self._avatar_label, alignment=Qt.AlignmentFlag.AlignCenter
        )

        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(40)
        shadow.setOffset(0, 0)
        shadow.setColor(QColor(COLORS["primary"]))
        self._glow_frame.setGraphicsEffect(shadow)

        center_layout.addWidget(
            self._glow_frame, alignment=Qt.AlignmentFlag.AlignHCenter
        )

        self._char_name_label = QLabel(self._char_name)
        self._char_name_label.setFont(
            QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold)
        )
        self._char_name_label.setStyleSheet(
            f"color: {COLORS['text']}; background: transparent;"
        )
        self._char_name_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        center_layout.addWidget(self._char_name_label)

        self._state_label = QLabel(_STATE_LABELS[_CALL_STATES["IDLE"]])
        self._state_label.setFont(QFont("Microsoft YaHei UI", 13))
        self._state_label.setStyleSheet(
            f"color: {COLORS['primary']}; background: transparent;"
        )
        self._state_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        center_layout.addWidget(self._state_label)

        self._waveform = _WaveformWidget()
        self._waveform.setFixedHeight(60)
        self._waveform.setFixedWidth(360)
        center_layout.addWidget(
            self._waveform, alignment=Qt.AlignmentFlag.AlignHCenter
        )

        self._subtitle_frame = QFrame()
        self._subtitle_frame.setFixedWidth(420)
        self._subtitle_frame.setMinimumHeight(80)
        self._subtitle_frame.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS['glass_bg']};
                border: 1px solid {COLORS['border']};
                border-radius: 16px;
                padding: 12px;
            }}
        """)
        sub_layout = QVBoxLayout(self._subtitle_frame)
        sub_layout.setSpacing(6)
        sub_layout.setContentsMargins(18, 12, 18, 12)

        self._user_text_label = QLabel("")
        self._user_text_label.setWordWrap(True)
        self._user_text_label.setFont(QFont("Microsoft YaHei UI", 13))
        self._user_text_label.setStyleSheet(
            f"color: {COLORS['text']}; background: transparent;"
        )
        self._user_text_label.setAlignment(Qt.AlignmentFlag.AlignLeft)
        sub_layout.addWidget(self._user_text_label)

        separator = QFrame()
        separator.setFrameShape(QFrame.Shape.HLine)
        separator.setStyleSheet("color: #E0E0E0; max-height: 1px;")
        sub_layout.addWidget(separator)

        self._ai_text_label = QLabel("")
        self._ai_text_label.setWordWrap(True)
        self._ai_text_label.setFont(QFont("Microsoft YaHei UI", 13))
        self._ai_text_label.setStyleSheet(
            f"color: {COLORS['text_secondary']}; background: transparent;"
        )
        self._ai_text_label.setAlignment(Qt.AlignmentFlag.AlignLeft)
        sub_layout.addWidget(self._ai_text_label)

        center_layout.addWidget(
            self._subtitle_frame, alignment=Qt.AlignmentFlag.AlignHCenter
        )
        center_layout.addStretch()

        self._call_btn = QPushButton("📞  开始通话")
        self._call_btn.setFixedSize(200, 56)
        self._call_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._call_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["success"]}, stop:1 #059669);
                color: white;
                border: none;
                border-radius: 28px;
                font-size: 18px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #059669, stop:1 #047857);
            }}
            QPushButton:disabled {{
                background-color: #C4C9D4;
            }}
        """)
        self._call_btn.clicked.connect(self._toggle_call)
        center_layout.addWidget(self._call_btn, alignment=Qt.AlignmentFlag.AlignHCenter)

        center_layout.addStretch()

        root.addWidget(center_container, 1)

        controls_bar = QFrame()
        controls_bar.setFixedHeight(90)
        controls_bar.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS['glass_bg']};
                border-top: 1px solid {COLORS['border']};
                backdrop-filter: blur(16px);
            }}
        """)
        controls_layout = QHBoxLayout(controls_bar)
        controls_layout.setContentsMargins(40, 12, 40, 12)
        controls_layout.setSpacing(0)

        self._mute_btn = self._make_control_button("🎤", "静音", 56)
        self._mute_btn.clicked.connect(self._toggle_mute)
        controls_layout.addWidget(
            self._mute_btn, alignment=Qt.AlignmentFlag.AlignCenter
        )

        self._hangup_btn = QPushButton("📞")
        self._hangup_btn.setFixedSize(70, 70)
        self._hangup_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._hangup_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["error"]};
                color: white;
                border: none;
                border-radius: 35px;
                font-size: 28px;
            }}
            QPushButton:hover {{
                background-color: #DC2626;
            }}
        """)
        self._hangup_btn.setToolTip("挂断")
        self._hangup_btn.clicked.connect(self._hangup)
        controls_layout.addWidget(
            self._hangup_btn, alignment=Qt.AlignmentFlag.AlignCenter
        )

        self._speaker_btn = self._make_control_button("🔊", "扬声器", 56)
        self._speaker_btn.clicked.connect(self._toggle_speaker)
        controls_layout.addWidget(
            self._speaker_btn, alignment=Qt.AlignmentFlag.AlignCenter
        )

        root.addWidget(controls_bar)

    def _make_control_button(self, icon: str, tooltip: str, size: int) -> QPushButton:
        btn = QPushButton(icon)
        btn.setFixedSize(size, size)
        btn.setCursor(Qt.CursorShape.PointingHandCursor)
        btn.setToolTip(tooltip)
        btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS['surface']};
                color: {COLORS['text']};
                border: 1px solid {COLORS['border']};
                border-radius: {size // 2}px;
                font-size: 22px;
            }}
            QPushButton:hover {{
                background-color: {COLORS['surface_hover']};
                border-color: {COLORS['primary']};
            }}
        """)
        return btn

    def _on_help(self):
        show_install_guide(self)

    def _set_state(self, state: int):
        self._state = state
        self._state_label.setText(_STATE_LABELS.get(state, ""))
        self._state_label.setStyleSheet(
            f"color: {COLORS['primary']}; background: transparent;"
        )
        is_active = state in (_CALL_STATES["LISTENING"], _CALL_STATES["SPEAKING"])
        self._waveform.set_active(is_active)

        if state == _CALL_STATES["LISTENING"]:
            shadow_color = QColor(COLORS["success"])
        elif state == _CALL_STATES["THINKING"]:
            shadow_color = QColor(COLORS["warning"])
        elif state == _CALL_STATES["SPEAKING"]:
            shadow_color = QColor(COLORS["accent"])
        else:
            shadow_color = QColor(COLORS["primary"])

        effect = self._glow_frame.graphicsEffect()
        if effect:
            effect.setColor(shadow_color)

    def _update_duration(self):
        self._call_seconds += 1
        mins = self._call_seconds // 60
        secs = self._call_seconds % 60
        self._duration_label.setText(f"{mins:02d}:{secs:02d}")

    def start_call(self):
        if self._state != _CALL_STATES["IDLE"]:
            return
        # 预检依赖
        missing = get_missing_deps()
        if missing:
            self._user_text_label.setText(
                f"⚠️ 缺少依赖: {', '.join(missing)}\n点击右上角 ? 查看安装方法"
            )
            self._state_label.setText("依赖未就绪")
            self._state_label.setStyleSheet(
                f"color: {COLORS['error']}; background: transparent;"
            )
            return

        self._call_seconds = 0
        self._duration_label.setText("00:00")
        self._duration_timer.start(1000)
        self._messages.clear()
        self._user_text_label.setText("")
        self._ai_text_label.setText("")
        self._start_listening()

    def _start_listening(self):
        if self._muted:
            QTimer.singleShot(500, self._start_listening)
            return
        if not _HAS_PYAUDIO:
            self._user_text_label.setText("⚠️ 缺少 pyaudio, 点击右上角 ? 安装")
            return

        self._set_state(_CALL_STATES["LISTENING"])
        self._user_text_label.setText("正在听您说话...")
        self._ai_text_label.setText("")
        self._audio_chunks = []

        # 直接录制并收集
        self._mic_thread = _MicRecordThread(self)
        self._mic_thread.chunk_ready.connect(self._on_mic_chunk)
        self._mic_thread.recording_stopped.connect(self._on_mic_stopped)
        self._mic_thread.error_occurred.connect(self._on_recognize_error)
        self._mic_thread.start()

    def _on_mic_chunk(self, data: bytes):
        if self._state == _CALL_STATES["LISTENING"]:
            self._audio_chunks.append(data)

    def _on_mic_stopped(self):
        if self._state != _CALL_STATES["LISTENING"]:
            return
        if not self._audio_chunks:
            self._user_text_label.setText("未检测到语音，请再试一次")
            QTimer.singleShot(1500, self._start_listening)
            return
        # 启动识别
        self._recognize_thread = _RecognizeThread(self, engine="auto")
        self._recognize_thread.text_recognized.connect(self._on_text_recognized)
        self._recognize_thread.error_occurred.connect(self._on_recognize_error)
        self._recognize_thread.set_audio_data(self._audio_chunks, 16000)
        self._recognize_thread.start()

    def _on_text_recognized(self, text: str):
        if not text:
            self._start_listening()
            return
        self._user_text_label.setText(f"🧑 {text}")
        self._messages.append({"role": "user", "content": text})
        self._send_to_ai()

    def _on_recognize_error(self, error: str):
        print(f"[VoiceCall] Recognize error: {error}")
        if "timeout" in error.lower() or "listening timed out" in error.lower():
            self._user_text_label.setText("没有检测到语音，请再试一次")
            QTimer.singleShot(1500, self._start_listening)
        else:
            self._user_text_label.setText(f"识别错误: {error}")
            QTimer.singleShot(2000, self._start_listening)

    def _send_to_ai(self):
        self._set_state(_CALL_STATES["THINKING"])
        self._ai_text_label.setText("思考中...")

        provider = self.config.get_current_ai_provider()
        api_messages = [{"role": "system", "content": self._system_prompt}]
        for msg in self._messages:
            api_messages.append(msg)

        self._chat_thread = _ChatThread(api_messages, provider, self)
        self._chat_thread.response_ready.connect(self._on_ai_response)
        self._chat_thread.error_occurred.connect(self._on_ai_error)
        self._chat_thread.start()

    def _on_ai_response(self, text: str):
        self._messages.append({"role": "assistant", "content": text})
        self._ai_text_label.setText(f"💬 {text}")
        self._generate_tts(text)

    def _on_ai_error(self, error: str):
        print(f"[VoiceCall] Chat error: {error}")
        self._ai_text_label.setText(f"AI出错: {error}")
        QTimer.singleShot(2000, self._start_listening)

    def _generate_tts(self, text: str):
        self._set_state(_CALL_STATES["SPEAKING"])
        tts_provider = self.config.get_tts_provider()
        provider_type = tts_provider.get("name", "openai")
        base_url = tts_provider.get("base_url", "")
        api_key = tts_provider.get("api_key", "")

        if not base_url or not api_key:
            self._ai_text_label.setText("⚠️ 请先在设置中配置 TTS 服务")
            QTimer.singleShot(2000, self._start_listening)
            return

        tts_client = TtsClient(
            provider_type=provider_type,
            base_url=base_url,
            api_key=api_key,
        )

        self._tts_thread = _TtsThread(tts_client, text, self)
        self._tts_thread.audio_ready.connect(self._play_audio)
        self._tts_thread.error_occurred.connect(self._on_tts_error)
        self._tts_thread.start()

    def _on_tts_error(self, error: str):
        print(f"[VoiceCall] TTS error: {error}")
        self._ai_text_label.setText("语音生成失败，继续聆听...")
        QTimer.singleShot(1500, self._start_listening)

    def _play_audio(self, audio_path: str):
        self._playback_thread = _PlaybackThread(audio_path, self)
        self._playback_thread.playback_finished.connect(self._on_playback_done)
        self._playback_thread.start()

    def _on_playback_done(self):
        QTimer.singleShot(300, self._start_listening)

    def _toggle_mute(self):
        self._muted = not self._muted
        if self._muted:
            self._mute_btn.setText("🔇")
            self._mute_btn.setStyleSheet(f"""
                QPushButton {{
                    background-color: #FFE0E0;
                    color: {COLORS["error"]};
                    border: none;
                    border-radius: 28px;
                    font-size: 22px;
                }}
                QPushButton:hover {{
                    background-color: #FFD0D0;
                }}
            """)
        else:
            self._mute_btn.setText("🎤")
            self._mute_btn.setStyleSheet(f"""
                QPushButton {{
                    background-color: #E0F5E8;
                    color: {COLORS["success"]};
                    border: none;
                    border-radius: 28px;
                    font-size: 22px;
                }}
                QPushButton:hover {{
                    background-color: #D0F0DA;
                }}
            """)

    def _toggle_speaker(self):
        self._speaker_on = not self._speaker_on
        if self._speaker_on:
            self._speaker_btn.setText("🔊")
        else:
            self._speaker_btn.setText("🔈")
        if _HAS_PYGAME:
            try:
                if not pygame.mixer.get_init():
                    pygame.mixer.init()
                vol = 1.0 if self._speaker_on else 0.0
                pygame.mixer.music.set_volume(vol)
            except Exception:
                pass

    def _hangup(self):
        self._duration_timer.stop()
        self._stop_all_threads()
        self._set_state(_CALL_STATES["IDLE"])
        self._waveform.set_active(False)
        self._call_btn.setText("📞  开始通话")
        self._call_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["success"]}, stop:1 #059669);
                color: white;
                border: none;
                border-radius: 28px;
                font-size: 18px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #059669, stop:1 #047857);
            }}
        """)
        self.call_ended.emit()

    def _toggle_call(self):
        if self._state == _CALL_STATES["IDLE"]:
            if not _HAS_PYAUDIO:
                self._user_text_label.setText("⚠️ 请先安装 pyaudio (点击右上角 ?)")
                return
            self._call_btn.setText("⏹  结束通话")
            self._call_btn.setStyleSheet(f"""
                QPushButton {{
                    background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                        stop:0 {COLORS["error"]}, stop:1 #DC2626);
                    color: white;
                    border: none;
                    border-radius: 28px;
                    font-size: 18px;
                    font-weight: bold;
                }}
                QPushButton:hover {{
                    background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                        stop:0 #DC2626, stop:1 #B91C1C);
                }}
            """)
            self.start_call()
        else:
            self._hangup()

    def _on_back(self):
        self._hangup()
        self.navigate_back.emit()

    def _stop_all_threads(self):
        if self._mic_thread and self._mic_thread.isRunning():
            self._mic_thread.stop()
            self._mic_thread.wait(2000)
        if self._recognize_thread and self._recognize_thread.isRunning():
            self._recognize_thread.terminate()
        if self._tts_thread and self._tts_thread.isRunning():
            self._tts_thread.terminate()
        if self._chat_thread and self._chat_thread.isRunning():
            self._chat_thread.terminate()
        if self._playback_thread and self._playback_thread.isRunning():
            self._playback_thread.stop()
            self._playback_thread.wait(2000)
        self._audio_chunks = []

    def showEvent(self, event):
        super().showEvent(event)
        self._update_avatar_text()
        self._char_name_label.setText(self._char_name)
        self._show_initial_state_hint()

    def hideEvent(self, event):
        super().hideEvent(event)
        self._hangup()
