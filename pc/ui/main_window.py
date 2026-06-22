"""ALin PC Main Window v2.0

Redesigned with:
- Expanded sidebar (220px) with icon+text navigation
- Frosted glass effect on sidebar
- Better spacing and typography
- Status bar with connection indicator
- Smooth transitions between pages
"""

import sys
import os

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QMainWindow, QWidget, QVBoxLayout, QHBoxLayout, QLabel,
    QPushButton, QStackedWidget, QFrame, QSizePolicy, QApplication
)
from PyQt6.QtCore import Qt, QSize
from PyQt6.QtGui import QFont, QColor, QPainter, QLinearGradient, QBrush, QPen, QIcon

from config import ConfigManager
from ui.styles import COLORS, get_sidebar_style, GLOBAL_STYLES, toggle_dark_mode, is_dark_mode, DARK_MODE_COLORS
from ui.login_page import LoginPage
from ui.chat_page import ChatPage
from ui.settings_page import SettingsPage
from ui.member_page import MemberPage
from ui.moments_page import MomentsPage
from ui.todo_page import TodoPage
from ui.character_page import CharacterPage
from ui.companion_page import CompanionPage
from ui.voice_call_page import VoiceCallPage
from ui.tts_settings_page import TtsSettingsPage
from ui.scenario_page import ScenarioPage
from ui.wechat_sync_page import WechatSyncPage
from ui.habit_page import HabitPage
from ui.emotion_weather_page import EmotionWeatherPage
from ui.interaction_page import InteractionPage
from ui.pinned_messages_page import PinnedMessagesPage
from ui.favorite_messages_page import FavoriteMessagesPage
from ui.local_model_page import LocalModelPage
from ui.tts_debug_page import TtsDebugPage
from ui.splash_screen import SplashScreen


class MainWindow(QMainWindow):
    NAV_CHAT = 0
    NAV_SETTINGS = 1
    NAV_MEMBER = 2
    NAV_MOMENTS = 3
    NAV_TODO = 4
    NAV_CHARACTER = 5
    NAV_COMPANION = 6
    NAV_VOICE = 7
    NAV_TTS = 8
    NAV_SCENARIO = 9
    NAV_WECHAT = 10
    NAV_HABIT = 11
    NAV_EMOTION = 12
    NAV_INTERACTION = 13
    NAV_PINNED = 14
    NAV_FAVORITE = 15
    NAV_LOCAL_MODEL = 16
    NAV_TTS_DEBUG = 17

    def __init__(self):
        super().__init__()
        self.config = ConfigManager()
        self._nav_buttons: list[QPushButton] = []
        self._current_nav = -1
        self._nav_history: list[int] = []

        self.setWindowTitle("ALin - AI 伴侣")
        self.setMinimumSize(1200, 800)
        self.resize(1400, 900)

        self.setStyleSheet(GLOBAL_STYLES)

        if self.config.get_theme() == "dark":
            self.setStyleSheet(toggle_dark_mode(True))

        self._login_page = LoginPage()
        self._login_page.login_success.connect(self._on_login_success)

        self._main_widget = QWidget()
        self._init_main_ui()

        self._stack = QStackedWidget()
        self._stack.addWidget(self._login_page)
        self._stack.addWidget(self._main_widget)
        self.setCentralWidget(self._stack)

        self._check_initial_state()

    def _init_main_ui(self):
        layout = QHBoxLayout(self._main_widget)
        layout.setContentsMargins(0, 0, 0, 0)
        layout.setSpacing(0)

        # v2.0: Expanded sidebar with frosted glass effect
        self._sidebar = QFrame()
        self._sidebar.setFixedWidth(220)
        self._update_sidebar_gradient()

        sidebar = self._sidebar

        sidebar_layout = QVBoxLayout(sidebar)
        sidebar_layout.setContentsMargins(16, 20, 16, 20)
        sidebar_layout.setSpacing(8)

        # Logo with better styling
        logo = QLabel("ALin")
        logo.setAlignment(Qt.AlignmentFlag.AlignCenter)
        logo.setFont(QFont("Segoe UI Variable", 24, QFont.Weight.Bold))
        logo.setStyleSheet(f"""
            color: {COLORS["primary"]};
            background-color: rgba(129, 140, 248, 0.1);
            border-radius: 16px;
            padding: 16px;
            margin-bottom: 16px;
        """)
        sidebar_layout.addWidget(logo)

        # Navigation items with icon+text
        nav_items = [
            ("💬", "聊天", self.NAV_CHAT),
            ("️", "语音通话", self.NAV_VOICE),
            ("👤", "角色管理", self.NAV_CHARACTER),
            ("💕", "心动空间", self.NAV_COMPANION),
            ("📋", "待办清单", self.NAV_TODO),
            ("📱", "朋友圈", self.NAV_MOMENTS),
            ("️", "设置", self.NAV_SETTINGS),
            ("👑", "会员中心", self.NAV_MEMBER),
        ]

        for icon, label, nav_id in nav_items:
            btn = QPushButton(f"{icon}  {label}")
            btn.setCursor(Qt.CursorShape.PointingHandCursor)
            btn.setStyleSheet(get_sidebar_style(False))
            btn.setSizePolicy(QSizePolicy.Policy.Expanding, QSizePolicy.Policy.Fixed)
            btn.clicked.connect(lambda checked, nid=nav_id: self._navigate(nid))
            sidebar_layout.addWidget(btn)
            self._nav_buttons.append(btn)

        sidebar_layout.addStretch()

        # Theme toggle button
        self._theme_btn = QPushButton("☀️  浅色模式" if is_dark_mode() else "🌙  深色模式")
        self._theme_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._theme_btn.setStyleSheet("""
            QPushButton {
                background-color: transparent;
                color: #94A3B8;
                border: none;
                border-radius: 12px;
                padding: 12px 16px;
                font-size: 12px;
                text-align: left;
            }
            QPushButton:hover {
                background-color: rgba(129, 140, 248, 0.1);
                color: #818CF8;
            }
        """)
        self._theme_btn.clicked.connect(self._toggle_dark_mode)
        sidebar_layout.addWidget(self._theme_btn)

        # User label
        self._user_label = QLabel()
        self._user_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._user_label.setStyleSheet(f"""
            color: #94A3B8; font-size: 12px;
            background: transparent; padding: 8px;
        """)
        sidebar_layout.addWidget(self._user_label)

        # Logout button
        logout_btn = QPushButton("⏻  退出登录")
        logout_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        logout_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: #64748B;
                border: none;
                border-radius: 12px;
                padding: 12px 16px;
                font-size: 12px;
                text-align: left;
            }}
            QPushButton:hover {{
                background-color: rgba(248, 113, 113, 0.1);
                color: {COLORS["error"]};
            }}
        """)
        logout_btn.clicked.connect(self._logout)
        sidebar_layout.addWidget(logout_btn)

        layout.addWidget(sidebar)

        # Content area
        self._content_stack = QStackedWidget()
        self._content_stack.setStyleSheet(f"background-color: {COLORS['bg']};")

        self._chat_page = ChatPage()
        self._chat_page.navigate_to_settings.connect(lambda: self._navigate(self.NAV_SETTINGS))
        self._chat_page.navigate_to_pinned.connect(lambda: self._navigate(self.NAV_PINNED))
        self._chat_page.navigate_to_favorite.connect(lambda: self._navigate(self.NAV_FAVORITE))

        self._settings_page = SettingsPage()
        self._settings_page.provider_saved.connect(lambda: None)
        self._settings_page.navigate_to_tts.connect(lambda: self._navigate(self.NAV_TTS))
        self._settings_page.navigate_to_voice.connect(lambda: self._navigate(self.NAV_VOICE))
        self._settings_page.navigate_to_member.connect(lambda: self._navigate(self.NAV_MEMBER))

        self._member_page = MemberPage()
        self._member_page.navigate_back.connect(self._navigate_back)

        self._moments_page = MomentsPage()
        self._moments_page.navigate_back.connect(self._navigate_back)

        self._todo_page = TodoPage()
        self._todo_page.navigate_back.connect(self._navigate_back)

        self._character_page = CharacterPage()
        self._character_page.navigate_back.connect(self._navigate_back)
        self._character_page.character_changed.connect(self._on_character_changed)

        self._companion_page = CompanionPage()
        self._companion_page.navigate_back.connect(self._navigate_back)
        self._companion_page.navigate_to_scenario.connect(lambda: self._navigate(self.NAV_SCENARIO))

        self._voice_call_page = VoiceCallPage()
        self._voice_call_page.navigate_back.connect(self._navigate_back)

        self._tts_settings_page = TtsSettingsPage()
        self._tts_settings_page.navigate_back.connect(self._navigate_back)
        self._tts_settings_page.navigate_to_local_model.connect(lambda: self._navigate(self.NAV_LOCAL_MODEL))
        self._tts_settings_page.navigate_to_debug.connect(lambda: self._navigate(self.NAV_TTS_DEBUG))

        self._scenario_page = ScenarioPage()
        self._scenario_page.navigate_back.connect(self._navigate_back)
        self._scenario_page.start_scenario.connect(self._on_start_scenario)

        self._wechat_sync_page = WechatSyncPage()
        self._wechat_sync_page.navigate_back.connect(self._navigate_back)

        self._habit_page = HabitPage()
        self._habit_page.navigate_back.connect(self._navigate_back)

        self._emotion_weather_page = EmotionWeatherPage()
        self._emotion_weather_page.navigate_back.connect(self._navigate_back)

        self._interaction_page = InteractionPage()
        self._interaction_page.navigate_back.connect(self._navigate_back)

        self._pinned_messages_page = PinnedMessagesPage()
        self._pinned_messages_page.navigate_back.connect(self._navigate_back)

        self._favorite_messages_page = FavoriteMessagesPage()
        self._favorite_messages_page.navigate_back.connect(self._navigate_back)

        self._local_model_page = LocalModelPage()
        self._local_model_page.navigate_back.connect(self._navigate_back)
        self._local_model_page.model_selected.connect(self._on_local_model_selected)

        self._tts_debug_page = TtsDebugPage()
        self._tts_debug_page.navigate_back.connect(self._navigate_back)

        self._content_stack.addWidget(self._chat_page)              # 0
        self._content_stack.addWidget(self._settings_page)          # 1
        self._content_stack.addWidget(self._member_page)            # 2
        self._content_stack.addWidget(self._moments_page)           # 3
        self._content_stack.addWidget(self._todo_page)              # 4
        self._content_stack.addWidget(self._character_page)         # 5
        self._content_stack.addWidget(self._companion_page)         # 6
        self._content_stack.addWidget(self._voice_call_page)        # 7
        self._content_stack.addWidget(self._tts_settings_page)      # 8
        self._content_stack.addWidget(self._scenario_page)          # 9
        self._content_stack.addWidget(self._wechat_sync_page)       # 10
        self._content_stack.addWidget(self._habit_page)             # 11
        self._content_stack.addWidget(self._emotion_weather_page)   # 12
        self._content_stack.addWidget(self._interaction_page)       # 13
        self._content_stack.addWidget(self._pinned_messages_page)   # 14
        self._content_stack.addWidget(self._favorite_messages_page) # 15
        self._content_stack.addWidget(self._local_model_page)       # 16
        self._content_stack.addWidget(self._tts_debug_page)         # 17

        right_col = QVBoxLayout()
        right_col.setContentsMargins(0, 0, 0, 0)
        right_col.setSpacing(0)
        right_col.addWidget(self._content_stack, 1)

        # Status bar
        self._status_bar = QFrame()
        self._status_bar.setFixedHeight(36)
        self._status_bar.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS["surface"]};
                border-top: 1px solid {COLORS["border"]};
            }}
        """)
        status_layout = QHBoxLayout(self._status_bar)
        status_layout.setContentsMargins(20, 0, 20, 0)

        self._status_label = QLabel("就绪")
        self._status_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        status_layout.addWidget(self._status_label)

        self._connection_label = QLabel("● 未连接")
        self._connection_label.setStyleSheet(f"color: {COLORS['text_muted']}; font-size: 12px; background: transparent;")
        status_layout.addWidget(self._connection_label)

        status_layout.addStretch()

        self._character_status_label = QLabel("")
        self._character_status_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        status_layout.addWidget(self._character_status_label)

        version_label = QLabel("v2.0.0")
        version_label.setStyleSheet(f"color: {COLORS['text_muted']}; font-size: 12px; background: transparent;")
        status_layout.addWidget(version_label)

        right_col.addWidget(self._status_bar)
        layout.addLayout(right_col, 1)

    def _check_initial_state(self):
        username = self.config.get_username()
        user_id = self.config.get_user_id()
        if username and user_id:
            self._on_login_success(int(user_id), username)
        else:
            self._stack.setCurrentIndex(0)

    def _on_login_success(self, user_id: int, username: str):
        self.config.set_user_id(str(user_id))
        self.config.set_username(username)
        self.config.sync()

        self._user_label.setText(username)
        self._status_label.setText(f"欢迎回来，{username}")

        self._stack.setCurrentIndex(1)
        self._navigate(self.NAV_CHAT)

    def _on_character_changed(self):
        import json
        characters_json = self.config.get_value("characters/list", "[]")
        try:
            characters = json.loads(characters_json)
        except (json.JSONDecodeError, TypeError):
            characters = []
        active = next((c for c in characters if c.get("is_active")), None)
        if active:
            name = active.get("name", "ALin")
            persona = active.get("personality", "")
            system_prompt = active.get("system_prompt", "")
            self._chat_page.set_character(name, persona, system_prompt)

    def _on_start_scenario(self, scenario: dict):
        title = scenario.get("title", "")
        desc = scenario.get("desc", "")
        prompt = f"[情景剧本: {title}] {desc}\n\n请以{title}的情景设定开始互动，扮演场景中的角色，引导用户体验剧情。保持沉浸感和角色一致性。"
        self._chat_page.set_character(title, desc, prompt)
        self._navigate(self.NAV_CHAT)
        self._chat_page.add_message("assistant", f"📖 进入剧本「{title}」\n\n{desc}\n\n准备好了吗？让我们开始吧~")

    def _on_local_model_selected(self, model_id: str, provider: str):
        import json
        
        providers = self.config.get_value("tts/providers", "[]")
        try:
            providers = json.loads(providers) if isinstance(providers, str) else providers
        except:
            providers = []
        
        local_provider = {
            "id": f"local_{model_id}",
            "name": f"本地模型: {model_id}",
            "type": provider,
            "base_url": "",
            "api_key": "",
            "model": model_id,
            "voice": "",
            "speed": 1.0,
            "volume": 100,
            "language": "zh",
            "preset": "balance",
            "vivid": False,
            "available_voices": [],
            "is_default": True,
        }
        
        providers.append(local_provider)
        self.config.set_value("tts/providers", json.dumps(providers, ensure_ascii=False))
        self.config.set_value("tts/current", local_provider["id"])
        self.config.sync()

    def _navigate(self, nav_id: int):
        if nav_id == self._current_nav:
            return

        if self._current_nav >= 0:
            self._nav_history.append(self._current_nav)
            if len(self._nav_history) > 20:
                self._nav_history = self._nav_history[-20:]

        self._current_nav = nav_id
        self._content_stack.setCurrentIndex(nav_id)

        nav_targets = [
            self.NAV_CHAT,
            self.NAV_VOICE,
            self.NAV_CHARACTER,
            self.NAV_COMPANION,
            self.NAV_TODO,
            self.NAV_MOMENTS,
            self.NAV_SETTINGS,
            self.NAV_MEMBER,
        ]

        for i, btn in enumerate(self._nav_buttons):
            btn_nav = nav_targets[i]
            is_active = (btn_nav == nav_id)
            btn.setStyleSheet(get_sidebar_style(is_active))

        page_names = {
            self.NAV_CHAT: "聊天",
            self.NAV_SETTINGS: "设置",
            self.NAV_MEMBER: "会员中心",
            self.NAV_MOMENTS: "朋友圈",
            self.NAV_TODO: "待办清单",
            self.NAV_CHARACTER: "角色管理",
            self.NAV_COMPANION: "心动空间",
            self.NAV_VOICE: "语音通话",
            self.NAV_TTS: "语音设置",
            self.NAV_SCENARIO: "情景剧本",
            self.NAV_WECHAT: "微信同步",
            self.NAV_HABIT: "习惯追踪",
            self.NAV_EMOTION: "情绪天气",
            self.NAV_INTERACTION: "互动空间",
            self.NAV_PINNED: "置顶消息",
            self.NAV_FAVORITE: "收藏消息",
            self.NAV_LOCAL_MODEL: "本地模型管理",
            self.NAV_TTS_DEBUG: "TTS调试工具",
        }
        self._status_label.setText(page_names.get(nav_id, "就绪"))

    def _navigate_back(self):
        if self._nav_history:
            prev = self._nav_history.pop()
            self._current_nav = -1
            self._navigate(prev)
        else:
            self._current_nav = -1
            self._navigate(self.NAV_CHAT)

    def _logout(self):
        self.config.set_username("")
        self.config.set_user_id("")
        self.config.sync()

        self._user_label.setText("")
        self._current_nav = -1
        self._stack.setCurrentIndex(0)
        self._status_label.setText("已退出登录")

    def _toggle_dark_mode(self):
        is_dark = not is_dark_mode()
        stylesheet = toggle_dark_mode(is_dark)
        QApplication.instance().setStyleSheet(stylesheet)
        self.config.set_theme("dark" if is_dark else "light")
        self.config.sync()
        self._update_theme_button()
        self._update_sidebar_gradient()

    def _update_theme_button(self):
        if is_dark_mode():
            self._theme_btn.setText("☀️  浅色模式")
        else:
            self._theme_btn.setText("🌙  深色模式")

    def _update_sidebar_gradient(self):
        if is_dark_mode():
            self._sidebar.setStyleSheet("""
                QFrame {
                    background-color: #1E293B;
                    border-right: 1px solid #334155;
                }
            """)
        else:
            self._sidebar.setStyleSheet("""
                QFrame {
                    background-color: #F8FAFC;
                    border-right: 1px solid #E2E8F0;
                }
            """)
