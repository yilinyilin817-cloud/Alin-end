import sys
import os
import json
import time

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QFrame, QScrollArea, QCheckBox,
    QGraphicsDropShadowEffect
)
from PyQt6.QtCore import Qt, pyqtSignal
from PyQt6.QtGui import QFont, QColor

from config import ConfigManager
from ui.styles import COLORS, get_card_style


class _TodoCard(QFrame):
    toggled = pyqtSignal(str, bool)
    delete_requested = pyqtSignal(str)

    def __init__(self, todo: dict, parent=None):
        super().__init__(parent)
        self._todo_id = todo.get("id", "")
        self.setStyleSheet(get_card_style())
        self.setCursor(Qt.CursorShape.PointingHandCursor)

        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(20)
        shadow.setOffset(0, 4)
        shadow.setColor(QColor(0, 0, 0, 25))
        self.setGraphicsEffect(shadow)

        layout = QHBoxLayout(self)
        layout.setContentsMargins(16, 12, 12, 12)
        layout.setSpacing(12)

        is_done = todo.get("is_done", False)

        self._checkbox = QCheckBox()
        self._checkbox.setChecked(is_done)
        self._checkbox.stateChanged.connect(self._on_toggled)
        layout.addWidget(self._checkbox, alignment=Qt.AlignmentFlag.AlignTop)

        text_col = QVBoxLayout()
        text_col.setSpacing(4)

        self._title_label = QLabel(todo.get("title", ""))
        self._title_label.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
        self._title_label.setWordWrap(True)
        self._update_title_style(is_done)
        text_col.addWidget(self._title_label)

        created = todo.get("created_at", "")
        if created:
            time_label = QLabel(created)
            time_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 11px; background: transparent;")
            text_col.addWidget(time_label)

        layout.addLayout(text_col, 1)

        del_btn = QPushButton("✕")
        del_btn.setFixedSize(32, 32)
        del_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        del_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["text_secondary"]};
                border: none;
                border-radius: 16px;
                font-size: 14px;
            }}
            QPushButton:hover {{
                background-color: rgba(248, 113, 113, 0.1);
                color: {COLORS["error"]};
            }}
        """)
        del_btn.clicked.connect(lambda: self.delete_requested.emit(self._todo_id))
        layout.addWidget(del_btn, alignment=Qt.AlignmentFlag.AlignTop)

    def _update_title_style(self, is_done: bool):
        if is_done:
            self._title_label.setStyleSheet(
                f"color: {COLORS['text_secondary']}; background: transparent; text-decoration: line-through;"
            )
        else:
            self._title_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")

    def _on_toggled(self, state: int):
        is_done = state == Qt.CheckState.Checked.value
        self._update_title_style(is_done)
        self.toggled.emit(self._todo_id, is_done)


class _FilterTab(QPushButton):
    def __init__(self, text: str, parent=None):
        super().__init__(text, parent)
        self.setCheckable(True)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self._update_style(False)

    def set_active(self, active: bool):
        self.setChecked(active)
        self._update_style(active)

    def _update_style(self, active: bool):
        if active:
            self.setStyleSheet(f"""
                QPushButton {{
                    background-color: {COLORS["primary"]};
                    color: white;
                    border: none;
                    border-radius: 20px;
                    padding: 8px 20px;
                    font-size: 13px;
                    font-weight: bold;
                }}
            """)
        else:
            self.setStyleSheet(f"""
                QPushButton {{
                    background-color: {COLORS["surface"]};
                    color: {COLORS["text_secondary"]};
                    border: 1px solid {COLORS["border"]};
                    border-radius: 20px;
                    padding: 8px 20px;
                    font-size: 13px;
                }}
                QPushButton:hover {{
                    border-color: {COLORS["primary"]};
                    color: {COLORS["primary"]};
                }}
            """)


class TodoPage(QWidget):
    navigate_back = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._todos = []
        self._filter = "all"
        self._init_ui()
        self._load_todos()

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

        title = QLabel("待办清单")
        title.setFont(QFont("Microsoft YaHei UI", 22, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        header.addWidget(title)
        header.addStretch()

        self._counter_label = QLabel("剩余 0 项")
        self._counter_label.setStyleSheet(f"""
            color: {COLORS["text_secondary"]}; font-size: 13px;
            background-color: {COLORS["surface_hover"]}; border-radius: 10px;
            padding: 6px 14px;
        """)
        header.addWidget(self._counter_label)
        root.addLayout(header)

        input_row = QHBoxLayout()
        input_row.setSpacing(12)

        self._input = QLineEdit()
        self._input.setPlaceholderText("添加新的待办事项...")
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
        self._input.returnPressed.connect(self._add_todo)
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
        add_btn.clicked.connect(self._add_todo)
        input_row.addWidget(add_btn)
        root.addLayout(input_row)

        filter_row = QHBoxLayout()
        filter_row.setSpacing(8)

        self._filter_tabs = {}
        for key, label in [("all", "全部"), ("active", "未完成"), ("done", "已完成")]:
            tab = _FilterTab(label)
            tab.clicked.connect(lambda checked, k=key: self._set_filter(k))
            filter_row.addWidget(tab)
            self._filter_tabs[key] = tab

        filter_row.addStretch()
        root.addLayout(filter_row)

        self._scroll = QScrollArea()
        self._scroll.setWidgetResizable(True)
        self._scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        self._scroll.setStyleSheet("QScrollArea { border: none; background: transparent; }")

        self._list_widget = QWidget()
        self._list_layout = QVBoxLayout(self._list_widget)
        self._list_layout.setContentsMargins(0, 0, 8, 0)
        self._list_layout.setSpacing(10)
        self._list_layout.addStretch()

        self._empty_label = QLabel("还没有待办事项，快来添加吧 ✨")
        self._empty_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._empty_label.setStyleSheet(f"""
            color: {COLORS["text_secondary"]}; font-size: 15px;
            padding: 60px; background: transparent;
        """)
        self._empty_label.hide()
        self._list_layout.insertWidget(0, self._empty_label)

        self._scroll.setWidget(self._list_widget)
        root.addWidget(self._scroll, 1)

        self._set_filter("all")

    def _load_todos(self):
        raw = self.config.get_value("todos/list", "[]")
        try:
            self._todos = json.loads(raw) if isinstance(raw, str) else raw
        except (json.JSONDecodeError, TypeError):
            self._todos = []
        self._refresh_list()

    def _save_todos(self):
        self.config.set_value("todos/list", json.dumps(self._todos, ensure_ascii=False))
        self.config.sync()

    def _add_todo(self):
        title = self._input.text().strip()
        if not title:
            return
        todo = {
            "id": f"todo_{int(time.time() * 1000)}",
            "title": title,
            "is_done": False,
            "created_at": time.strftime("%Y-%m-%d %H:%M"),
        }
        self._todos.insert(0, todo)
        self._save_todos()
        self._input.clear()
        self._refresh_list()

    def _toggle_todo(self, todo_id: str, is_done: bool):
        for t in self._todos:
            if t.get("id") == todo_id:
                t["is_done"] = is_done
                break
        self._save_todos()
        self._refresh_list()

    def _delete_todo(self, todo_id: str):
        self._todos = [t for t in self._todos if t.get("id") != todo_id]
        self._save_todos()
        self._refresh_list()

    def _set_filter(self, key: str):
        self._filter = key
        for k, tab in self._filter_tabs.items():
            tab.set_active(k == key)
        self._refresh_list()

    def _refresh_list(self):
        while self._list_layout.count() > 1:
            child = self._list_layout.takeAt(0)
            if child.widget() and child.widget() != self._empty_label:
                child.widget().deleteLater()

        filtered = []
        for t in self._todos:
            if self._filter == "active" and t.get("is_done"):
                continue
            if self._filter == "done" and not t.get("is_done"):
                continue
            filtered.append(t)

        remaining = sum(1 for t in self._todos if not t.get("is_done"))
        self._counter_label.setText(f"剩余 {remaining} 项")

        if not filtered:
            self._empty_label.show()
            self._list_layout.insertWidget(0, self._empty_label)
        else:
            self._empty_label.hide()
            for i, t in enumerate(filtered):
                card = _TodoCard(t)
                card.toggled.connect(self._toggle_todo)
                card.delete_requested.connect(self._delete_todo)
                self._list_layout.insertWidget(i, card)
