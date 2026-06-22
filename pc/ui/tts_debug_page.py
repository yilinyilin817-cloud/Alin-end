import sys
import os
import datetime
import tempfile

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QFrame, QScrollArea, QTextEdit, QComboBox,
    QProgressBar, QGraphicsDropShadowEffect, QMessageBox,
    QSplitter, QSizePolicy
)
from PyQt6.QtCore import Qt, pyqtSignal, QThread, QTimer
from PyQt6.QtGui import QFont, QColor

from config import ConfigManager
from tts_client import TtsClient
from ui.styles import COLORS, get_card_style, add_shadow


class _TestThread(QThread):
    finished = pyqtSignal(str, str)
    error = pyqtSignal(str)
    progress = pyqtSignal(int, str)

    def __init__(self, provider_type: str, base_url: str, api_key: str, 
                 voice: str, model: str, text: str, parent=None):
        super().__init__(parent)
        self.provider_type = provider_type
        self.base_url = base_url
        self.api_key = api_key
        self.voice = voice
        self.model = model
        self.text = text

    def run(self):
        try:
            self.progress.emit(25, "初始化TTS客户端...")
            
            client = TtsClient(
                provider_type=self.provider_type,
                base_url=self.base_url,
                api_key=self.api_key,
                voice=self.voice,
                model=self.model,
            )
            
            self.progress.emit(50, "正在生成语音...")
            
            fd, output_path = tempfile.mkstemp(suffix=".mp3")
            os.close(fd)
            
            result = client.generate_speech(self.text, output_path)
            
            self.progress.emit(75, "生成完成")
            
            if result and os.path.exists(result):
                size = os.path.getsize(result)
                self.progress.emit(100, f"文件大小: {size} bytes")
                self.finished.emit(result, str(size))
            else:
                self.error.emit("语音生成失败")
                if os.path.exists(output_path):
                    os.remove(output_path)
                    
        except Exception as e:
            self.error.emit(str(e))


class TtsDebugPage(QWidget):
    navigate_back = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._test_thread = None
        self._audio_path = None
        self._log_lines = []
        self._init_ui()
        self._load_providers()

    def _init_ui(self):
        root = QVBoxLayout(self)
        root.setContentsMargins(0, 0, 0, 0)
        root.setSpacing(0)

        top_bar = QFrame()
        top_bar.setFixedHeight(56)
        top_bar.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS["surface"]};
                border-bottom: 1px solid {COLORS["border"]};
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
                color: {COLORS["text_secondary"]};
                border: none;
                border-radius: 18px;
                font-size: 18px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["surface"]};
            }}
        """)
        back_btn.clicked.connect(self._on_back)
        top_layout.addWidget(back_btn)

        title_label = QLabel("TTS 调试工具")
        title_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        title_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        top_layout.addWidget(title_label)
        top_layout.addStretch()
        root.addWidget(top_bar)

        splitter = QSplitter(Qt.Orientation.Vertical)
        splitter.setStyleSheet(f"QSplitter::handle {{ background-color: {COLORS['border']}; }}")

        test_panel = QWidget()
        test_layout = QVBoxLayout(test_panel)
        test_layout.setContentsMargins(24, 20, 24, 20)
        test_layout.setSpacing(16)

        header_label = QLabel("🔧 语音测试")
        header_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        header_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        test_layout.addWidget(header_label)

        provider_frame = QFrame()
        provider_frame.setStyleSheet(get_card_style())
        add_shadow(provider_frame, blur=20, offset_y=4, alpha=25)
        provider_layout = QVBoxLayout(provider_frame)
        provider_layout.setContentsMargins(20, 16, 20, 16)
        provider_layout.setSpacing(12)

        provider_label = QLabel("选择服务商")
        provider_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        provider_layout.addWidget(provider_label)

        self._provider_combo = QComboBox()
        self._provider_combo.setMinimumHeight(40)
        self._provider_combo.currentTextChanged.connect(self._on_provider_changed)
        self._provider_combo.setStyleSheet(f"""
            QComboBox {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 10px;
                padding: 8px 14px;
                font-size: 14px;
                background-color: {COLORS["surface"]};
                color: {COLORS["text"]};
            }}
            QComboBox:focus {{
                border: 1.5px solid {COLORS["primary"]};
                background-color: {COLORS["surface_hover"]};
            }}
        """)
        provider_layout.addWidget(self._provider_combo)
        test_layout.addWidget(provider_frame)

        voice_frame = QFrame()
        voice_frame.setStyleSheet(get_card_style())
        add_shadow(voice_frame, blur=20, offset_y=4, alpha=25)
        voice_layout = QVBoxLayout(voice_frame)
        voice_layout.setContentsMargins(20, 16, 20, 16)
        voice_layout.setSpacing(12)

        voice_label = QLabel("选择语音")
        voice_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        voice_layout.addWidget(voice_label)

        self._voice_combo = QComboBox()
        self._voice_combo.setMinimumHeight(40)
        self._voice_combo.setStyleSheet(f"""
            QComboBox {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 10px;
                padding: 8px 14px;
                font-size: 14px;
                background-color: {COLORS["surface"]};
                color: {COLORS["text"]};
            }}
            QComboBox:focus {{
                border: 1.5px solid {COLORS["primary"]};
                background-color: {COLORS["surface_hover"]};
            }}
        """)
        voice_layout.addWidget(self._voice_combo)

        sync_voices_btn = QPushButton("🔄 同步语音列表")
        sync_voices_btn.setFixedHeight(36)
        sync_voices_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        sync_voices_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["primary"]};
                border: 2px solid {COLORS["primary"]};
                border-radius: 8px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["primary"]};
                color: white;
            }}
        """)
        sync_voices_btn.clicked.connect(self._sync_voices)
        voice_layout.addWidget(sync_voices_btn)
        test_layout.addWidget(voice_frame)

        text_frame = QFrame()
        text_frame.setStyleSheet(get_card_style())
        add_shadow(text_frame, blur=20, offset_y=4, alpha=25)
        text_layout = QVBoxLayout(text_frame)
        text_layout.setContentsMargins(20, 16, 20, 16)
        text_layout.setSpacing(12)

        text_label = QLabel("测试文本")
        text_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        text_layout.addWidget(text_label)

        self._text_input = QTextEdit()
        self._text_input.setMinimumHeight(80)
        self._text_input.setText("你好，我是你的AI伴侣ALin，很高兴认识你！今天天气真好，我们聊聊天吧。")
        self._text_input.setStyleSheet(f"""
            QTextEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 10px;
                padding: 12px;
                font-size: 14px;
                background-color: {COLORS["surface"]};
                color: {COLORS["text"]};
            }}
            QTextEdit:focus {{
                border: 1.5px solid {COLORS["primary"]};
                background-color: {COLORS["surface_hover"]};
            }}
        """)
        text_layout.addWidget(self._text_input)
        test_layout.addWidget(text_frame)

        self._progress_bar = QProgressBar()
        self._progress_bar.setVisible(False)
        self._progress_bar.setStyleSheet(f"""
            QProgressBar {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 8px;
                height: 8px;
                background-color: {COLORS["surface"]};
            }}
            QProgressBar::chunk {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["accent"]});
                border-radius: 6px;
            }}
        """)
        test_layout.addWidget(self._progress_bar)

        self._status_label = QLabel("")
        self._status_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        test_layout.addWidget(self._status_label)

        btn_row = QHBoxLayout()
        btn_row.setSpacing(12)

        self._test_btn = QPushButton("▶ 开始测试")
        self._test_btn.setFixedHeight(44)
        self._test_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._test_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["success"]}, stop:1 #059669);
                color: white;
                border: none;
                border-radius: 12px;
                font-size: 15px;
                font-weight: bold;
                padding: 0 32px;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #059669, stop:1 #047857);
            }}
            QPushButton:disabled {{
                background-color: #C4C9D4;
            }}
        """)
        self._test_btn.clicked.connect(self._run_test)
        btn_row.addWidget(self._test_btn)

        self._play_btn = QPushButton("🔊 播放结果")
        self._play_btn.setFixedHeight(44)
        self._play_btn.setEnabled(False)
        self._play_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._play_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["accent"]}, stop:1 {COLORS["primary"]});
                color: white;
                border: none;
                border-radius: 12px;
                font-size: 15px;
                font-weight: bold;
                padding: 0 32px;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #D87DF0, stop:1 {COLORS["secondary"]});
            }}
            QPushButton:disabled {{
                background-color: #C4C9D4;
            }}
        """)
        self._play_btn.clicked.connect(self._play_audio)
        btn_row.addWidget(self._play_btn)

        self._clear_log_btn = QPushButton("🗑️ 清空日志")
        self._clear_log_btn.setFixedHeight(44)
        self._clear_log_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._clear_log_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["text_secondary"]};
                border: none;
                border-radius: 12px;
                font-size: 14px;
                padding: 0 20px;
            }}
            QPushButton:hover {{
                background-color: {COLORS["border"]};
            }}
        """)
        self._clear_log_btn.clicked.connect(self._clear_log)
        btn_row.addWidget(self._clear_log_btn)

        btn_row.addStretch()
        test_layout.addLayout(btn_row)

        test_layout.addStretch()
        splitter.addWidget(test_panel)

        log_panel = QWidget()
        log_layout = QVBoxLayout(log_panel)
        log_layout.setContentsMargins(24, 12, 24, 24)
        log_layout.setSpacing(12)

        log_header = QHBoxLayout()
        log_label = QLabel("📝 调试日志")
        log_label.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
        log_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        log_header.addWidget(log_label)
        log_header.addStretch()

        self._log_level_combo = QComboBox()
        self._log_level_combo.addItems(["全部", "调试", "信息", "警告", "错误"])
        self._log_level_combo.setFixedWidth(120)
        self._log_level_combo.setStyleSheet(f"""
            QComboBox {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 8px;
                padding: 6px 10px;
                font-size: 12px;
                background-color: {COLORS["surface"]};
            }}
        """)
        log_header.addWidget(self._log_level_combo)
        log_layout.addLayout(log_header)

        self._log_text = QTextEdit()
        self._log_text.setReadOnly(True)
        self._log_text.setStyleSheet(f"""
            QTextEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 10px;
                padding: 12px;
                font-family: Consolas, monospace;
                font-size: 12px;
                background-color: #1A1A2E;
                color: {COLORS["border"]};
            }}
        """)
        log_layout.addWidget(self._log_text)
        splitter.addWidget(log_panel)

        root.addWidget(splitter, 1)

        self._add_log("INFO", "TTS调试工具已启动")

    def _load_providers(self):
        providers_raw = self.config.get_value("tts/providers", "[]")
        try:
            import json
            providers = json.loads(providers_raw) if isinstance(providers_raw, str) else providers_raw
        except:
            providers = []

        self._provider_combo.clear()
        self._provider_data = {}

        if providers:
            for p in providers:
                name = p.get("name", "")
                if name:
                    self._provider_combo.addItem(name)
                    self._provider_data[name] = p
        else:
            self._provider_combo.addItem("请先配置服务商")

    def _on_provider_changed(self, name: str):
        self._voice_combo.clear()
        provider = self._provider_data.get(name)
        if provider and provider.get("available_voices"):
            voices = provider["available_voices"]
            for v in voices:
                if isinstance(v, dict):
                    voice_name = v.get("name", v.get("id", str(v)))
                    self._voice_combo.addItem(voice_name)
                else:
                    self._voice_combo.addItem(str(v))

    def _sync_voices(self):
        name = self._provider_combo.currentText()
        provider = self._provider_data.get(name)
        if not provider:
            self._add_log("ERROR", "请先选择服务商")
            return

        provider_type = provider.get("type", "")
        base_url = provider.get("base_url", "")
        api_key = provider.get("api_key", "")

        try:
            client = TtsClient(
                provider_type=provider_type,
                base_url=base_url,
                api_key=api_key,
            )
            
            voices = client.get_voices()
            
            self._voice_combo.clear()
            for v in voices:
                if isinstance(v, dict):
                    voice_name = v.get("name", v.get("id", str(v)))
                    self._voice_combo.addItem(voice_name)
                else:
                    self._voice_combo.addItem(str(v))
            
            provider["available_voices"] = voices
            self._save_providers()
            
            self._add_log("INFO", f"成功同步 {len(voices)} 个语音")
        except Exception as e:
            self._add_log("ERROR", f"同步语音失败: {str(e)}")

    def _save_providers(self):
        import json
        providers = []
        for name, data in self._provider_data.items():
            providers.append(data)
        self.config.set_value("tts/providers", json.dumps(providers, ensure_ascii=False))
        self.config.sync()

    def _run_test(self):
        name = self._provider_combo.currentText()
        provider = self._provider_data.get(name)
        if not provider:
            self._add_log("ERROR", "请先选择服务商")
            return

        text = self._text_input.toPlainText().strip()
        if not text:
            self._add_log("ERROR", "请输入测试文本")
            return

        provider_type = provider.get("type", "")
        base_url = provider.get("base_url", "")
        api_key = provider.get("api_key", "")
        voice = self._voice_combo.currentText() or provider.get("voice", "")
        model = provider.get("model", "")

        self._test_btn.setEnabled(False)
        self._progress_bar.setVisible(True)
        self._status_label.setText("正在测试...")
        self._add_log("INFO", f"开始测试: {name}")

        self._test_thread = _TestThread(
            provider_type=provider_type,
            base_url=base_url,
            api_key=api_key,
            voice=voice,
            model=model,
            text=text,
            parent=self
        )
        self._test_thread.finished.connect(self._on_test_finished)
        self._test_thread.error.connect(self._on_test_error)
        self._test_thread.progress.connect(self._on_test_progress)
        self._test_thread.start()

    def _on_test_progress(self, progress: int, message: str):
        self._progress_bar.setValue(progress)
        self._status_label.setText(message)
        self._add_log("DEBUG", message)

    def _on_test_finished(self, audio_path: str, size: str):
        self._audio_path = audio_path
        self._test_btn.setEnabled(True)
        self._play_btn.setEnabled(True)
        self._progress_bar.setVisible(False)
        self._status_label.setText(f"测试完成，文件大小: {size} bytes")
        self._add_log("INFO", f"测试完成，文件大小: {size} bytes")

    def _on_test_error(self, error: str):
        self._test_btn.setEnabled(True)
        self._progress_bar.setVisible(False)
        self._status_label.setText(f"测试失败: {error}")
        self._add_log("ERROR", f"测试失败: {error}")

    def _play_audio(self):
        if not self._audio_path or not os.path.exists(self._audio_path):
            return

        try:
            import pygame.mixer
            if not pygame.mixer.get_init():
                pygame.mixer.init()
            pygame.mixer.music.load(self._audio_path)
            pygame.mixer.music.play()
            self._add_log("INFO", "正在播放音频")
        except Exception as e:
            self._add_log("ERROR", f"播放失败: {str(e)}")

    def _add_log(self, level: str, message: str):
        timestamp = datetime.datetime.now().strftime("%H:%M:%S")
        line = f"[{timestamp}] [{level}] {message}\n"
        self._log_lines.append((level, line))
        self._log_text.append(line)
        self._log_text.verticalScrollBar().setValue(self._log_text.verticalScrollBar().maximum())

    def _clear_log(self):
        self._log_text.clear()
        self._log_lines.clear()
        self._add_log("INFO", "日志已清空")

    def _on_back(self):
        if self._audio_path and os.path.exists(self._audio_path):
            try:
                os.remove(self._audio_path)
            except:
                pass
        self.navigate_back.emit()

    def showEvent(self, event):
        super().showEvent(event)
        self._load_providers()