import sys
import os
import json

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from datetime import datetime, timedelta
from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QPushButton,
    QFrame, QScrollArea, QTabWidget, QTextEdit, QDialog,
    QDialogButtonBox, QDateEdit, QLineEdit, QGraphicsDropShadowEffect,
    QGridLayout, QSizePolicy
)
from PyQt6.QtCore import Qt, pyqtSignal, QDate, QTimer
from PyQt6.QtGui import QFont, QColor, QPainter, QBrush, QPen

from config import ConfigManager
from ui.styles import (
    COLORS, get_card_style,
    RADIUS_SM, RADIUS_BASE, RADIUS_LG,
    SPACING_SM, SPACING_BASE, SPACING_LG, SPACING_XL,
    FONT_FAMILY, FONT_SIZE_SM, FONT_SIZE_BASE, FONT_SIZE_LG,
    add_shadow,
)


QUIZ_QUESTIONS = [
    {
        "question": "如果约会，你更喜欢哪种方式？",
        "options": ["看电影", "散步聊天", "一起玩游戏", "一起做饭"],
        "answer": 1
    },
    {
        "question": "你最看重伴侣的哪个品质？",
        "options": ["幽默感", "温柔体贴", "聪明才智", "忠诚可靠"],
        "answer": 3
    },
    {
        "question": "收到什么样的礼物你最开心？",
        "options": ["亲手做的东西", "实用的物品", "惊喜体验", "浪漫的鲜花"],
        "answer": 0
    },
    {
        "question": "你觉得最重要的相处方式是？",
        "options": ["每天说晚安", "分享日常小事", "定期旅行", "互相鼓励成长"],
        "answer": 1
    },
    {
        "question": "如果对方生气了，你会？",
        "options": ["先道歉哄TA", "等TA冷静后再聊", "讲道理分析问题", "用行动表达歉意"],
        "answer": 0
    },
    {
        "question": "你理想的周末是？",
        "options": ["宅在家看电影", "出门逛街吃美食", "一起运动健身", "各自做喜欢的事"],
        "answer": 2
    },
    {
        "question": "你觉得恋爱中最重要的是？",
        "options": ["信任", "沟通", "陪伴", "仪式感"],
        "answer": 0
    },
    {
        "question": "第一次见面你希望对方？",
        "options": ["主动打招呼", "温柔微笑", "准备小礼物", "自然聊天就好"],
        "answer": 3
    },
]


class _AvatarCircle(QWidget):
    def __init__(self, text: str = "L", size: int = 44, color: str = None, parent=None):
        super().__init__(parent)
        self._text = text[:2]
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
        font = QFont("Microsoft YaHei UI", max(10, self._size // 4), QFont.Weight.Bold)
        painter.setFont(font)
        painter.drawText(self.rect(), Qt.AlignmentFlag.AlignCenter, self._text)
        painter.end()


class _AnniversaryCard(QFrame):
    delete_clicked = pyqtSignal(int)

    def __init__(self, index: int, item: dict, parent=None):
        super().__init__(parent)
        self._index = index
        self.setStyleSheet(get_card_style())
        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(16)
        shadow.setOffset(0, 2)
        shadow.setColor(QColor(0, 0, 0, 20))
        self.setGraphicsEffect(shadow)

        layout = QHBoxLayout(self)
        layout.setContentsMargins(20, 14, 16, 14)
        layout.setSpacing(14)

        icon_label = QLabel("💕")
        icon_label.setFont(QFont("Microsoft YaHei UI", 22))
        icon_label.setStyleSheet("background: transparent;")
        layout.addWidget(icon_label, alignment=Qt.AlignmentFlag.AlignTop)

        info_col = QVBoxLayout()
        info_col.setSpacing(4)

        title_label = QLabel(item.get("title", ""))
        title_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        title_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        info_col.addWidget(title_label)

        date_str = item.get("date", "")
        date_label = QLabel(f"📅 {date_str}")
        date_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        info_col.addWidget(date_label)

        days_text = self._calc_days(date_str)
        days_label = QLabel(days_text)
        days_label.setStyleSheet(f"color: {COLORS['primary']}; font-size: 13px; font-weight: bold; background: transparent;")
        info_col.addWidget(days_label)

        layout.addLayout(info_col, 1)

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
                background-color: {COLORS["surface_hover"]};
                color: {COLORS["error"]};
            }}
        """)
        del_btn.clicked.connect(lambda: self.delete_clicked.emit(self._index))
        layout.addWidget(del_btn, alignment=Qt.AlignmentFlag.AlignTop)

    def _calc_days(self, date_str: str) -> str:
        try:
            target = datetime.strptime(date_str, "%Y-%m-%d")
            now = datetime.now()
            delta = (target - now).days
            if delta > 0:
                return f"还有 {delta} 天"
            elif delta < 0:
                return f"已过 {abs(delta)} 天"
            else:
                return "🎉 就是今天！"
        except (ValueError, TypeError):
            return ""


class _DiaryCard(QFrame):
    delete_clicked = pyqtSignal(int)
    view_clicked = pyqtSignal(int)

    def __init__(self, index: int, item: dict, parent=None):
        super().__init__(parent)
        self._index = index
        self.setStyleSheet(get_card_style())
        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(16)
        shadow.setOffset(0, 2)
        shadow.setColor(QColor(0, 0, 0, 20))
        self.setGraphicsEffect(shadow)
        self.setCursor(Qt.CursorShape.PointingHandCursor)

        layout = QVBoxLayout(self)
        layout.setContentsMargins(20, 14, 20, 14)
        layout.setSpacing(8)

        header = QHBoxLayout()
        date_str = item.get("date", "")
        date_label = QLabel(f"📝 {date_str}")
        date_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        header.addWidget(date_label)
        header.addStretch()

        del_btn = QPushButton("✕")
        del_btn.setFixedSize(24, 24)
        del_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        del_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["text_secondary"]};
                border: none;
                border-radius: 12px;
                font-size: 12px;
            }}
            QPushButton:hover {{
                background-color: {COLORS["surface_hover"]};
                color: {COLORS["error"]};
            }}
        """)
        del_btn.clicked.connect(lambda: self.delete_clicked.emit(self._index))
        header.addWidget(del_btn)
        layout.addLayout(header)

        content = item.get("content", "")
        preview = content[:50] + ("..." if len(content) > 50 else "")
        content_label = QLabel(preview)
        content_label.setWordWrap(True)
        content_label.setStyleSheet(f"color: {COLORS['text']}; font-size: 14px; line-height: 1.6; background: transparent;")
        layout.addWidget(content_label)

    def mousePressEvent(self, event):
        super().mousePressEvent(event)
        self.view_clicked.emit(self._index)


class _LoveTokenCard(QFrame):
    delete_clicked = pyqtSignal(int)
    view_clicked = pyqtSignal(int)

    def __init__(self, index: int, item: dict, parent=None):
        super().__init__(parent)
        self._index = index
        self._item = item
        self.setStyleSheet(get_card_style())
        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(16)
        shadow.setOffset(0, 2)
        shadow.setColor(QColor(0, 0, 0, 20))
        self.setGraphicsEffect(shadow)
        self.setCursor(Qt.CursorShape.PointingHandCursor)

        layout = QVBoxLayout(self)
        layout.setContentsMargins(16, 16, 16, 16)
        layout.setSpacing(8)

        emoji = item.get("emoji", "🎁")
        emoji_label = QLabel(emoji)
        emoji_label.setFont(QFont("Microsoft YaHei UI", 32))
        emoji_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        emoji_label.setStyleSheet("background: transparent;")
        layout.addWidget(emoji_label)

        name_label = QLabel(item.get("name", ""))
        name_label.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
        name_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        name_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(name_label)

        desc = item.get("description", "")
        if desc:
            desc_label = QLabel(desc)
            desc_label.setWordWrap(True)
            desc_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
            desc_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
            layout.addWidget(desc_label)

        del_btn = QPushButton("移除")
        del_btn.setFixedHeight(28)
        del_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        del_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["text_secondary"]};
                border: 1px solid {COLORS["border"]};
                border-radius: 8px;
                font-size: 11px;
            }}
            QPushButton:hover {{
                color: {COLORS["error"]};
                border-color: {COLORS["error"]};
            }}
        """)
        del_btn.clicked.connect(lambda: self.delete_clicked.emit(self._index))
        layout.addWidget(del_btn)

    def mousePressEvent(self, event):
        super().mousePressEvent(event)
        self.view_clicked.emit(self._index)


class _AnniversaryDialog(QDialog):
    def __init__(self, parent=None):
        super().__init__(parent)
        self.setWindowTitle("添加纪念日")
        self.setMinimumWidth(400)
        self.setModal(True)
        self.setStyleSheet(f"""
            QDialog {{
                background-color: {COLORS["surface"]};
            }}
        """)
        self.result_data = None

        layout = QVBoxLayout(self)
        layout.setSpacing(14)
        layout.setContentsMargins(24, 20, 24, 20)

        title_lbl = QLabel("添加纪念日")
        title_lbl.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        title_lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title_lbl)

        self._title_input = QLineEdit()
        self._title_input.setPlaceholderText("输入纪念日名称...")
        layout.addWidget(self._title_input)

        date_row = QHBoxLayout()
        date_lbl = QLabel("日期：")
        date_lbl.setStyleSheet(f"color: {COLORS['text']}; font-size: 14px; background: transparent;")
        date_row.addWidget(date_lbl)

        self._date_input = QDateEdit()
        self._date_input.setCalendarPopup(True)
        self._date_input.setDate(QDate.currentDate())
        self._date_input.setDisplayFormat("yyyy-MM-dd")
        self._date_input.setStyleSheet(f"""
            QDateEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 10px;
                padding: 8px 14px;
                font-size: 14px;
                background-color: {COLORS["surface"]};
                color: {COLORS["text"]};
            }}
            QDateEdit:focus {{
                border: 1.5px solid {COLORS["primary"]};
            }}
        """)
        date_row.addWidget(self._date_input, 1)
        layout.addLayout(date_row)

        btns = QDialogButtonBox(QDialogButtonBox.StandardButton.Ok | QDialogButtonBox.StandardButton.Cancel)
        ok_btn = btns.button(QDialogButtonBox.StandardButton.Ok)
        ok_btn.setText("添加")
        btns.accepted.connect(self._on_accept)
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

    def _on_accept(self):
        title = self._title_input.text().strip()
        if title:
            self.result_data = {
                "title": title,
                "date": self._date_input.date().toString("yyyy-MM-dd")
            }
            self.accept()


class _DiaryDialog(QDialog):
    def __init__(self, parent=None):
        super().__init__(parent)
        self.setWindowTitle("写日记")
        self.setMinimumWidth(440)
        self.setModal(True)
        self.setStyleSheet(f"""
            QDialog {{
                background-color: {COLORS["surface"]};
            }}
            QTextEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 12px;
                padding: 12px;
                font-size: 14px;
            }}
            QTextEdit:focus {{
                border: 1.5px solid {COLORS["primary"]};
            }}
        """)
        self.result_text = None

        layout = QVBoxLayout(self)
        layout.setSpacing(14)
        layout.setContentsMargins(24, 20, 24, 20)

        title_lbl = QLabel("写下今天的心情...")
        title_lbl.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        title_lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title_lbl)

        self._text_edit = QTextEdit()
        self._text_edit.setPlaceholderText("记录今天的点滴...")
        self._text_edit.setMinimumHeight(160)
        layout.addWidget(self._text_edit)

        btns = QDialogButtonBox(QDialogButtonBox.StandardButton.Ok | QDialogButtonBox.StandardButton.Cancel)
        ok_btn = btns.button(QDialogButtonBox.StandardButton.Ok)
        ok_btn.setText("保存")
        btns.accepted.connect(self._on_accept)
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

    def _on_accept(self):
        text = self._text_edit.toPlainText().strip()
        if text:
            self.result_text = text
            self.accept()


class _LoveTokenDialog(QDialog):
    def __init__(self, parent=None):
        super().__init__(parent)
        self.setWindowTitle("添加爱情信物")
        self.setMinimumWidth(400)
        self.setModal(True)
        self.setStyleSheet(f"""
            QDialog {{
                background-color: {COLORS["surface"]};
            }}
        """)
        self.result_data = None

        layout = QVBoxLayout(self)
        layout.setSpacing(14)
        layout.setContentsMargins(24, 20, 24, 20)

        title_lbl = QLabel("添加爱情信物")
        title_lbl.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        title_lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title_lbl)

        self._emoji_input = QLineEdit()
        self._emoji_input.setPlaceholderText("输入 emoji 图标，如 💍 🧸 🌹")
        layout.addWidget(self._emoji_input)

        self._name_input = QLineEdit()
        self._name_input.setPlaceholderText("信物名称...")
        layout.addWidget(self._name_input)

        self._desc_input = QTextEdit()
        self._desc_input.setPlaceholderText("信物描述（可选）...")
        self._desc_input.setMaximumHeight(80)
        self._desc_input.setStyleSheet(f"""
            QTextEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 12px;
                padding: 10px;
                font-size: 14px;
            }}
            QTextEdit:focus {{
                border: 1.5px solid {COLORS["primary"]};
            }}
        """)
        layout.addWidget(self._desc_input)

        btns = QDialogButtonBox(QDialogButtonBox.StandardButton.Ok | QDialogButtonBox.StandardButton.Cancel)
        ok_btn = btns.button(QDialogButtonBox.StandardButton.Ok)
        ok_btn.setText("添加")
        btns.accepted.connect(self._on_accept)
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

    def _on_accept(self):
        name = self._name_input.text().strip()
        if name:
            self.result_data = {
                "emoji": self._emoji_input.text().strip() or "🎁",
                "name": name,
                "description": self._desc_input.toPlainText().strip()
            }
            self.accept()


class CompanionPage(QWidget):
    navigate_back = pyqtSignal()
    navigate_to_scenario = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._anniversaries = []
        self._diaries = []
        self._love_tokens = []
        self._quiz_score = 0
        self._quiz_index = 0
        self._quiz_timer = QTimer(self)
        self._quiz_timer.setSingleShot(True)
        self._quiz_timer.timeout.connect(self._advance_quiz)
        self._init_ui()
        self._load_active_character()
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
                background-color: {COLORS["surface_hover"]};
            }}
        """)
        back_btn.clicked.connect(self.navigate_back.emit)
        top_layout.addWidget(back_btn)

        title = QLabel("心动空间")
        title.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        top_layout.addWidget(title)
        top_layout.addStretch()

        scenario_btn = QPushButton("📖 情景剧本")
        scenario_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        scenario_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["primary"]};
                border: 1px solid {COLORS["primary"]};
                border-radius: 10px;
                padding: 6px 14px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["primary"]};
                color: white;
            }}
        """)
        scenario_btn.clicked.connect(self.navigate_to_scenario.emit)
        top_layout.addWidget(scenario_btn)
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

        self._build_character_header()
        self._build_tab_widget()

        self._content_layout.addStretch()
        self._scroll.setWidget(content)
        root.addWidget(self._scroll, 1)

    def _build_character_header(self):
        self._char_card = QFrame()
        self._char_card.setStyleSheet(get_card_style())
        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(20)
        shadow.setOffset(0, 4)
        shadow.setColor(QColor(0, 0, 0, 25))
        self._char_card.setGraphicsEffect(shadow)

        self._char_header_layout = QHBoxLayout(self._char_card)
        self._char_header_layout.setContentsMargins(24, 18, 24, 18)
        self._char_header_layout.setSpacing(16)

        self._char_avatar = _AvatarCircle("AL", 52, COLORS["accent"])
        self._char_header_layout.addWidget(self._char_avatar)

        info_col = QVBoxLayout()
        info_col.setSpacing(4)

        self._char_name = QLabel("ALin")
        self._char_name.setFont(QFont("Microsoft YaHei UI", 17, QFont.Weight.Bold))
        self._char_name.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        info_col.addWidget(self._char_name)

        self._char_desc = QLabel("你的专属 AI 伴侣 💜")
        self._char_desc.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        info_col.addWidget(self._char_desc)

        self._char_header_layout.addLayout(info_col, 1)
        self._content_layout.addWidget(self._char_card)

    def _build_tab_widget(self):
        self._tabs = QTabWidget()
        self._tabs.setStyleSheet(f"""
            QTabWidget::pane {{
                border: none;
                background-color: transparent;
                border-radius: 12px;
            }}
            QTabBar::tab {{
                background-color: transparent;
                color: {COLORS["text_secondary"]};
                padding: 10px 16px;
                font-size: 13px;
                font-weight: bold;
                border-bottom: 3px solid transparent;
                margin-right: 2px;
            }}
            QTabBar::tab:selected {{
                color: {COLORS["primary"]};
                border-bottom: 3px solid {COLORS["primary"]};
            }}
            QTabBar::tab:hover {{
                color: {COLORS["secondary"]};
            }}
        """)

        self._tabs.addTab(self._build_anniversary_tab(), "纪念日")
        self._tabs.addTab(self._build_diary_tab(), "共同日记")
        self._tabs.addTab(self._build_token_tab(), "爱情信物")
        self._tabs.addTab(self._build_quiz_tab(), "默契问答")

        self._content_layout.addWidget(self._tabs)

    def _build_anniversary_tab(self):
        page = QWidget()
        page.setStyleSheet("background: transparent;")
        layout = QVBoxLayout(page)
        layout.setContentsMargins(0, 12, 0, 0)
        layout.setSpacing(12)

        header = QHBoxLayout()
        header_label = QLabel("📅 我们的纪念日")
        header_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        header_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        header.addWidget(header_label)
        header.addStretch()

        add_btn = QPushButton("+ 添加纪念日")
        add_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        add_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["accent"]});
                color: white;
                border: none;
                border-radius: 10px;
                padding: 8px 18px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #5B6FD6, stop:1 #D87DE8);
            }}
        """)
        add_btn.clicked.connect(self._add_anniversary)
        header.addWidget(add_btn)
        layout.addLayout(header)

        self._anniversary_list = QVBoxLayout()
        self._anniversary_list.setSpacing(10)
        layout.addLayout(self._anniversary_list)
        layout.addStretch()
        return page

    def _build_diary_tab(self):
        page = QWidget()
        page.setStyleSheet("background: transparent;")
        layout = QVBoxLayout(page)
        layout.setContentsMargins(0, 12, 0, 0)
        layout.setSpacing(12)

        header = QHBoxLayout()
        header_label = QLabel("📖 共同日记")
        header_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        header_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        header.addWidget(header_label)
        header.addStretch()

        add_btn = QPushButton("+ 写日记")
        add_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        add_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["accent"]});
                color: white;
                border: none;
                border-radius: 10px;
                padding: 8px 18px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #5B6FD6, stop:1 #D87DE8);
            }}
        """)
        add_btn.clicked.connect(self._add_diary)
        header.addWidget(add_btn)
        layout.addLayout(header)

        self._diary_list = QVBoxLayout()
        self._diary_list.setSpacing(10)
        layout.addLayout(self._diary_list)
        layout.addStretch()
        return page

    def _build_token_tab(self):
        page = QWidget()
        page.setStyleSheet("background: transparent;")
        layout = QVBoxLayout(page)
        layout.setContentsMargins(0, 12, 0, 0)
        layout.setSpacing(12)

        header = QHBoxLayout()
        header_label = QLabel("💍 爱情信物")
        header_label.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        header_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        header.addWidget(header_label)
        header.addStretch()

        add_btn = QPushButton("+ 添加信物")
        add_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        add_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["accent"]});
                color: white;
                border: none;
                border-radius: 10px;
                padding: 8px 18px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #5B6FD6, stop:1 #D87DE8);
            }}
        """)
        add_btn.clicked.connect(self._add_token)
        header.addWidget(add_btn)
        layout.addLayout(header)

        self._token_grid_widget = QWidget()
        self._token_grid = QGridLayout(self._token_grid_widget)
        self._token_grid.setSpacing(12)
        layout.addWidget(self._token_grid_widget)
        layout.addStretch()
        return page

    def _build_quiz_tab(self):
        self._quiz_page = QWidget()
        self._quiz_page.setStyleSheet("background: transparent;")
        layout = QVBoxLayout(self._quiz_page)
        layout.setContentsMargins(0, 12, 0, 0)
        layout.setSpacing(14)

        self._quiz_header = QLabel("💕 默契问答")
        self._quiz_header.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        self._quiz_header.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(self._quiz_header)

        self._quiz_progress = QLabel()
        self._quiz_progress.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        layout.addWidget(self._quiz_progress)

        self._quiz_question = QLabel()
        self._quiz_question.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        self._quiz_question.setWordWrap(True)
        self._quiz_question.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(self._quiz_question)

        self._quiz_options_layout = QVBoxLayout()
        self._quiz_options_layout.setSpacing(10)
        layout.addLayout(self._quiz_options_layout)

        self._quiz_result_card = QFrame()
        self._quiz_result_card.setStyleSheet(get_card_style())
        self._quiz_result_card.setVisible(False)
        result_shadow = QGraphicsDropShadowEffect()
        result_shadow.setBlurRadius(20)
        result_shadow.setOffset(0, 4)
        result_shadow.setColor(QColor(0, 0, 0, 25))
        self._quiz_result_card.setGraphicsEffect(result_shadow)
        result_layout = QVBoxLayout(self._quiz_result_card)
        result_layout.setContentsMargins(24, 24, 24, 24)
        result_layout.setSpacing(10)

        self._quiz_result_title = QLabel()
        self._quiz_result_title.setFont(QFont("Microsoft YaHei UI", 20, QFont.Weight.Bold))
        self._quiz_result_title.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._quiz_result_title.setStyleSheet(f"color: {COLORS['primary']}; background: transparent;")
        result_layout.addWidget(self._quiz_result_title)

        self._quiz_result_desc = QLabel()
        self._quiz_result_desc.setWordWrap(True)
        self._quiz_result_desc.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._quiz_result_desc.setStyleSheet(f"color: {COLORS['text']}; font-size: 14px; line-height: 1.6; background: transparent;")
        result_layout.addWidget(self._quiz_result_desc)

        self._quiz_retry_btn = QPushButton("重新答题")
        self._quiz_retry_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._quiz_retry_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                color: white;
                border: none;
                border-radius: 12px;
                padding: 12px 32px;
                font-size: 14px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #5B6FD6, stop:1 #6A3F96);
            }}
        """)
        self._quiz_retry_btn.clicked.connect(self._start_quiz)
        result_layout.addWidget(self._quiz_retry_btn, alignment=Qt.AlignmentFlag.AlignCenter)

        layout.addWidget(self._quiz_result_card)
        layout.addStretch()

        self._start_quiz()
        return self._quiz_page

    def _start_quiz(self):
        self._quiz_score = 0
        self._quiz_index = 0
        self._quiz_result_card.setVisible(False)
        self._quiz_question.setVisible(True)
        self._quiz_progress.setVisible(True)
        self._show_quiz_question()

    def _show_quiz_question(self):
        while self._quiz_options_layout.count():
            child = self._quiz_options_layout.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

        if self._quiz_index >= len(QUIZ_QUESTIONS):
            self._show_quiz_result()
            return

        q = QUIZ_QUESTIONS[self._quiz_index]
        total = len(QUIZ_QUESTIONS)
        self._quiz_progress.setText(f"第 {self._quiz_index + 1}/{total} 题")
        self._quiz_question.setText(q["question"])

        for i, option in enumerate(q["options"]):
            btn = QPushButton(f"  {chr(65 + i)}.  {option}")
            btn.setMinimumHeight(48)
            btn.setCursor(Qt.CursorShape.PointingHandCursor)
            btn.setStyleSheet(f"""
                QPushButton {{
                    background-color: {COLORS["surface"]};
                    color: {COLORS["text"]};
                    border: 1.5px solid {COLORS["border"]};
                    border-radius: 12px;
                    padding: 10px 20px;
                    font-size: 14px;
                    text-align: left;
                }}
                QPushButton:hover {{
                    border-color: {COLORS["primary"]};
                    background-color: rgba(129, 140, 248, 0.1);
                }}
            """)
            btn.clicked.connect(lambda checked, idx=i: self._on_quiz_answer(idx))
            self._quiz_options_layout.addWidget(btn)

    def _on_quiz_answer(self, selected: int):
        q = QUIZ_QUESTIONS[self._quiz_index]
        correct = q["answer"]
        if selected == correct:
            self._quiz_score += 1

        for i in range(self._quiz_options_layout.count()):
            w = self._quiz_options_layout.itemAt(i).widget()
            if not isinstance(w, QPushButton):
                continue
            w.setEnabled(False)
            w.setCursor(Qt.CursorShape.ArrowCursor)
            if i == correct:
                w.setStyleSheet(f"""
                    QPushButton {{
                        background-color: {COLORS["success"]};
                        color: white;
                        border: 2px solid {COLORS["success"]};
                        border-radius: 12px;
                        padding: 10px 20px;
                        font-size: 14px;
                        font-weight: bold;
                        text-align: left;
                    }}
                """)
            elif i == selected:
                w.setStyleSheet(f"""
                    QPushButton {{
                        background-color: {COLORS["error"]};
                        color: white;
                        border: 2px solid {COLORS["error"]};
                        border-radius: 12px;
                        padding: 10px 20px;
                        font-size: 14px;
                        font-weight: bold;
                        text-align: left;
                    }}
                """)

        self._quiz_timer.start(1000)

    def _advance_quiz(self):
        self._quiz_index += 1
        self._show_quiz_question()

    def _show_quiz_result(self):
        self._quiz_question.setVisible(False)
        self._quiz_progress.setVisible(False)
        while self._quiz_options_layout.count():
            child = self._quiz_options_layout.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

        total = len(QUIZ_QUESTIONS)
        score = self._quiz_score
        ratio = score / total if total > 0 else 0

        if ratio >= 0.8:
            icon = "💕"
            title = "天作之合！"
            desc = f"答对 {score}/{total} 题，你们的默契度超高！心有灵犀一点通~"
        elif ratio >= 0.5:
            icon = "💜"
            title = "默契不错！"
            desc = f"答对 {score}/{total} 题，你们正在越来越了解彼此，继续加油！"
        else:
            icon = "💙"
            title = "还需磨合~"
            desc = f"答对 {score}/{total} 题，多交流多沟通，默契会越来越好的！"

        self._quiz_result_title.setText(f"{icon} {title}")
        self._quiz_result_desc.setText(desc)
        self._quiz_result_card.setVisible(True)

    def _clear_layout(self, layout):
        while layout.count():
            child = layout.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

    def _refresh_anniversary_list(self):
        self._clear_layout(self._anniversary_list)
        if not self._anniversaries:
            empty = QLabel("还没有纪念日，快去添加一个吧 💕")
            empty.setAlignment(Qt.AlignmentFlag.AlignCenter)
            empty.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 14px; padding: 40px 0; background: transparent;")
            self._anniversary_list.addWidget(empty)
            return
        for i, item in enumerate(self._anniversaries):
            card = _AnniversaryCard(i, item)
            card.delete_clicked.connect(self._delete_anniversary)
            self._anniversary_list.addWidget(card)

    def _refresh_diary_list(self):
        self._clear_layout(self._diary_list)
        if not self._diaries:
            empty = QLabel("还没有日记，记录今天的点滴吧 📖")
            empty.setAlignment(Qt.AlignmentFlag.AlignCenter)
            empty.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 14px; padding: 40px 0; background: transparent;")
            self._diary_list.addWidget(empty)
            return
        for i, item in enumerate(self._diaries):
            card = _DiaryCard(i, item)
            card.delete_clicked.connect(self._delete_diary)
            card.view_clicked.connect(self._view_diary)
            self._diary_list.addWidget(card)

    def _refresh_token_grid(self):
        while self._token_grid.count():
            child = self._token_grid.takeAt(0)
            if child.widget():
                child.widget().deleteLater()
        if not self._love_tokens:
            empty = QLabel("还没有信物，添加你们的专属记忆 🎁")
            empty.setAlignment(Qt.AlignmentFlag.AlignCenter)
            empty.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 14px; padding: 40px 0; background: transparent;")
            self._token_grid.addWidget(empty, 0, 0, 1, 3)
            return
        for i, item in enumerate(self._love_tokens):
            card = _LoveTokenCard(i, item)
            card.delete_clicked.connect(self._delete_token)
            card.view_clicked.connect(self._view_token)
            self._token_grid.addWidget(card, i // 3, i % 3)

    def _add_anniversary(self):
        dlg = _AnniversaryDialog(self)
        if dlg.exec() == QDialog.DialogCode.Accepted and dlg.result_data:
            self._anniversaries.append(dlg.result_data)
            self._save_data()
            self._refresh_anniversary_list()

    def _delete_anniversary(self, index: int):
        if 0 <= index < len(self._anniversaries):
            self._anniversaries.pop(index)
            self._save_data()
            self._refresh_anniversary_list()

    def _add_diary(self):
        dlg = _DiaryDialog(self)
        if dlg.exec() == QDialog.DialogCode.Accepted and dlg.result_text:
            entry = {
                "date": datetime.now().strftime("%Y-%m-%d %H:%M"),
                "content": dlg.result_text
            }
            self._diaries.insert(0, entry)
            self._save_data()
            self._refresh_diary_list()

    def _delete_diary(self, index: int):
        if 0 <= index < len(self._diaries):
            self._diaries.pop(index)
            self._save_data()
            self._refresh_diary_list()

    def _view_diary(self, index: int):
        if 0 <= index < len(self._diaries):
            item = self._diaries[index]
            dlg = QDialog(self)
            dlg.setWindowTitle("日记详情")
            dlg.setMinimumSize(500, 400)
            dlg.setModal(True)
            dlg.setStyleSheet(f"""
                QDialog {{
                    background-color: {COLORS["surface"]};
                    border-radius: 16px;
                }}
            """)
            layout = QVBoxLayout(dlg)
            layout.setSpacing(14)
            layout.setContentsMargins(28, 24, 28, 24)

            date_lbl = QLabel(f"📝 {item.get('date', '')}")
            date_lbl.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
            date_lbl.setStyleSheet(f"color: {COLORS['primary']}; background: transparent;")
            layout.addWidget(date_lbl)

            content_edit = QTextEdit()
            content_edit.setReadOnly(True)
            content_edit.setPlainText(item.get("content", ""))
            content_edit.setMinimumHeight(250)
            content_edit.setStyleSheet(f"""
                QTextEdit {{
                    border: 1.5px solid {COLORS["border"]};
                    border-radius: 12px;
                    padding: 12px;
                    font-size: 14px;
                    background-color: {COLORS["bg"]};
                    color: {COLORS["text"]};
                }}
            """)
            layout.addWidget(content_edit)

            close_btn = QPushButton("关闭")
            close_btn.setCursor(Qt.CursorShape.PointingHandCursor)
            close_btn.setStyleSheet(f"""
                QPushButton {{
                    background-color: {COLORS["primary"]};
                    color: white;
                    border: none;
                    border-radius: 12px;
                    padding: 10px 32px;
                    font-size: 14px;
                    font-weight: bold;
                }}
                QPushButton:hover {{
                    background-color: {COLORS["secondary"]};
                }}
            """)
            close_btn.clicked.connect(dlg.accept)
            layout.addWidget(close_btn, alignment=Qt.AlignmentFlag.AlignCenter)

            dlg.exec()

    def _add_token(self):
        dlg = _LoveTokenDialog(self)
        if dlg.exec() == QDialog.DialogCode.Accepted and dlg.result_data:
            self._love_tokens.append(dlg.result_data)
            self._save_data()
            self._refresh_token_grid()

    def _delete_token(self, index: int):
        if 0 <= index < len(self._love_tokens):
            self._love_tokens.pop(index)
            self._save_data()
            self._refresh_token_grid()

    def _view_token(self, index: int):
        if 0 <= index < len(self._tokens):
            item = self._tokens[index]
            dlg = QDialog(self)
            dlg.setWindowTitle("信物详情")
            dlg.setMinimumSize(400, 350)
            dlg.setModal(True)
            dlg.setStyleSheet(f"""
                QDialog {{
                    background-color: {COLORS["surface"]};
                    border-radius: 16px;
                }}
            """)
            layout = QVBoxLayout(dlg)
            layout.setSpacing(14)
            layout.setContentsMargins(28, 24, 28, 24)

            emoji = item.get("emoji", "🎁")
            emoji_lbl = QLabel(emoji)
            emoji_lbl.setFont(QFont("Microsoft YaHei UI", 48))
            emoji_lbl.setAlignment(Qt.AlignmentFlag.AlignCenter)
            emoji_lbl.setStyleSheet("background: transparent;")
            layout.addWidget(emoji_lbl)

            name_lbl = QLabel(item.get("name", ""))
            name_lbl.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
            name_lbl.setAlignment(Qt.AlignmentFlag.AlignCenter)
            name_lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
            layout.addWidget(name_lbl)

            desc = item.get("description", "")
            if desc:
                desc_lbl = QLabel(desc)
                desc_lbl.setWordWrap(True)
                desc_lbl.setAlignment(Qt.AlignmentFlag.AlignCenter)
                desc_lbl.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 14px; line-height: 1.6; background: transparent;")
                layout.addWidget(desc_lbl)

            close_btn = QPushButton("关闭")
            close_btn.setCursor(Qt.CursorShape.PointingHandCursor)
            close_btn.setStyleSheet(f"""
                QPushButton {{
                    background-color: {COLORS["primary"]};
                    color: white;
                    border: none;
                    border-radius: 12px;
                    padding: 10px 32px;
                    font-size: 14px;
                    font-weight: bold;
                }}
                QPushButton:hover {{
                    background-color: {COLORS["secondary"]};
                }}
            """)
            close_btn.clicked.connect(dlg.accept)
            layout.addWidget(close_btn, alignment=Qt.AlignmentFlag.AlignCenter)

            dlg.exec()

    def _load_active_character(self):
        try:
            characters_json = self.config.get_value("characters/list", "[]")
            characters = json.loads(characters_json) if isinstance(characters_json, str) else []
        except (json.JSONDecodeError, TypeError):
            characters = []
        active = next((c for c in characters if c.get("is_active")), None)
        if active:
            name = active.get("name", "ALin")
            personality = active.get("personality", "")
            self._char_name.setText(name)
            self._char_desc.setText(personality[:20] + "..." if len(personality) > 20 else (personality or "你的专属 AI 伴侣 💜"))
            avatar_text = name[:2] if name else "AL"
            new_avatar = _AvatarCircle(avatar_text, 52, COLORS["accent"])
            idx = self._char_header_layout.indexOf(self._char_avatar)
            if idx >= 0:
                self._char_header_layout.replaceWidget(self._char_avatar, new_avatar)
                self._char_avatar.deleteLater()
                self._char_avatar = new_avatar

    def _save_data(self):
        self.config.set_value("companion/anniversaries", json.dumps(self._anniversaries, ensure_ascii=False))
        self.config.set_value("companion/diaries", json.dumps(self._diaries, ensure_ascii=False))
        self.config.set_value("companion/love_tokens", json.dumps(self._love_tokens, ensure_ascii=False))
        self.config.sync()

    def _load_data(self):
        try:
            ann_raw = self.config.get_value("companion/anniversaries", "[]")
            self._anniversaries = json.loads(ann_raw) if isinstance(ann_raw, str) else []
        except (json.JSONDecodeError, TypeError):
            self._anniversaries = []

        try:
            dia_raw = self.config.get_value("companion/diaries", "[]")
            self._diaries = json.loads(dia_raw) if isinstance(dia_raw, str) else []
        except (json.JSONDecodeError, TypeError):
            self._diaries = []

        try:
            tok_raw = self.config.get_value("companion/love_tokens", "[]")
            self._love_tokens = json.loads(tok_raw) if isinstance(tok_raw, str) else []
        except (json.JSONDecodeError, TypeError):
            self._love_tokens = []

        self._refresh_anniversary_list()
        self._refresh_diary_list()
        self._refresh_token_grid()
