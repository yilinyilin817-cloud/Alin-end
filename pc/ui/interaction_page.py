import sys
import os
import json
import time
from datetime import datetime

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QFrame, QScrollArea, QDialog, QGraphicsDropShadowEffect,
    QGraphicsOpacityEffect, QSizePolicy
)
from PyQt6.QtCore import Qt, pyqtSignal, QTimer, QPropertyAnimation, QEasingCurve
from PyQt6.QtGui import QFont, QColor, QPainter, QBrush, QPen

from config import ConfigManager
from ui.styles import COLORS, get_card_style, add_shadow


GIFTS = [
    {"emoji": "🍫", "name": "巧克力", "affinity": 5},
    {"emoji": "🧋", "name": "奶茶", "affinity": 10},
    {"emoji": "🌹", "name": "玫瑰花", "affinity": 20},
    {"emoji": "🔮", "name": "水晶球", "affinity": 50},
]


class _AvatarCircle(QWidget):
    def __init__(self, text: str = "A", size: int = 120, color: str = None, parent=None):
        super().__init__(parent)
        self._text = text[:1]
        self._size = size
        self._color = QColor(color or COLORS["primary"])
        self.setFixedSize(size, size)

    def paintEvent(self, event):
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)
        gradient_color = self._color.lighter(120)
        painter.setBrush(QBrush(self._color))
        painter.setPen(Qt.PenStyle.NoPen)
        painter.drawEllipse(4, 4, self._size - 8, self._size - 8)
        painter.setPen(QPen(QColor("white")))
        font = QFont("Microsoft YaHei UI", max(16, self._size // 3), QFont.Weight.Bold)
        painter.setFont(font)
        inner = self.rect().adjusted(4, 4, -4, -4)
        painter.drawText(inner, Qt.AlignmentFlag.AlignCenter, self._text)
        painter.end()


class _FloatingLabel(QLabel):
    def __init__(self, text: str, parent=None):
        super().__init__(text, parent)
        self.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self.setStyleSheet(f"""
            color: {COLORS["primary"]};
            font-size: 20px;
            font-weight: bold;
            background: transparent;
        """)
        self._opacity_effect = QGraphicsOpacityEffect(self)
        self._opacity_effect.setOpacity(1.0)
        self.setGraphicsEffect(self._opacity_effect)
        self._timer = QTimer(self)
        self._timer.timeout.connect(self._fade_step)
        self._step = 0

    def start_fade(self):
        self._step = 0
        self._opacity_effect.setOpacity(1.0)
        self.show()
        self._timer.start(30)

    def _fade_step(self):
        self._step += 1
        opacity = max(0.0, 1.0 - self._step / 30.0)
        self._opacity_effect.setOpacity(opacity)
        y = self.y() - 2
        self.move(self.x(), y)
        if self._step >= 30:
            self._timer.stop()
            self.hide()
            self.deleteLater()


class _GiftDialog(QDialog):
    gift_selected = pyqtSignal(int)

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setWindowTitle("选择礼物")
        self.setMinimumWidth(400)
        self.setModal(True)
        self.setStyleSheet(f"""
            QDialog {{
                background-color: {COLORS["surface"]};
                border-radius: 16px;
            }}
        """)

        layout = QVBoxLayout(self)
        layout.setSpacing(14)
        layout.setContentsMargins(24, 20, 24, 20)

        title_lbl = QLabel("🎁 选择礼物")
        title_lbl.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        title_lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title_lbl)

        hint = QLabel("送出礼物可以增加亲密度哦~")
        hint.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        layout.addWidget(hint)

        grid = QVBoxLayout()
        grid.setSpacing(10)

        for i, gift in enumerate(GIFTS):
            card = QFrame()
            card.setStyleSheet(get_card_style())
            card.setCursor(Qt.CursorShape.PointingHandCursor)
            shadow = QGraphicsDropShadowEffect()
            shadow.setBlurRadius(16)
            shadow.setOffset(0, 2)
            shadow.setColor(QColor(0, 0, 0, 20))
            card.setGraphicsEffect(shadow)

            row = QHBoxLayout(card)
            row.setContentsMargins(16, 12, 16, 12)
            row.setSpacing(14)

            emoji_lbl = QLabel(gift["emoji"])
            emoji_lbl.setFont(QFont("Microsoft YaHei UI", 28))
            emoji_lbl.setFixedWidth(50)
            emoji_lbl.setAlignment(Qt.AlignmentFlag.AlignCenter)
            emoji_lbl.setStyleSheet("background: transparent;")
            row.addWidget(emoji_lbl)

            info = QVBoxLayout()
            info.setSpacing(2)
            name_lbl = QLabel(gift["name"])
            name_lbl.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
            name_lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
            info.addWidget(name_lbl)

            affinity_lbl = QLabel(f"+{gift['affinity']} 亲密度")
            affinity_lbl.setStyleSheet(f"color: {COLORS['primary']}; font-size: 12px; font-weight: bold; background: transparent;")
            info.addWidget(affinity_lbl)

            row.addLayout(info, 1)

            send_btn = QPushButton("赠送")
            send_btn.setFixedSize(64, 34)
            send_btn.setCursor(Qt.CursorShape.PointingHandCursor)
            send_btn.setStyleSheet(f"""
                QPushButton {{
                    background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                        stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                    color: white;
                    border: none;
                    border-radius: 10px;
                    font-size: 13px;
                    font-weight: bold;
                }}
                QPushButton:hover {{
                    background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                        stop:0 #5B6FD6, stop:1 #6A3F96);
                }}
            """)
            idx = i
            send_btn.clicked.connect(lambda checked, x=idx: self._on_select(x))
            row.addWidget(send_btn)

            grid.addWidget(card)

        layout.addLayout(grid)

        close_btn = QPushButton("关闭")
        close_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        close_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["text_secondary"]};
                border: none;
                border-radius: 12px;
                padding: 10px 28px;
                font-size: 14px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["border"]};
            }}
        """)
        close_btn.clicked.connect(self.close)
        layout.addWidget(close_btn, alignment=Qt.AlignmentFlag.AlignCenter)

    def _on_select(self, index: int):
        self.gift_selected.emit(index)
        self.close()


class _InteractionButton(QPushButton):
    def __init__(self, emoji: str, label: str, parent=None):
        super().__init__(f"{emoji}\n{label}", parent)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.setFixedSize(80, 80)
        self.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["text"]};
                border: 1.5px solid {COLORS["border"]};
                border-radius: 18px;
                font-size: 13px;
                padding: 8px;
            }}
            QPushButton:hover {{
                border-color: {COLORS["primary"]};
                background-color: rgba(102, 126, 234, 0.06);
            }}
            QPushButton:pressed {{
                background-color: rgba(102, 126, 234, 0.12);
            }}
        """)


class InteractionPage(QWidget):
    navigate_back = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._affinity = 0
        self._level = 1
        self._today_count = 0
        self._char_name = "ALin"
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

        title = QLabel("互动空间")
        title.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        top_layout.addWidget(title)
        top_layout.addStretch()
        root.addWidget(top_bar)

        self._scroll = QScrollArea()
        self._scroll.setWidgetResizable(True)
        self._scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        self._scroll.setStyleSheet("QScrollArea { border: none; background: transparent; }")

        content = QWidget()
        content.setStyleSheet(f"background-color: {COLORS['bg']};")
        self._content_layout = QVBoxLayout(content)
        self._content_layout.setContentsMargins(20, 16, 20, 20)
        self._content_layout.setSpacing(16)

        self._build_avatar_section()
        self._build_stats_section()
        self._build_action_buttons()
        self._build_gift_button()

        self._content_layout.addStretch()
        self._scroll.setWidget(content)
        root.addWidget(self._scroll, 1)

    def _build_avatar_section(self):
        card = QFrame()
        card.setStyleSheet(get_card_style())
        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(24)
        shadow.setOffset(0, 6)
        shadow.setColor(QColor(0, 0, 0, 30))
        card.setGraphicsEffect(shadow)

        layout = QVBoxLayout(card)
        layout.setContentsMargins(24, 24, 24, 24)
        layout.setSpacing(12)
        layout.setAlignment(Qt.AlignmentFlag.AlignCenter)

        self._avatar = _AvatarCircle("A", 120, COLORS["primary"])
        layout.addWidget(self._avatar, alignment=Qt.AlignmentFlag.AlignCenter)

        self._name_label = QLabel(self._char_name)
        self._name_label.setFont(QFont("Microsoft YaHei UI", 20, QFont.Weight.Bold))
        self._name_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._name_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(self._name_label)

        self._desc_label = QLabel("你的专属 AI 伴侣 💜")
        self._desc_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._desc_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        layout.addWidget(self._desc_label)

        self._content_layout.addWidget(card)

    def _build_stats_section(self):
        card = QFrame()
        card.setStyleSheet(get_card_style())
        add_shadow(card, blur=16, offset_y=2, alpha=20)

        layout = QHBoxLayout(card)
        layout.setContentsMargins(20, 14, 20, 14)
        layout.setSpacing(0)

        affinity_col = QVBoxLayout()
        affinity_col.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._affinity_label = QLabel("亲密度: Lv.1")
        self._affinity_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        self._affinity_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._affinity_label.setStyleSheet(f"color: {COLORS['primary']}; background: transparent;")
        affinity_col.addWidget(self._affinity_label)

        self._affinity_value = QLabel("0 点")
        self._affinity_value.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._affinity_value.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        affinity_col.addWidget(self._affinity_value)

        layout.addLayout(affinity_col, 1)

        sep = QFrame()
        sep.setFrameShape(QFrame.Shape.VLine)
        sep.setStyleSheet(f"color: {COLORS['border']}; max-width: 1px;")
        layout.addWidget(sep)

        count_col = QVBoxLayout()
        count_col.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._count_label = QLabel("今日互动: 0 次")
        self._count_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        self._count_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._count_label.setStyleSheet(f"color: {COLORS['accent']}; background: transparent;")
        count_col.addWidget(self._count_label)

        hint_lbl = QLabel("每天互动可增加亲密度")
        hint_lbl.setAlignment(Qt.AlignmentFlag.AlignCenter)
        hint_lbl.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        count_col.addWidget(hint_lbl)

        layout.addLayout(count_col, 1)
        self._content_layout.addWidget(card)

    def _build_action_buttons(self):
        card = QFrame()
        card.setStyleSheet(get_card_style())
        add_shadow(card, blur=16, offset_y=2, alpha=20)

        layout = QVBoxLayout(card)
        layout.setContentsMargins(20, 18, 20, 18)
        layout.setSpacing(14)

        header = QLabel("选择互动方式")
        header.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
        header.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(header)

        btn_row = QHBoxLayout()
        btn_row.setSpacing(12)
        btn_row.setAlignment(Qt.AlignmentFlag.AlignCenter)

        self._pat_btn = _InteractionButton("🤚", "摸头")
        self._pat_btn.clicked.connect(lambda: self._do_interaction("摸头", "开心 +1"))
        btn_row.addWidget(self._pat_btn)

        self._hug_btn = _InteractionButton("🤗", "拥抱")
        self._hug_btn.clicked.connect(lambda: self._do_interaction("拥抱", "害羞 +1"))
        btn_row.addWidget(self._hug_btn)

        self._poke_btn = _InteractionButton("👆", "戳一戳")
        self._poke_btn.clicked.connect(lambda: self._do_interaction("戳一戳", "惊讶 +1"))
        btn_row.addWidget(self._poke_btn)

        layout.addLayout(btn_row)
        self._content_layout.addWidget(card)

    def _build_gift_button(self):
        self._gift_btn = QPushButton("🎁  送礼物")
        self._gift_btn.setMinimumHeight(52)
        self._gift_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._gift_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["accent"]}, stop:1 {COLORS["primary"]});
                color: white;
                border: none;
                border-radius: 16px;
                font-size: 16px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #D87DE8, stop:1 #5B6FD6);
            }}
        """)
        self._gift_btn.clicked.connect(self._open_gift_dialog)
        self._content_layout.addWidget(self._gift_btn)

    def _load_data(self):
        today = datetime.now().strftime("%Y-%m-%d")
        self._affinity = int(self.config.get_value("interaction/affinity", 0))
        self._level = int(self.config.get_value("interaction/level", 1))
        last_date = self.config.get_value("interaction/last_date", "")
        if last_date == today:
            self._today_count = int(self.config.get_value("interaction/today_count", 0))
        else:
            self._today_count = 0
            self.config.set_value("interaction/today_count", 0)
            self.config.set_value("interaction/last_date", today)
            self.config.sync()
        self._char_name = self.config.get_value("character/name", "ALin") or "ALin"
        self._update_display()

    def _save_data(self):
        self.config.set_value("interaction/affinity", self._affinity)
        self.config.set_value("interaction/level", self._level)
        self.config.set_value("interaction/today_count", self._today_count)
        self.config.set_value("interaction/last_date", datetime.now().strftime("%Y-%m-%d"))
        self.config.sync()

    def _update_display(self):
        self._affinity_label.setText(f"亲密度: Lv.{self._level}")
        self._affinity_value.setText(f"{self._affinity} 点")
        self._count_label.setText(f"今日互动: {self._today_count} 次")
        self._name_label.setText(self._char_name)
        self._avatar._text = self._char_name[:1]
        self._avatar.update()

    def _calc_level(self):
        thresholds = [0, 50, 150, 300, 500, 800, 1200, 1800, 2500, 3500]
        level = 1
        for i, t in enumerate(thresholds):
            if self._affinity >= t:
                level = i + 1
        self._level = level

    def _add_affinity(self, amount: int):
        self._affinity += amount
        self._today_count += 1
        self._calc_level()
        self._save_data()
        self._update_display()

    def _do_interaction(self, action: str, feedback: str):
        self._add_affinity(1)
        self._show_floating_label(feedback)
        self._pulse_avatar()

    def _pulse_avatar(self):
        if hasattr(self, '_avatar_anim') and self._avatar_anim is not None:
            self._avatar_anim.stop()

        from PyQt6.QtCore import QSequentialAnimationGroup
        scale_up = QPropertyAnimation(self._avatar, b"geometry")
        cur_geo = self._avatar.geometry()
        scale_up.setDuration(100)
        scale_up.setEndValue(cur_geo.adjusted(-4, -4, 4, 4))

        scale_down = QPropertyAnimation(self._avatar, b"geometry")
        scale_down.setDuration(150)
        scale_down.setEndValue(cur_geo)
        scale_down.setEasingCurve(QEasingCurve.Type.OutElastic)

        group = QSequentialAnimationGroup(self)
        group.addAnimation(scale_up)
        group.addAnimation(scale_down)
        group.start()
        self._avatar_anim = group

    def _show_floating_label(self, text: str):
        lbl = _FloatingLabel(text, self)
        lbl.setFont(QFont("Microsoft YaHei UI", 20, QFont.Weight.Bold))
        lbl.adjustSize()
        center_x = self.width() // 2 - lbl.width() // 2
        avatar_center = self._avatar.mapTo(self, self._avatar.rect().center())
        center_y = avatar_center.y()
        lbl.move(center_x, center_y)
        lbl.start_fade()

    def _open_gift_dialog(self):
        dlg = _GiftDialog(self)
        dlg.gift_selected.connect(self._on_gift_selected)
        dlg.exec()

    def _on_gift_selected(self, index: int):
        if 0 <= index < len(GIFTS):
            gift = GIFTS[index]
            self._add_affinity(gift["affinity"])
            self._show_floating_label(f"{gift['name']} +{gift['affinity']}")

    def showEvent(self, event):
        super().showEvent(event)
        self._load_data()
