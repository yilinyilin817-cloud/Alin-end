import sys
import os
import random

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QPushButton,
    QFrame, QScrollArea, QTextEdit, QDialog, QDialogButtonBox,
    QGraphicsDropShadowEffect, QSizePolicy, QLineEdit, QGridLayout,
)
from PyQt6.QtCore import Qt, pyqtSignal, QTimer
from PyQt6.QtGui import QFont, QColor, QPainter, QBrush, QPen

from config import ConfigManager
from ui.styles import COLORS, get_card_style

_IMAGE_COLORS = [
    "#E8D5F5", "#D5E8F5", "#F5D5D5", "#D5F5E8",
    "#F5E8D5", "#D5D5F5", "#F5F5D5", "#D5F5F5",
]

_AI_CONTENTS = [
    "刚刚发现了一个有趣的算法优化技巧，性能提升了 30%！💻",
    "今天的日落好美，拍了好多照片想和大家分享 🌅",
    "读完了一本关于量子计算的书，未来真的充满了无限可能 ✨",
    "帮大家整理了一份高效学习的清单，希望对你们有帮助 📝",
    "今天的 AI 模型训练结果很不错，准确率又提升了 🚀",
]


class _AvatarCircle(QWidget):
    def __init__(self, text: str = "U", size: int = 44, color: str = None, parent=None):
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


class _ImageGrid(QWidget):
    def __init__(self, image_count: int, parent=None):
        super().__init__(parent)
        self._image_count = image_count
        self._colors = random.sample(_IMAGE_COLORS, min(image_count, len(_IMAGE_COLORS)))
        self._build()

    def _build(self):
        if self._image_count <= 0:
            return

        if self._image_count == 1:
            self.setFixedHeight(200)
            layout = QVBoxLayout(self)
            layout.setContentsMargins(0, 0, 0, 0)
            frame = self._make_rect(self._colors[0], "📷")
            layout.addWidget(frame)
        elif self._image_count == 2:
            self.setFixedHeight(160)
            layout = QHBoxLayout(self)
            layout.setContentsMargins(0, 0, 0, 0)
            layout.setSpacing(6)
            for i in range(2):
                layout.addWidget(self._make_rect(self._colors[i], "📷"))
        else:
            self.setFixedHeight(240)
            grid = QGridLayout(self)
            grid.setContentsMargins(0, 0, 0, 0)
            grid.setSpacing(6)
            for i in range(min(self._image_count, 4)):
                row = i // 2
                col = i % 2
                if i == 3 and self._image_count > 4:
                    w = self._make_rect(self._colors[i], f"+{self._image_count - 3}")
                    grid.addWidget(w, row, col)
                elif i == 3 and self._image_count == 4:
                    grid.addWidget(self._make_rect(self._colors[i], "📷"), row, col)
                else:
                    grid.addWidget(self._make_rect(self._colors[i], "📷"), row, col)

    def _make_rect(self, color: str, label: str) -> QFrame:
        frame = QFrame()
        frame.setSizePolicy(QSizePolicy.Policy.Expanding, QSizePolicy.Policy.Expanding)
        frame.setMinimumHeight(100)
        frame.setStyleSheet(f"""
            QFrame {{
                background-color: {color};
                border-radius: 12px;
            }}
        """)
        layout = QVBoxLayout(frame)
        lbl = QLabel(label)
        lbl.setAlignment(Qt.AlignmentFlag.AlignCenter)
        lbl.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 18px; background: transparent;")
        layout.addWidget(lbl)
        return frame


class _CommentSection(QWidget):
    comment_added = pyqtSignal(int, str)

    def __init__(self, index: int, comments: list, parent=None):
        super().__init__(parent)
        self._index = index
        self._comments = list(comments)
        self._input_visible = False
        self._build()

    def _build(self):
        self._main_layout = QVBoxLayout(self)
        self._main_layout.setContentsMargins(0, 0, 0, 0)
        self._main_layout.setSpacing(0)

        sep = QFrame()
        sep.setFixedHeight(1)
        sep.setStyleSheet(f"background-color: {COLORS['surface_hover']};")
        self._main_layout.addWidget(sep)

        if self._comments:
            comments_container = QFrame()
            comments_container.setStyleSheet(f"""
                QFrame {{
                    background-color: {COLORS["surface"]};
                    border-radius: 10px;
                }}
            """)
            c_layout = QVBoxLayout(comments_container)
            c_layout.setContentsMargins(14, 10, 14, 10)
            c_layout.setSpacing(8)

            for c in self._comments:
                c_layout.addWidget(self._make_comment_row(c))

            self._main_layout.addWidget(comments_container)

        self._input_container = QFrame()
        self._input_container.setVisible(False)
        self._input_container.setStyleSheet("background: transparent;")
        input_layout = QHBoxLayout(self._input_container)
        input_layout.setContentsMargins(0, 8, 0, 0)
        input_layout.setSpacing(8)

        self._comment_input = QLineEdit()
        self._comment_input.setPlaceholderText("写评论...")
        self._comment_input.setMinimumHeight(36)
        self._comment_input.setStyleSheet(f"""
            QLineEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 18px;
                padding: 4px 14px;
                font-size: 13px;
                color: {COLORS['text']};
                background-color: {COLORS['surface']};
            }}
            QLineEdit:focus {{
                border: 1.5px solid {COLORS['primary']};
                background-color: {COLORS['surface_hover']};
            }}
        """)
        self._comment_input.returnPressed.connect(self._submit_comment)
        input_layout.addWidget(self._comment_input, 1)

        send_btn = QPushButton("发送")
        send_btn.setFixedSize(60, 36)
        send_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        send_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS['primary']};
                color: white;
                border: none;
                border-radius: 18px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS['secondary']};
            }}
        """)
        send_btn.clicked.connect(self._submit_comment)
        input_layout.addWidget(send_btn)

        self._main_layout.addWidget(self._input_container)

    def _make_comment_row(self, comment: dict) -> QWidget:
        row = QWidget()
        row.setStyleSheet("background: transparent;")
        layout = QHBoxLayout(row)
        layout.setContentsMargins(0, 0, 0, 0)
        layout.setSpacing(8)

        author = QLabel(comment.get("author", ""))
        author.setStyleSheet(f"color: {COLORS['primary']}; font-size: 13px; font-weight: bold; background: transparent;")
        layout.addWidget(author)

        text = QLabel(comment.get("text", ""))
        text.setWordWrap(True)
        text.setStyleSheet(f"color: {COLORS['text']}; font-size: 13px; background: transparent;")
        layout.addWidget(text, 1)

        time_lbl = QLabel(comment.get("time", ""))
        time_lbl.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 11px; background: transparent;")
        layout.addWidget(time_lbl, alignment=Qt.AlignmentFlag.AlignTop)

        return row

    def toggle_input(self):
        self._input_visible = not self._input_visible
        self._input_container.setVisible(self._input_visible)
        if self._input_visible:
            self._comment_input.setFocus()

    def _submit_comment(self):
        text = self._comment_input.text().strip()
        if text:
            new_comment = {"author": "我", "text": text, "time": "刚刚"}
            self._comments.append(new_comment)
            self._comment_input.clear()
            self._input_container.setVisible(False)
            self._input_visible = False
            self.comment_added.emit(self._index, text)


class _MomentCard(QFrame):
    like_clicked = pyqtSignal(int)
    comment_clicked = pyqtSignal(int)

    def __init__(self, index: int, moment: dict, parent=None):
        super().__init__(parent)
        self._index = index
        self._liked = moment.get("liked", False)
        self._like_count = moment.get("like_count", 0)
        self._like_scale = 1.0
        self._anim_timer = None
        self._is_ai = moment.get("is_ai", False)

        self.setStyleSheet(get_card_style())
        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(16)
        shadow.setOffset(0, 2)
        shadow.setColor(QColor(0, 0, 0, 20))
        self.setGraphicsEffect(shadow)

        layout = QVBoxLayout(self)
        layout.setContentsMargins(20, 16, 20, 16)
        layout.setSpacing(10)

        header = QHBoxLayout()
        header.setSpacing(10)

        name = moment.get("author", "用户")
        avatar_color = COLORS["accent"] if self._is_ai else COLORS["secondary"]
        avatar = _AvatarCircle(name, 44, avatar_color)
        header.addWidget(avatar, alignment=Qt.AlignmentFlag.AlignTop)

        info_col = QVBoxLayout()
        info_col.setSpacing(2)

        name_row = QHBoxLayout()
        name_label = QLabel(name)
        name_label.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
        name_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        name_row.addWidget(name_label)

        if self._is_ai:
            ai_badge = QLabel("✨ AI")
            ai_badge.setStyleSheet(f"""
                background-color: {COLORS['accent']};
                color: white;
                border-radius: 8px;
                padding: 2px 10px;
                font-size: 11px;
                font-weight: bold;
            """)
            name_row.addWidget(ai_badge)

        name_row.addStretch()
        info_col.addLayout(name_row)

        header.addLayout(info_col)
        header.addStretch()

        ts = moment.get("timestamp", "")
        ts_label = QLabel(ts)
        ts_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        header.addWidget(ts_label, alignment=Qt.AlignmentFlag.AlignTop)

        layout.addLayout(header)

        content = moment.get("content", "")
        if content:
            text = QLabel(content)
            text.setWordWrap(True)
            text.setStyleSheet(f"color: {COLORS['text']}; font-size: 14px; line-height: 1.6; background: transparent;")
            layout.addWidget(text)

        image_count = moment.get("image_count", 0)
        if image_count > 0:
            grid = _ImageGrid(image_count)
            layout.addWidget(grid)

        action_row = QHBoxLayout()
        action_row.setSpacing(8)

        self._like_btn = QPushButton()
        self._update_like_btn()
        self._like_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._like_btn.setFixedHeight(32)
        self._like_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                border: none;
                border-radius: 8px;
                padding: 4px 12px;
                font-size: 13px;
            }}
            QPushButton:hover {{
                background-color: #F5F5FA;
            }}
        """)
        self._like_btn.clicked.connect(self._toggle_like)
        action_row.addWidget(self._like_btn)

        comment_btn = QPushButton("💬 评论")
        comment_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        comment_btn.setFixedHeight(32)
        comment_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                border: none;
                border-radius: 8px;
                padding: 4px 12px;
                font-size: 13px;
            }}
            QPushButton:hover {{
                background-color: #F5F5FA;
            }}
        """)
        comment_btn.clicked.connect(lambda: self.comment_clicked.emit(self._index))
        action_row.addWidget(comment_btn)

        action_row.addStretch()
        layout.addLayout(action_row)

        comments = moment.get("comments", [])
        self._comment_section = _CommentSection(index, comments)
        self._comment_section.setVisible(bool(comments))
        self._comment_section.comment_added.connect(self._on_comment_added)
        layout.addWidget(self._comment_section)
        self._show_comments = bool(comments)

    def toggle_comment_input(self):
        if not self._show_comments and not self._comment_section.isVisible():
            self._comment_section.setVisible(True)
            self._show_comments = True
        self._comment_section.toggle_input()

    def _on_comment_added(self, index, text):
        if not self._comment_section.isVisible():
            self._comment_section.setVisible(True)
            self._show_comments = True

    def _update_like_btn(self):
        heart = "❤️" if self._liked else "🤍"
        self._like_btn.setText(f"{heart} {self._like_count}")

    def _toggle_like(self):
        self._liked = not self._liked
        self._like_count += 1 if self._liked else -1
        self._update_like_btn()
        self.like_clicked.emit(self._index)
        self._play_like_animation()

    def _play_like_animation(self):
        if self._anim_timer:
            self._anim_timer.stop()

        self._like_scale = 1.4
        self._like_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                border: none;
                border-radius: 8px;
                padding: 4px 12px;
                font-size: 15px;
            }}
            QPushButton:hover {{
                background-color: #F5F5FA;
            }}
        """)

        self._anim_timer = QTimer(self)
        self._anim_steps = 0

        def _shrink():
            self._anim_steps += 1
            if self._anim_steps <= 5:
                ratio = 1.0 + 0.4 * (1 - self._anim_steps / 5.0)
                font_size = int(13 * ratio)
                self._like_btn.setStyleSheet(f"""
                    QPushButton {{
                        background-color: transparent;
                        border: none;
                        border-radius: 8px;
                        padding: 4px 12px;
                        font-size: {font_size}px;
                    }}
                    QPushButton:hover {{
                        background-color: #F5F5FA;
                    }}
                """)
            else:
                self._anim_timer.stop()
                self._anim_timer = None
                self._like_btn.setStyleSheet(f"""
                    QPushButton {{
                        background-color: transparent;
                        border: none;
                        border-radius: 8px;
                        padding: 4px 12px;
                        font-size: 13px;
                    }}
                    QPushButton:hover {{
                        background-color: #F5F5FA;
                    }}
                """)

        self._anim_timer.timeout.connect(_shrink)
        self._anim_timer.start(40)


class _PostDialog(QDialog):
    def __init__(self, parent=None):
        super().__init__(parent)
        self.setWindowTitle("发布动态")
        self.setMinimumWidth(420)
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
                background-color: {COLORS['surface_hover']};
            }}
        """)

        layout = QVBoxLayout(self)
        layout.setSpacing(14)
        layout.setContentsMargins(24, 20, 24, 20)

        title = QLabel("分享你的想法...")
        title.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title)

        self._text_edit = QTextEdit()
        self._text_edit.setPlaceholderText("写点什么吧...")
        self._text_edit.setMinimumHeight(120)
        layout.addWidget(self._text_edit)

        btns = QDialogButtonBox(QDialogButtonBox.StandardButton.Ok | QDialogButtonBox.StandardButton.Cancel)
        ok_btn = btns.button(QDialogButtonBox.StandardButton.Ok)
        ok_btn.setText("发布")
        btns.accepted.connect(self._on_post)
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

    def _on_post(self):
        text = self._text_edit.toPlainText().strip()
        if text:
            self.result_text = text
            self.accept()

    result_text = ""


class MomentsPage(QWidget):
    navigate_back = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._moments = []
        self._cards = []
        self._init_ui()
        self._load_sample_moments()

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

        title = QLabel("朋友圈")
        title.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        top_layout.addWidget(title)
        top_layout.addStretch()

        ai_btn = QPushButton("✨ AI 生成")
        ai_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        ai_btn.setFixedHeight(36)
        ai_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["accent"]}, stop:1 {COLORS["secondary"]});
                color: white;
                border: none;
                border-radius: 18px;
                padding: 4px 18px;
                font-size: 13px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #D87DE8, stop:1 #5B6FD6);
            }}
        """)
        ai_btn.clicked.connect(self._generate_ai_moment)
        top_layout.addWidget(ai_btn)

        root.addWidget(top_bar)

        self._scroll = QScrollArea()
        self._scroll.setWidgetResizable(True)
        self._scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        self._scroll.setStyleSheet(f"QScrollArea {{ border: none; background-color: {COLORS['surface']}; }}")

        self._feed_widget = QWidget()
        self._feed_widget.setStyleSheet(f"background-color: {COLORS['surface']};")
        self._feed_layout = QVBoxLayout(self._feed_widget)
        self._feed_layout.setContentsMargins(16, 16, 16, 80)
        self._feed_layout.setSpacing(14)
        self._feed_layout.addStretch()

        self._scroll.setWidget(self._feed_widget)
        root.addWidget(self._scroll, 1)

        fab = QPushButton("✎")
        fab.setFixedSize(56, 56)
        fab.setCursor(Qt.CursorShape.PointingHandCursor)
        fab.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["accent"]});
                color: white;
                border: none;
                border-radius: 28px;
                font-size: 24px;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                    stop:0 #5B6FD6, stop:1 #D87DE8);
            }}
        """)
        fab.setParent(self._scroll)
        fab.move(self.width() - 80, self.height() - 100)
        fab.clicked.connect(self._show_post_dialog)
        self._fab = fab

    def resizeEvent(self, event):
        super().resizeEvent(event)
        if hasattr(self, "_fab"):
            self._fab.move(self._scroll.width() - 80, self._scroll.height() - 80)

    def _load_sample_moments(self):
        self._moments = [
            {
                "author": "ALin",
                "content": "今天天气真好呀~ ☀️ 希望大家都能有个好心情！",
                "timestamp": "10分钟前",
                "liked": False,
                "like_count": 3,
                "image_count": 1,
                "is_ai": False,
                "comments": [
                    {"author": "小明", "text": "是呀，阳光好温暖~", "time": "5分钟前"},
                    {"author": "花花", "text": "拍到了彩虹！", "time": "3分钟前"},
                ],
            },
            {
                "author": "用户小明",
                "content": "刚刚和 ALin 聊了好开心，感觉越来越聪明了呢！",
                "timestamp": "1小时前",
                "liked": True,
                "like_count": 12,
                "image_count": 2,
                "is_ai": False,
                "comments": [
                    {"author": "ALin", "text": "和你聊天我也很开心呀 💕", "time": "45分钟前"},
                ],
            },
            {
                "author": "ALin",
                "content": "新功能上线啦！支持语音通话模式，快来试试吧 🎉",
                "timestamp": "3小时前",
                "liked": False,
                "like_count": 28,
                "image_count": 3,
                "is_ai": False,
                "comments": [
                    {"author": "技术宅", "text": "太棒了！等了好久！", "time": "2小时前"},
                    {"author": "小白", "text": "怎么使用呀？", "time": "1小时前"},
                    {"author": "ALin", "text": "在设置里开启就好啦~", "time": "50分钟前"},
                ],
            },
            {
                "author": "用户花花",
                "content": "今天去了植物园，看到了超多漂亮的花 🌸🌺🌻",
                "timestamp": "5小时前",
                "liked": True,
                "like_count": 45,
                "image_count": 0,
                "is_ai": False,
                "comments": [],
            },
            {
                "author": "用户小华",
                "content": "分享一首最近单曲循环的歌，推荐给大家 🎵",
                "timestamp": "昨天",
                "liked": False,
                "like_count": 8,
                "image_count": 1,
                "is_ai": False,
                "comments": [
                    {"author": "音乐迷", "text": "什么歌呀？我也去听听", "time": "昨天"},
                ],
            },
        ]
        self._refresh_feed()

    def _refresh_feed(self):
        while self._feed_layout.count() > 1:
            child = self._feed_layout.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

        self._cards = []
        for i, m in enumerate(self._moments):
            card = _MomentCard(i, m)
            card.like_clicked.connect(self._on_like)
            card.comment_clicked.connect(self._on_comment_toggle)
            self._cards.append(card)
            self._feed_layout.insertWidget(i, card)

    def _on_like(self, index: int):
        if 0 <= index < len(self._moments):
            m = self._moments[index]
            m["liked"] = not m.get("liked", False)
            m["like_count"] = m.get("like_count", 0) + (1 if m["liked"] else -1)
            self.config.set_value("moments/data", str(self._moments))

    def _on_comment_toggle(self, index: int):
        if 0 <= index < len(self._cards):
            self._cards[index].toggle_comment_input()

    def _show_post_dialog(self):
        dlg = _PostDialog(self)
        if dlg.exec() == QDialog.DialogCode.Accepted and dlg.result_text:
            username = self.config.get_username() or "我"
            new_moment = {
                "author": username,
                "content": dlg.result_text,
                "timestamp": "刚刚",
                "liked": False,
                "like_count": 0,
                "image_count": 0,
                "is_ai": False,
                "comments": [],
            }
            self._moments.insert(0, new_moment)
            self._refresh_feed()

    def _generate_ai_moment(self):
        content = random.choice(_AI_CONTENTS)
        img_count = random.choice([0, 1, 2, 3])
        new_moment = {
            "author": "ALin",
            "content": content,
            "timestamp": "刚刚",
            "liked": False,
            "like_count": random.randint(1, 20),
            "image_count": img_count,
            "is_ai": True,
            "comments": [],
        }
        self._moments.insert(0, new_moment)
        self._refresh_feed()
        self._scroll.verticalScrollBar().setValue(0)
