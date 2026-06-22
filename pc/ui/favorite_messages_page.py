import sys
import os
import json
import time
from datetime import datetime

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QFrame, QScrollArea, QDialog, QGraphicsDropShadowEffect,
    QSizePolicy, QApplication
)
from PyQt6.QtCore import Qt, pyqtSignal, QTimer, QPropertyAnimation, QEasingCurve
from PyQt6.QtGui import QFont, QColor, QPainter, QBrush, QPen

from config import ConfigManager
from ui.styles import COLORS, get_card_style, add_shadow


class _FavoriteCard(QFrame):
    unfavorite_requested = pyqtSignal(int)
    copy_requested = pyqtSignal(str)

    def __init__(self, index: int, item: dict, parent=None):
        super().__init__(parent)
        self._index = index
        self._content = item.get("content", "")
        self.setStyleSheet(get_card_style())
        self.setCursor(Qt.CursorShape.PointingHandCursor)

        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(16)
        shadow.setOffset(0, 2)
        shadow.setColor(QColor(0, 0, 0, 20))
        self.setGraphicsEffect(shadow)

        layout = QHBoxLayout(self)
        layout.setContentsMargins(20, 14, 16, 14)
        layout.setSpacing(14)

        icon_label = QLabel("⭐")
        icon_label.setFont(QFont("Microsoft YaHei UI", 22))
        icon_label.setFixedWidth(36)
        icon_label.setAlignment(Qt.AlignmentFlag.AlignTop)
        icon_label.setStyleSheet("background: transparent;")
        layout.addWidget(icon_label)

        info_col = QVBoxLayout()
        info_col.setSpacing(4)

        content = item.get("content", "")
        preview = content[:80] + ("..." if len(content) > 80 else "")
        content_label = QLabel(preview)
        content_label.setFont(QFont("Microsoft YaHei UI", 13))
        content_label.setWordWrap(True)
        content_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        info_col.addWidget(content_label)

        timestamp = item.get("timestamp", "")
        if timestamp:
            time_label = QLabel(timestamp)
            time_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 11px; background: transparent;")
            info_col.addWidget(time_label)

        layout.addLayout(info_col, 1)

        btn_col = QVBoxLayout()
        btn_col.setSpacing(4)

        copy_btn = QPushButton("复制")
        copy_btn.setFixedHeight(28)
        copy_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        copy_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["primary"]};
                border: 1px solid {COLORS["primary"]};
                border-radius: 8px;
                padding: 2px 10px;
                font-size: 12px;
            }}
            QPushButton:hover {{
                background-color: rgba(102, 126, 234, 0.1);
            }}
        """)
        copy_btn.clicked.connect(lambda: self.copy_requested.emit(self._content))
        btn_col.addWidget(copy_btn)

        unfav_btn = QPushButton("取消收藏")
        unfav_btn.setFixedHeight(28)
        unfav_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        unfav_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["text_secondary"]};
                border: 1px solid {COLORS["border"]};
                border-radius: 8px;
                padding: 2px 10px;
                font-size: 12px;
            }}
            QPushButton:hover {{
                color: {COLORS["error"]};
                border-color: {COLORS["error"]};
                background-color: rgba(248, 113, 113, 0.1);
            }}
        """)
        unfav_btn.clicked.connect(lambda: self.unfavorite_requested.emit(self._index))
        btn_col.addWidget(unfav_btn)

        layout.addLayout(btn_col)


class FavoriteMessagesPage(QWidget):
    navigate_back = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._favorite_messages = []
        self._init_ui()
        self._load_data()

    def _init_ui(self):
        root = QVBoxLayout(self)
        root.setContentsMargins(0, 0, 0, 0)
        root.setSpacing(0)

        top_bar = QFrame()
        top_bar.setFixedHeight(64)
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
                color: {COLORS["text"]};
                border: none;
                border-radius: 10px;
                font-size: 18px;
            }}
            QPushButton:hover {{
                background-color: {COLORS["surface"]};
            }}
        """)
        back_btn.clicked.connect(self.navigate_back.emit)
        top_layout.addWidget(back_btn)

        title = QLabel("收藏消息")
        title.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        top_layout.addWidget(title)

        top_layout.addStretch()

        self._count_badge = QLabel()
        self._count_badge.setStyleSheet(f"""
            color: {COLORS["text_secondary"]};
            font-size: 13px;
            background-color: {COLORS["surface"]};
            border-radius: 10px;
            padding: 4px 12px;
        """)
        top_layout.addWidget(self._count_badge)
        root.addWidget(top_bar)

        self._scroll = QScrollArea()
        self._scroll.setWidgetResizable(True)
        self._scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        self._scroll.setStyleSheet("QScrollArea { border: none; background: transparent; }")

        self._list_widget = QWidget()
        self._list_widget.setStyleSheet(f"background-color: {COLORS['bg']};")
        self._list_layout = QVBoxLayout(self._list_widget)
        self._list_layout.setContentsMargins(20, 16, 20, 20)
        self._list_layout.setSpacing(12)
        self._list_layout.addStretch()

        self._empty_label = QLabel("暂无收藏消息")
        self._empty_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._empty_label.setStyleSheet(f"""
            color: {COLORS["text_secondary"]};
            font-size: 15px;
            padding: 80px;
            background: transparent;
        """)
        self._empty_label.hide()
        self._list_layout.insertWidget(0, self._empty_label)

        self._scroll.setWidget(self._list_widget)
        root.addWidget(self._scroll, 1)

    def _load_data(self):
        raw = self.config.get_value("chat/favorite_messages", "[]")
        try:
            self._favorite_messages = json.loads(raw) if isinstance(raw, str) else raw
        except (json.JSONDecodeError, TypeError):
            self._favorite_messages = []
        self._refresh_list()

    def _save_data(self):
        self.config.set_value("chat/favorite_messages", json.dumps(self._favorite_messages, ensure_ascii=False))
        self.config.sync()

    def _refresh_list(self):
        while self._list_layout.count() > 1:
            child = self._list_layout.takeAt(0)
            if child.widget() and child.widget() != self._empty_label:
                child.widget().deleteLater()

        self._count_badge.setText(f"共 {len(self._favorite_messages)} 条")

        if not self._favorite_messages:
            self._empty_label.show()
            self._list_layout.insertWidget(0, self._empty_label)
            return

        self._empty_label.hide()
        for i, item in enumerate(self._favorite_messages):
            card = _FavoriteCard(i, item)
            card.unfavorite_requested.connect(self._unfavorite_message)
            card.copy_requested.connect(self._copy_message)
            self._list_layout.insertWidget(i, card)

    def _unfavorite_message(self, index: int):
        if 0 <= index < len(self._favorite_messages):
            self._favorite_messages.pop(index)
            self._save_data()
            self._refresh_list()

    def _copy_message(self, text: str):
        QApplication.clipboard().setText(text)

    def showEvent(self, event):
        super().showEvent(event)
        self._load_data()
