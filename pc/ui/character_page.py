import sys
import os
import json

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QFrame, QScrollArea, QDialog, QTextEdit,
    QDialogButtonBox, QGraphicsDropShadowEffect, QSizePolicy
)
from PyQt6.QtCore import Qt, pyqtSignal
from PyQt6.QtGui import QFont, QColor, QPainter, QBrush, QPen

from config import ConfigManager
from ui.styles import COLORS, get_card_style

_AVATAR_COLORS = ["#667EEA", "#764BA2", "#F093FB", "#10B981", "#F59E0B", "#EF4444"]


class _AvatarCircle(QWidget):
    def __init__(self, text: str = "角", size: int = 48, color: str = None, parent=None):
        super().__init__(parent)
        self._text = text[:1]
        self._size = size
        self._color = QColor(color or COLORS["primary"])
        self.setFixedSize(size, size)

    def paintEvent(self, event):
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        painter.setBrush(QBrush(self._color))
        painter.setPen(Qt.PenStyle.NoPen)
        painter.drawEllipse(0, 0, self._size, self._size)
        painter.setPen(QPen(QColor("white")))
        font = QFont("Microsoft YaHei UI", max(10, self._size // 3), QFont.Weight.Bold)
        painter.setFont(font)
        painter.drawText(self.rect(), Qt.AlignmentFlag.AlignCenter, self._text)
        painter.end()


class _CharacterDialog(QDialog):
    def __init__(self, character: dict = None, parent=None):
        super().__init__(parent)
        self.character = character or {}
        is_edit = bool(self.character.get("name"))
        self.setWindowTitle("编辑角色" if is_edit else "添加新角色")
        self.setMinimumWidth(480)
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
            QTextEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 10px;
                padding: 10px 14px;
                font-size: 14px;
                background-color: {COLORS["surface"]};
            }}
            QTextEdit:focus {{
                border: 1.5px solid {COLORS["primary"]};
                background-color: {COLORS["surface_hover"]};
            }}
            QCheckBox {{
                font-size: 14px;
                color: {COLORS["text"]};
                spacing: 8px;
                background: transparent;
            }}
        """)

        layout = QVBoxLayout(self)
        layout.setSpacing(14)
        layout.setContentsMargins(28, 24, 28, 24)

        is_edit = bool(self.character.get("name"))
        title = QLabel("编辑角色" if is_edit else "添加新角色")
        title.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title)

        layout.addWidget(QLabel("角色名称"))
        self._name_input = QLineEdit()
        self._name_input.setPlaceholderText("如：温柔姐姐")
        self._name_input.setText(self.character.get("name", ""))
        layout.addWidget(self._name_input)

        layout.addWidget(QLabel("人设描述"))
        self._personality_edit = QTextEdit()
        self._personality_edit.setPlaceholderText("描述角色的性格、背景等...")
        self._personality_edit.setText(self.character.get("personality", ""))
        self._personality_edit.setMaximumHeight(100)
        layout.addWidget(self._personality_edit)

        layout.addWidget(QLabel("系统提示词"))
        self._prompt_edit = QTextEdit()
        self._prompt_edit.setPlaceholderText("系统级提示词，指导 AI 的行为方式...")
        self._prompt_edit.setText(self.character.get("system_prompt", ""))
        self._prompt_edit.setMaximumHeight(120)
        layout.addWidget(self._prompt_edit)

        self._active_check = QCheckBox("设为当前角色")
        self._active_check.setChecked(self.character.get("is_active", False))
        layout.addWidget(self._active_check)

        btns = QDialogButtonBox(
            QDialogButtonBox.StandardButton.Save | QDialogButtonBox.StandardButton.Cancel
        )
        btns.accepted.connect(self._on_save)
        btns.rejected.connect(self.reject)
        btns.setStyleSheet(f"""
            QPushButton {{
                border-radius: 10px;
                padding: 10px 28px;
                font-size: 14px;
                font-weight: bold;
                min-width: 80px;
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

    def _on_save(self):
        name = self._name_input.text().strip()
        if not name:
            return
        self.result_data = {
            "id": self.character.get("id", ""),
            "name": name,
            "personality": self._personality_edit.toPlainText().strip(),
            "system_prompt": self._prompt_edit.toPlainText().strip(),
            "is_active": self._active_check.isChecked(),
        }
        self.accept()


class _CharacterCard(QFrame):
    clicked = pyqtSignal(str)
    edit_requested = pyqtSignal(str)
    delete_requested = pyqtSignal(str)

    def __init__(self, character: dict, parent=None):
        super().__init__(parent)
        self._char_id = character.get("id", "")
        self.setStyleSheet(get_card_style())
        self.setCursor(Qt.CursorShape.PointingHandCursor)

        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(20)
        shadow.setOffset(0, 4)
        shadow.setColor(QColor(0, 0, 0, 25))
        self.setGraphicsEffect(shadow)

        layout = QHBoxLayout(self)
        layout.setContentsMargins(20, 16, 16, 16)
        layout.setSpacing(14)

        name = character.get("name", "未命名")
        color_idx = hash(name) % len(_AVATAR_COLORS)
        avatar = _AvatarCircle(name, 48, _AVATAR_COLORS[color_idx])
        layout.addWidget(avatar, alignment=Qt.AlignmentFlag.AlignTop)

        info_col = QVBoxLayout()
        info_col.setSpacing(4)

        name_row = QHBoxLayout()
        name_label = QLabel(name)
        name_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        name_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        name_row.addWidget(name_label)

        if character.get("is_active"):
            active_badge = QLabel("✓ 当前")
            active_badge.setStyleSheet(f"""
                background-color: {COLORS["success"]};
                color: white;
                border-radius: 8px;
                padding: 2px 10px;
                font-size: 11px;
                font-weight: bold;
            """)
            name_row.addWidget(active_badge)

        name_row.addStretch()
        info_col.addLayout(name_row)

        desc = character.get("personality", "")
        if desc:
            if len(desc) > 60:
                desc = desc[:60] + "..."
            desc_label = QLabel(desc)
            desc_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
            desc_label.setWordWrap(True)
            info_col.addWidget(desc_label)

        layout.addLayout(info_col, 1)

        btn_col = QVBoxLayout()
        btn_col.setSpacing(6)

        if not character.get("is_active"):
            select_btn = QPushButton("使用")
            select_btn.setFixedSize(64, 34)
            select_btn.setCursor(Qt.CursorShape.PointingHandCursor)
            select_btn.setStyleSheet(f"""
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
            select_btn.clicked.connect(lambda: self.clicked.emit(self._char_id))
            btn_col.addWidget(select_btn)

        edit_btn = QPushButton("编辑")
        edit_btn.setFixedSize(64, 34)
        edit_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        edit_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface_hover"]};
                color: {COLORS["text_secondary"]};
                border: none;
                border-radius: 8px;
                font-size: 13px;
            }}
            QPushButton:hover {{
                background-color: {COLORS["primary"]};
                color: white;
            }}
        """)
        edit_btn.clicked.connect(lambda: self.edit_requested.emit(self._char_id))
        btn_col.addWidget(edit_btn)

        del_btn = QPushButton("删除")
        del_btn.setFixedSize(64, 34)
        del_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        del_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: rgba(248, 113, 113, 0.1);
                color: {COLORS["error"]};
                border: none;
                border-radius: 8px;
                font-size: 13px;
            }}
            QPushButton:hover {{
                background-color: rgba(248, 113, 113, 0.2);
            }}
        """)
        del_btn.clicked.connect(lambda: self.delete_requested.emit(self._char_id))
        btn_col.addWidget(del_btn)

        layout.addLayout(btn_col)

    def mousePressEvent(self, event):
        if event.button() == Qt.MouseButton.LeftButton:
            child = self.childAt(event.pos())
            if not isinstance(child, QPushButton):
                self.clicked.emit(self._char_id)
        super().mousePressEvent(event)


class CharacterPage(QWidget):
    navigate_back = pyqtSignal()
    character_changed = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._init_ui()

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

        title = QLabel("角色管理")
        title.setFont(QFont("Microsoft YaHei UI", 22, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        header.addWidget(title)
        header.addStretch()
        root.addLayout(header)

        self._scroll = QScrollArea()
        self._scroll.setWidgetResizable(True)
        self._scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        self._scroll.setStyleSheet("QScrollArea { border: none; background: transparent; }")

        self._list_widget = QWidget()
        self._list_layout = QVBoxLayout(self._list_widget)
        self._list_layout.setContentsMargins(0, 0, 8, 0)
        self._list_layout.setSpacing(12)
        self._list_layout.addStretch()

        self._scroll.setWidget(self._list_widget)
        root.addWidget(self._scroll, 1)

        add_btn = QPushButton("＋  添加新角色")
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
        add_btn.clicked.connect(self._add_character)
        root.addWidget(add_btn)

    def _load_characters(self) -> list:
        raw = self.config.get_value("characters/list", "[]")
        try:
            return json.loads(raw) if isinstance(raw, str) else raw
        except (json.JSONDecodeError, TypeError):
            return []

    def _save_characters(self, characters: list):
        self.config.set_value("characters/list", json.dumps(characters, ensure_ascii=False))
        self.config.sync()

    def refresh_characters(self):
        while self._list_layout.count() > 1:
            child = self._list_layout.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

        characters = self._load_characters()

        if not characters:
            empty = QLabel("还没有角色，点击下方按钮添加。")
            empty.setAlignment(Qt.AlignmentFlag.AlignCenter)
            empty.setStyleSheet(f"""
                color: {COLORS["text_secondary"]}; font-size: 15px;
                padding: 60px; background: transparent;
            """)
            self._list_layout.insertWidget(0, empty)
            return

        for char in characters:
            card = _CharacterCard(char)
            card.clicked.connect(self._set_active)
            card.edit_requested.connect(self._edit_character)
            card.delete_requested.connect(self._delete_character)
            idx = self._list_layout.count() - 1
            self._list_layout.insertWidget(idx, card)

    def showEvent(self, event):
        super().showEvent(event)
        self.refresh_characters()

    def _add_character(self):
        dlg = _CharacterDialog(parent=self)
        if dlg.exec() == QDialog.DialogCode.Accepted:
            data = dlg.result_data
            import time
            data["id"] = f"char_{int(time.time() * 1000)}"
            characters = self._load_characters()

            if data.get("is_active"):
                for c in characters:
                    c["is_active"] = False

            characters.append(data)
            self._save_characters(characters)
            self.refresh_characters()
            self.character_changed.emit()

    def _edit_character(self, char_id: str):
        characters = self._load_characters()
        target = None
        target_idx = -1
        for i, c in enumerate(characters):
            if c.get("id") == char_id:
                target = c
                target_idx = i
                break
        if target is None:
            return

        dlg = _CharacterDialog(target, parent=self)
        if dlg.exec() == QDialog.DialogCode.Accepted:
            data = dlg.result_data
            data["id"] = char_id

            if data.get("is_active"):
                for c in characters:
                    c["is_active"] = False

            characters[target_idx] = data
            self._save_characters(characters)
            self.refresh_characters()
            self.character_changed.emit()

    def _delete_character(self, char_id: str):
        characters = self._load_characters()
        characters = [c for c in characters if c.get("id") != char_id]
        self._save_characters(characters)
        self.refresh_characters()
        self.character_changed.emit()

    def _set_active(self, char_id: str):
        characters = self._load_characters()
        active_name = ""
        for c in characters:
            if c.get("id") == char_id:
                active_name = c.get("name", "")
                c["is_active"] = True
            else:
                c["is_active"] = False
        self._save_characters(characters)
        self.refresh_characters()
        self.character_changed.emit()
        self._show_switch_feedback(active_name)

    def _show_switch_feedback(self, name: str):
        from PyQt6.QtWidgets import QGraphicsOpacityEffect
        from PyQt6.QtCore import QPropertyAnimation, QEasingCurve
        label = QLabel(f"✅ 已切换到「{name}」", self)
        label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        label.setStyleSheet(f"""
            color: {COLORS["success"]};
            background-color: rgba(16, 185, 129, 0.12);
            border-radius: 14px;
            padding: 12px 24px;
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
        self._switch_anim = anim
