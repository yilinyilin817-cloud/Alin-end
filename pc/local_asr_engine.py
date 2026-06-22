"""本地语音识别引擎集合 (PC 端)

按优先级尝试不同引擎:
  1. Vosk  (推荐, 离线, ~40-1300MB 模型可选)
  2. Faster-Whisper (可选, 离线, 高精度)
  3. SpeechRecognition + Google (在线回退)
  4. SpeechRecognition + Sphinx (在线识别率低)

API 统一为:
  engine = LocalAsrEngine.create(prefer=("vosk", "whisper", "google"))
  text = engine.recognize(audio_bytes, sample_rate=16000)
"""

import os
import json
import tempfile
import threading
from typing import Optional, List, Dict, Any


# ================================================================
# Vosk 离线引擎
# ================================================================
class VoskAsrEngine:
    """Vosk 离线语音识别引擎。

    需要先在 local_model_manager 中下载 vosk-zh-cn-small/big 等模型。
    """

    def __init__(self, model_path: str, sample_rate: int = 16000):
        self.model_path = model_path
        self.sample_rate = sample_rate
        self._model = None
        self._lock = threading.Lock()
        self._initialized = False

    def initialize(self) -> bool:
        if self._initialized:
            return True
        try:
            from vosk import Model, KaldiRecognizer, SetLogLevel
            SetLogLevel(-1)  # 抑制 INFO 日志
            self._model = Model(self.model_path)
            self._initialized = True
            return True
        except Exception as e:
            print(f"[VoskAsr] initialize failed: {e}")
            return False

    def recognize(self, audio_data, sample_rate: Optional[int] = None) -> str:
        """识别一段 PCM 音频 (bytes / bytearray / list[int16])。

        Returns:
            识别文本，失败时返回 ""。
        """
        if not self._initialized and not self.initialize():
            return ""
        try:
            from vosk import KaldiRecognizer
            sr = sample_rate or self.sample_rate
            rec = KaldiRecognizer(self._model, sr)
            rec.SetWords(True)

            if isinstance(audio_data, (bytes, bytearray)):
                data = audio_data
            elif isinstance(audio_data, list):
                import struct
                data = struct.pack("<" + "h" * len(audio_data), *audio_data)
            else:
                return ""

            # Vosk 每次喂 4000 字节
            chunk = 4000
            text_parts: List[str] = []
            for i in range(0, len(data), chunk):
                if rec.AcceptWaveform(data[i:i + chunk]):
                    res = json.loads(rec.Result())
                    if res.get("text"):
                        text_parts.append(res["text"])
            res = json.loads(rec.FinalResult())
            if res.get("text"):
                text_parts.append(res["text"])
            return "".join(text_parts).strip()
        except Exception as e:
            print(f"[VoskAsr] recognize failed: {e}")
            return ""


# ================================================================
# Faster-Whisper 离线引擎 (可选, 高精度但依赖较重)
# ================================================================
class WhisperAsrEngine:
    """Faster-Whisper 离线引擎。

    需要先 pip install faster-whisper。
    """

    def __init__(self, model_size: str = "base", language: str = "zh"):
        self.model_size = model_size
        self.language = language
        self._model = None
        self._lock = threading.Lock()

    def initialize(self) -> bool:
        try:
            from faster_whisper import WhisperModel
            self._model = WhisperModel(self.model_size, device="cpu", compute_type="int8")
            return True
        except Exception as e:
            print(f"[WhisperAsr] initialize failed: {e}")
            return False

    def recognize_file(self, audio_path: str) -> str:
        if self._model is None and not self.initialize():
            return ""
        try:
            segments, _ = self._model.transcribe(
                audio_path,
                language=self.language,
                beam_size=5,
                vad_filter=True,
            )
            return "".join(seg.text for seg in segments).strip()
        except Exception as e:
            print(f"[WhisperAsr] recognize failed: {e}")
            return ""

    def recognize(self, audio_data, sample_rate: int = 16000) -> str:
        if self._model is None and not self.initialize():
            return ""
        # Whisper 需要文件输入，先写入临时 wav
        import wave
        fd, path = tempfile.mkstemp(suffix=".wav")
        os.close(fd)
        try:
            if isinstance(audio_data, (bytes, bytearray)):
                pcm = audio_data
            elif isinstance(audio_data, list):
                import struct
                pcm = struct.pack("<" + "h" * len(audio_data), *audio_data)
            else:
                return ""
            with wave.open(path, "wb") as wf:
                wf.setnchannels(1)
                wf.setsampwidth(2)
                wf.setframerate(sample_rate)
                wf.writeframes(pcm)
            return self.recognize_file(path)
        finally:
            try:
                os.remove(path)
            except OSError:
                pass


# ================================================================
# Google Web Speech API 引擎 (在线回退)
# ================================================================
class GoogleAsrEngine:
    """SpeechRecognition + Google Web Speech (需要联网)。"""

    def __init__(self):
        self._recognizer = None

    def initialize(self) -> bool:
        try:
            import speech_recognition as sr
            self._recognizer = sr.Recognizer()
            return True
        except Exception as e:
            print(f"[GoogleAsr] initialize failed: {e}")
            return False

    def recognize(self, audio_data, sample_rate: int = 16000, language: str = "zh-CN") -> str:
        if self._recognizer is None and not self.initialize():
            return ""
        try:
            import speech_recognition as sr
            import io
            import wave
            import struct

            if isinstance(audio_data, list):
                pcm = struct.pack("<" + "h" * len(audio_data), *audio_data)
            else:
                pcm = audio_data
            buf = io.BytesIO(pcm)
            with wave.open(buf, "rb") as wf:
                audio = sr.AudioData(pcm, sample_rate, 2)
            return self._recognizer.recognize_google(audio, language=language)
        except Exception as e:
            print(f"[GoogleAsr] recognize failed: {e}")
            return ""


# ================================================================
# 统一工厂
# ================================================================
class LocalAsrEngine:
    """根据环境自动选择最佳 ASR 引擎。

    使用:
        engine = LocalAsrEngine.create()
        text = engine.recognize(audio_bytes, sample_rate=16000)
    """

    @staticmethod
    def get_available_engines() -> Dict[str, Dict[str, Any]]:
        """列出当前可用的 ASR 引擎及其状态。"""
        engines: Dict[str, Dict[str, Any]] = {}

        # Vosk
        vosk_ok = False
        try:
            import vosk  # noqa
            vosk_ok = True
        except ImportError:
            vosk_ok = False
        engines["vosk"] = {"installed": vosk_ok, "offline": True, "model_needed": True}

        # Whisper
        whisper_ok = False
        try:
            import faster_whisper  # noqa
            whisper_ok = True
        except ImportError:
            whisper_ok = False
        engines["whisper"] = {"installed": whisper_ok, "offline": True, "model_needed": True}

        # Google
        google_ok = False
        try:
            import speech_recognition  # noqa
            google_ok = True
        except ImportError:
            google_ok = False
        engines["google"] = {"installed": google_ok, "offline": False, "model_needed": False}

        return engines

    @staticmethod
    def create(
        prefer: Optional[List[str]] = None,
        vosk_model_path: Optional[str] = None,
    ) -> Optional[object]:
        """根据偏好与可用性创建最合适的 ASR 引擎。

        Args:
            prefer: 引擎优先级列表，如 ["vosk", "whisper", "google"]
            vosk_model_path: Vosk 模型目录，留空则使用默认

        Returns:
            引擎实例，所有引擎都不可用时返回 None。
        """
        if prefer is None:
            prefer = ["vosk", "whisper", "google"]

        for name in prefer:
            if name == "vosk":
                try:
                    import vosk  # noqa
                    if vosk_model_path is None:
                        # 尝试默认位置
                        vosk_model_path = LocalAsrEngine._find_vosk_model()
                    if vosk_model_path and os.path.isdir(vosk_model_path):
                        eng = VoskAsrEngine(vosk_model_path)
                        if eng.initialize():
                            return eng
                except ImportError:
                    pass
                except Exception as e:
                    print(f"[LocalAsr] vosk create failed: {e}")

            elif name == "whisper":
                try:
                    import faster_whisper  # noqa
                    eng = WhisperAsrEngine()
                    if eng.initialize():
                        return eng
                except ImportError:
                    pass
                except Exception as e:
                    print(f"[LocalAsr] whisper create failed: {e}")

            elif name == "google":
                try:
                    import speech_recognition  # noqa
                    eng = GoogleAsrEngine()
                    if eng.initialize():
                        return eng
                except ImportError:
                    pass
                except Exception as e:
                    print(f"[LocalAsr] google create failed: {e}")

        return None

    @staticmethod
    def _find_vosk_model() -> Optional[str]:
        """查找默认 Vosk 模型位置。"""
        candidates = []
        # 1) 用户主目录下的 alin/models
        home = os.path.expanduser("~")
        candidates.append(os.path.join(home, ".alin", "models", "asr", "vosk-zh-cn-small"))
        candidates.append(os.path.join(home, ".alin", "models", "asr", "vosk-zh-cn-big"))
        # 2) 应用目录
        for c in candidates:
            if os.path.isdir(c):
                return c
        return None
