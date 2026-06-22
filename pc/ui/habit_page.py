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


DEFAULT_HABITS = [
    {"id": "habit_1", "name": "早起", "records": []},
    {"id": "habit_2", "name": "运动", "records": []},
    {"id": "habit_3", "name": "阅读", "records": []},
    {"id": "habit_4", "name": "喝水", "records": []},
]


class _HistoryDots(QWidget):
    def __init__(self, records: list, parent=None):
        super().__init__(parent)
        self._records = records
        self.setFixedHeight(20)
        self.setFixedWidth(140)

    def paintEvent(self, event):
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        today = datetime.now().date()
        for i in range(7):
            day = today - timedelta(days=6 - i)
            day_str = day.strftime("%Y-%m-%d")
            x = 10 + i * 18
            y = 10
            if day_str in self._records:
                painter.setBrush(QBrush(QColor(COLORS["success"])))
                painter.setPen(Qt.PenStyle.NoPen)
                painter.drawEllipse(x - 5, y - 5, 10, 10)
            else:
                painter.setBrush(QBrush(QColor(COLORS["border"])))
                painter.setPen(QPen(QColor("#C0C0C0"), 1))
                painter.drawEllipse(x - 5, y - 5, 10, 10)
        painter.end()


class _HabitCard(QFrame):
    completed = pyqtSignal(str)
    delete_requested = pyqtSignal(str)

    def __init__(self, habit: dict, parent=None):
        super().__init__(parent)
        self._habit_id = habit.get("id", "")
        self._habit = habit
        self.setStyleSheet(get_card_style())
        add_shadow(self)

        layout = QVBoxLayout(self)
        layout.setContentsMargins(18, 14, 18, 14)
        layout.setSpacing(8)

        top_row = QHBoxLayout()
        top_row.setSpacing(10)

        name = habit.get("name", "")
        name_label = QLabel(name)
        name_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        name_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        top_row.addWidget(name_label)
        top_row.addStretch()

        del_btn = QPushButton("✕")
        del_btn.setFixedSize(28, 28)
        del_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        del_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["text_secondary"]};
                border: none;
                border-radius: 14px;
                font-size: 14px;
            }}
            QPushButton:hover {{
                background-color: rgba(248, 113, 113, 0.1);
                color: {COLORS["error"]};
            }}
        """)
        del_btn.clicked.connect(lambda: self.delete_requested.emit(self._habit_id))
        top_row.addWidget(del_btn)
        layout.addLayout(top_row)

        records = habit.get("records", [])
        today_str = datetime.now().strftime("%Y-%m-%d")
        is_done_today = today_str in records

        streak = self._calc_streak(records)

        info_row = QHBoxLayout()
        info_row.setSpacing(16)

        streak_label = QLabel(f"连续 {streak} 天")
        streak_label.setStyleSheet(f"""
            color: {COLORS["primary"]};
            font-size: 13px;
            font-weight: bold;
            background-color: rgba(102, 126, 234, 0.1);
            border-radius: 8px;
            padding: 4px 10px;
        """)
        info_row.addWidget(streak_label)

        if is_done_today:
            status_label = QLabel("✅ 已完成")
            status_label.setStyleSheet(f"""
                color: {COLORS["success"]};
                font-size: 13px;
                font-weight: bold;
                background-color: rgba(16, 185, 129, 0.1);
                border-radius: 8px;
                padding: 4px 10px;
            """)
            info_row.addWidget(status_label)
        else:
            status_label = QLabel("⬜ 未完成")
            status_label.setStyleSheet(f"""
                color: {COLORS["text_secondary"]};
                font-size: 13px;
                background-color: {COLORS["surface"]};
                border-radius: 8px;
                padding: 4px 10px;
            """)
            info_row.addWidget(status_label)

            complete_btn = QPushButton("完成")
            complete_btn.setFixedHeight(32)
            complete_btn.setCursor(Qt.CursorShape.PointingHandCursor)
            complete_btn.setStyleSheet(f"""
                QPushButton {{
                    background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                        stop:0 {COLORS["success"]}, stop:1 #059669);
                    color: white;
                    border: none;
                    border-radius: 10px;
                    padding: 4px 16px;
                    font-size: 13px;
                    font-weight: bold;
                }}
                QPushButton:hover {{
                    background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                        stop:0 #059669, stop:1 #047857);
                }}
            """)
            complete_btn.clicked.connect(lambda: self.completed.emit(self._habit_id))
            info_row.addWidget(complete_btn)

        info_row.addStretch()
        layout.addLayout(info_row)

        history_dots = _HistoryDots(records)
        layout.addWidget(history_dots)

    def _calc_streak(self, records: list) -> int:
        if not records:
            return 0
        streak = 0
        today = datetime.now().date()
        for i in range(365):
            day = today - timedelta(days=i)
            day_str = day.strftime("%Y-%m-%d")
            if day_str in records:
                streak += 1
            else:
                break
        return streak


class HabitPage(QWidget):
    navigate_back = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._habits = []
        self._init_ui()
        self._load_habits()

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

        title = QLabel("习惯追踪")
        title.setFont(QFont("Microsoft YaHei UI", 22, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        header.addWidget(title)
        header.addStretch()

        self._counter_label = QLabel("今日完成 0/0")
        self._counter_label.setStyleSheet(f"""
            color: {COLORS["text_secondary"]}; font-size: 13px;
            background-color: {COLORS["surface"]}; border-radius: 10px;
            padding: 6px 14px;
        """)
        header.addWidget(self._counter_label)
        root.addLayout(header)

        input_row = QHBoxLayout()
        input_row.setSpacing(12)

        self._input = QLineEdit()
        self._input.setPlaceholderText("添加新的习惯...")
        self._input.setMinimumHeight(46)
        self._input.setStyleSheet(f"""
            QLineEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 14px;
                padding: 10px 18px;
                font-size: 14px;
                background-color: {COLORS["surface"]};
            }}
            QLineEdit:focus {{
                border: 1.5px solid {COLORS["primary"]};
                background-color: {COLORS["surface_hover"]};
            }}
        """)
        self._input.returnPressed.connect(self._add_habit)
        input_row.addWidget(self._input, 1)

        add_btn = QPushButton("添加")
        add_btn.setFixedSize(90, 46)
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
        add_btn.clicked.connect(self._add_habit)
        input_row.addWidget(add_btn)
        root.addLayout(input_row)

        self._scroll = QScrollArea()
        self._scroll.setWidgetResizable(True)
        self._scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        self._scroll.setStyleSheet("QScrollArea { border: none; background: transparent; }")

        self._list_widget = QWidget()
        self._list_layout = QVBoxLayout(self._list_widget)
        self._list_layout.setContentsMargins(0, 0, 8, 0)
        self._list_layout.setSpacing(10)
        self._list_layout.addStretch()

        self._empty_label = QLabel("还没有习惯，快来添加吧 ✨")
        self._empty_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._empty_label.setStyleSheet(f"""
            color: {COLORS["text_secondary"]}; font-size: 15px;
            padding: 60px; background: transparent;
        """)
        self._empty_label.hide()
        self._list_layout.insertWidget(0, self._empty_label)

        self._scroll.setWidget(self._list_widget)
        root.addWidget(self._scroll, 1)

    def _load_habits(self):
        raw = self.config.get_value("habits/list", None)
        if raw is None:
            self._habits = [dict(h) for h in DEFAULT_HABITS]
            self._save_habits()
        else:
            try:
                self._habits = json.loads(raw) if isinstance(raw, str) else raw
            except (json.JSONDecodeError, TypeError):
                self._habits = [dict(h) for h in DEFAULT_HABITS]
        self._refresh_list()

    def _save_habits(self):
        self.config.set_value("habits/list", json.dumps(self._habits, ensure_ascii=False))
        self.config.sync()

    def _add_habit(self):
        name = self._input.text().strip()
        if not name:
            return
        habit = {
            "id": f"habit_{int(time.time() * 1000)}",
            "name": name,
            "records": [],
        }
        self._habits.append(habit)
        self._save_habits()
        self._input.clear()
        self._refresh_list()

    def _complete_habit(self, habit_id: str):
        today_str = datetime.now().strftime("%Y-%m-%d")
        for h in self._habits:
            if h.get("id") == habit_id:
                if today_str not in h.get("records", []):
                    h.setdefault("records", []).append(today_str)
                break
        self._save_habits()
        self._refresh_list()
        self._show_complete_animation()

    def _delete_habit(self, habit_id: str):
        self._habits = [h for h in self._habits if h.get("id") != habit_id]
        self._save_habits()
        self._refresh_list()

    def _refresh_list(self):
        while self._list_layout.count() > 1:
            child = self._list_layout.takeAt(0)
            if child.widget() and child.widget() != self._empty_label:
                child.widget().deleteLater()

        if not self._habits:
            self._empty_label.show()
            self._list_layout.insertWidget(0, self._empty_label)
        else:
            self._empty_label.hide()
            for i, h in enumerate(self._habits):
                card = _HabitCard(h)
                card.completed.connect(self._complete_habit)
                card.delete_requested.connect(self._delete_habit)
                self._list_layout.insertWidget(i, card)

        today_str = datetime.now().strftime("%Y-%m-%d")
        done_count = sum(1 for h in self._habits if today_str in h.get("records", []))
        total = len(self._habits)
        self._counter_label.setText(f"今日完成 {done_count}/{total}")

    def _show_complete_animation(self):
        from PyQt6.QtWidgets import QGraphicsOpacityEffect
        from PyQt6.QtCore import QPropertyAnimation, QEasingCurve
        label = QLabel("🎉 打卡成功！", self)
        label.setFont(QFont("Microsoft YaHei UI", 20, QFont.Weight.Bold))
        label.setStyleSheet(f"""
            color: {COLORS["success"]};
            background-color: rgba(16, 185, 129, 0.15);
            border-radius: 16px;
            padding: 16px 32px;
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
        anim.setDuration(1500)
        anim.setEasingCurve(QEasingCurve.Type.InOutQuad)
        anim.finished.connect(label.deleteLater)
        anim.start()
        self._complete_anim = anim
