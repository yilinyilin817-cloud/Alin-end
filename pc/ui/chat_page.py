"""ALin Chat Page v2.0

Redesigned with:
- Modern gradient bubbles
- Frosted glass top bar
- Rounded input field
- Better avatar styling
- Smooth animations
"""

import sys
import os
import time
import json

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QScrollArea, QFrame, QTextEdit, QSizePolicy,
    QMenu, QApplication, QFileDialog
)
from PyQt6.QtCore import Qt, QThread, pyqtSignal, QTimer, QSize
from PyQt6.QtGui import QFont, QColor, QPainter, QLinearGradient, QBrush, QPen, QAction, QCursor

from config import ConfigManager
from storage import MessageStorage
from ui.styles import COLORS, get_card_style, RADIUS_LG, RADIUS_BASE, SPACING_BASE, SPACING_LG


class _StreamThread(QThread):
    chunk_received = pyqtSignal(str)
    stream_finished = pyqtSignal(str)
    error_occurred = pyqtSignal(str)

    def __init__(self, messages: list, provider: dict):
        super().__init__()
        self.messages = messages
        self.provider = provider

    def run(self):
        try:
            import requests
            base_url = self.provider.get("base_url", "").rstrip("/")
            api_key = self.provider.get("api_key", "")
            model = self.provider.get("model", "gpt-4")

            if not base_url or not api_key:
                self.error_occurred.emit("请先在设置中配置 AI 模型")
                return

            headers = {
                "Authorization": f"Bearer {api_key}",
                "Content-Type": "application/json",
            }
            payload = {
                "model": model,
                "messages": self.messages,
                "stream": True,
            }

            url = f"{base_url}/v1/chat/completions"
            if "chat/completions" in base_url:
                url = base_url

            resp = requests.post(url, json=payload, headers=headers, stream=True, timeout=60)
            resp.raise_for_status()

            full_text = ""
            for line in resp.iter_lines(decode_unicode=True):
                if not line or not line.startswith("data: "):
                    continue
                data_str = line[6:]
                if data_str.strip() == "[DONE]":
                    break
                try:
                    import json
                    chunk = json.loads(data_str)
                    delta = chunk.get("choices", [{}])[0].get("delta", {})
                    content = delta.get("content", "")
                    if content:
                        full_text += content
                        self.chunk_received.emit(content)
                except Exception:
                    continue

            self.stream_finished.emit(full_text)
        except Exception as e:
            self.error_occurred.emit(str(e))


class _AvatarCircle(QWidget):
    def __init__(self, text: str = "AI", size: int = 40, color: str = None, parent=None):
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
        font = QFont("Segoe UI Variable", max(10, self._size // 4), QFont.Weight.Bold)
        painter.setFont(font)
        painter.drawText(self.rect(), Qt.AlignmentFlag.AlignCenter, self._text)
        painter.end()


class _MessageBubble(QFrame):
    read_aloud_requested = pyqtSignal(str)
    delete_requested = pyqtSignal(object)
    favorite_requested = pyqtSignal(str, str)
    pin_requested = pyqtSignal(str, str)

    def __init__(self, role: str, content: str, timestamp: str, parent=None):
        super().__init__(parent)
        self._role = role
        self._full_text = content
        self._timestamp = timestamp
        self._init_ui(content, timestamp)

    def _init_ui(self, content: str, timestamp: str):
        main_layout = QHBoxLayout(self)
        main_layout.setContentsMargins(16, 6, 16, 6)
        main_layout.setSpacing(12)

        if self._role == "user":
            main_layout.addStretch()

        if self._role == "assistant":
            avatar = _AvatarCircle("AI", 40, COLORS["primary"])
            main_layout.addWidget(avatar, alignment=Qt.AlignmentFlag.AlignTop)

        bubble_col = QVBoxLayout()
        bubble_col.setSpacing(6)

        bubble = QFrame()
        bubble.setMaximumWidth(560)
        bubble.setSizePolicy(QSizePolicy.Policy.Preferred, QSizePolicy.Policy.Minimum)

        # v2.0: Modern gradient bubbles
        if self._role == "user":
            bubble.setStyleSheet(f"""
                QFrame {{
                    background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                        stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                    border-radius: {RADIUS_LG};
                    padding: 4px;
                }}
            """)
        else:
            bubble.setStyleSheet(f"""
                QFrame {{
                    background-color: {COLORS["surface"]};
                    border: 1px solid {COLORS["border"]};
                    border-radius: {RADIUS_LG};
                    padding: 4px;
                }}
            """)

        bubble_layout = QVBoxLayout(bubble)
        bubble_layout.setContentsMargins(16, 12, 16, 12)

        text_edit = QTextEdit()
        text_edit.setReadOnly(True)
        text_edit.setMarkdown(content)
        text_edit.setVerticalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        text_edit.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)

        text_color = "#FFFFFF" if self._role == "user" else COLORS["text"]
        text_edit.setStyleSheet(f"""
            QTextEdit {{
                background: transparent;
                border: none;
                color: {text_color};
                font-size: 14px;
                padding: 0px;
                font-family: "Segoe UI Variable", "Microsoft YaHei UI", sans-serif;
            }}
        """)
        self._text_edit = text_edit
        bubble_layout.addWidget(text_edit)

        bubble_col.addWidget(bubble)

        ts_label = QLabel(timestamp)
        ts_label.setStyleSheet(f"color: {COLORS['text_muted']}; font-size: 11px; background: transparent;")
        ts_label.setContentsMargins(4, 0, 4, 0)

        if self._role == "assistant":
            ts_row = QHBoxLayout()
            ts_row.setSpacing(4)
            ts_row.addWidget(ts_label)
            read_btn = QPushButton("🔊")
            read_btn.setFixedSize(26, 26)
            read_btn.setCursor(Qt.CursorShape.PointingHandCursor)
            read_btn.setStyleSheet(f"""
                QPushButton {{
                    background-color: transparent;
                    border: none;
                    border-radius: 6px;
                    font-size: 13px;
                }}
                QPushButton:hover {{
                    background-color: rgba(129, 140, 248, 0.15);
                }}
            """)
            read_btn.clicked.connect(lambda: self.read_aloud_requested.emit(self._full_text))
            ts_row.addWidget(read_btn)
            ts_row.addStretch()
            bubble_col.addLayout(ts_row)
        else:
            bubble_col.addWidget(ts_label, alignment=Qt.AlignmentFlag.AlignRight)

        main_layout.addLayout(bubble_col)

        if self._role == "user":
            avatar = _AvatarCircle("我", 40, COLORS["secondary"])
            main_layout.addWidget(avatar, alignment=Qt.AlignmentFlag.AlignTop)

        self._adjust_height()
        self.setContextMenuPolicy(Qt.ContextMenuPolicy.CustomContextMenu)
        self.customContextMenuRequested.connect(self._show_context_menu)

    def _show_context_menu(self, pos):
        menu = QMenu(self)
        copy_action = menu.addAction("📋 复制")
        delete_action = menu.addAction("️ 删除")
        fav_action = menu.addAction("⭐ 收藏")
        pin_action = menu.addAction("📌 置顶")
        action = menu.exec(self.mapToGlobal(pos))
        if action == copy_action:
            QApplication.clipboard().setText(self._full_text)
        elif action == delete_action:
            self.delete_requested.emit(self)
        elif action == fav_action:
            self.favorite_requested.emit(self._role, self._full_text)
        elif action == pin_action:
            self.pin_requested.emit(self._role, self._full_text)

    def _adjust_height(self):
        doc = self._text_edit.document()
        doc.setTextWidth(self._text_edit.viewport().width() if self._text_edit.viewport().width() > 0 else 480)
        h = int(doc.size().height()) + 8
        self._text_edit.setFixedHeight(max(30, min(h, 400)))

    def append_text(self, text: str):
        self._full_text += text
        self._text_edit.setMarkdown(self._full_text)
        self._adjust_height()

    def set_full_text(self, text: str):
        self._full_text = text
        self._text_edit.setMarkdown(text)
        self._adjust_height()


class _LoadingIndicator(QWidget):
    def __init__(self, parent=None):
        super().__init__(parent)
        self._dots = 0
        self._timer = QTimer(self)
        self._timer.timeout.connect(self._animate)
        self._label = QLabel("  ")
        self._label.setStyleSheet(f"""
            color: {COLORS["text_secondary"]}; font-size: 14px;
            background: transparent; padding: 8px;
        """)
        layout = QHBoxLayout(self)
        layout.setContentsMargins(24, 4, 0, 4)
        avatar = _AvatarCircle("AI", 40, COLORS["primary"])
        layout.addWidget(avatar, alignment=Qt.AlignmentFlag.AlignTop)
        layout.addWidget(self._label)
        layout.addStretch()

    def start(self):
        self._dots = 0
        self._timer.start(400)
        self._animate()
        self.show()

    def stop(self):
        self._timer.stop()
        self.hide()

    def _animate(self):
        self._dots = (self._dots + 1) % 4
        self._label.setText("思考中" + "." * self._dots)


class ChatPage(QWidget):
    message_sent = pyqtSignal(str)
    navigate_to_settings = pyqtSignal()
    navigate_to_pinned = pyqtSignal()
    navigate_to_favorite = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._storage = MessageStorage()
        self._character_id = "default"
        self._messages = []
        self._stream_thread = None
        self._current_bubble = None
        self._char_queue = []
        self._system_prompt = "你是ALin，一个温柔体贴的AI伴侣。用温暖、亲切的语气回复用户，像恋人一样关心对方。回复要简洁自然，不要过长。"
        self._stream_timer = QTimer()
        self._stream_timer.timeout.connect(self._flush_stream_char)
        self._init_ui()
        self._load_active_character()

    def _load_active_character(self):
        import json
        characters_json = self.config.get_value("characters/list", "[]")
        try:
            characters = json.loads(characters_json)
        except (json.JSONDecodeError, TypeError):
            characters = []
        active = next((c for c in characters if c.get("is_active")), None)
        if active:
            name = active.get("name", "ALin")
            self._character_id = name
            self.set_character(
                name,
                active.get("personality", ""),
                active.get("system_prompt", "")
            )
        self._load_messages_from_storage()

    def _load_messages_from_storage(self):
        stored = self._storage.get_messages(self._character_id, limit=200)
        if not stored:
            self._show_welcome_if_needed()
            return
        for msg in stored:
            self.add_message(msg["role"], msg["content"], msg["timestamp"].split(" ")[-1][:5])
            self._messages.append({"role": msg["role"], "content": msg["content"], "id": msg["id"]})

    def set_character(self, name: str, personality: str, system_prompt: str):
        self._char_name.setText(name)
        display_text = personality[:20] + "..." if len(personality) > 20 else personality
        self._char_status.setText(display_text if display_text else "在线")
        avatar_text = name[:2] if name else "AI"
        new_avatar = _AvatarCircle(avatar_text, 44, COLORS["primary"])
        idx = self._avatar_layout.indexOf(self._avatar_widget)
        if idx >= 0:
            self._avatar_layout.replaceWidget(self._avatar_widget, new_avatar)
            self._avatar_widget.deleteLater()
            self._avatar_widget = new_avatar
        if system_prompt:
            self._system_prompt = system_prompt

    def _init_ui(self):
        root = QVBoxLayout(self)
        root.setContentsMargins(0, 0, 0, 0)
        root.setSpacing(0)

        # v2.0: Frosted glass top bar
        top_bar = QFrame()
        top_bar.setFixedHeight(72)
        top_bar.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS["surface"]};
                border-bottom: 1px solid {COLORS["border"]};
            }}
        """)
        top_layout = QHBoxLayout(top_bar)
        top_layout.setContentsMargins(24, 0, 20, 0)

        self._avatar_widget = _AvatarCircle("AI", 48, COLORS["primary"])
        self._avatar_layout = top_layout
        top_layout.addWidget(self._avatar_widget)

        name_col = QVBoxLayout()
        name_col.setSpacing(4)
        self._char_name = QLabel("ALin 伴侣")
        self._char_name.setFont(QFont("Segoe UI Variable", 18, QFont.Weight.Bold))
        self._char_name.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        name_col.addWidget(self._char_name)

        self._char_status = QLabel("在线")
        self._char_status.setStyleSheet(f"color: {COLORS['success']}; font-size: 13px; background: transparent;")
        name_col.addWidget(self._char_status)
        top_layout.addLayout(name_col)

        top_layout.addStretch()

        chat_info_btn = QPushButton("⋮")
        chat_info_btn.setFixedSize(44, 44)
        chat_info_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["text_secondary"]};
                border: none;
                border-radius: {RADIUS_BASE};
                font-size: 20px;
            }}
            QPushButton:hover {{
                background-color: {COLORS["surface_hover"]};
            }}
        """)
        chat_info_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        chat_info_btn.clicked.connect(self._show_chat_info_menu)
        top_layout.addWidget(chat_info_btn)

        settings_btn = QPushButton("⚙")
        settings_btn.setFixedSize(44, 44)
        settings_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS["text_secondary"]};
                border: none;
                border-radius: {RADIUS_BASE};
                font-size: 20px;
            }}
            QPushButton:hover {{
                background-color: {COLORS["surface_hover"]};
            }}
        """)
        settings_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        settings_btn.clicked.connect(self.navigate_to_settings.emit)
        top_layout.addWidget(settings_btn)

        root.addWidget(top_bar)

        # Message area
        self._scroll = QScrollArea()
        self._scroll.setWidgetResizable(True)
        self._scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        self._scroll.setStyleSheet(f"QScrollArea {{ border: none; background-color: {COLORS['bg']}; }}")

        self._msg_container = QWidget()
        self._msg_container.setStyleSheet(f"background-color: {COLORS['bg']};")
        self._msg_layout = QVBoxLayout(self._msg_container)
        self._msg_layout.setContentsMargins(12, 16, 12, 16)
        self._msg_layout.setSpacing(6)
        self._msg_layout.addStretch()

        self._loading = _LoadingIndicator(self._msg_container)
        self._loading.hide()
        self._msg_layout.addWidget(self._loading)

        self._scroll.setWidget(self._msg_container)
        root.addWidget(self._scroll, 1)

        # v2.0: Modern input bar
        input_bar = QFrame()
        input_bar.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS["surface"]};
                border-top: 1px solid {COLORS["border"]};
            }}
        """)
        input_bar.setFixedHeight(80)
        input_layout = QHBoxLayout(input_bar)
        input_layout.setContentsMargins(20, 16, 20, 16)
        input_layout.setSpacing(16)

        self._input = QLineEdit()
        self._input.setPlaceholderText("输入消息...")
        self._input.setMinimumHeight(48)
        self._input.setStyleSheet(f"""
            QLineEdit {{
                border: 1.5px solid {COLORS["border"]};
                border-radius: 24px;
                padding: 10px 24px;
                font-size: 14px;
                background-color: {COLORS["bg"]};
                color: {COLORS["text"]};
                font-family: "Segoe UI Variable", "Microsoft YaHei UI", sans-serif;
            }}
            QLineEdit:focus {{
                border: 1.5px solid {COLORS["primary"]};
                background-color: {COLORS["surface"]};
            }}
            QLineEdit::placeholder {{
                color: {COLORS["text_muted"]};
            }}
        """)
        self._input.returnPressed.connect(self.send_message)
        input_layout.addWidget(self._input)

        send_btn = QPushButton("发送")
        send_btn.setFixedSize(88, 48)
        send_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        send_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                color: white;
                border: none;
                border-radius: 24px;
                font-size: 15px;
                font-weight: 600;
                font-family: "Segoe UI Variable", "Microsoft YaHei UI", sans-serif;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary_dark"]}, stop:1 {COLORS["secondary_dark"]});
            }}
        """)
        send_btn.clicked.connect(self.send_message)
        input_layout.addWidget(send_btn)

        root.addWidget(input_bar)

    def _show_welcome_if_needed(self):
        welcome_shown = self.config.get_value("chat/welcome_shown", "false")
        if welcome_shown == "false" or not welcome_shown:
            self.add_message("assistant", "你好呀！我是你的 AI 伴侣 💕\n\n有什么想聊的吗？我一直在这里陪你~")
            self.config.set_value("chat/welcome_shown", "true")

    def _show_chat_info_menu(self):
        menu = QMenu(self)
        clear_action = menu.addAction("清空聊天")
        export_action = menu.addAction("导出记录")
        pinned_action = menu.addAction("置顶消息")
        fav_action = menu.addAction("收藏消息")
        action = menu.exec(QCursor.pos())
        if action == clear_action:
            self.clear_messages()
        elif action == export_action:
            self._export_chat_history()
        elif action == pinned_action:
            self.navigate_to_pinned.emit()
        elif action == fav_action:
            self.navigate_to_favorite.emit()

    def _export_chat_history(self):
        if not self._messages:
            return
        file_path, _ = QFileDialog.getSaveFileName(
            self, "导出聊天记录", "chat_history.json", "JSON 文件 (*.json);;文本文件 (*.txt)"
        )
        if file_path:
            if file_path.endswith(".json"):
                self._storage.export_messages(self._character_id, file_path)
            else:
                with open(file_path, "w", encoding="utf-8") as f:
                    for msg in self._messages:
                        role = "用户" if msg["role"] == "user" else "AI"
                        f.write(f"[{role}]: {msg['content']}\n\n")

    def _scroll_to_bottom(self):
        QTimer.singleShot(50, lambda: self._scroll.verticalScrollBar().setValue(
            self._scroll.verticalScrollBar().maximum()
        ))

    def add_message(self, role: str, content: str, timestamp: str = "") -> _MessageBubble:
        if not timestamp:
            timestamp = time.strftime("%H:%M")

        bubble = _MessageBubble(role, content, timestamp, self._msg_container)
        if role == "assistant":
            bubble.read_aloud_requested.connect(self._read_aloud)
        bubble.delete_requested.connect(self._delete_message)
        bubble.favorite_requested.connect(self._favorite_message)
        bubble.pin_requested.connect(self._pin_message)
        insert_idx = self._msg_layout.count() - 2
        self._msg_layout.insertWidget(max(0, insert_idx), bubble)
        self._scroll_to_bottom()
        return bubble

    def _delete_message(self, bubble):
        content = bubble._full_text
        for i, msg in enumerate(self._messages):
            if msg["content"] == content:
                if "id" in msg:
                    self._storage.delete_message(msg["id"])
                self._messages.pop(i)
                break
        bubble.deleteLater()

    def _favorite_message(self, role, content):
        for msg in self._messages:
            if msg["content"] == content and msg["role"] == role and "id" in msg:
                self._storage.toggle_favorite(msg["id"])
                return
        favorites_json = self.config.get_value("chat/favorite_messages", "[]")
        try:
            favorites = json.loads(favorites_json)
        except (json.JSONDecodeError, TypeError):
            favorites = []
        favorites.append({"role": role, "content": content, "timestamp": time.strftime("%Y-%m-%d %H:%M:%S")})
        self.config.set_value("chat/favorite_messages", json.dumps(favorites, ensure_ascii=False))
        self.config.sync()

    def _pin_message(self, role, content):
        for msg in self._messages:
            if msg["content"] == content and msg["role"] == role and "id" in msg:
                self._storage.toggle_pin(msg["id"])
                return
        pinned_json = self.config.get_value("chat/pinned_messages", "[]")
        try:
            pinned = json.loads(pinned_json)
        except (json.JSONDecodeError, TypeError):
            pinned = []
        pinned.append({"role": role, "content": content, "timestamp": time.strftime("%Y-%m-%d %H:%M:%S")})
        self.config.set_value("chat/pinned_messages", json.dumps(pinned, ensure_ascii=False))
        self.config.sync()

    def send_message(self):
        text = self._input.text().strip()
        if not text:
            return
        self._input.clear()

        ts = time.strftime("%H:%M")
        self.add_message("user", text, ts)
        msg_id = self._storage.save_message(self._character_id, "user", text)
        self._messages.append({"role": "user", "content": text, "id": msg_id})
        self.message_sent.emit(text)

        self._loading.start()

        provider = self.config.get_current_ai_provider()
        if not provider.get("base_url") or not provider.get("api_key"):
            self._loading.stop()
            self.add_message("assistant", "️ 请先前往设置页面配置 AI 模型后再使用。", ts)
            return

        self._current_bubble = self.add_message("assistant", "", ts)
        api_messages = [{"role": "system", "content": self._system_prompt}]
        for msg in self._messages:
            api_messages.append({"role": msg["role"], "content": msg["content"]})
        self._stream_thread = _StreamThread(api_messages, provider)
        self._stream_thread.chunk_received.connect(self._on_chunk)
        self._stream_thread.stream_finished.connect(self._on_stream_done)
        self._stream_thread.error_occurred.connect(self._on_stream_error)
        self._stream_thread.start()

    def _on_chunk(self, text: str):
        for ch in text:
            self._char_queue.append(ch)
        if not self._stream_timer.isActive():
            self._stream_timer.start(20)

    def _flush_stream_char(self):
        if self._char_queue:
            batch = ""
            for _ in range(min(3, len(self._char_queue))):
                batch += self._char_queue.pop(0)
            if self._current_bubble:
                self._current_bubble.append_text(batch)
            self._scroll_to_bottom()
        elif not self._stream_thread or not self._stream_thread.isRunning():
            self._stream_timer.stop()

    def _on_stream_done(self, full_text: str):
        self._loading.stop()
        self._stream_timer.stop()
        while self._char_queue:
            ch = self._char_queue.pop(0)
            if self._current_bubble:
                self._current_bubble.append_text(ch)
        if not full_text:
            self._current_bubble = None
            return
        self._current_bubble.set_full_text(full_text)
        msg_id = self._storage.save_message(self._character_id, "assistant", full_text)
        self._messages.append({"role": "assistant", "content": full_text, "id": msg_id})
        self._current_bubble = None
        self._scroll_to_bottom()
        if self.config.get_value("settings/auto_read", "false") == "true":
            self._read_aloud(full_text)

    def _add_remaining_bubble(self, text: str):
        ts = time.strftime("%H:%M")
        bubble = self.add_message("assistant", text, ts)
        msg_id = self._storage.save_message(self._character_id, "assistant", text)
        self._messages.append({"role": "assistant", "content": text, "id": msg_id})
        self._scroll_to_bottom()

    def _on_stream_error(self, error: str):
        self._loading.stop()
        self._stream_timer.stop()
        self._char_queue.clear()
        if self._current_bubble:
            self._current_bubble.set_full_text(f"️ 出错了：{error}")
        self._current_bubble = None

    def clear_messages(self):
        self._messages.clear()
        self._storage.clear_messages(self._character_id)
        while self._msg_layout.count() > 1:
            child = self._msg_layout.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

    def _read_aloud(self, text: str):
        if not text or not text.strip():
            return
        try:
            from tts_client import TtsClient
            import threading, subprocess, platform
            tts_providers_raw = self.config.get_value("tts/providers", "[]")
            try:
                tts_providers = json.loads(tts_providers_raw) if isinstance(tts_providers_raw, str) else tts_providers_raw
            except (json.JSONDecodeError, TypeError):
                tts_providers = []
            current_id = self.config.get_value("tts/current", "")
            provider = None
            for p in tts_providers:
                if p.get("id") == current_id:
                    provider = p
                    break
            if not provider and tts_providers:
                provider = tts_providers[0]
            if not provider:
                return
            ptype_display = provider.get("type", "OpenAI 兼容")
            type_map = {"OpenAI 兼容": "openai", "Fish Audio": "fish", "悟声": "wusheng", "硅基流动": "silicon"}
            provider_type = type_map.get(ptype_display, "openai")
            base_url = provider.get("base_url", "")
            api_key = provider.get("api_key", "")
            voice = provider.get("voice", "")
            model = provider.get("model", "")
            if not base_url or not api_key:
                return
            client = TtsClient(provider_type, base_url, api_key, voice, model)
            def _do_tts():
                try:
                    path = client.generate_speech(text)
                    if path and os.path.exists(path):
                        try:
                            if platform.system() == "Windows":
                                os.startfile(path)
                            elif platform.system() == "Darwin":
                                subprocess.run(["open", path], check=True)
                            else:
                                subprocess.run(["xdg-open", path], check=True)
                            import time as _t
                            _t.sleep(2)
                        except Exception:
                            try:
                                import winsound
                                winsound.PlaySound(path, winsound.SND_FILENAME)
                            except Exception:
                                pass
                        finally:
                            _t = __import__('time')
                            _t.sleep(1)
                            try:
                                os.remove(path)
                            except OSError:
                                pass
                except Exception as e:
                    print(f"TTS error: {e}")
            threading.Thread(target=_do_tts, daemon=True).start()
        except ImportError as e:
            print(f"TTS import error: {e}")
