import sys
import os
import json

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QFrame, QScrollArea, QDialog, QCheckBox,
    QDialogButtonBox, QGridLayout, QGraphicsDropShadowEffect,
    QSizePolicy, QComboBox, QSlider
)
from PyQt6.QtCore import Qt, QThread, pyqtSignal
from PyQt6.QtGui import QFont, QColor

from config import ConfigManager
from ui.styles import (
    COLORS, get_card_style, add_shadow,
    RADIUS_SM, RADIUS_BASE, RADIUS_LG,
    SPACING_SM, SPACING_BASE, SPACING_LG, SPACING_XL,
    FONT_FAMILY, FONT_SIZE_SM, FONT_SIZE_BASE, FONT_SIZE_LG,
)


class SyncModelsThread(QThread):
    finished = pyqtSignal(bool, list, str)

    def __init__(self, base_url: str, api_key: str):
        super().__init__()
        self.base_url = base_url.rstrip("/")
        self.api_key = api_key

    def run(self):
        try:
            import requests
            headers = {"Authorization": f"Bearer {self.api_key}"}
            r = requests.get(f"{self.base_url}/v1/models", headers=headers, timeout=15)
            if r.status_code == 200:
                data = r.json()
                models = [m.get("id", "") for m in data.get("data", []) if m.get("id")]
                models.sort()
                self.finished.emit(True, models, "")
            else:
                self.finished.emit(False, [], f"HTTP {r.status_code}")
        except Exception as e:
            self.finished.emit(False, [], str(e))


class _SyncThread(QThread):
    finished = pyqtSignal(bool, str)

    def __init__(self, action: str, api_base: str, username: str):
        super().__init__()
        self.action = action
        self.api_base = api_base
        self.username = username

    def run(self):
        try:
            import requests
            base = self.api_base.rstrip("/")
            if self.action == "upload":
                r = requests.post(f"{base}/api/chat/sync/upload",
                                  json={"username": self.username}, timeout=15)
            elif self.action == "download":
                r = requests.get(f"{base}/api/chat/sync/download",
                                 params={"username": self.username}, timeout=15)
            else:
                self.finished.emit(False, "未知操作")
                return
            if r.status_code == 200:
                data = r.json()
                self.finished.emit(data.get("success", False), data.get("message", ""))
            else:
                self.finished.emit(False, f"HTTP {r.status_code}")
        except Exception as e:
            self.finished.emit(False, str(e))


class ExpandableSection(QFrame):
    def __init__(self, icon: str, title: str, expanded: bool = False, parent=None):
        super().__init__(parent)
        self._expanded = expanded
        self.setStyleSheet(get_card_style())
        add_shadow(self, blur=20, offset_y=4, alpha=25)

        self._main_layout = QVBoxLayout(self)
        self._main_layout.setContentsMargins(0, 0, 0, 0)
        self._main_layout.setSpacing(0)

        self._header = QWidget()
        self._header.setCursor(Qt.CursorShape.PointingHandCursor)
        self._header.setStyleSheet("background: transparent;")
        header_layout = QHBoxLayout(self._header)
        header_layout.setContentsMargins(24, 18, 24, 18)
        header_layout.setSpacing(10)

        self._arrow_label = QLabel("▼" if expanded else "▶")
        self._arrow_label.setFont(QFont("Microsoft YaHei UI", 11))
        self._arrow_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        self._arrow_label.setFixedWidth(16)
        header_layout.addWidget(self._arrow_label)

        icon_label = QLabel(icon)
        icon_label.setFont(QFont("Microsoft YaHei UI", 16))
        icon_label.setStyleSheet("background: transparent;")
        header_layout.addWidget(icon_label)

        title_label = QLabel(title)
        title_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        title_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        header_layout.addWidget(title_label)
        header_layout.addStretch()

        self._main_layout.addWidget(self._header)

        self._content = QWidget()
        self._content.setStyleSheet("background: transparent;")
        self._content_layout = QVBoxLayout(self._content)
        self._content_layout.setContentsMargins(24, 0, 24, 20)
        self._content_layout.setSpacing(12)
        self._content.setVisible(expanded)

        self._main_layout.addWidget(self._content)

        self._header.mousePressEvent = lambda _: self._toggle()

    def _toggle(self):
        self._expanded = not self._expanded
        self._content.setVisible(self._expanded)
        self._arrow_label.setText("▼" if self._expanded else "▶")

    def content_layout(self):
        return self._content_layout

    def add_widget(self, widget):
        self._content_layout.addWidget(widget)

    def add_layout(self, layout):
        self._content_layout.addLayout(layout)


class _ProviderDialog(QDialog):
    def __init__(self, provider: dict = None, synced_models: list = None, parent=None):
        super().__init__(parent)
        self.provider = provider or {}
        self._synced_models = synced_models or []
        self.result_data = {}
        self.setWindowTitle("编辑服务商" if provider else "添加新服务商")
        self.setMinimumWidth(500)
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
                border-radius: {RADIUS_BASE};
                padding: {SPACING_BASE} {SPACING_LG};
                font-size: {FONT_SIZE_BASE};
                background-color: {COLORS["surface"]};
            }}
            QLineEdit:focus {{
                border: 1.5px solid {COLORS["primary"]};
                background-color: {COLORS["surface_hover"]};
            }}
            QCheckBox {{
                font-size: {FONT_SIZE_BASE};
                color: {COLORS["text"]};
                spacing: {SPACING_SM};
                background: transparent;
            }}
            QComboBox {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: {RADIUS_BASE};
                padding: {SPACING_BASE} {SPACING_LG};
                font-size: {FONT_SIZE_BASE};
                background-color: {COLORS["surface"]};
            }}
            QComboBox:focus {{
                border: 1.5px solid {COLORS["primary"]};
            }}
            QComboBox::drop-down {{
                border: none;
                width: 30px;
            }}
        """)

        layout = QVBoxLayout(self)
        layout.setSpacing(14)
        layout.setContentsMargins(28, 24, 28, 24)

        title = QLabel("编辑服务商" if self.provider else "添加新服务商")
        title.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title)

        grid = QGridLayout()
        grid.setSpacing(10)

        grid.addWidget(QLabel("名称"), 0, 0)
        self._name_input = QLineEdit()
        self._name_input.setPlaceholderText("如：OpenAI")
        self._name_input.setText(self.provider.get("name", ""))
        grid.addWidget(self._name_input, 0, 1)

        grid.addWidget(QLabel("API 地址"), 1, 0)
        self._url_input = QLineEdit()
        self._url_input.setPlaceholderText("如：https://api.openai.com")
        self._url_input.setText(self.provider.get("base_url", ""))
        grid.addWidget(self._url_input, 1, 1)

        grid.addWidget(QLabel("API 密钥"), 2, 0)
        self._key_input = QLineEdit()
        self._key_input.setPlaceholderText("sk-...")
        self._key_input.setEchoMode(QLineEdit.EchoMode.Password)
        self._key_input.setText(self.provider.get("api_key", ""))
        grid.addWidget(self._key_input, 2, 1)

        grid.addWidget(QLabel("模型"), 3, 0)
        self._model_combo = QComboBox()
        self._model_combo.setEditable(True)
        self._model_combo.setMinimumWidth(260)
        self._refresh_model_list()
        saved_model = self.provider.get("model", "")
        if saved_model:
            idx = self._model_combo.findText(saved_model)
            if idx >= 0:
                self._model_combo.setCurrentIndex(idx)
            else:
                self._model_combo.setEditText(saved_model)
        grid.addWidget(self._model_combo, 3, 1)

        layout.addLayout(grid)

        checks_layout = QHBoxLayout()
        checks_layout.setSpacing(20)

        self._auto_sync_check = QCheckBox("自动同步模型")
        self._auto_sync_check.setChecked(self.provider.get("auto_sync", False))
        self._auto_sync_check.setStyleSheet(f"""
            QCheckBox {{
                font-size: 14px; color: {COLORS['text']}; spacing: 8px; background: transparent;
            }}
        """)
        checks_layout.addWidget(self._auto_sync_check)

        self._active_check = QCheckBox("启用")
        self._active_check.setChecked(self.provider.get("active", True))
        self._active_check.setStyleSheet(f"""
            QCheckBox {{
                font-size: 14px; color: {COLORS['text']}; spacing: 8px; background: transparent;
            }}
        """)
        checks_layout.addWidget(self._active_check)
        checks_layout.addStretch()

        layout.addLayout(checks_layout)

        btns = QDialogButtonBox(QDialogButtonBox.StandardButton.Save | QDialogButtonBox.StandardButton.Cancel)
        btns.accepted.connect(self._on_save)
        btns.rejected.connect(self.reject)
        btns.setStyleSheet(f"""
            QPushButton {{
                border-radius: {RADIUS_BASE};
                padding: {SPACING_BASE} {SPACING_XL};
                font-size: {FONT_SIZE_BASE};
                font-weight: bold;
                min-width: 80px;
                font-family: {FONT_FAMILY};
            }}
            QPushButton:first-child {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                color: white;
                border: none;
            }}
            QPushButton:last-child {{
                background-color: {COLORS["surface"]};
                color: {COLORS["text_secondary"]};
                border: none;
            }}
        """)
        layout.addWidget(btns)

    def _refresh_model_list(self):
        self._model_combo.clear()
        for m in self._synced_models:
            self._model_combo.addItem(m)

    def _on_save(self):
        name = self._name_input.text().strip()
        url = self._url_input.text().strip()
        key = self._key_input.text().strip()
        model = self._model_combo.currentText().strip()

        if not name or not url or not key or not model:
            return

        self.result_data = {
            "name": name,
            "base_url": url,
            "api_key": key,
            "model": model,
            "auto_sync": self._auto_sync_check.isChecked(),
            "active": self._active_check.isChecked(),
            "is_default": self.provider.get("is_default", False),
        }
        self.accept()


class _ProviderCard(QFrame):
    edit_requested = pyqtSignal(int)
    delete_requested = pyqtSignal(int)
    set_default_requested = pyqtSignal(int)
    toggle_active_requested = pyqtSignal(int, bool)

    def __init__(self, index: int, provider: dict, is_default: bool = False, parent=None):
        super().__init__(parent)
        self.index = index
        self.setStyleSheet(get_card_style())
        add_shadow(self, blur=20, offset_y=4, alpha=25)

        layout = QHBoxLayout(self)
        layout.setContentsMargins(20, 16, 16, 16)
        layout.setSpacing(12)

        self._active_check = QCheckBox()
        self._active_check.setChecked(provider.get("active", True))
        self._active_check.setToolTip("启用/停用此服务商")
        self._active_check.stateChanged.connect(
            lambda s: self.toggle_active_requested.emit(self.index, bool(s))
        )
        layout.addWidget(self._active_check, alignment=Qt.AlignmentFlag.AlignTop)

        if is_default:
            star = QLabel("⭐")
            star.setStyleSheet("font-size: 20px; background: transparent;")
            layout.addWidget(star, alignment=Qt.AlignmentFlag.AlignTop)

        info_col = QVBoxLayout()
        info_col.setSpacing(4)

        name_row = QHBoxLayout()
        name_label = QLabel(provider.get("name", "未命名"))
        name_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        name_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        name_row.addWidget(name_label)

        if is_default:
            badge = QLabel("默认")
            badge.setStyleSheet(f"""
                background-color: {COLORS["primary"]};
                color: white;
                border-radius: 8px;
                padding: 2px 10px;
                font-size: 11px;
                font-weight: bold;
            """)
            name_row.addWidget(badge)
        name_row.addStretch()
        info_col.addLayout(name_row)

        model_label = QLabel(f"模型：{provider.get('model', '-')}")
        model_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        info_col.addWidget(model_label)

        url_text = provider.get("base_url", "")
        if len(url_text) > 40:
            url_text = url_text[:40] + "..."
        url_label = QLabel(f"地址：{url_text}")
        url_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        info_col.addWidget(url_label)

        layout.addLayout(info_col, 1)

        btn_col = QVBoxLayout()
        btn_col.setSpacing(6)

        edit_btn = QPushButton("编辑")
        edit_btn.setFixedSize(64, 34)
        edit_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        edit_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["primary"]};
                color: white;
                border: none;
                border-radius: 8px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["secondary"]};
            }}
        """)
        edit_btn.clicked.connect(lambda: self.edit_requested.emit(self.index))
        btn_col.addWidget(edit_btn)

        del_btn = QPushButton("删除")
        del_btn.setFixedSize(64, 34)
        del_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        del_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: rgba(248, 113, 113, 0.1);
                color: {COLORS["error"]};
                border: none;
                border-radius: {RADIUS_SM};
                font-size: {FONT_SIZE_SM};
            }}
            QPushButton:hover {{
                background-color: rgba(248, 113, 113, 0.2);
            }}
        """)
        del_btn.clicked.connect(lambda: self.delete_requested.emit(self.index))
        btn_col.addWidget(del_btn)

        if not is_default:
            set_def_btn = QPushButton("设默认")
            set_def_btn.setFixedSize(64, 34)
            set_def_btn.setCursor(Qt.CursorShape.PointingHandCursor)
            set_def_btn.setStyleSheet(f"""
                QPushButton {{
                    background-color: {COLORS["surface"]};
                    color: {COLORS["text_secondary"]};
                    border: none;
                    border-radius: {RADIUS_SM};
                    font-size: {FONT_SIZE_SM};
                    font-family: {FONT_FAMILY};
                }}
                QPushButton:hover {{
                    background-color: {COLORS["primary"]};
                    color: white;
                }}
            """)
            set_def_btn.clicked.connect(lambda: self.set_default_requested.emit(self.index))
            btn_col.addWidget(set_def_btn)

        layout.addLayout(btn_col)


class SettingsPage(QWidget):
    provider_saved = pyqtSignal()
    navigate_to_tts = pyqtSignal()
    navigate_to_voice = pyqtSignal()
    navigate_to_member = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._sync_thread = None
        self._models_thread = None
        self._synced_models = []
        self._init_ui()

    def _init_ui(self):
        root = QVBoxLayout(self)
        root.setContentsMargins(24, 20, 24, 20)
        root.setSpacing(16)

        header = QHBoxLayout()
        title = QLabel("设置")
        title.setFont(QFont("Microsoft YaHei UI", 22, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        header.addWidget(title)
        header.addStretch()

        member_btn = QPushButton("👑 会员中心")
        member_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        member_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["vip_gold"]};
                border: 2px solid {COLORS["vip_gold"]};
                border-radius: 10px;
                padding: 8px 18px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["vip_gold"]};
                color: white;
            }}
        """)
        header.addWidget(member_btn)
        member_btn.clicked.connect(self.navigate_to_member.emit)
        self._member_btn = member_btn

        root.addLayout(header)

        self._scroll = QScrollArea()
        self._scroll.setWidgetResizable(True)
        self._scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        self._scroll.setStyleSheet("QScrollArea { border: none; background: transparent; }")

        self._scroll_content = QWidget()
        self._scroll_layout = QVBoxLayout(self._scroll_content)
        self._scroll_layout.setContentsMargins(0, 0, 8, 0)
        self._scroll_layout.setSpacing(16)

        self._build_llm_section()
        self._build_tts_section()
        self._build_behavior_section()
        self._build_visual_section()
        self._build_sync_section()

        self._scroll_layout.addStretch()

        self._scroll.setWidget(self._scroll_content)
        root.addWidget(self._scroll, 1)

    def _build_llm_section(self):
        self._llm_section = ExpandableSection("🤖", "LLM 模型配置", expanded=True)
        lay = self._llm_section.content_layout()

        self._llm_info_label = QLabel()
        self._llm_info_label.setStyleSheet(f"color: {COLORS['text']}; font-size: 14px; background: transparent;")
        lay.addWidget(self._llm_info_label)

        btn_row = QHBoxLayout()
        btn_row.setSpacing(10)

        edit_current_btn = QPushButton("编辑")
        edit_current_btn.setFixedHeight(38)
        edit_current_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        edit_current_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["primary"]};
                color: white; border: none; border-radius: 10px;
                font-size: 13px; font-weight: bold; padding: 0 20px;
            }}
            QPushButton:hover {{
                background-color: {COLORS["secondary"]};
            }}
        """)
        edit_current_btn.clicked.connect(self._edit_current_provider)
        btn_row.addWidget(edit_current_btn)

        sync_models_btn = QPushButton("同步模型列表")
        sync_models_btn.setFixedHeight(38)
        sync_models_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        sync_models_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["primary"]};
                border: 2px solid {COLORS["primary"]};
                border-radius: 10px;
                font-size: 13px; font-weight: bold; padding: 0 20px;
            }}
            QPushButton:hover {{
                background-color: {COLORS["primary"]};
                color: white;
            }}
        """)
        sync_models_btn.clicked.connect(self._sync_models)
        btn_row.addWidget(sync_models_btn)
        btn_row.addStretch()

        lay.addLayout(btn_row)

        model_row = QHBoxLayout()
        model_row.setSpacing(12)
        model_lbl = QLabel("切换模型")
        model_lbl.setFont(QFont("Microsoft YaHei UI", 13))
        model_lbl.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        model_row.addWidget(model_lbl)

        self._model_selector = QComboBox()
        self._model_selector.setMinimumWidth(260)
        self._model_selector.setStyleSheet(f"""
            QComboBox {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: {RADIUS_BASE};
                padding: {SPACING_SM} {SPACING_LG};
                font-size: {FONT_SIZE_SM};
                background-color: {COLORS["surface"]};
                font-family: {FONT_FAMILY};
            }}
            QComboBox:focus {{
                border: 1.5px solid {COLORS["primary"]};
            }}
            QComboBox::drop-down {{
                border: none;
                width: 30px;
            }}
        """)
        self._model_selector.currentTextChanged.connect(self._on_model_selected)
        model_row.addWidget(self._model_selector)
        model_row.addStretch()
        lay.addLayout(model_row)

        self._model_sync_status = QLabel()
        self._model_sync_status.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        lay.addWidget(self._model_sync_status)

        sep = QFrame()
        sep.setFrameShape(QFrame.Shape.HLine)
        sep.setStyleSheet(f"background-color: {COLORS['border']}; max-height: 1px;")
        lay.addWidget(sep)

        add_btn = QPushButton("＋  添加新服务商")
        add_btn.setMinimumHeight(46)
        add_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        add_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                color: white;
                border: none;
                border-radius: 14px;
                font-size: 15px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #5B6FD6, stop:1 #6A3F96);
            }}
        """)
        add_btn.clicked.connect(self._add_provider)
        lay.addWidget(add_btn)

        self._list_widget = QWidget()
        self._list_widget.setStyleSheet("background: transparent;")
        self._list_layout = QVBoxLayout(self._list_widget)
        self._list_layout.setContentsMargins(0, 0, 0, 0)
        self._list_layout.setSpacing(12)
        self._list_layout.addStretch()
        lay.addWidget(self._list_widget)

        self._scroll_layout.addWidget(self._llm_section)

    def _build_tts_section(self):
        self._tts_section = ExpandableSection("🔊", "语音服务配置")
        lay = self._tts_section.content_layout()

        self._tts_info_label = QLabel()
        self._tts_info_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        lay.addWidget(self._tts_info_label)

        btn_row = QHBoxLayout()
        btn_row.setSpacing(10)

        tts_cfg_btn = QPushButton("配置语音")
        tts_cfg_btn.setFixedHeight(40)
        tts_cfg_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        tts_cfg_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["accent"]});
                color: white; border: none; border-radius: 10px;
                font-size: 14px; font-weight: bold; padding: 0 24px;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #5B6FD6, stop:1 #D87DE8);
            }}
        """)
        tts_cfg_btn.clicked.connect(self.navigate_to_tts.emit)
        btn_row.addWidget(tts_cfg_btn)

        voice_btn = QPushButton("语音通话")
        voice_btn.setFixedHeight(40)
        voice_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        voice_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["primary"]};
                border: 2px solid {COLORS["primary"]};
                border-radius: 10px;
                font-size: 14px; font-weight: bold; padding: 0 24px;
            }}
            QPushButton:hover {{
                background-color: {COLORS["primary"]};
                color: white;
            }}
        """)
        voice_btn.clicked.connect(self.navigate_to_voice.emit)
        btn_row.addWidget(voice_btn)
        btn_row.addStretch()

        lay.addLayout(btn_row)

        self._tts_provider_list = QWidget()
        self._tts_provider_list.setStyleSheet("background: transparent;")
        self._tts_list_layout = QVBoxLayout(self._tts_provider_list)
        self._tts_list_layout.setContentsMargins(0, 0, 0, 0)
        self._tts_list_layout.setSpacing(8)
        lay.addWidget(self._tts_provider_list)

        self._scroll_layout.addWidget(self._tts_section)

    def _build_behavior_section(self):
        self._behavior_section = ExpandableSection("💡", "伴侣行为设置")
        lay = self._behavior_section.content_layout()

        self._multi_bubble_cb = QCheckBox("多段式气泡回复")
        self._multi_bubble_cb.setChecked(
            self.config.get_value("settings/multi_bubble", "false") == "true"
        )
        self._multi_bubble_cb.setStyleSheet(f"""
            QCheckBox {{
                font-size: 14px; color: {COLORS['text']}; spacing: 8px; background: transparent;
            }}
        """)
        self._multi_bubble_cb.stateChanged.connect(
            lambda s: self._save_setting("settings/multi_bubble", "true" if s else "false")
        )
        lay.addWidget(self._multi_bubble_cb)

        self._auto_read_cb = QCheckBox("自动朗读回复")
        self._auto_read_cb.setChecked(
            self.config.get_value("settings/auto_read", "false") == "true"
        )
        self._auto_read_cb.setStyleSheet(f"""
            QCheckBox {{
                font-size: 14px; color: {COLORS['text']}; spacing: 8px; background: transparent;
            }}
        """)
        self._auto_read_cb.stateChanged.connect(
            lambda s: self._save_setting("settings/auto_read", "true" if s else "false")
        )
        lay.addWidget(self._auto_read_cb)

        opacity_row = QHBoxLayout()
        opacity_row.setSpacing(12)

        opacity_lbl = QLabel("聊天背景透明度")
        opacity_lbl.setFont(QFont("Microsoft YaHei UI", 14))
        opacity_lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        opacity_row.addWidget(opacity_lbl)

        self._opacity_slider = QSlider(Qt.Orientation.Horizontal)
        self._opacity_slider.setRange(0, 100)
        saved_opacity = self.config.get_value("settings/bg_opacity", "100")
        try:
            self._opacity_slider.setValue(int(saved_opacity))
        except (ValueError, TypeError):
            self._opacity_slider.setValue(100)
        self._opacity_slider.setStyleSheet(f"""
            QSlider::groove:horizontal {{
                border: none;
                height: 8px;
                background: {COLORS["surface_active"]};
                border-radius: 4px;
            }}
            QSlider::handle:horizontal {{
                background: {COLORS["primary"]};
                border: none;
                width: 20px;
                height: 20px;
                margin: -6px 0;
                border-radius: 10px;
            }}
            QSlider::sub-page:horizontal {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["accent"]});
                border-radius: 4px;
            }}
        """)
        self._opacity_slider.valueChanged.connect(
            lambda v: self._save_setting("settings/bg_opacity", str(v))
        )
        opacity_row.addWidget(self._opacity_slider, 1)

        self._opacity_value_label = QLabel(f"{self._opacity_slider.value()}%")
        self._opacity_value_label.setFont(QFont("Microsoft YaHei UI", 13))
        self._opacity_value_label.setFixedWidth(44)
        self._opacity_value_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._opacity_value_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        self._opacity_slider.valueChanged.connect(
            lambda v: self._opacity_value_label.setText(f"{v}%")
        )
        opacity_row.addWidget(self._opacity_value_label)

        lay.addLayout(opacity_row)

        self._scroll_layout.addWidget(self._behavior_section)

    def _build_visual_section(self):
        self._visual_section = ExpandableSection("🎨", "界面个性化")
        lay = self._visual_section.content_layout()

        row = QHBoxLayout()
        row.setSpacing(12)

        lbl = QLabel("气泡样式")
        lbl.setFont(QFont("Microsoft YaHei UI", 14))
        lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        row.addWidget(lbl)

        self._bubble_combo = QComboBox()
        self._bubble_combo.addItems(["默认", "薄荷绿", "粉蓝流光", "赛博霓虹", "黑金尊享", "薰衣草紫", "极光绿"])
        saved_style = self.config.get_value("settings/bubble_style", "默认")
        idx = self._bubble_combo.findText(saved_style)
        if idx >= 0:
            self._bubble_combo.setCurrentIndex(idx)
        self._bubble_combo.currentTextChanged.connect(
            lambda t: self._save_setting("settings/bubble_style", t)
        )
        self._bubble_combo.setMinimumWidth(180)
        self._bubble_combo.setStyleSheet(f"""
            QComboBox {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: {RADIUS_BASE};
                padding: {SPACING_SM} {SPACING_LG};
                font-size: {FONT_SIZE_BASE};
                background-color: {COLORS["surface"]};
                font-family: {FONT_FAMILY};
            }}
            QComboBox:focus {{
                border: 1.5px solid {COLORS["primary"]};
            }}
            QComboBox::drop-down {{
                border: none;
                width: 30px;
            }}
        """)
        row.addWidget(self._bubble_combo)
        row.addStretch()

        lay.addLayout(row)

        self._scroll_layout.addWidget(self._visual_section)

    def _build_sync_section(self):
        self._sync_section = ExpandableSection("☁️", "数据同步")
        lay = self._sync_section.content_layout()

        btn_row = QHBoxLayout()
        btn_row.setSpacing(12)

        upload_btn = QPushButton("📤 上传聊天记录")
        upload_btn.setMinimumHeight(44)
        upload_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        upload_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["primary"]};
                color: white; border: none; border-radius: 12px;
                font-size: 14px; font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["secondary"]};
            }}
            QPushButton:disabled {{
                background-color: {COLORS["surface_active"]};
            }}
        """)
        upload_btn.clicked.connect(lambda: self._do_sync("upload"))
        btn_row.addWidget(upload_btn)

        download_btn = QPushButton("📥 下载聊天记录")
        download_btn.setMinimumHeight(44)
        download_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        download_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["primary"]};
                border: 2px solid {COLORS["primary"]};
                border-radius: 12px;
                font-size: 14px; font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["primary"]};
                color: white;
            }}
            QPushButton:disabled {{
                background-color: {COLORS["surface_active"]};
                border: none; color: {COLORS["text_muted"]};
            }}
        """)
        download_btn.clicked.connect(lambda: self._do_sync("download"))
        btn_row.addWidget(download_btn)

        lay.addLayout(btn_row)

        self._sync_status = QLabel()
        self._sync_status.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        lay.addWidget(self._sync_status)

        self._upload_btn = upload_btn
        self._download_btn = download_btn

        self._scroll_layout.addWidget(self._sync_section)

    def _save_setting(self, key: str, value: str):
        self.config.set_value(key, value)
        self.config.sync()

    def _refresh_current_provider_info(self):
        current = self.config.get_current_ai_provider()
        name = current.get("name", "")
        base_url = current.get("base_url", "")
        model = current.get("model", "")
        if name:
            self._llm_info_label.setText(f"当前：{name}　｜　{base_url}　｜　模型：{model}")
        else:
            self._llm_info_label.setText("尚未配置 AI 服务商，请添加或同步模型")

        self._model_selector.blockSignals(True)
        self._model_selector.clear()
        if model:
            self._model_selector.addItem(model)
        saved_models = self.config.get_value("providers/synced_models", "")
        if saved_models:
            try:
                for m in json.loads(saved_models):
                    if m != model:
                        self._model_selector.addItem(m)
            except (json.JSONDecodeError, TypeError):
                pass
        self._model_selector.blockSignals(False)

    def _refresh_tts_info(self):
        tts_providers_raw = self.config.get_value("tts/providers", "[]")
        try:
            tts_providers = json.loads(tts_providers_raw) if isinstance(tts_providers_raw, str) else tts_providers_raw
        except (json.JSONDecodeError, TypeError):
            tts_providers = []
        current_id = self.config.get_value("tts/current", "")
        active_provider = None
        for p in tts_providers:
            if p.get("id") == current_id:
                active_provider = p
                break
        if not active_provider and tts_providers:
            active_provider = tts_providers[0]

        if active_provider:
            name = active_provider.get("name", "")
            ptype = active_provider.get("type", "")
            voice = active_provider.get("voice", "")
            self._tts_info_label.setText(f"当前服务商：{name}（{ptype}）　｜　语音音色：{voice or '未设置'}")
        else:
            self._tts_info_label.setText("尚未配置语音服务，点击下方按钮开始设置")

        while self._tts_list_layout.count():
            child = self._tts_list_layout.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

        for p in tts_providers:
            is_active = (p.get("id") == current_id) or (not current_id and p == tts_providers[0])
            card = QFrame()
            card.setStyleSheet(get_card_style())
            add_shadow(card, blur=12, offset_y=2, alpha=18)
            card_layout = QHBoxLayout(card)
            card_layout.setContentsMargins(16, 12, 16, 12)
            card_layout.setSpacing(10)

            name_lbl = QLabel(p.get("name", ""))
            name_lbl.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
            name_lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
            card_layout.addWidget(name_lbl)

            type_lbl = QLabel(f"类型：{p.get('type', '未知')}")
            type_lbl.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
            card_layout.addWidget(type_lbl)

            voice_lbl = QLabel(f"音色：{p.get('voice', '未设置')}")
            voice_lbl.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
            card_layout.addWidget(voice_lbl)

            if is_active:
                active_badge = QLabel("✓ 使用中")
                active_badge.setStyleSheet(f"""
                    color: {COLORS["success"]}; font-size: 12px; font-weight: bold;
                    background-color: rgba(16, 185, 129, 0.1);
                    border-radius: 8px; padding: 4px 10px;
                """)
                card_layout.addWidget(active_badge)

            card_layout.addStretch()
            self._tts_list_layout.addWidget(card)

    def _sync_models(self):
        current = self.config.get_current_ai_provider()
        base_url = current.get("base_url", "")
        api_key = current.get("api_key", "")
        if not base_url or not api_key:
            self._model_sync_status.setText("请先配置服务商的 API 地址和密钥")
            self._model_sync_status.setStyleSheet(f"color: {COLORS['error']}; font-size: 12px; background: transparent;")
            return

        self._model_sync_status.setText("正在同步模型列表...")
        self._model_sync_status.setStyleSheet(f"color: {COLORS['warning']}; font-size: 12px; background: transparent;")

        self._models_thread = SyncModelsThread(base_url, api_key)
        self._models_thread.finished.connect(self._on_models_synced)
        self._models_thread.start()

    def _on_models_synced(self, success: bool, models: list, error: str):
        if success:
            self._synced_models = models
            self._model_sync_status.setText(f"同步成功，共 {len(models)} 个模型")
            self._model_sync_status.setStyleSheet(f"color: {COLORS['success']}; font-size: 12px; background: transparent;")

            self.config.set_value("providers/synced_models", json.dumps(models))
            self.config.sync()

            current = self.config.get_current_ai_provider()
            current_model = current.get("model", "")

            self._model_selector.blockSignals(True)
            self._model_selector.clear()
            for m in models:
                self._model_selector.addItem(m)
            if current_model:
                idx = self._model_selector.findText(current_model)
                if idx >= 0:
                    self._model_selector.setCurrentIndex(idx)
            self._model_selector.blockSignals(False)
        else:
            self._model_sync_status.setText(f"同步失败：{error}")
            self._model_sync_status.setStyleSheet(f"color: {COLORS['error']}; font-size: 12px; background: transparent;")

    def _on_model_selected(self, model_name: str):
        if not model_name:
            return
        current = self.config.get_current_ai_provider()
        if current.get("model") == model_name:
            return
        self.config.set_current_ai_provider(
            current.get("name", ""),
            current.get("base_url", ""),
            current.get("api_key", ""),
            model_name,
        )
        self.config.sync()
        self.provider_saved.emit()
        self._refresh_current_provider_info()

    def _edit_current_provider(self):
        providers = self.config.get_saved_ai_providers()
        current = self.config.get_current_ai_provider()
        current_name = current.get("name", "")
        target_idx = -1
        for i, p in enumerate(providers):
            if p.get("name") == current_name:
                target_idx = i
                break
        if target_idx >= 0:
            self._edit_provider(target_idx)
        else:
            self._add_provider()

    def refresh_providers(self):
        while self._list_layout.count() > 1:
            child = self._list_layout.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

        providers = self.config.get_saved_ai_providers()
        current = self.config.get_current_ai_provider()
        current_name = current.get("name", "")

        if not providers:
            empty = QLabel("还没有配置任何服务商，点击上方按钮添加。")
            empty.setAlignment(Qt.AlignmentFlag.AlignCenter)
            empty.setStyleSheet(f"""
                color: {COLORS["text_secondary"]}; font-size: 14px;
                padding: 40px; background: transparent;
            """)
            self._list_layout.insertWidget(0, empty)
            return

        for i, p in enumerate(providers):
            is_def = p.get("is_default", False) or p.get("name") == current_name
            card = _ProviderCard(i, p, is_default=is_def)
            card.edit_requested.connect(self._edit_provider)
            card.delete_requested.connect(self._delete_provider)
            card.set_default_requested.connect(self._set_default)
            card.toggle_active_requested.connect(self._toggle_active)
            self._list_layout.insertWidget(i, card)

    def showEvent(self, event):
        super().showEvent(event)
        self.refresh_providers()
        self._refresh_current_provider_info()
        self._refresh_tts_info()

    def _add_provider(self):
        dlg = _ProviderDialog(synced_models=self._synced_models, parent=self)
        if dlg.exec() == QDialog.DialogCode.Accepted:
            data = dlg.result_data
            self.config.add_ai_provider(data)
            if data.get("is_default") or data.get("active"):
                self._apply_active(data)
            self.refresh_providers()
            self._refresh_current_provider_info()
            self.provider_saved.emit()

    def _edit_provider(self, index: int):
        providers = self.config.get_saved_ai_providers()
        if 0 <= index < len(providers):
            dlg = _ProviderDialog(providers[index], synced_models=self._synced_models, parent=self)
            if dlg.exec() == QDialog.DialogCode.Accepted:
                data = dlg.result_data
                self.config.update_ai_provider(index, data)
                if data.get("is_default") or data.get("active"):
                    self._apply_active(data)
                self.refresh_providers()
                self._refresh_current_provider_info()
                self.provider_saved.emit()

    def _delete_provider(self, index: int):
        self.config.delete_ai_provider(index)
        self.refresh_providers()
        self._refresh_current_provider_info()
        self.provider_saved.emit()

    def _set_default(self, index: int):
        providers = self.config.get_saved_ai_providers()
        for i, p in enumerate(providers):
            p["is_default"] = (i == index)
        self.config.save_ai_providers(providers)
        self._apply_active(providers[index])
        self.refresh_providers()
        self._refresh_current_provider_info()
        self.provider_saved.emit()

    def _toggle_active(self, index: int, active: bool):
        providers = self.config.get_saved_ai_providers()
        if 0 <= index < len(providers):
            providers[index]["active"] = active
            self.config.save_ai_providers(providers)
            if active:
                self._apply_active(providers[index])
            self.refresh_providers()
            self._refresh_current_provider_info()
            self.provider_saved.emit()

    def _apply_active(self, provider: dict):
        self.config.set_current_ai_provider(
            provider["name"],
            provider["base_url"],
            provider["api_key"],
            provider["model"],
        )

    def _do_sync(self, action: str):
        username = self.config.get_username()
        if not username:
            self._sync_status.setText("请先登录后再同步")
            self._sync_status.setStyleSheet(f"color: {COLORS['error']}; font-size: 13px; background: transparent;")
            return
        self._upload_btn.setEnabled(False)
        self._download_btn.setEnabled(False)
        self._sync_status.setText("同步中...")
        self._sync_status.setStyleSheet(f"color: {COLORS['warning']}; font-size: 13px; background: transparent;")

        base = self.config.get_api_base_url()
        self._sync_thread = _SyncThread(action, base, username)
        self._sync_thread.finished.connect(self._on_sync_result)
        self._sync_thread.start()

    def _on_sync_result(self, success: bool, message: str):
        self._upload_btn.setEnabled(True)
        self._download_btn.setEnabled(True)
        if success:
            self._sync_status.setText(f"{message or '同步完成'}")
            self._sync_status.setStyleSheet(f"color: {COLORS['success']}; font-size: 13px; background: transparent;")
        else:
            self._sync_status.setText(f"{message or '同步失败'}")
            self._sync_status.setStyleSheet(f"color: {COLORS['error']}; font-size: 13px; background: transparent;")
