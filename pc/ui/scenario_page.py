import sys
import os

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QPushButton,
    QFrame, QScrollArea, QDialog, QGraphicsDropShadowEffect,
    QSizePolicy, QGridLayout
)
from PyQt6.QtCore import Qt, pyqtSignal
from PyQt6.QtGui import QFont, QColor

from ui.styles import COLORS, get_card_style

CATEGORY_EMOJI = {
    "日常": "☕",
    "冒险": "⚔️",
    "悬疑": "🔍",
    "治愈": "🌿",
    "浪漫": "💕",
    "奇幻": "✨"
}

SCENARIOS = [
    {"id": "rainy_cafe", "title": "雨夜咖啡馆", "category": "治愈", "difficulty": 1, "episodes": 3, "duration": "20min", "desc": "在一个下雨的夜晚，你走进一家温暖的咖啡馆...", "premium": False},
    {"id": "stargazing", "title": "天台观星", "category": "浪漫", "difficulty": 1, "episodes": 3, "duration": "25min", "desc": "你们一起来到天台，仰望满天繁星...", "premium": False},
    {"id": "healing_trip", "title": "治愈之旅", "category": "治愈", "difficulty": 1, "episodes": 3, "duration": "30min", "desc": "一场说走就走的旅行，治愈疲惫的心...", "premium": False},
    {"id": "mystery_letter", "title": "神秘来信", "category": "悬疑", "difficulty": 2, "episodes": 3, "duration": "25min", "desc": "你收到一封没有署名的神秘信件...", "premium": False},
    {"id": "morning_routine", "title": "晨间仪式感", "category": "日常", "difficulty": 1, "episodes": 5, "duration": "15min", "desc": "和TA一起开始美好的一天...", "premium": False},
    {"id": "cooking_together", "title": "厨房协奏曲", "category": "日常", "difficulty": 2, "episodes": 6, "duration": "25min", "desc": "一起下厨，创造属于你们的美味...", "premium": False},
    {"id": "time_travel", "title": "时光邮差", "category": "冒险", "difficulty": 4, "episodes": 11, "duration": "50min", "desc": "穿越时空的信件，连接过去与未来...", "premium": True},
    {"id": "underwater_city", "title": "深海之城", "category": "冒险", "difficulty": 5, "episodes": 15, "duration": "70min", "desc": "探索沉睡在海底的神秘城市...", "premium": True},
    {"id": "detective_partner", "title": "搭档侦探", "category": "悬疑", "difficulty": 4, "episodes": 10, "duration": "45min", "desc": "你们是一对侦探搭档，破解各种谜案...", "premium": True},
    {"id": "haunted_mansion", "title": "古宅惊魂", "category": "悬疑", "difficulty": 3, "episodes": 8, "duration": "35min", "desc": "一座废弃的古宅，隐藏着不为人知的秘密...", "premium": False},
    {"id": "cat_cafe", "title": "猫咪咖啡馆", "category": "治愈", "difficulty": 1, "episodes": 5, "duration": "15min", "desc": "一家被猫咪们占据的温馨咖啡馆...", "premium": False},
    {"id": "seasonal_walk", "title": "四季漫步", "category": "治愈", "difficulty": 2, "episodes": 8, "duration": "30min", "desc": "春夏秋冬，每个季节都有不同的风景...", "premium": False},
    {"id": "first_date", "title": "初次约会", "category": "浪漫", "difficulty": 2, "episodes": 7, "duration": "30min", "desc": "紧张又期待的第一次约会...", "premium": False},
    {"id": "long_distance", "title": "异地日记", "category": "浪漫", "difficulty": 3, "episodes": 10, "duration": "40min", "desc": "距离无法阻挡真爱...", "premium": False},
    {"id": "magic_academy", "title": "魔法学院", "category": "奇幻", "difficulty": 4, "episodes": 14, "duration": "60min", "desc": "欢迎来到霍格沃茨...不，是ALin魔法学院！", "premium": True},
    {"id": "dream_weaver", "title": "织梦人", "category": "奇幻", "difficulty": 3, "episodes": 8, "duration": "35min", "desc": "在梦境与现实的边界，编织属于你们的故事...", "premium": False},
]


class _CategoryTab(QPushButton):
    def __init__(self, text, parent=None):
        super().__init__(text, parent)
        self.setCursor(Qt.CursorShape.PointingHandCursor)
        self._is_active = False
        self._update_style()

    def set_active(self, active):
        self._is_active = active
        self._update_style()

    def _update_style(self):
        if self._is_active:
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


class _ScenarioCard(QFrame):
    start_requested = pyqtSignal(dict)

    def __init__(self, scenario, parent=None):
        super().__init__(parent)
        self._scenario = scenario
        self.setStyleSheet(get_card_style())
        self.setCursor(Qt.CursorShape.PointingHandCursor)

        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(20)
        shadow.setOffset(0, 4)
        shadow.setColor(QColor(0, 0, 0, 25))
        self.setGraphicsEffect(shadow)

        self._init_ui()

    def _init_ui(self):
        layout = QHBoxLayout(self)
        layout.setContentsMargins(16, 16, 16, 16)
        layout.setSpacing(16)

        category = self._scenario.get("category", "")
        emoji = CATEGORY_EMOJI.get(category, "📖")

        emoji_label = QLabel(emoji)
        emoji_label.setFont(QFont("Segoe UI Emoji", 28))
        emoji_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        emoji_label.setFixedSize(60, 60)
        emoji_label.setStyleSheet(f"""
            background-color: {COLORS["bg"]};
            border-radius: 12px;
        """)
        layout.addWidget(emoji_label)

        text_col = QVBoxLayout()
        text_col.setSpacing(6)

        title_row = QHBoxLayout()
        title_row.setSpacing(8)

        title_label = QLabel(self._scenario["title"])
        title_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        title_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        title_row.addWidget(title_label)

        if self._scenario.get("premium"):
            premium_badge = QLabel("VIP")
            premium_badge.setStyleSheet(f"""
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["vip_gold"]}, stop:1 #FFA500);
                color: {COLORS["text"]};
                border-radius: 8px;
                padding: 2px 8px;
                font-size: 11px;
                font-weight: bold;
            """)
            title_row.addWidget(premium_badge)

        title_row.addStretch()
        text_col.addLayout(title_row)

        desc_label = QLabel(self._scenario["desc"])
        desc_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent; font-size: 13px;")
        desc_label.setWordWrap(True)
        desc_label.setMaximumHeight(40)
        text_col.addWidget(desc_label)

        info_row = QHBoxLayout()
        info_row.setSpacing(16)

        difficulty = self._scenario.get("difficulty", 1)
        stars = "⭐" * difficulty
        diff_label = QLabel(stars)
        diff_label.setStyleSheet("background: transparent; font-size: 12px;")
        info_row.addWidget(diff_label)

        duration_label = QLabel(f"⏱️ {self._scenario.get('duration', '')}")
        duration_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent; font-size: 12px;")
        info_row.addWidget(duration_label)

        episodes_label = QLabel(f"📖 {self._scenario.get('episodes', 0)}幕")
        episodes_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent; font-size: 12px;")
        info_row.addWidget(episodes_label)

        info_row.addStretch()
        text_col.addLayout(info_row)

        layout.addLayout(text_col, 1)

        start_btn = QPushButton("开始")
        start_btn.setFixedSize(80, 40)
        start_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        start_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["accent"]});
                color: white;
                border: none;
                border-radius: 12px;
                font-size: 14px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                    stop:0 {COLORS["accent"]}, stop:1 {COLORS["primary"]});
            }}
        """)
        start_btn.clicked.connect(lambda: self.start_requested.emit(self._scenario))
        layout.addWidget(start_btn, alignment=Qt.AlignmentFlag.AlignVCenter)


class _ScenarioDetailDialog(QDialog):
    start_confirmed = pyqtSignal(dict)

    def __init__(self, scenario, parent=None):
        super().__init__(parent)
        self._scenario = scenario
        self.setWindowTitle("情景剧本详情")
        self.setMinimumSize(500, 550)
        self.setStyleSheet(f"""
            QDialog {{
                background-color: {COLORS["surface"]};
                border-radius: 20px;
            }}
        """)
        self._init_ui()

    def _init_ui(self):
        layout = QVBoxLayout(self)
        layout.setContentsMargins(30, 30, 30, 30)
        layout.setSpacing(20)

        title = QLabel(self._scenario["title"])
        title.setFont(QFont("Microsoft YaHei UI", 24, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(title)

        category = self._scenario.get("category", "")
        emoji = CATEGORY_EMOJI.get(category, "📖")
        category_label = QLabel(f"{emoji} {category}")
        category_label.setStyleSheet(f"""
            color: {COLORS["primary"]};
            font-size: 14px;
            font-weight: bold;
            background: transparent;
        """)
        layout.addWidget(category_label)

        desc_label = QLabel(self._scenario["desc"])
        desc_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 14px; background: transparent;")
        desc_label.setWordWrap(True)
        layout.addWidget(desc_label)

        info_frame = QFrame()
        info_frame.setStyleSheet(f"""
            background-color: {COLORS["bg"]};
            border-radius: 12px;
            padding: 12px;
        """)
        info_layout = QHBoxLayout(info_frame)
        info_layout.setSpacing(20)

        difficulty = self._scenario.get("difficulty", 1)
        stars = "⭐" * difficulty
        diff_info = QLabel(f"难度: {stars}")
        diff_info.setStyleSheet("background: transparent; font-size: 13px;")
        info_layout.addWidget(diff_info)

        duration_info = QLabel(f"时长: {self._scenario.get('duration', '')}")
        duration_info.setStyleSheet("background: transparent; font-size: 13px;")
        info_layout.addWidget(duration_info)

        episodes_info = QLabel(f"幕数: {self._scenario.get('episodes', 0)}")
        episodes_info.setStyleSheet("background: transparent; font-size: 13px;")
        info_layout.addWidget(episodes_info)

        layout.addWidget(info_frame)

        episodes_title = QLabel("剧情大纲")
        episodes_title.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        episodes_title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(episodes_title)

        episodes_list = QVBoxLayout()
        episodes_list.setSpacing(8)

        episodes_count = self._scenario.get("episodes", 3)
        default_names = ["相遇", "相知", "冒险", "转折", "考验", "成长", "危机", "突破", "高潮", "结局", "新的开始", "奇迹", "命运", "觉醒", "终章"]
        for i in range(min(episodes_count, 15)):
            name = default_names[i] if i < len(default_names) else f"剧情 {i+1}"
            ep_label = QLabel(f"第{i+1}幕: {name}")
            ep_label.setStyleSheet(f"""
                color: {COLORS['text']};
                font-size: 14px;
                padding: 10px;
                background: transparent;
                border-left: 3px solid {COLORS["primary"]};
                margin-left: 10px;
            """)
            episodes_list.addWidget(ep_label)

        layout.addLayout(episodes_list)

        layout.addStretch()

        start_btn = QPushButton("开始剧本")
        start_btn.setFixedHeight(50)
        start_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        start_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["accent"]});
                color: white;
                border: none;
                border-radius: 16px;
                font-size: 18px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["accent"]}, stop:1 {COLORS["primary"]});
            }}
        """)
        start_btn.clicked.connect(self._on_start)
        layout.addWidget(start_btn)

    def _on_start(self):
        self.start_confirmed.emit(self._scenario)
        self.accept()


class ScenarioPage(QWidget):
    navigate_back = pyqtSignal()
    start_scenario = pyqtSignal(dict)

    def __init__(self, parent=None):
        super().__init__(parent)
        self._current_category = "全部"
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

        title = QLabel("情景剧本")
        title.setFont(QFont("Microsoft YaHei UI", 22, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        header.addWidget(title)
        header.addStretch()

        count_label = QLabel(f"共 {len(SCENARIOS)} 个剧本")
        count_label.setStyleSheet(f"""
            color: {COLORS["text_secondary"]}; font-size: 13px;
            background-color: {COLORS["surface"]}; border-radius: 10px;
            padding: 6px 14px;
        """)
        header.addWidget(count_label)
        root.addLayout(header)

        filter_scroll = QScrollArea()
        filter_scroll.setWidgetResizable(True)
        filter_scroll.setFixedHeight(50)
        filter_scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        filter_scroll.setVerticalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        filter_scroll.setStyleSheet("QScrollArea { border: none; background: transparent; }")

        filter_container = QWidget()
        filter_layout = QHBoxLayout(filter_container)
        filter_layout.setContentsMargins(0, 0, 0, 0)
        filter_layout.setSpacing(8)

        categories = ["全部", "日常", "冒险", "悬疑", "治愈", "浪漫", "奇幻"]
        self._filter_tabs = {}
        for cat in categories:
            tab = _CategoryTab(cat)
            tab.clicked.connect(lambda checked, c=cat: self._on_filter_clicked(c))
            filter_layout.addWidget(tab)
            self._filter_tabs[cat] = tab

        filter_layout.addStretch()
        filter_scroll.setWidget(filter_container)
        root.addWidget(filter_scroll)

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

        self._set_filter("全部")

    def _on_filter_clicked(self, category):
        self._set_filter(category)

    def _set_filter(self, category):
        self._current_category = category
        for cat, tab in self._filter_tabs.items():
            tab.set_active(cat == category)
        self._refresh_list()

    def _refresh_list(self):
        while self._list_layout.count() > 1:
            child = self._list_layout.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

        filtered = SCENARIOS
        if self._current_category != "全部":
            filtered = [s for s in SCENARIOS if s["category"] == self._current_category]

        for scenario in filtered:
            card = _ScenarioCard(scenario)
            card.start_requested.connect(self._on_start_scenario)
            self._list_layout.insertWidget(self._list_layout.count() - 1, card)

    def _on_start_scenario(self, scenario):
        dialog = _ScenarioDetailDialog(scenario, self)
        dialog.start_confirmed.connect(self.start_scenario.emit)
        dialog.exec()
