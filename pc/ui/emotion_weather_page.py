import sys
import os
import json
import time

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from datetime import datetime, timedelta
from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QFrame, QScrollArea, QGraphicsDropShadowEffect,
    QSizePolicy
)
from PyQt6.QtCore import Qt, pyqtSignal
from PyQt6.QtGui import QFont, QColor, QPainter, QBrush, QPen

from config import ConfigManager
from ui.styles import COLORS, get_card_style, add_shadow


MOOD_EMOJIS = ["😊", "😐", "😢", "😠", "😴"]
MOOD_SCORES = {"😊": 90, "😐": 60, "😢": 30, "😠": 20, "😴": 50}


def _get_weather_info(score: int) -> tuple:
    if score >= 80:
        return "☀️", "晴朗", "#FFD700"
    elif score >= 60:
        return "⛅", "多云", "#87CEEB"
    elif score >= 40:
        return "🌧️", "小雨", "#6B7280"
    else:
        return "⛈️", "暴风雨", "#EF4444"


def _get_score_color(score: int) -> str:
    if score >= 80:
        return COLORS["success"]
    elif score >= 60:
        return COLORS["primary"]
    elif score >= 40:
        return COLORS["warning"]
    else:
        return COLORS["error"]


class _MoodBar(QWidget):
    def __init__(self, score: int, parent=None):
        super().__init__(parent)
        self._score = score
        self.setFixedHeight(8)

    def paintEvent(self, event):
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        w = self.width()
        h = self.height()

        painter.setBrush(QBrush(QColor(COLORS["border"])))
        painter.setPen(Qt.PenStyle.NoPen)
        painter.drawRoundedRect(0, 0, w, h, 4, 4)

        bar_w = int(w * self._score / 100)
        color = QColor(_get_score_color(self._score))
        painter.setBrush(QBrush(color))
        painter.drawRoundedRect(0, 0, bar_w, h, 4, 4)
        painter.end()


class _MoodChart(QWidget):
    def __init__(self, entries: list, parent=None):
        super().__init__(parent)
        self._entries = entries
        self.setFixedHeight(160)

    def paintEvent(self, event):
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        w = self.width()
        h = self.height()

        today = datetime.now().date()
        days = []
        for i in range(6, -1, -1):
            day = today - timedelta(days=i)
            day_str = day.strftime("%Y-%m-%d")
            score = 0
            for e in self._entries:
                if e.get("date", "").startswith(day_str):
                    score = e.get("score", 0)
                    break
            days.append((day.strftime("%m/%d"), score))

        bar_count = len(days)
        if bar_count == 0:
            painter.end()
            return

        margin = 20
        chart_w = w - margin * 2
        chart_h = h - 50
        bar_w = min(30, chart_w // bar_count - 8)
        gap = (chart_w - bar_w * bar_count) / (bar_count + 1)

        for i, (label, score) in enumerate(days):
            x = margin + gap + i * (bar_w + gap)
            bar_h = int(chart_h * score / 100) if score > 0 else 2
            y = h - 30 - bar_h

            color = QColor(_get_score_color(score))
            painter.setBrush(QBrush(color))
            painter.setPen(Qt.PenStyle.NoPen)
            painter.drawRoundedRect(int(x), y, bar_w, bar_h, 4, 4)

            painter.setPen(QPen(QColor(COLORS["text_secondary"])))
            font = QFont("Microsoft YaHei UI", 9)
            painter.setFont(font)
            painter.drawText(
                int(x), h - 12, bar_w, 16,
                Qt.AlignmentFlag.AlignCenter, label
            )

            if score > 0:
                painter.setPen(QPen(QColor(COLORS["text"])))
                font_s = QFont("Microsoft YaHei UI", 9, QFont.Weight.Bold)
                painter.setFont(font_s)
                painter.drawText(
                    int(x), y - 16, bar_w, 14,
                    Qt.AlignmentFlag.AlignCenter, str(score)
                )
        painter.end()


class _EmojiButton(QPushButton):
    def __init__(self, emoji: str, parent=None):
        super().__init__(emoji, parent)
        self._emoji = emoji
        self.setFixedSize(52, 52)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.setFont(QFont("Segoe UI Emoji", 24))
        self._update_style(False)

    def set_selected(self, selected: bool):
        self._update_style(selected)

    def _update_style(self, selected: bool):
        if selected:
            self.setStyleSheet(f"""
                QPushButton {{
                    background-color: rgba(102, 126, 234, 0.2);
                    border: 2px solid {COLORS["primary"]};
                    border-radius: 26px;
                    font-size: 24px;
                }}
            """)
        else:
            self.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                border: 2px solid transparent;
                border-radius: 26px;
                font-size: 24px;
            }}
            QPushButton:hover {{
                background-color: {COLORS["border"]};
                border-color: {COLORS["border"]};
            }}
        """)


class EmotionWeatherPage(QWidget):
    navigate_back = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._entries = []
        self._selected_emoji = None
        self._emoji_buttons = []
        self._init_ui()
        self._load_data()

    def _init_ui(self):
        root = QVBoxLayout(self)
        root.setContentsMargins(24, 20, 24, 20)
        root.setSpacing(16)

        header = QHBoxLayout()
        back_btn = QPushButton("← 返回")
        back_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        back_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent; color: {COLORS["primary"]};
                border: none; font-size: 14px; font-weight: bold;
            }}
            QPushButton:hover {{ color: {COLORS["secondary"]}; }}
        """)
        back_btn.clicked.connect(self.navigate_back.emit)
        header.addWidget(back_btn)

        title = QLabel("情绪天气")
        title.setFont(QFont("Microsoft YaHei UI", 22, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        header.addWidget(title)
        header.addStretch()
        root.addLayout(header)

        self._scroll = QScrollArea()
        self._scroll.setWidgetResizable(True)
        self._scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        self._scroll.setStyleSheet("QScrollArea { border: none; background: transparent; }")

        content = QWidget()
        content.setStyleSheet(f"background-color: {COLORS['bg']};")
        self._content_layout = QVBoxLayout(content)
        self._content_layout.setContentsMargins(0, 0, 8, 0)
        self._content_layout.setSpacing(16)

        self._build_weather_card()
        self._build_record_section()
        self._build_history_chart()
        self._build_summary()

        self._content_layout.addStretch()
        self._scroll.setWidget(content)
        root.addWidget(self._scroll, 1)

    def _build_weather_card(self):
        card = QFrame()
        card.setStyleSheet(get_card_style())
        add_shadow(card)

        layout = QVBoxLayout(card)
        layout.setContentsMargins(24, 20, 24, 20)
        layout.setSpacing(12)

        self._weather_icon = QLabel("☀️")
        self._weather_icon.setFont(QFont("Segoe UI Emoji", 56))
        self._weather_icon.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._weather_icon.setStyleSheet("background: transparent;")
        layout.addWidget(self._weather_icon)

        self._weather_text = QLabel("晴朗")
        self._weather_text.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
        self._weather_text.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._weather_text.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(self._weather_text)

        self._score_label = QLabel("心情指数: 100")
        self._score_label.setFont(QFont("Microsoft YaHei UI", 14))
        self._score_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._score_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
        layout.addWidget(self._score_label)

        self._mood_bar = _MoodBar(100)
        layout.addWidget(self._mood_bar)

        self._weather_card = card
        self._content_layout.addWidget(card)

    def _build_record_section(self):
        section_label = QLabel("记录今日心情")
        section_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        section_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        self._content_layout.addWidget(section_label)

        card = QFrame()
        card.setStyleSheet(get_card_style())
        add_shadow(card)

        layout = QVBoxLayout(card)
        layout.setContentsMargins(20, 18, 20, 18)
        layout.setSpacing(14)

        emoji_row = QHBoxLayout()
        emoji_row.setSpacing(12)
        emoji_row.setAlignment(Qt.AlignmentFlag.AlignCenter)

        self._emoji_buttons = []
        for emoji in MOOD_EMOJIS:
            btn = _EmojiButton(emoji)
            btn.clicked.connect(lambda checked, e=emoji: self._on_emoji_selected(e))
            emoji_row.addWidget(btn)
            self._emoji_buttons.append(btn)
        layout.addLayout(emoji_row)

        self._selected_label = QLabel("")
        self._selected_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._selected_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        layout.addWidget(self._selected_label)

        self._note_input = QLineEdit()
        self._note_input.setPlaceholderText("写点什么记录今天的心情...（可选）")
        self._note_input.setMinimumHeight(42)
        self._note_input.setStyleSheet(f"""
            QLineEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 12px;
                padding: 10px 16px;
                font-size: 14px;
                background-color: {COLORS["surface"]};
            }}
            QLineEdit:focus {{
                border: 1.5px solid {COLORS["primary"]};
                background-color: {COLORS["surface_hover"]};
            }}
        """)
        layout.addWidget(self._note_input)

        record_btn = QPushButton("记录")
        record_btn.setMinimumHeight(44)
        record_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        record_btn.setStyleSheet(f"""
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
        record_btn.clicked.connect(self._record_mood)
        layout.addWidget(record_btn)

        self._record_card = card
        self._content_layout.addWidget(card)

    def _build_history_chart(self):
        section_label = QLabel("7 天情绪趋势")
        section_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        section_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        self._content_layout.addWidget(section_label)

        card = QFrame()
        card.setStyleSheet(get_card_style())
        add_shadow(card)

        layout = QVBoxLayout(card)
        layout.setContentsMargins(20, 18, 20, 18)

        self._chart = _MoodChart(self._entries)
        layout.addWidget(self._chart)

        self._history_card = card
        self._content_layout.addWidget(card)

    def _build_summary(self):
        self._summary_label = QLabel("")
        self._summary_label.setWordWrap(True)
        self._summary_label.setStyleSheet(f"""
            color: {COLORS["text_secondary"]};
            font-size: 14px;
            line-height: 1.6;
            padding: 8px 4px;
            background: transparent;
        """)
        self._summary_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._content_layout.addWidget(self._summary_label)

    def _load_data(self):
        raw = self.config.get_value("emotions/list", "[]")
        try:
            self._entries = json.loads(raw) if isinstance(raw, str) else raw
        except (json.JSONDecodeError, TypeError):
            self._entries = []
        self._refresh_display()

    def _save_data(self):
        self.config.set_value("emotions/list", json.dumps(self._entries, ensure_ascii=False))
        self.config.sync()

    def _on_emoji_selected(self, emoji: str):
        self._selected_emoji = emoji
        for btn in self._emoji_buttons:
            btn.set_selected(btn.text() == emoji)
        self._selected_label.setText(f"已选择: {emoji}")

    def _record_mood(self):
        if not self._selected_emoji:
            self._selected_label.setText("请先选择一个心情表情")
            self._selected_label.setStyleSheet(f"color: {COLORS['error']}; font-size: 13px; background: transparent;")
            return

        today_str = datetime.now().strftime("%Y-%m-%d")
        self._entries = [e for e in self._entries if not e.get("date", "").startswith(today_str)]

        score = MOOD_SCORES.get(self._selected_emoji, 50)
        entry = {
            "date": datetime.now().strftime("%Y-%m-%d %H:%M"),
            "score": score,
            "emoji": self._selected_emoji,
            "note": self._note_input.text().strip(),
        }
        self._entries.append(entry)
        self._save_data()

        self._selected_emoji = None
        for btn in self._emoji_buttons:
            btn.set_selected(False)
        self._selected_label.setText("")
        self._selected_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        self._note_input.clear()

        self._refresh_display()
        self._show_record_feedback()

    def _refresh_display(self):
        today_str = datetime.now().strftime("%Y-%m-%d")
        today_entry = None
        for e in self._entries:
            if e.get("date", "").startswith(today_str):
                today_entry = e
                break

        if today_entry:
            score = today_entry.get("score", 50)
            emoji = today_entry.get("emoji", "😐")
        else:
            score = 70
            emoji = "😐"

        icon, weather_name, _ = _get_weather_info(score)
        self._weather_icon.setText(icon)
        self._weather_text.setText(weather_name)
        self._score_label.setText(f"心情指数: {score}")
        self._mood_bar._score = score
        self._mood_bar.update()

        self._chart._entries = self._entries
        self._chart.update()

        self._update_summary()

    def _update_summary(self):
        today = datetime.now().date()
        recent = []
        for e in self._entries:
            try:
                d = datetime.strptime(e.get("date", ""), "%Y-%m-%d %H:%M").date()
                if (today - d).days < 7:
                    recent.append(e)
            except (ValueError, TypeError):
                pass

        if not recent:
            self._summary_label.setText("还没有情绪记录，快来记录今天的心情吧 ✨")
            return

        avg = sum(e.get("score", 0) for e in recent) / len(recent)
        _, weather, _ = _get_weather_info(int(avg))
        count = len(recent)

        summary = f"近 {count} 天平均心情指数 {int(avg)}，整体天气：{weather}。"
        if avg >= 80:
            summary += " 近期心情很好，继续保持！☀️"
        elif avg >= 60:
            summary += " 心情还不错，注意劳逸结合哦 ⛅"
        elif avg >= 40:
            summary += " 心情有些低落，试试做些喜欢的事吧 🌧️"
        else:
            summary += " 心情不太好，记得找人聊聊，照顾好自己 ⛈️"

        self._summary_label.setText(summary)

    def _show_record_feedback(self):
        from PyQt6.QtWidgets import QGraphicsOpacityEffect
        from PyQt6.QtCore import QPropertyAnimation, QEasingCurve
        label = QLabel("✅ 心情已记录", self)
        label.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
        label.setStyleSheet(f"""
            color: {COLORS["primary"]};
            background-color: rgba(102, 126, 234, 0.12);
            border-radius: 16px;
            padding: 14px 28px;
        """)
        label.adjustSize()
        x = (self.width() - label.width()) // 2
        y = (self.height() - label.height()) // 2
        label.move(x, y)
        label.show()
        label.raise_()

        opacity = QGraphicsOpacityEffect(label)
        label.setGraphicsEffect(opacity)

        anim = QPropertyAnimation(opacity, b"opacity")
        anim.setStartValue(1.0)
        anim.setEndValue(0.0)
        anim.setDuration(1200)
        anim.setEasingCurve(QEasingCurve.Type.InOutQuad)
        anim.finished.connect(label.deleteLater)
        anim.start()
        self._record_anim = anim
