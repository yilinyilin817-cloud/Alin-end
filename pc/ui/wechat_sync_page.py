import sys
import os
import json
import time

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QFrame, QScrollArea, QGraphicsDropShadowEffect,
)
from PyQt6.QtCore import Qt, QThread, pyqtSignal
from PyQt6.QtGui import QFont, QColor

from config import ConfigManager
from ui.styles import COLORS, get_card_style, add_shadow


class _ConnectThread(QThread):
    finished = pyqtSignal(bool, str)

    def __init__(self, base_url: str, parent=None):
        super().__init__(parent)
        self.base_url = base_url.rstrip("/")

    def run(self):
        try:
            import requests
            r = requests.get(f"{self.base_url}/api/health", timeout=10)
            if r.status_code == 200:
                self.finished.emit(True, "连接成功")
            else:
                self.finished.emit(False, f"服务器返回 HTTP {r.status_code}")
        except Exception as e:
            self.finished.emit(False, str(e))


class _SyncThread(QThread):
    finished = pyqtSignal(bool, str)

    def __init__(self, action: str, base_url: str, parent=None):
        super().__init__(parent)
        self.action = action
        self.base_url = base_url.rstrip("/")

    def run(self):
        try:
            import requests
            if self.action == "upload":
                r = requests.post(f"{self.base_url}/api/wechat/sync/upload", timeout=30)
            elif self.action == "download":
                r = requests.get(f"{self.base_url}/api/wechat/sync/download", timeout=30)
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


class WechatSyncPage(QWidget):
    navigate_back = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._connect_thread = None
        self._sync_thread = None
        self._connected = self.config.get_value("wechat/connected", "false") == "true"
        self._init_ui()
        self._update_connection_ui()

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

        self._build_status_card()
        self._build_settings_card()
        self._build_sync_card()
        self._build_info_card()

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

        title = QLabel("微信同步")
        title.setFont(QFont("Microsoft YaHei UI", 22, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title)
        layout.addStretch()

        return header

    def _build_status_card(self):
        card = QFrame()
        card.setStyleSheet(get_card_style())
        add_shadow(card, blur=20, offset_y=4, alpha=25)

        layout = QVBoxLayout(card)
        layout.setContentsMargins(20, 16, 20, 16)
        layout.setSpacing(12)

        header_label = QLabel("📡 连接状态")
        header_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        header_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(header_label)

        status_row = QHBoxLayout()
        status_row.setSpacing(8)

        status_title = QLabel("当前状态:")
        status_title.setFont(QFont("Microsoft YaHei UI", 14))
        status_title.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        status_row.addWidget(status_title)

        self._status_label = QLabel("未连接")
        self._status_label.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
        self._status_label.setStyleSheet(f"color: {COLORS['error']}; background: transparent;")
        status_row.addWidget(self._status_label)
        status_row.addStretch()

        layout.addLayout(status_row)

        url_row = QHBoxLayout()
        url_row.setSpacing(8)

        url_title = QLabel("服务器地址:")
        url_title.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        url_row.addWidget(url_title)

        self._server_url_label = QLabel()
        self._server_url_label.setStyleSheet(f"color: {COLORS['text']}; font-size: 13px; background: transparent;")
        url_row.addWidget(self._server_url_label, 1)

        layout.addLayout(url_row)

        btn_row = QHBoxLayout()
        btn_row.setSpacing(12)

        self._connect_btn = QPushButton("连接服务器")
        self._connect_btn.setMinimumHeight(44)
        self._connect_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._connect_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                color: white;
                border: none;
                border-radius: 12px;
                font-size: 14px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #5B6FD6, stop:1 #6A3F96);
            }}
            QPushButton:disabled {{
                background-color: #C4C9D4;
                color: #888;
            }}
        """)
        self._connect_btn.clicked.connect(self._on_connect)
        btn_row.addWidget(self._connect_btn)

        self._disconnect_btn = QPushButton("断开连接")
        self._disconnect_btn.setMinimumHeight(44)
        self._disconnect_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._disconnect_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["error"]};
                border: 2px solid {COLORS["error"]};
                border-radius: 12px;
                font-size: 14px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["error"]};
                color: white;
            }}
        """)
        self._disconnect_btn.clicked.connect(self._on_disconnect)
        self._disconnect_btn.setVisible(False)
        btn_row.addWidget(self._disconnect_btn)

        layout.addLayout(btn_row)

        self._connect_status = QLabel()
        self._connect_status.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        layout.addWidget(self._connect_status)

        self._scroll_layout.addWidget(card)

    def _build_settings_card(self):
        card = QFrame()
        card.setStyleSheet(get_card_style())
        add_shadow(card, blur=20, offset_y=4, alpha=25)

        layout = QVBoxLayout(card)
        layout.setContentsMargins(20, 16, 20, 16)
        layout.setSpacing(12)

        header_label = QLabel("⚙️ 服务器设置")
        header_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        header_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(header_label)

        url_label = QLabel("服务器地址")
        url_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        layout.addWidget(url_label)

        url_row = QHBoxLayout()
        url_row.setSpacing(12)

        self._url_input = QLineEdit()
        self._url_input.setPlaceholderText("https://ilink.example.com")
        self._url_input.setMinimumHeight(42)
        saved_url = self.config.get_value("wechat/base_url", "")
        self._url_input.setText(saved_url)
        url_row.addWidget(self._url_input, 1)

        save_url_btn = QPushButton("保存地址")
        save_url_btn.setFixedSize(90, 42)
        save_url_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        save_url_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["primary"]};
                color: white;
                border: none;
                border-radius: 10px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["secondary"]};
            }}
        """)
        save_url_btn.clicked.connect(self._on_save_url)
        url_row.addWidget(save_url_btn)

        layout.addLayout(url_row)

        self._url_status = QLabel()
        self._url_status.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        layout.addWidget(self._url_status)

        self._scroll_layout.addWidget(card)

    def _build_sync_card(self):
        self._sync_card = QFrame()
        self._sync_card.setStyleSheet(get_card_style())
        add_shadow(self._sync_card, blur=20, offset_y=4, alpha=25)

        layout = QVBoxLayout(self._sync_card)
        layout.setContentsMargins(20, 16, 20, 16)
        layout.setSpacing(12)

        header_label = QLabel("🔄 聊天记录同步")
        header_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        header_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(header_label)

        btn_row = QHBoxLayout()
        btn_row.setSpacing(12)

        self._upload_btn = QPushButton("📤 上传聊天记录")
        self._upload_btn.setMinimumHeight(44)
        self._upload_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._upload_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["primary"]};
                color: white;
                border: none;
                border-radius: 12px;
                font-size: 14px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["secondary"]};
            }}
            QPushButton:disabled {{
                background-color: #C4C9D4;
                color: #888;
            }}
        """)
        self._upload_btn.clicked.connect(lambda: self._do_sync("upload"))
        btn_row.addWidget(self._upload_btn)

        self._download_btn = QPushButton("📥 下载聊天记录")
        self._download_btn.setMinimumHeight(44)
        self._download_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._download_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["primary"]};
                border: 2px solid {COLORS["primary"]};
                border-radius: 12px;
                font-size: 14px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["primary"]};
                color: white;
            }}
            QPushButton:disabled {{
                background-color: #C4C9D4;
                border: none;
                color: #888;
            }}
        """)
        self._download_btn.clicked.connect(lambda: self._do_sync("download"))
        btn_row.addWidget(self._download_btn)

        layout.addLayout(btn_row)

        self._last_sync_label = QLabel()
        self._last_sync_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        layout.addWidget(self._last_sync_label)

        self._sync_status = QLabel()
        self._sync_status.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        layout.addWidget(self._sync_status)

        self._sync_card.setVisible(self._connected)
        self._scroll_layout.addWidget(self._sync_card)

    def _build_info_card(self):
        card = QFrame()
        card.setStyleSheet(get_card_style())
        add_shadow(card, blur=16, offset_y=2, alpha=18)

        layout = QVBoxLayout(card)
        layout.setContentsMargins(20, 14, 20, 14)
        layout.setSpacing(8)

        header_label = QLabel("💡 功能说明")
        header_label.setFont(QFont("Microsoft YaHei UI", 13, QFont.Weight.Bold))
        header_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(header_label)

        info_text = QLabel(
            "微信同步功能可以将您的聊天记录与微信iLink服务同步，实现多端消息互通。"
        )
        info_text.setWordWrap(True)
        info_text.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; line-height: 1.6; background: transparent;")
        layout.addWidget(info_text)

        self._scroll_layout.addWidget(card)

    def _update_connection_ui(self):
        base_url = self.config.get_value("wechat/base_url", "")
        self._server_url_label.setText(base_url or "未设置")

        if self._connected:
            self._status_label.setText("已连接")
            self._status_label.setStyleSheet(f"color: {COLORS['success']}; font-size: 14px; font-weight: bold; background: transparent;")
            self._connect_btn.setVisible(False)
            self._disconnect_btn.setVisible(True)
            self._sync_card.setVisible(True)
        else:
            self._status_label.setText("未连接")
            self._status_label.setStyleSheet(f"color: {COLORS['error']}; font-size: 14px; font-weight: bold; background: transparent;")
            self._connect_btn.setVisible(True)
            self._disconnect_btn.setVisible(False)
            self._sync_card.setVisible(False)

        self._refresh_last_sync()

    def _refresh_last_sync(self):
        last_sync = self.config.get_value("wechat/last_sync", "")
        if last_sync:
            self._last_sync_label.setText(f"上次同步: {last_sync}")
        else:
            self._last_sync_label.setText("上次同步: 从未同步")

    def _on_save_url(self):
        url = self._url_input.text().strip()
        if not url:
            self._url_status.setText("请输入服务器地址")
            self._url_status.setStyleSheet(f"color: {COLORS['error']}; font-size: 12px; background: transparent;")
            return

        self.config.set_value("wechat/base_url", url)
        self.config.sync()
        self._server_url_label.setText(url)
        self._url_status.setText("地址已保存")
        self._url_status.setStyleSheet(f"color: {COLORS['success']}; font-size: 12px; background: transparent;")

    def _on_connect(self):
        base_url = self.config.get_value("wechat/base_url", "")
        if not base_url:
            self._connect_status.setText("请先保存服务器地址")
            self._connect_status.setStyleSheet(f"color: {COLORS['error']}; font-size: 13px; background: transparent;")
            return

        self._connect_btn.setEnabled(False)
        self._connect_btn.setText("连接中...")
        self._connect_status.setText("正在连接服务器...")
        self._connect_status.setStyleSheet(f"color: {COLORS['warning']}; font-size: 13px; background: transparent;")

        self._connect_thread = _ConnectThread(base_url, self)
        self._connect_thread.finished.connect(self._on_connect_result)
        self._connect_thread.start()

    def _on_connect_result(self, success: bool, message: str):
        self._connect_btn.setEnabled(True)
        self._connect_btn.setText("连接服务器")

        if success:
            self._connected = True
            self.config.set_value("wechat/connected", "true")
            self.config.sync()
            self._connect_status.setText("连接成功")
            self._connect_status.setStyleSheet(f"color: {COLORS['success']}; font-size: 13px; background: transparent;")
            self._update_connection_ui()
        else:
            self._connect_status.setText(f"连接失败: {message}")
            self._connect_status.setStyleSheet(f"color: {COLORS['error']}; font-size: 13px; background: transparent;")

    def _on_disconnect(self):
        self._connected = False
        self.config.set_value("wechat/connected", "false")
        self.config.sync()
        self._connect_status.setText("已断开连接")
        self._connect_status.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        self._update_connection_ui()

    def _do_sync(self, action: str):
        base_url = self.config.get_value("wechat/base_url", "")
        if not base_url:
            self._sync_status.setText("请先配置服务器地址")
            self._sync_status.setStyleSheet(f"color: {COLORS['error']}; font-size: 13px; background: transparent;")
            return

        self._upload_btn.setEnabled(False)
        self._download_btn.setEnabled(False)

        action_text = "上传" if action == "upload" else "下载"
        self._sync_status.setText(f"正在{action_text}聊天记录...")
        self._sync_status.setStyleSheet(f"color: {COLORS['warning']}; font-size: 13px; background: transparent;")

        self._sync_thread = _SyncThread(action, base_url, self)
        self._sync_thread.finished.connect(self._on_sync_result)
        self._sync_thread.start()

    def _on_sync_result(self, success: bool, message: str):
        self._upload_btn.setEnabled(True)
        self._download_btn.setEnabled(True)

        if success:
            now = time.strftime("%Y-%m-%d %H:%M:%S")
            self.config.set_value("wechat/last_sync", now)
            self.config.sync()
            self._refresh_last_sync()
            self._sync_status.setText(message or "同步完成")
            self._sync_status.setStyleSheet(f"color: {COLORS['success']}; font-size: 13px; background: transparent;")
        else:
            self._sync_status.setText(f"同步失败: {message}")
            self._sync_status.setStyleSheet(f"color: {COLORS['error']}; font-size: 13px; background: transparent;")

    def showEvent(self, event):
        super().showEvent(event)
        self._update_connection_ui()
