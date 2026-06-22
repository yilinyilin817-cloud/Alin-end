import sys
import os
import json
import uuid
import tempfile

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QFrame, QScrollArea, QDialog, QCheckBox,
    QDialogButtonBox, QComboBox, QSlider, QGraphicsDropShadowEffect,
    QSizePolicy
)
from PyQt6.QtCore import Qt, QThread, pyqtSignal
from PyQt6.QtGui import QFont, QColor

from config import ConfigManager
from tts_client import TtsClient
from ui.styles import COLORS, get_card_style, add_shadow


PROVIDER_TYPE_MAP = {
    "OpenAI 兼容": "openai",
    "Fish Audio": "fish",
    "悟声": "wusheng",
    "硅基流动": "silicon",
    "Edge TTS (本地)": "edge-tts",
    "Coqui TTS (本地)": "coqui",
    "本地HTTP服务": "local-http",
}

PROVIDER_INFO = {
    "OpenAI 兼容": "支持 alloy / echo / fable / onyx / nova / shimmer\n通用TTS接口，兼容 OpenAI 语音合成协议",
    "Fish Audio": "高质量语音克隆，支持情感表达\n适合需要个性化语音的场景",
    "悟声": "中文优化，支持粤语/日语/韩语\n对中文语境有更自然的发音效果",
    "硅基流动": "国内服务，低延迟\n低延迟、高可用的语音合成服务",
    "Edge TTS (本地)": "Microsoft Edge TTS在线服务\n免费使用，需要网络连接，支持多种语言",
    "Coqui TTS (本地)": "完全离线语音合成\n需要下载模型，无需网络即可使用",
    "本地HTTP服务": "自定义本地HTTP服务\n对接自定义的TTS服务接口",
}

PROVIDER_DEFAULTS = {
    "OpenAI 兼容": {
        "base_url": "https://api.openai.com",
        "model": "tts-1",
        "voice": "alloy",
        "model_ph": "如: tts-1",
        "voice_ph": "如: alloy",
    },
    "Fish Audio": {
        "base_url": "https://api.fish.audio",
        "model": "",
        "voice": "",
        "model_ph": "如: fish-speech-1.5",
        "voice_ph": "如: 语音ID",
    },
    "悟声": {
        "base_url": "",
        "model": "",
        "voice": "",
        "model_ph": "输入模型名称",
        "voice_ph": "输入语音标识",
    },
    "硅基流动": {
        "base_url": "https://api.siliconflow.cn",
        "model": "",
        "voice": "",
        "model_ph": "如: FishAudio/Fish-Speech-1.5",
        "voice_ph": "如: 语音标识",
    },
    "Edge TTS (本地)": {
        "base_url": "",
        "model": "",
        "voice": "zh-CN-XiaoxiaoNeural",
        "model_ph": "(无需填写)",
        "voice_ph": "如: zh-CN-XiaoxiaoNeural",
    },
    "Coqui TTS (本地)": {
        "base_url": "",
        "model": "",
        "voice": "",
        "model_ph": "模型路径或名称",
        "voice_ph": "语音名称(可选)",
    },
    "本地HTTP服务": {
        "base_url": "http://localhost:8080",
        "model": "",
        "voice": "default",
        "model_ph": "(无需填写)",
        "voice_ph": "如: default",
    },
}

LANGUAGES = [
    ("自动(auto)", "auto"),
    ("中文(zh)", "zh"),
    ("英文(en)", "en"),
    ("日文(ja)", "ja"),
    ("韩文(ko)", "ko"),
    ("粤语(yue)", "yue"),
]

PRESETS = [
    ("平衡(balance)", "balance"),
    ("创意(creative)", "creative"),
    ("稳定(stable)", "stable"),
]


class _VoiceSyncThread(QThread):
    finished = pyqtSignal(list)
    error = pyqtSignal(str)

    def __init__(self, provider_type: str, base_url: str, api_key: str, parent=None):
        super().__init__(parent)
        self.provider_type = provider_type
        self.base_url = base_url
        self.api_key = api_key

    def run(self):
        try:
            client = TtsClient(
                provider_type=self.provider_type,
                base_url=self.base_url,
                api_key=self.api_key,
            )
            voices = client.get_voices()
            self.finished.emit(voices)
        except Exception as e:
            self.error.emit(str(e))


class _PreviewThread(QThread):
    finished = pyqtSignal(str)
    error = pyqtSignal(str)

    def __init__(self, provider_type: str, base_url: str, api_key: str,
                 voice: str, model: str, speed: float = 1.0,
                 volume: int = 100, parent=None):
        super().__init__(parent)
        self.provider_type = provider_type
        self.base_url = base_url
        self.api_key = api_key
        self.voice = voice
        self.model = model
        self.speed = speed
        self.volume = volume

    def run(self):
        try:
            client = TtsClient(
                provider_type=self.provider_type,
                base_url=self.base_url,
                api_key=self.api_key,
                voice=self.voice,
                model=self.model,
            )
            result = client.generate_speech("你好，我是你的AI伴侣，今天天气真好！")
            if result:
                self.finished.emit(result)
            else:
                self.error.emit("语音生成失败，请检查配置")
        except Exception as e:
            self.error.emit(str(e))


class _ProviderCard(QFrame):
    edit_requested = pyqtSignal(str)
    delete_requested = pyqtSignal(str)
    activate_requested = pyqtSignal(str)

    def __init__(self, provider: dict, is_active: bool = False, parent=None):
        super().__init__(parent)
        self.provider = provider
        self.provider_id = provider.get("id", "")
        self.setStyleSheet(get_card_style())
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.setMinimumHeight(90)

        add_shadow(self, blur=20, offset_y=4, alpha=25)

        layout = QHBoxLayout(self)
        layout.setContentsMargins(20, 14, 16, 14)
        layout.setSpacing(12)

        ptype = provider.get("type", "OpenAI 兼容")
        icon_map = {
            "OpenAI 兼容": "🤖",
            "Fish Audio": "🐟",
            "悟声": "🎙️",
            "硅基流动": "💎",
        }
        icon_label = QLabel(icon_map.get(ptype, "🔊"))
        icon_label.setFixedSize(40, 40)
        icon_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        icon_label.setStyleSheet("font-size: 22px; background: transparent;")
        layout.addWidget(icon_label, alignment=Qt.AlignmentFlag.AlignTop)

        info_col = QVBoxLayout()
        info_col.setSpacing(4)

        name_row = QHBoxLayout()
        name_label = QLabel(provider.get("name", "未命名"))
        name_label.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
        name_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        name_row.addWidget(name_label)

        if is_active:
            check = QLabel("✓")
            check.setStyleSheet(f"""
                background-color: {COLORS['success']};
                color: white;
                border-radius: 10px;
                padding: 2px 8px;
                font-size: 12px;
                font-weight: bold;
            """)
            name_row.addWidget(check)

        name_row.addStretch()
        info_col.addLayout(name_row)

        voice = provider.get("voice", "")
        detail_parts = [ptype]
        if voice:
            detail_parts.append(f"语音: {voice}")
        detail_label = QLabel(" · ".join(detail_parts))
        detail_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        info_col.addWidget(detail_label)

        layout.addLayout(info_col, 1)

        btn_col = QHBoxLayout()
        btn_col.setSpacing(6)

        if not is_active:
            activate_btn = QPushButton("使用")
            activate_btn.setFixedSize(56, 32)
            activate_btn.setCursor(Qt.CursorShape.PointingHandCursor)
            activate_btn.setStyleSheet(f"""
                QPushButton {{
                    background-color: {COLORS['success']};
                    color: white;
                    border: none;
                    border-radius: 8px;
                    font-size: 12px;
                    font-weight: bold;
                }}
                QPushButton:hover {{
                    background-color: #0D9668;
                }}
            """)
            activate_btn.clicked.connect(lambda: self.activate_requested.emit(self.provider_id))
            btn_col.addWidget(activate_btn)

        edit_btn = QPushButton("编辑")
        edit_btn.setFixedSize(56, 32)
        edit_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        edit_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS['primary']};
                color: white;
                border: none;
                border-radius: 8px;
                font-size: 12px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS['secondary']};
            }}
        """)
        edit_btn.clicked.connect(lambda: self.edit_requested.emit(self.provider_id))
        btn_col.addWidget(edit_btn)

        del_btn = QPushButton("删除")
        del_btn.setFixedSize(56, 32)
        del_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        del_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS['error']};
                color: white;
                border: none;
                border-radius: 8px;
                font-size: 12px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: #DC2626;
            }}
        """)
        del_btn.clicked.connect(lambda: self.delete_requested.emit(self.provider_id))
        btn_col.addWidget(del_btn)

        layout.addLayout(btn_col)

    def mousePressEvent(self, event):
        super().mousePressEvent(event)
        self.activate_requested.emit(self.provider_id)


class _ProviderDialog(QDialog):
    def __init__(self, provider: dict = None, parent=None):
        super().__init__(parent)
        self.provider = provider or {}
        self.result_data = {}
        self._available_voices = self.provider.get("available_voices", [])
        self._voice_sync_thread = None
        self.setWindowTitle("编辑服务商" if provider else "添加服务商")
        self.setMinimumWidth(520)
        self.setModal(True)
        self._init_ui()

    def _init_ui(self):
        self.setStyleSheet(f"""
            QDialog {{
                background-color: {COLORS["surface"]};
                border-radius: 16px;
            }}
            QLabel {{
                font-size: 13px;
                color: {COLORS["text_secondary"]};
                background: transparent;
            }}
            QLineEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 10px;
                padding: 10px 14px;
                font-size: 14px;
                background-color: {COLORS["surface"]};
            }}
            QLineEdit:focus {{
                border: 1.5px solid {COLORS["primary"]};
                background-color: {COLORS["surface_hover"]};
            }}
            QCheckBox {{
                font-size: 14px;
                color: {COLORS["text"]};
                spacing: 8px;
                background: transparent;
            }}
            QComboBox {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 10px;
                padding: 8px 14px;
                font-size: 14px;
                background-color: {COLORS["surface"]};
                color: {COLORS["text"]};
            }}
            QComboBox:focus {{
                border: 2px solid {COLORS["primary"]};
            }}
            QSlider::groove:horizontal {{
                border: none;
                height: 6px;
                background: {COLORS["border"]};
                border-radius: 3px;
            }}
            QSlider::handle:horizontal {{
                background: {COLORS["primary"]};
                border: none;
                width: 18px;
                height: 18px;
                margin: -6px 0;
                border-radius: 9px;
            }}
            QSlider::sub-page:horizontal {{
                background: {COLORS["primary"]};
                border-radius: 3px;
            }}
        """)

        layout = QVBoxLayout(self)
        layout.setSpacing(14)
        layout.setContentsMargins(28, 24, 28, 24)

        title = QLabel("编辑服务商" if self.provider else "添加服务商")
        title.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title)

        self._name_input = self._add_field(layout, "名称", "如: 我的OpenAI")
        self._name_input.setText(self.provider.get("name", ""))

        type_label = QLabel("服务商类型")
        type_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        layout.addWidget(type_label)
        self._type_combo = QComboBox()
        self._type_combo.addItems(PROVIDER_TYPE_MAP.keys())
        self._type_combo.setMinimumHeight(40)
        self._type_combo.currentTextChanged.connect(self._on_type_changed)
        layout.addWidget(self._type_combo)

        saved_type = self.provider.get("type", "OpenAI 兼容")
        idx = self._type_combo.findText(saved_type)
        if idx >= 0:
            self._type_combo.setCurrentIndex(idx)

        self._base_url_input = self._add_field(layout, "API 地址", "")
        self._base_url_input.setText(self.provider.get("base_url", ""))

        self._api_key_input = self._add_field(layout, "API 密钥", "请输入 API 密钥", password=True)
        self._api_key_input.setText(self.provider.get("api_key", ""))

        self._model_input = self._add_field(layout, "模型", "")
        self._model_input.setText(self.provider.get("model", ""))

        voice_row = QHBoxLayout()
        voice_col = QVBoxLayout()
        voice_label = QLabel("语音")
        voice_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        voice_col.addWidget(voice_label)

        voice_input_row = QHBoxLayout()
        self._voice_input = QLineEdit()
        self._voice_input.setPlaceholderText("")
        self._voice_input.setMinimumHeight(40)
        self._voice_input.setText(self.provider.get("voice", ""))
        voice_input_row.addWidget(self._voice_input, 1)

        self._voice_combo = QComboBox()
        self._voice_combo.setMinimumHeight(40)
        self._voice_combo.setMinimumWidth(140)
        self._voice_combo.setSizePolicy(QSizePolicy.Policy.Expanding, QSizePolicy.Policy.Fixed)
        self._voice_combo.setVisible(False)
        self._voice_combo.currentTextChanged.connect(self._on_voice_combo_changed)
        voice_input_row.addWidget(self._voice_combo)

        voice_col.addLayout(voice_input_row)
        voice_row.addLayout(voice_col, 1)

        self._sync_btn = QPushButton("同步语音列表")
        self._sync_btn.setFixedSize(110, 40)
        self._sync_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._sync_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS['accent']};
                color: white;
                border: none;
                border-radius: 10px;
                font-size: 12px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: #D87DF0;
            }}
            QPushButton:disabled {{
                background-color: #C4C9D4;
                color: #888;
            }}
        """)
        self._sync_btn.clicked.connect(self._on_sync_voices)
        voice_row.addWidget(self._sync_btn, alignment=Qt.AlignmentFlag.AlignBottom)
        layout.addLayout(voice_row)

        self._sync_status = QLabel("")
        self._sync_status.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        layout.addWidget(self._sync_status)

        speed_label = QLabel("语速")
        speed_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        layout.addWidget(speed_label)
        speed_row = QHBoxLayout()
        self._speed_slider = QSlider(Qt.Orientation.Horizontal)
        self._speed_slider.setRange(25, 400)
        saved_speed = self.provider.get("speed", 1.0)
        self._speed_slider.setValue(int(float(saved_speed) * 100))
        self._speed_slider.valueChanged.connect(self._on_speed_changed)
        speed_row.addWidget(self._speed_slider, 1)
        self._speed_label = QLabel(f"{self._speed_slider.value() / 100:.2f}")
        self._speed_label.setFixedWidth(45)
        self._speed_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._speed_label.setStyleSheet(f"color: {COLORS['text']}; font-size: 13px; font-weight: bold; background: transparent;")
        speed_row.addWidget(self._speed_label)
        layout.addLayout(speed_row)

        vol_label = QLabel("音量")
        vol_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        layout.addWidget(vol_label)
        vol_row = QHBoxLayout()
        self._volume_slider = QSlider(Qt.Orientation.Horizontal)
        self._volume_slider.setRange(0, 100)
        self._volume_slider.setValue(int(self.provider.get("volume", 100)))
        self._volume_slider.valueChanged.connect(self._on_volume_changed)
        vol_row.addWidget(self._volume_slider, 1)
        self._volume_label = QLabel(str(self._volume_slider.value()))
        self._volume_label.setFixedWidth(45)
        self._volume_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._volume_label.setStyleSheet(f"color: {COLORS['text']}; font-size: 13px; font-weight: bold; background: transparent;")
        vol_row.addWidget(self._volume_label)
        layout.addLayout(vol_row)

        lang_label = QLabel("语言")
        lang_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        layout.addWidget(lang_label)
        self._lang_combo = QComboBox()
        for display, _ in LANGUAGES:
            self._lang_combo.addItem(display)
        self._lang_combo.setMinimumHeight(40)
        saved_lang = self.provider.get("language", "auto")
        for i, (_, code) in enumerate(LANGUAGES):
            if code == saved_lang:
                self._lang_combo.setCurrentIndex(i)
                break
        layout.addWidget(self._lang_combo)

        preset_label = QLabel("预设模式")
        preset_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        layout.addWidget(preset_label)
        self._preset_label = preset_label
        self._preset_combo = QComboBox()
        for display, _ in PRESETS:
            self._preset_combo.addItem(display)
        self._preset_combo.setMinimumHeight(40)
        saved_preset = self.provider.get("preset", "balance")
        for i, (_, code) in enumerate(PRESETS):
            if code == saved_preset:
                self._preset_combo.setCurrentIndex(i)
                break
        layout.addWidget(self._preset_combo)
        self._preset_combo_ref = self._preset_combo

        self._vivid_check = QCheckBox("生动表达")
        self._vivid_check.setChecked(self.provider.get("vivid", False))
        layout.addWidget(self._vivid_check)

        self._default_check = QCheckBox("设为默认")
        self._default_check.setChecked(self.provider.get("is_default", False))
        layout.addWidget(self._default_check)

        if self._available_voices:
            self._populate_voice_combo()

        btns = QDialogButtonBox(
            QDialogButtonBox.StandardButton.Save | QDialogButtonBox.StandardButton.Cancel
        )
        btns.accepted.connect(self._on_save)
        btns.rejected.connect(self.reject)
        btns.setStyleSheet(f"""
            QPushButton {{
                min-width: 80px;
                padding: 8px 20px;
                border-radius: 10px;
                font-size: 14px;
                font-weight: bold;
            }}
        """)
        layout.addWidget(btns)

        self._on_type_changed(self._type_combo.currentText())

    def _add_field(self, parent_layout, label_text, placeholder, password=False):
        label = QLabel(label_text)
        label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        parent_layout.addWidget(label)
        inp = QLineEdit()
        inp.setPlaceholderText(placeholder)
        inp.setMinimumHeight(40)
        if password:
            inp.setEchoMode(QLineEdit.EchoMode.Password)
        parent_layout.addWidget(inp)
        return inp

    def _on_type_changed(self, ptype: str):
        defaults = PROVIDER_DEFAULTS.get(ptype, {})
        if not self._base_url_input.text().strip():
            self._base_url_input.setPlaceholderText(
                f"如: {defaults.get('base_url', '')}" if defaults.get("base_url") else "请输入 API 地址"
            )
        self._model_input.setPlaceholderText(defaults.get("model_ph", "输入模型名称"))
        self._voice_input.setPlaceholderText(defaults.get("voice_ph", "输入语音标识"))

        is_wusheng = (ptype == "悟声")
        self._preset_label.setVisible(is_wusheng)
        self._preset_combo_ref.setVisible(is_wusheng)
        self._vivid_check.setVisible(is_wusheng)

    def _on_speed_changed(self, value: int):
        self._speed_label.setText(f"{value / 100:.2f}")

    def _on_volume_changed(self, value: int):
        self._volume_label.setText(str(value))

    def _on_voice_combo_changed(self, text: str):
        if text and self._voice_combo.isVisible():
            self._voice_input.setText(text)

    def _populate_voice_combo(self):
        self._voice_combo.clear()
        self._voice_combo.addItem("")
        for v in self._available_voices:
            if isinstance(v, dict):
                name = v.get("name", v.get("voice_id", str(v)))
                self._voice_combo.addItem(name)
            else:
                self._voice_combo.addItem(str(v))
        self._voice_combo.setVisible(True)
        current_voice = self._voice_input.text().strip()
        if current_voice:
            idx = self._voice_combo.findText(current_voice)
            if idx >= 0:
                self._voice_combo.setCurrentIndex(idx)

    def _on_sync_voices(self):
        ptype_display = self._type_combo.currentText()
        ptype_key = PROVIDER_TYPE_MAP.get(ptype_display, "openai")
        base_url = self._base_url_input.text().strip()
        api_key = self._api_key_input.text().strip()

        if not base_url or not api_key:
            self._sync_status.setText("⚠️ 请先填写 API 地址和密钥")
            self._sync_status.setStyleSheet(f"color: {COLORS['warning']}; font-size: 12px; background: transparent;")
            return

        self._sync_btn.setEnabled(False)
        self._sync_btn.setText("同步中...")
        self._sync_status.setText("正在获取语音列表...")
        self._sync_status.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")

        self._voice_sync_thread = _VoiceSyncThread(ptype_key, base_url, api_key, self)
        self._voice_sync_thread.finished.connect(self._on_voices_synced)
        self._voice_sync_thread.error.connect(self._on_voices_error)
        self._voice_sync_thread.start()

    def _on_voices_synced(self, voices: list):
        self._sync_btn.setEnabled(True)
        self._sync_btn.setText("同步语音列表")
        self._available_voices = voices
        if voices:
            self._populate_voice_combo()
            self._sync_status.setText(f"✅ 同步成功，获取到 {len(voices)} 个语音")
            self._sync_status.setStyleSheet(f"color: {COLORS['success']}; font-size: 12px; background: transparent;")
        else:
            self._sync_status.setText("⚠️ 未获取到语音列表")
            self._sync_status.setStyleSheet(f"color: {COLORS['warning']}; font-size: 12px; background: transparent;")

    def _on_voices_error(self, message: str):
        self._sync_btn.setEnabled(True)
        self._sync_btn.setText("同步语音列表")
        self._sync_status.setText(f"❌ 同步失败: {message}")
        self._sync_status.setStyleSheet(f"color: {COLORS['error']}; font-size: 12px; background: transparent;")

    def _on_save(self):
        name = self._name_input.text().strip()
        if not name:
            self._name_input.setFocus()
            return

        ptype_display = self._type_combo.currentText()
        lang_index = self._lang_combo.currentIndex()
        preset_index = self._preset_combo.currentIndex()

        self.result_data = {
            "id": self.provider.get("id", str(uuid.uuid4())),
            "name": name,
            "type": ptype_display,
            "base_url": self._base_url_input.text().strip(),
            "api_key": self._api_key_input.text().strip(),
            "model": self._model_input.text().strip(),
            "voice": self._voice_input.text().strip(),
            "speed": self._speed_slider.value() / 100.0,
            "volume": self._volume_slider.value(),
            "language": LANGUAGES[lang_index][1] if lang_index < len(LANGUAGES) else "auto",
            "preset": PRESETS[preset_index][1] if preset_index < len(PRESETS) else "balance",
            "vivid": self._vivid_check.isChecked(),
            "available_voices": self._available_voices,
            "is_default": self._default_check.isChecked(),
        }
        self.accept()


class TtsSettingsPage(QWidget):
    navigate_back = pyqtSignal()
    settings_saved = pyqtSignal()
    navigate_to_local_model = pyqtSignal()
    navigate_to_debug = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._preview_thread = None
        self._audio_path = None
        self._init_ui()
        self._load_providers()

    def _init_ui(self):
        root = QVBoxLayout(self)
        root.setContentsMargins(24, 20, 24, 20)
        root.setSpacing(16)

        root.addWidget(self._build_header())

        self._scroll = QScrollArea()
        self._scroll.setWidgetResizable(True)
        self._scroll.setFrameShape(QFrame.Shape.NoFrame)
        self._scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)

        scroll_content = QWidget()
        self._scroll_layout = QVBoxLayout(scroll_content)
        self._scroll_layout.setContentsMargins(0, 0, 8, 0)
        self._scroll_layout.setSpacing(16)

        section_label = QLabel("语音服务提供商")
        section_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        section_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        self._scroll_layout.addWidget(section_label)

        self._list_widget = QWidget()
        self._list_layout = QVBoxLayout(self._list_widget)
        self._list_layout.setContentsMargins(0, 0, 0, 0)
        self._list_layout.setSpacing(12)
        self._list_layout.addStretch()
        self._scroll_layout.addWidget(self._list_widget)

        add_btn = QPushButton("＋  添加服务商")
        add_btn.setMinimumHeight(50)
        add_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        add_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                color: white;
                border: none;
                border-radius: 14px;
                font-size: 16px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #5B6FD6, stop:1 #6A3F96);
            }}
        """)
        add_btn.clicked.connect(self._add_provider)
        self._scroll_layout.addWidget(add_btn)

        local_model_btn = QPushButton("📦  管理本地模型")
        local_model_btn.setMinimumHeight(50)
        local_model_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        local_model_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["primary"]};
                border: 2px solid {COLORS["primary"]};
                border-radius: 14px;
                font-size: 16px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["primary"]};
                color: white;
            }}
        """)
        local_model_btn.clicked.connect(self.navigate_to_local_model.emit)
        self._scroll_layout.addWidget(local_model_btn)

        debug_btn = QPushButton("🔧  TTS调试工具")
        debug_btn.setMinimumHeight(50)
        debug_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        debug_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["accent"]};
                border: 2px solid {COLORS["accent"]};
                border-radius: 14px;
                font-size: 16px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["accent"]};
                color: white;
            }}
        """)
        debug_btn.clicked.connect(self.navigate_to_debug.emit)
        self._scroll_layout.addWidget(debug_btn)

        self._scroll_layout.addWidget(self._build_preview_section())
        self._scroll_layout.addWidget(self._build_info_card())
        self._scroll_layout.addStretch()

        self._scroll.setWidget(scroll_content)
        root.addWidget(self._scroll, 1)

    def _build_header(self) -> QWidget:
        header = QWidget()
        layout = QHBoxLayout(header)
        layout.setContentsMargins(0, 0, 0, 0)

        back_btn = QPushButton("← 返回")
        back_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        back_btn.setFixedSize(80, 36)
        back_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["primary"]};
                border: 2px solid {COLORS["primary"]};
                border-radius: 10px;
                padding: 4px 10px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["primary"]};
                color: white;
            }}
        """)
        back_btn.clicked.connect(self.navigate_back.emit)
        layout.addWidget(back_btn)

        title = QLabel("语音设置")
        title.setFont(QFont("Microsoft YaHei UI", 22, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title)
        layout.addStretch()

        return header

    def _build_preview_section(self) -> QFrame:
        card = QFrame()
        card.setStyleSheet(get_card_style())
        add_shadow(card, blur=20, offset_y=4, alpha=25)

        layout = QVBoxLayout(card)
        layout.setContentsMargins(20, 16, 20, 16)
        layout.setSpacing(12)

        header_label = QLabel("🔊 语音试听")
        header_label.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
        header_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(header_label)

        self._preview_input = QLineEdit()
        self._preview_input.setText("你好，我是你的AI伴侣，今天天气真好！")
        self._preview_input.setMinimumHeight(40)
        layout.addWidget(self._preview_input)

        btn_row = QHBoxLayout()
        btn_row.setSpacing(12)

        self._preview_btn = QPushButton("🔊 试听")
        self._preview_btn.setFixedHeight(42)
        self._preview_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._preview_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["accent"]}, stop:1 {COLORS["primary"]});
                color: white;
                border: none;
                border-radius: 12px;
                padding: 0 28px;
                font-size: 14px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #D87DF0, stop:1 {COLORS["secondary"]});
            }}
            QPushButton:disabled {{
                background-color: #C4C9D4;
                color: #888;
            }}
        """)
        self._preview_btn.clicked.connect(self._on_preview)
        btn_row.addWidget(self._preview_btn)

        self._preview_status = QLabel("点击试听当前激活的服务商语音效果")
        self._preview_status.setStyleSheet(
            f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;"
        )
        btn_row.addWidget(self._preview_status, 1)

        layout.addLayout(btn_row)
        return card

    def _build_info_card(self) -> QFrame:
        card = QFrame()
        card.setStyleSheet(get_card_style())
        add_shadow(card, blur=16, offset_y=2, alpha=18)

        layout = QVBoxLayout(card)
        layout.setContentsMargins(20, 14, 20, 14)
        layout.setSpacing(8)

        header_label = QLabel("📖 服务商说明")
        header_label.setFont(QFont("Microsoft YaHei UI", 13, QFont.Weight.Bold))
        header_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(header_label)

        for ptype, info in PROVIDER_INFO.items():
            row = QHBoxLayout()
            row.setSpacing(8)

            icon_map = {
                "OpenAI 兼容": "🤖",
                "Fish Audio": "🐟",
                "悟声": "🎙️",
                "硅基流动": "💎",
            }
            icon = QLabel(icon_map.get(ptype, "🔊"))
            icon.setFixedWidth(24)
            icon.setStyleSheet("font-size: 16px; background: transparent;")
            row.addWidget(icon, alignment=Qt.AlignmentFlag.AlignTop)

            text_col = QVBoxLayout()
            text_col.setSpacing(2)
            name_lbl = QLabel(ptype)
            name_lbl.setFont(QFont("Microsoft YaHei UI", 12, QFont.Weight.Bold))
            name_lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
            text_col.addWidget(name_lbl)
            info_lbl = QLabel(info)
            info_lbl.setWordWrap(True)
            info_lbl.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
            text_col.addWidget(info_lbl)
            row.addLayout(text_col, 1)
            layout.addLayout(row)

        return card

    def _load_providers(self):
        self._refresh_provider_list()

    def _refresh_provider_list(self):
        while self._list_layout.count() > 1:
            child = self._list_layout.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

        providers = self._get_providers()
        current_id = self.config.get_value("tts/current", "")

        if not providers:
            empty = QLabel("还没有配置任何语音服务商，点击下方按钮添加。")
            empty.setAlignment(Qt.AlignmentFlag.AlignCenter)
            empty.setStyleSheet(f"""
                color: {COLORS['text_secondary']}; font-size: 15px;
                padding: 60px; background: transparent;
            """)
            self._list_layout.insertWidget(0, empty)
            return

        for i, p in enumerate(providers):
            pid = p.get("id", "")
            is_active = (pid == current_id) or (not current_id and i == 0)
            card = _ProviderCard(p, is_active=is_active)
            card.edit_requested.connect(self._edit_provider)
            card.delete_requested.connect(self._delete_provider)
            card.activate_requested.connect(self._activate_provider)
            self._list_layout.insertWidget(i, card)

    def _get_providers(self) -> list:
        raw = self.config.get_value("tts/providers", "[]")
        try:
            return json.loads(raw) if isinstance(raw, str) else raw
        except (json.JSONDecodeError, TypeError):
            return []

    def _save_providers(self, providers: list):
        self.config.set_value("tts/providers", json.dumps(providers, ensure_ascii=False))
        self.config.sync()

    def _get_provider_by_id(self, pid: str) -> dict:
        for p in self._get_providers():
            if p.get("id") == pid:
                return p
        return {}

    def _add_provider(self):
        dlg = _ProviderDialog(parent=self)
        if dlg.exec() == QDialog.DialogCode.Accepted:
            data = dlg.result_data
            providers = self._get_providers()
            if data.get("is_default"):
                for p in providers:
                    p["is_default"] = False
                self.config.set_value("tts/current", data["id"])
            providers.append(data)
            self._save_providers(providers)
            self._refresh_provider_list()
            self.settings_saved.emit()

    def _edit_provider(self, pid: str):
        providers = self._get_providers()
        target = None
        target_idx = -1
        for i, p in enumerate(providers):
            if p.get("id") == pid:
                target = p
                target_idx = i
                break
        if target is None:
            return

        dlg = _ProviderDialog(target, parent=self)
        if dlg.exec() == QDialog.DialogCode.Accepted:
            data = dlg.result_data
            if data.get("is_default"):
                for p in providers:
                    p["is_default"] = False
                self.config.set_value("tts/current", data["id"])
            providers[target_idx] = data
            self._save_providers(providers)
            self._refresh_provider_list()
            self.settings_saved.emit()

    def _delete_provider(self, pid: str):
        providers = self._get_providers()
        providers = [p for p in providers if p.get("id") != pid]
        self._save_providers(providers)

        current_id = self.config.get_value("tts/current", "")
        if current_id == pid:
            if providers:
                self.config.set_value("tts/current", providers[0].get("id", ""))
            else:
                self.config.set_value("tts/current", "")

        self._refresh_provider_list()
        self.settings_saved.emit()

    def _activate_provider(self, pid: str):
        self.config.set_value("tts/current", pid)
        providers = self._get_providers()
        for p in providers:
            p["is_default"] = (p.get("id") == pid)
        self._save_providers(providers)
        self._refresh_provider_list()
        self.settings_saved.emit()

    def _get_active_provider(self) -> dict:
        providers = self._get_providers()
        current_id = self.config.get_value("tts/current", "")
        for p in providers:
            if p.get("id") == current_id:
                return p
        if providers:
            return providers[0]
        return {}

    def _on_preview(self):
        provider = self._get_active_provider()
        if not provider:
            self._preview_status.setText("⚠️ 请先添加并激活一个服务商")
            self._preview_status.setStyleSheet(
                f"color: {COLORS['warning']}; font-size: 13px; background: transparent;"
            )
            return

        base_url = provider.get("base_url", "").strip()
        api_key = provider.get("api_key", "").strip()
        voice = provider.get("voice", "").strip()
        model = provider.get("model", "").strip()

        if not base_url or not api_key:
            self._preview_status.setText("⚠️ 当前服务商缺少 API 地址或密钥")
            self._preview_status.setStyleSheet(
                f"color: {COLORS['warning']}; font-size: 13px; background: transparent;"
            )
            return

        ptype_display = provider.get("type", "OpenAI 兼容")
        ptype_key = PROVIDER_TYPE_MAP.get(ptype_display, "openai")
        speed = float(provider.get("speed", 1.0))
        volume = int(provider.get("volume", 100))

        self._preview_btn.setEnabled(False)
        self._preview_btn.setText("⏳ 生成中...")
        self._preview_status.setText("生成中...")
        self._preview_status.setStyleSheet(
            f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;"
        )

        self._stop_playback()

        self._preview_thread = _PreviewThread(
            ptype_key, base_url, api_key, voice, model, speed, volume, self
        )
        self._preview_thread.finished.connect(self._on_preview_ready)
        self._preview_thread.error.connect(self._on_preview_error)
        self._preview_thread.start()

    def _on_preview_ready(self, path: str):
        self._audio_path = path
        self._preview_btn.setEnabled(True)
        self._preview_btn.setText("🔊 试听")
        self._preview_status.setText("播放中...")
        self._preview_status.setStyleSheet(
            f"color: {COLORS['success']}; font-size: 13px; background: transparent;"
        )
        self._play_audio(path)

    def _on_preview_error(self, message: str):
        self._preview_btn.setEnabled(True)
        self._preview_btn.setText("🔊 试听")
        self._preview_status.setText(f"❌ {message}")
        self._preview_status.setStyleSheet(
            f"color: {COLORS['error']}; font-size: 13px; background: transparent;"
        )

    def _play_audio(self, path: str):
        try:
            import pygame.mixer
            if not pygame.mixer.get_init():
                pygame.mixer.init()
            pygame.mixer.music.load(path)
            pygame.mixer.music.play()
            self._preview_status.setText("播放中...")
            self._preview_status.setStyleSheet(
                f"color: {COLORS['success']}; font-size: 13px; background: transparent;"
            )
        except Exception as e:
            self._preview_status.setText(f"⚠️ 播放失败: {e}")
            self._preview_status.setStyleSheet(
                f"color: {COLORS['warning']}; font-size: 13px; background: transparent;"
            )

    def _stop_playback(self):
        try:
            import pygame.mixer
            if pygame.mixer.get_init() and pygame.mixer.music.get_busy():
                pygame.mixer.music.stop()
        except Exception:
            pass
        if self._audio_path and os.path.exists(self._audio_path):
            try:
                os.unlink(self._audio_path)
            except OSError:
                pass
            self._audio_path = None

    def showEvent(self, event):
        super().showEvent(event)
        self._refresh_provider_list()

    def hideEvent(self, event):
        self._stop_playback()
        super().hideEvent(event)
