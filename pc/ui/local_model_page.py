"""本地模型管理页面

展示 / 下载 / 卸载 离线模型，提供依赖检测与系统诊断。
"""

import os
import sys
import time
from typing import Optional

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QPushButton,
    QFrame, QScrollArea, QProgressBar, QMessageBox, QDialog,
    QTextEdit, QListWidget, QListWidgetItem, QSizePolicy,
)
from PyQt6.QtCore import Qt, QTimer, pyqtSignal
from PyQt6.QtGui import QFont, QColor

from local_model_manager import LocalModelManager, DownloadProgress
from local_asr_engine import LocalAsrEngine
from ui.styles import COLORS


class _ModelItemCard(QFrame):
    """单个模型卡: 名称 / 状态 / 进度 / 描述 / 操作。"""

    def __init__(self, model, parent_page, parent=None):
        super().__init__(parent)
        self._model = model
        self._parent_page = parent_page
        self._build_ui()

    def _build_ui(self):
        self.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS["surface"]};
                border-radius: 12px;
                padding: 14px;
                border: 1.5px solid {COLORS["border"]};
            }}
        """)

        layout = QVBoxLayout(self)
        layout.setContentsMargins(14, 12, 14, 12)
        layout.setSpacing(6)

        # 第一行: 名称 + 状态
        title_row = QHBoxLayout()
        title_row.setSpacing(8)

        self._title = QLabel(self._model.name)
        self._title.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
        self._title.setStyleSheet(f"color: {COLORS['text']};")
        title_row.addWidget(self._title)
        title_row.addStretch()

        self._status = QLabel(self._status_text())
        self._status.setFont(QFont("Microsoft YaHei UI", 11))
        self._status.setStyleSheet(self._status_style())
        title_row.addWidget(self._status)
        layout.addLayout(title_row)

        # 描述
        if self._model.description:
            desc = QLabel(self._model.description.replace("\n", " · "))
            desc.setWordWrap(True)
            desc.setFont(QFont("Microsoft YaHei UI", 11))
            desc.setStyleSheet(f"color: {COLORS['text_secondary']};")
            layout.addWidget(desc)

        # 进度条
        self._progress = QProgressBar()
        self._progress.setRange(0, 100)
        self._progress.setValue(0)
        self._progress.setFixedHeight(8)
        self._progress.setStyleSheet(f"""
            QProgressBar {{
                background-color: {COLORS["surface"]};
                border: none;
                border-radius: 4px;
            }}
            QProgressBar::chunk {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS['primary']}, stop:1 {COLORS['accent']});
                border-radius: 4px;
            }}
        """)
        self._progress.setVisible(False)
        layout.addWidget(self._progress)

        self._progress_text = QLabel("")
        self._progress_text.setFont(QFont("Consolas", 10))
        self._progress_text.setStyleSheet(f"color: {COLORS['text_secondary']};")
        self._progress_text.setVisible(False)
        layout.addWidget(self._progress_text)

        # 第二行: 操作按钮
        btn_row = QHBoxLayout()
        btn_row.setSpacing(8)

        # 来源信息
        source_text = self._format_source()
        if source_text:
            source_label = QLabel(source_text)
            source_label.setFont(QFont("Consolas", 10))
            source_label.setStyleSheet(f"color: {COLORS['text_secondary']};")
            btn_row.addWidget(source_label)

        btn_row.addStretch()

        self._install_btn = QPushButton()
        self._install_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._install_btn.setFixedHeight(32)
        self._install_btn.setMinimumWidth(96)
        self._install_btn.clicked.connect(self._on_install_clicked)
        self._update_button()
        btn_row.addWidget(self._install_btn)

        # 取消按钮
        self._cancel_btn = QPushButton("取消")
        self._cancel_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._cancel_btn.setFixedHeight(32)
        self._cancel_btn.setVisible(False)
        self._cancel_btn.clicked.connect(self._on_cancel)
        btn_row.addWidget(self._cancel_btn)

        layout.addLayout(btn_row)

    def _format_source(self) -> str:
        if self._model.tag == "online":
            return "在线服务"
        if not self._model.download_url:
            return "暂未提供下载源"
        # 缩短 URL
        try:
            from urllib.parse import urlparse
            host = urlparse(self._model.download_url).netloc
            return f"源: {host}"
        except Exception:
            return ""

    def _status_text(self) -> str:
        if self._model.tag == "online":
            return "✓ 在线"
        if self._model.installed:
            return "✓ 已安装"
        return "○ 未安装"

    def _status_style(self) -> str:
        if self._model.tag == "online":
            return f"color: {COLORS['info']};"
        if self._model.installed:
            return f"color: {COLORS['success']};"
        return f"color: {COLORS['text_secondary']};"

    def _update_button(self):
        if self._model.tag == "online":
            self._install_btn.setText("无需下载")
            self._install_btn.setEnabled(False)
            self._install_btn.setStyleSheet(_GHOST_BTN_STYLE)
            return
        if self._model.installed:
            self._install_btn.setText("🗑 卸载")
            self._install_btn.setStyleSheet(_DANGER_BTN_STYLE)
        else:
            self._install_btn.setText("⬇ 下载")
            self._install_btn.setStyleSheet(_PRIMARY_BTN_STYLE)

    def update_model(self, model):
        self._model = model
        self._title.setText(model.name)
        self._status.setText(self._status_text())
        self._status.setStyleSheet(self._status_style())
        self._update_button()

    def _on_install_clicked(self):
        if self._model.installed:
            # 卸载
            reply = QMessageBox.question(
                self, "确认卸载",
                f"确定要卸载 {self._model.name} 吗？\n将删除相关文件。",
                QMessageBox.StandardButton.Yes | QMessageBox.StandardButton.No,
                QMessageBox.StandardButton.No,
            )
            if reply == QMessageBox.StandardButton.Yes:
                ok = self._parent_page.manager.delete_model(self._model.id)
                if ok:
                    QMessageBox.information(self, "完成", f"{self._model.name} 已卸载")
                    self._parent_page.refresh()
                else:
                    QMessageBox.warning(self, "失败", "卸载失败")
        else:
            self._progress.setVisible(True)
            self._progress_text.setVisible(True)
            self._install_btn.setVisible(False)
            self._cancel_btn.setVisible(True)
            self._parent_page.manager.download_model(
                self._model.id, self._on_progress
            )

    def _on_cancel(self):
        self._parent_page.manager.cancel_download(self._model.id)
        self._progress.setVisible(False)
        self._progress_text.setVisible(False)
        self._install_btn.setVisible(True)
        self._cancel_btn.setVisible(False)
        self._progress_text.setText("已取消")

    def _on_progress(self, progress: DownloadProgress):
        self._progress.setValue(progress.progress)
        if progress.error:
            self._progress_text.setText(f"⚠️ {progress.status}: {progress.error}")
        else:
            if progress.total_bytes > 0:
                size_mb = progress.downloaded_bytes / 1024 / 1024
                total_mb = progress.total_bytes / 1024 / 1024
                speed_kb = progress.speed / 1024
                self._progress_text.setText(
                    f"{progress.status}  {size_mb:.1f} / {total_mb:.1f} MB"
                    f"  ·  {speed_kb:.0f} KB/s"
                )
            else:
                self._progress_text.setText(progress.status)

        if progress.progress >= 100 or progress.error:
            self._progress.setVisible(False)
            self._progress_text.setVisible(True)
            self._install_btn.setVisible(True)
            self._cancel_btn.setVisible(False)
            self._parent_page.refresh()
            self._update_button()


# 按钮样式
_PRIMARY_BTN_STYLE = f"""
    QPushButton {{
        background-color: {COLORS['primary']};
        color: white;
        border: none;
        border-radius: 6px;
        padding: 4px 16px;
        font-weight: bold;
    }}
    QPushButton:hover {{
        background-color: {COLORS['accent']};
    }}
"""

_DANGER_BTN_STYLE = f"""
    QPushButton {{
        background-color: {COLORS['error']};
        color: white;
        border: none;
        border-radius: 6px;
        padding: 4px 16px;
        font-weight: bold;
    }}
    QPushButton:hover {{
        background-color: #DC2626;
    }}
"""

_GHOST_BTN_STYLE = f"""
    QPushButton {{
        background-color: transparent;
        color: {COLORS['text_secondary']};
        border: 1.5px solid {COLORS["border"]};
        border-radius: 6px;
        padding: 4px 16px;
    }}
    QPushButton:hover {{
        background-color: {COLORS["surface_hover"]};
    }}
"""


class LocalModelPage(QWidget):
    """本地模型管理页。"""

    navigate_back = pyqtSignal()
    model_selected = pyqtSignal(str, str)

    def __init__(self, parent=None):
        super().__init__(parent)
        self.manager = LocalModelManager()
        self._model_cards = {}
        self._init_ui()
        self.refresh()

        # 周期性刷新状态
        self._timer = QTimer(self)
        self._timer.timeout.connect(self._poll_diagnostics)
        self._timer.start(2000)
        self._poll_diagnostics()

    def _init_ui(self):
        root = QVBoxLayout(self)
        root.setContentsMargins(0, 0, 0, 0)
        root.setSpacing(0)

        # 顶部
        top_bar = QFrame()
        top_bar.setFixedHeight(56)
        top_bar.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS["surface"]};
                border-bottom: 1.5px solid {COLORS["border"]};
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
                background-color: {COLORS["surface_hover"]};
            }}
        """)
        back_btn.clicked.connect(self.navigate_back.emit)
        top_layout.addWidget(back_btn)

        title = QLabel("本地模型管理")
        title.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']};")
        top_layout.addWidget(title)
        top_layout.addStretch()

        diag_btn = QPushButton("系统诊断")
        diag_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        diag_btn.setFixedHeight(32)
        diag_btn.setStyleSheet(_PRIMARY_BTN_STYLE)
        diag_btn.clicked.connect(self._show_diagnostics)
        top_layout.addWidget(diag_btn)

        help_btn = QPushButton("📖 安装说明")
        help_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        help_btn.setFixedHeight(32)
        help_btn.setStyleSheet(_GHOST_BTN_STYLE)
        help_btn.clicked.connect(self._show_install_guide)
        top_layout.addWidget(help_btn)

        root.addWidget(top_bar)

        # 诊断 / 概览
        self._overview = QFrame()
        self._overview.setFixedHeight(72)
        self._overview.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS["surface"]};
                border-bottom: 1.5px solid {COLORS["border"]};
            }}
        """)
        overview_layout = QHBoxLayout(self._overview)
        overview_layout.setContentsMargins(20, 8, 20, 8)
        overview_layout.setSpacing(20)

        self._overview_labels = {}
        for key, label in (
            ("models", "模型"),
            ("installed", "已就绪"),
            ("disk", "剩余空间"),
            ("deps", "依赖状态"),
        ):
            box = QVBoxLayout()
            box.setSpacing(2)
            title_lbl = QLabel(label)
            title_lbl.setFont(QFont("Microsoft YaHei UI", 10))
            title_lbl.setStyleSheet(f"color: {COLORS['text_secondary']};")
            value_lbl = QLabel("--")
            value_lbl.setFont(QFont("Microsoft YaHei UI", 13, QFont.Weight.Bold))
            value_lbl.setStyleSheet(f"color: {COLORS['text']};")
            box.addWidget(title_lbl)
            box.addWidget(value_lbl)
            overview_layout.addLayout(box)
            self._overview_labels[key] = value_lbl

        overview_layout.addStretch()

        refresh_btn = QPushButton("🔄 刷新")
        refresh_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        refresh_btn.setFixedHeight(32)
        refresh_btn.setStyleSheet(_GHOST_BTN_STYLE)
        refresh_btn.clicked.connect(self.refresh)
        overview_layout.addWidget(refresh_btn, alignment=Qt.AlignmentFlag.AlignVCenter)

        root.addWidget(self._overview)

        # 模型列表
        scroll = QScrollArea()
        scroll.setWidgetResizable(True)
        scroll.setStyleSheet("""
            QScrollArea {
                background-color: transparent;
                border: none;
            }
        """)

        list_container = QWidget()
        self._list_layout = QVBoxLayout(list_container)
        self._list_layout.setContentsMargins(20, 16, 20, 16)
        self._list_layout.setSpacing(12)
        self._list_layout.addStretch()

        scroll.setWidget(list_container)
        root.addWidget(scroll, 1)

    def refresh(self):
        # 清理
        for card in self._model_cards.values():
            card.setParent(None)
            card.deleteLater()
        self._model_cards.clear()

        models = self.manager.get_models()

        # 分类
        families = ("asr", "tts", "vad", "emotion")
        family_titles = {
            "asr": "🎙 语音识别 (ASR)",
            "tts": "🔊 语音合成 (TTS)",
            "vad": "🔇 语音活动检测 (VAD)",
            "emotion": "💗 情绪识别",
        }
        for fam in families:
            fam_models = [m for m in models if m.family == fam]
            if not fam_models:
                continue
            header = QLabel(family_titles[fam])
            header.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
            header.setStyleSheet(
                f"color: {COLORS['primary']}; margin-top: 8px;"
            )
            self._list_layout.insertWidget(self._list_layout.count() - 1, header)

            for m in fam_models:
                card = _ModelItemCard(m, self, self)
                self._list_layout.insertWidget(self._list_layout.count() - 1, card)
                self._model_cards[m.id] = card

    def _poll_diagnostics(self):
        diag = self.manager.get_diagnostics()
        self._overview_labels["models"].setText(str(diag["models_total"]))
        self._overview_labels["installed"].setText(str(diag["models_installed"]))
        self._overview_labels["disk"].setText(f"{diag['disk_free_gb']:.1f} GB")

        # 依赖检测
        deps = self.manager.check_dependencies()
        engines = LocalAsrEngine.get_available_engines()
        available_count = sum(1 for v in engines.values() if v["installed"])
        if available_count == 0:
            self._overview_labels["deps"].setText("⚠️ 未安装")
            self._overview_labels["deps"].setStyleSheet(f"color: {COLORS['error']};")
        else:
            self._overview_labels["deps"].setText(f"✓ {available_count} 个可用")
            self._overview_labels["deps"].setStyleSheet(f"color: {COLORS['success']};")

    def _show_diagnostics(self):
        diag = self.manager.get_diagnostics()
        deps = self.manager.check_dependencies()
        engines = LocalAsrEngine.get_available_engines()

        lines = []
        lines.append("📊 系统诊断")
        lines.append("=" * 50)
        lines.append(f"  模型目录:    {diag['model_base_path']}")
        lines.append(f"  平台:        {diag['platform']}")
        lines.append(f"  Python:      {diag['python']}")
        lines.append(f"  剩余空间:    {diag['disk_free_gb']} GB / {diag['disk_total_gb']} GB")
        lines.append("")
        lines.append("📦 模型状态")
        lines.append(f"  总模型:      {diag['models_total']}")
        lines.append(f"  已就绪:      {diag['models_installed']}")
        lines.append("")
        lines.append("🐍 Python 依赖")
        for name, ok in deps.items():
            mark = "✓" if ok else "✗"
            lines.append(f"  [{mark}] {name}")
        lines.append("")
        lines.append("🎙 可用 ASR 引擎")
        for name, info in engines.items():
            mark = "✓" if info["installed"] else "✗"
            tag = "离线" if info["offline"] else "在线"
            lines.append(f"  [{mark}] {name} ({tag})")

        QMessageBox.information(self, "系统诊断", "\n".join(lines))

    def _show_install_guide(self):
        text = """
📖 本地语音通话完整部署指南
========================================

【1. 安装 Python 依赖】
   pip install pyaudio pygame vosk SpeechRecognition
   pip install edge-tts  # 可选 - 在线TTS

【2. Windows 安装 pyaudio】
   若 pip install 失败, 推荐:
       pip install pipwin
       pipwin install pyaudio
   或下载 wheel: https://www.lfd.uci.edu/~gohlke/pythonlibs/#pyaudio

【3. macOS 安装 pyaudio】
       brew install portaudio
       pip install pyaudio

【4. 下载离线模型 (推荐)】
   在本页下载:
     ✓ Vosk 中文小模型 (42MB)  - 推荐
     ✓ Vosk 中文大模型 (1.3GB) - 高精度
     ✓ Silero VAD (1.6MB)      - 静音检测

【5. 国内加速镜像 (可选)】
   临时换源:
       pip install -i https://pypi.tuna.tsinghua.edu.cn/simple vosk

【6. 常见问题】
   Q: pyaudio 找不到 PortAudio?
   A: macOS - brew install portaudio; Linux - sudo apt install portaudio19-dev

   Q: Vosk 模型下载很慢?
   A: 已配置 huggingface 镜像源作为回退 URL

   Q: 麦克风无输入?
   A: 检查系统麦克风权限, 在「设置」中确认音频输入设备

   Q: 离线 TTS?
   A: edge-tts 必须联网 (使用 Microsoft 在线服务)
      若需要完全离线, 请下载 coqui-vits-zh (115MB)
"""
        QMessageBox.information(self, "部署指南", text)
