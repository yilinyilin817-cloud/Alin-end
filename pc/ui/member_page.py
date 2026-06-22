import sys
import os

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QPushButton,
    QFrame, QScrollArea, QProgressBar, QLineEdit, QDialog,
    QDialogButtonBox, QGraphicsDropShadowEffect, QGridLayout
)
from PyQt6.QtCore import Qt, QThread, pyqtSignal
from PyQt6.QtGui import QFont, QColor, QPainter, QLinearGradient, QBrush

from config import ConfigManager
from ui.styles import COLORS, get_card_style, CUSTOM_THEMES


class _MemberApiThread(QThread):
    finished = pyqtSignal(dict)

    def __init__(self, action: str, api_base: str, username: str, extra: dict = None):
        super().__init__()
        self.action = action
        self.api_base = api_base
        self.username = username
        self.extra = extra or {}

    def run(self):
        try:
            import requests
            base = self.api_base.rstrip("/")

            if self.action == "vip":
                r = requests.get(f"{base}/api/user/{self.username}/vip", timeout=10)
            elif self.action == "points":
                r = requests.get(f"{base}/api/user/{self.username}/points", timeout=10)
            elif self.action == "checkin_status":
                r = requests.get(f"{base}/api/checkin/status/{self.username}", timeout=10)
            elif self.action == "checkin":
                r = requests.post(f"{base}/api/checkin", json={"username": self.username}, timeout=10)
            elif self.action == "tasks":
                r = requests.get(f"{base}/api/tasks/{self.username}", timeout=10)
            elif self.action == "redeem":
                r = requests.post(f"{base}/api/app/redeem",
                                  json={"username": self.username, "code": self.extra.get("code", "")},
                                  timeout=10)
            elif self.action == "recharge":
                r = requests.get(f"{base}/api/recharge/url", params={"username": self.username}, timeout=10)
            elif self.action == "claim_task":
                r = requests.post(f"{base}/api/tasks/claim",
                                  json={"username": self.username, "task_id": self.extra.get("task_id", "")},
                                  timeout=10)
            else:
                self.finished.emit({"success": False, "message": "未知操作"})
                return

            self.finished.emit(r.json() if r.status_code == 200 else {"success": False, "message": f"HTTP {r.status_code}"})
        except Exception as e:
            self.finished.emit({"success": False, "message": str(e)})


class _InfoCard(QFrame):
    def __init__(self, parent=None):
        super().__init__(parent)
        self.setStyleSheet(get_card_style())
        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(20)
        shadow.setOffset(0, 4)
        shadow.setColor(QColor(0, 0, 0, 25))
        self.setGraphicsEffect(shadow)


class _TaskCard(QFrame):
    claim_clicked = pyqtSignal(str)

    def __init__(self, task: dict, parent=None):
        super().__init__(parent)
        self._task_id = task.get("task_id", "")
        self.setStyleSheet(get_card_style())

        layout = QHBoxLayout(self)
        layout.setContentsMargins(16, 12, 16, 12)

        info_col = QVBoxLayout()
        info_col.setSpacing(4)
        title = QLabel(task.get("title", ""))
        title.setFont(QFont("Microsoft YaHei UI", 14, QFont.Weight.Bold))
        title.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        info_col.addWidget(title)

        pts = QLabel(f"+{task.get('points', 0)} 积分")
        pts.setStyleSheet(f"color: {COLORS['primary']}; font-size: 12px; font-weight: bold; background: transparent;")
        info_col.addWidget(pts)
        layout.addLayout(info_col, 1)

        is_completed = task.get("is_completed", False)
        is_claimed = task.get("is_claimed", False)

        if is_claimed:
            status = QLabel("✓ 已领取")
            status.setStyleSheet(f"""
                color: {COLORS["success"]}; font-size: 13px; font-weight: bold;
                background-color: rgba(16, 185, 129, 0.1);
                border-radius: 8px; padding: 6px 14px;
            """)
            layout.addWidget(status)
        elif is_completed:
            btn = QPushButton("领取")
            btn.setFixedSize(70, 36)
            btn.setCursor(Qt.CursorShape.PointingHandCursor)
            btn.setStyleSheet(f"""
                QPushButton {{
                    background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                        stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                    color: white; border: none; border-radius: 10px;
                    font-size: 13px; font-weight: bold;
                }}
                QPushButton:hover {{
                    background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                        stop:0 #5B6FD6, stop:1 #6A3F96);
                }}
            """)
            btn.clicked.connect(lambda: self.claim_clicked.emit(self._task_id))
            layout.addWidget(btn)
        else:
            status = QLabel("未完成")
            status.setStyleSheet(f"""
                color: {COLORS["text_secondary"]}; font-size: 13px;
                background-color: {COLORS["surface"]}; border-radius: 8px;
                padding: 6px 14px;
            """)
            layout.addWidget(status)


class MemberPage(QWidget):
    navigate_back = pyqtSignal()

    _VIP_LEVELS = {
        0: ("普通用户", "#9BA3B5"),
        1: ("银卡会员", "#C0C0C0"),
        2: ("金卡会员", "#FFD700"),
        3: ("白金会员", "#E5E4E2"),
        4: ("钻石会员", "#B9F2FF"),
        5: ("黑金尊享", "#1A1A2E"),
    }

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._threads = []
        self._current_vip_level = 0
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

        title = QLabel("会员中心")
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
        self._content_layout = QVBoxLayout(content)
        self._content_layout.setContentsMargins(0, 0, 8, 0)
        self._content_layout.setSpacing(16)

        self._build_user_card()
        self._build_points_card()
        self._build_checkin_card()
        self._build_vip_levels()
        self._build_action_buttons()
        self._build_tasks_section()
        self._build_achievements_section()
        self._build_theme_section()
        self._content_layout.addStretch()

        self._scroll.setWidget(content)
        root.addWidget(self._scroll, 1)

    def _build_user_card(self):
        self._vip_card = QFrame()
        self._vip_card.setStyleSheet(f"""
            QFrame {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                    stop:0 #9BA3B5, stop:1 {COLORS["surface_active"]});
                border: none; border-radius: 20px; padding: 0px;
            }}
        """)
        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(28)
        shadow.setOffset(0, 6)
        shadow.setColor(QColor(0, 0, 0, 40))
        self._vip_card.setGraphicsEffect(shadow)

        layout = QVBoxLayout(self._vip_card)
        layout.setContentsMargins(28, 24, 28, 24)
        layout.setSpacing(10)

        top_row = QHBoxLayout()
        self._user_label = QLabel()
        self._user_label.setFont(QFont("Microsoft YaHei UI", 18, QFont.Weight.Bold))
        self._user_label.setStyleSheet("color: white; background: transparent;")
        top_row.addWidget(self._user_label)
        top_row.addStretch()

        self._vip_badge = QLabel()
        self._vip_badge.setStyleSheet(f"""
            background-color: rgba(255,255,255,0.25);
            color: white; border-radius: 12px;
            padding: 6px 18px; font-size: 14px; font-weight: bold;
        """)
        top_row.addWidget(self._vip_badge)
        layout.addLayout(top_row)

        self._vip_desc_label = QLabel()
        self._vip_desc_label.setStyleSheet("color: rgba(255,255,255,0.85); font-size: 13px; background: transparent;")
        layout.addWidget(self._vip_desc_label)

        self._vip_expire = QLabel()
        self._vip_expire.setStyleSheet("color: rgba(255,255,255,0.7); font-size: 12px; background: transparent;")
        layout.addWidget(self._vip_expire)

        self._content_layout.addWidget(self._vip_card)

    def _build_points_card(self):
        card = _InfoCard()
        layout = QVBoxLayout(card)
        layout.setContentsMargins(24, 20, 24, 20)
        layout.setSpacing(12)

        row = QHBoxLayout()
        self._points_label = QLabel("积分：0")
        self._points_label.setFont(QFont("Microsoft YaHei UI", 20, QFont.Weight.Bold))
        self._points_label.setStyleSheet(f"color: {COLORS['primary']}; background: transparent;")
        row.addWidget(self._points_label)
        row.addStretch()

        self._level_label = QLabel("等级：Lv.1")
        self._level_label.setStyleSheet(f"""
            color: {COLORS["secondary"]}; font-size: 15px; font-weight: bold;
            background-color: rgba(118, 75, 162, 0.1);
            border-radius: 10px; padding: 6px 16px;
        """)
        row.addWidget(self._level_label)
        layout.addLayout(row)

        exp_row = QHBoxLayout()
        exp_row.addWidget(QLabel("经验"))
        self._exp_bar = QProgressBar()
        self._exp_bar.setMaximum(100)
        self._exp_bar.setValue(0)
        self._exp_bar.setFixedHeight(10)
        self._exp_bar.setTextVisible(False)
        exp_row.addWidget(self._exp_bar, 1)
        self._exp_text = QLabel("0/100")
        self._exp_text.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
        exp_row.addWidget(self._exp_text)
        layout.addLayout(exp_row)

        self._content_layout.addWidget(card)

    def _build_checkin_card(self):
        card = _InfoCard()
        layout = QHBoxLayout(card)
        layout.setContentsMargins(24, 16, 24, 16)

        col = QVBoxLayout()
        self._checkin_status = QLabel("每日签到")
        self._checkin_status.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        self._checkin_status.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        col.addWidget(self._checkin_status)

        self._streak_label = QLabel("连续签到：0 天")
        self._streak_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 13px; background: transparent;")
        col.addWidget(self._streak_label)
        layout.addLayout(col, 1)

        self._checkin_btn = QPushButton("签到")
        self._checkin_btn.setFixedSize(100, 44)
        self._checkin_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._checkin_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["accent"]});
                color: white; border: none; border-radius: 12px;
                font-size: 15px; font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #5B6FD6, stop:1 #D87DE8);
            }}
            QPushButton:disabled {{
                background: {COLORS["surface_active"]};
            }}
        """)
        self._checkin_btn.clicked.connect(self._do_checkin)
        layout.addWidget(self._checkin_btn)

        self._content_layout.addWidget(card)

    def _build_vip_levels(self):
        section_label = QLabel("VIP 等级说明")
        section_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        section_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent; margin-top: 8px;")
        self._content_layout.addWidget(section_label)

        levels_info = [
            (1, "银卡会员", "基础特权", "#C0C0C0"),
            (2, "金卡会员", "专属标识", "#FFD700"),
            (3, "白金会员", "高级对话", "#E5E4E2"),
            (4, "钻石会员", "无限畅聊", "#B9F2FF"),
            (5, "黑金尊享", "全功能解锁", "#1A1A2E"),
        ]

        grid_widget = QWidget()
        grid = QGridLayout(grid_widget)
        grid.setSpacing(10)

        for idx, (lv, name, desc, color) in enumerate(levels_info):
            card = QFrame()
            card.setStyleSheet(f"""
                QFrame {{
                    background-color: {COLORS["surface"]};
                    border-left: 4px solid {color};
                    border-radius: 12px;
                    padding: 12px 16px;
                }}
            """)
            cl = QVBoxLayout(card)
            cl.setSpacing(4)
            nl = QLabel(f"⭐ Lv.{lv} {name}")
            nl.setFont(QFont("Microsoft YaHei UI", 13, QFont.Weight.Bold))
            nl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
            cl.addWidget(nl)
            dl = QLabel(desc)
            dl.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 12px; background: transparent;")
            cl.addWidget(dl)
            grid.addWidget(card, idx // 3, idx % 3)

        self._content_layout.addWidget(grid_widget)

    def _build_action_buttons(self):
        row = QHBoxLayout()
        row.setSpacing(12)

        self._redeem_btn = QPushButton("🎟 兑换码")
        self._redeem_btn.setMinimumHeight(48)
        self._redeem_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._redeem_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: {COLORS["surface"]};
                color: {COLORS["primary"]};
                border: 1.5px solid {COLORS["primary"]};
                border-radius: 14px;
                font-size: 15px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background-color: {COLORS["primary"]};
                color: white;
            }}
        """)
        self._redeem_btn.clicked.connect(self._show_redeem_dialog)
        row.addWidget(self._redeem_btn)

        self._recharge_btn = QPushButton("💰 充值")
        self._recharge_btn.setMinimumHeight(48)
        self._recharge_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._recharge_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 {COLORS["primary"]}, stop:1 {COLORS["secondary"]});
                color: white; border: none; border-radius: 14px;
                font-size: 15px; font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 #5B6FD6, stop:1 #6A3F96);
            }}
        """)
        self._recharge_btn.clicked.connect(self._do_recharge)
        row.addWidget(self._recharge_btn)

        self._content_layout.addLayout(row)

    def _build_tasks_section(self):
        section_label = QLabel("每日任务")
        section_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        section_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent; margin-top: 8px;")
        self._content_layout.addWidget(section_label)

        self._tasks_container = QVBoxLayout()
        self._tasks_container.setSpacing(8)
        self._content_layout.addLayout(self._tasks_container)

    def _build_achievements_section(self):
        section_label = QLabel("荣誉勋章")
        section_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        section_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent; margin-top: 8px;")
        self._content_layout.addWidget(section_label)

        self._achievements = [
            {"key": "first_chat", "icon": "🏆", "title": "初识心动", "desc": "完成首次聊天", "config_key": "achievement/first_chat"},
            {"key": "spend_100", "icon": "💰", "title": "挥金如土", "desc": "累计消费100积分", "config_key": "achievement/spend_100"},
            {"key": "streak_7", "icon": "🤝", "title": "陪伴常在", "desc": "连续签到7天", "config_key": "achievement/streak_7"},
            {"key": "vip_3", "icon": "💍", "title": "永恒之约", "desc": "达到VIP等级3", "config_key": "achievement/vip_3"},
        ]

        grid = QGridLayout()
        grid.setSpacing(10)

        for idx, ach in enumerate(self._achievements):
            card = QFrame()
            card.setStyleSheet(get_card_style())
            shadow = QGraphicsDropShadowEffect()
            shadow.setBlurRadius(16)
            shadow.setOffset(0, 2)
            shadow.setColor(QColor(0, 0, 0, 18))
            card.setGraphicsEffect(shadow)

            cl = QVBoxLayout(card)
            cl.setContentsMargins(16, 14, 16, 14)
            cl.setSpacing(6)

            is_unlocked = self.config.get_value(ach["config_key"], "false") == "true"

            icon_label = QLabel(ach["icon"])
            icon_label.setFont(QFont("Microsoft YaHei UI", 28))
            icon_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
            icon_label.setStyleSheet("background: transparent;")
            cl.addWidget(icon_label)

            title_label = QLabel(ach["title"])
            title_label.setFont(QFont("Microsoft YaHei UI", 13, QFont.Weight.Bold))
            title_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
            if is_unlocked:
                title_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
            else:
                title_label.setStyleSheet(f"color: {COLORS['text_secondary']}; background: transparent;")
            cl.addWidget(title_label)

            desc_label = QLabel(ach["desc"])
            desc_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
            desc_label.setStyleSheet(f"color: {COLORS['text_secondary']}; font-size: 11px; background: transparent;")
            cl.addWidget(desc_label)

            if is_unlocked:
                badge = QLabel("✅ 已解锁")
                badge.setAlignment(Qt.AlignmentFlag.AlignCenter)
                badge.setStyleSheet(f"""
                    color: {COLORS["success"]}; font-size: 11px; font-weight: bold;
                    background-color: rgba(16, 185, 129, 0.1);
                    border-radius: 8px; padding: 4px 8px;
                """)
            else:
                badge = QLabel("🔒 未解锁")
                badge.setAlignment(Qt.AlignmentFlag.AlignCenter)
                badge.setStyleSheet(f"""
                    color: {COLORS["text_secondary"]}; font-size: 11px;
                    background-color: {COLORS["surface"]};
                    border-radius: 8px; padding: 4px 8px;
                """)
            cl.addWidget(badge)

            grid.addWidget(card, idx // 2, idx % 2)

        self._content_layout.addWidget(QWidget())
        self._content_layout.itemAt(self._content_layout.count() - 1).widget().setLayout(grid)

    def _build_theme_section(self):
        section_label = QLabel("主题风格")
        section_label.setFont(QFont("Microsoft YaHei UI", 16, QFont.Weight.Bold))
        section_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent; margin-top: 8px;")
        self._content_layout.addWidget(section_label)

        card = QFrame()
        card.setStyleSheet(get_card_style())
        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(20)
        shadow.setOffset(0, 4)
        shadow.setColor(QColor(0, 0, 0, 25))
        card.setGraphicsEffect(shadow)

        grid = QGridLayout(card)
        grid.setContentsMargins(20, 16, 20, 16)
        grid.setSpacing(12)

        saved_theme = self.config.get_value("app/vip_theme", "默认")

        for idx, (name, data) in enumerate(CUSTOM_THEMES.items()):
            wrapper = QVBoxLayout()
            wrapper.setSpacing(6)

            circle_btn = QPushButton()
            circle_btn.setFixedSize(48, 48)
            circle_btn.setCursor(Qt.CursorShape.PointingHandCursor)
            circle_btn.setProperty("theme_name", name)
            circle_btn.setProperty("vip_required", data["vip_required"])

            is_locked = data["vip_required"] > self._current_vip_level
            if is_locked:
                circle_btn.setStyleSheet(f"""
                    QPushButton {{
                        background-color: {COLORS["surface_active"]};
                        border: 1.5px solid {COLORS["text_muted"]};
                        border-radius: 24px;
                        font-size: 16px;
                    }}
                """)
                circle_btn.setText("🔒")
            else:
                primary = data["primary"]
                circle_btn.setStyleSheet(f"""
                    QPushButton {{
                        background-color: {primary};
                        border: 3px solid {'white' if name != saved_theme else COLORS['text']};
                        border-radius: 24px;
                    }}
                    QPushButton:hover {{
                        border: 3px solid {COLORS['text']};
                    }}
                """)
                if name == saved_theme:
                    circle_btn.setText("✓")
                    circle_btn.setStyleSheet(f"""
                        QPushButton {{
                            background-color: {primary};
                            border: 3px solid {COLORS['text']};
                            border-radius: 24px;
                            color: white; font-size: 16px; font-weight: bold;
                        }}
                    """)

            circle_btn.clicked.connect(lambda checked, n=name, r=data["vip_required"]: self._apply_theme(n, r))
            wrapper.addWidget(circle_btn, alignment=Qt.AlignmentFlag.AlignCenter)

            name_lbl = QLabel(name)
            name_lbl.setAlignment(Qt.AlignmentFlag.AlignCenter)
            name_lbl.setStyleSheet(f"font-size: 11px; color: {COLORS['text_secondary']}; background: transparent;")
            wrapper.addWidget(name_lbl)

            vip_lbl = QLabel(f"VIP{data['vip_required']}+" if data['vip_required'] > 0 else "免费")
            vip_lbl.setAlignment(Qt.AlignmentFlag.AlignCenter)
            vip_lbl.setStyleSheet(f"font-size: 10px; color: {COLORS['text_secondary']}; background: transparent;")
            wrapper.addWidget(vip_lbl)

            wrapper_widget = QWidget()
            wrapper_widget.setLayout(wrapper)
            grid.addWidget(wrapper_widget, idx // 4, idx % 4)

        self._content_layout.addWidget(card)

    def _apply_theme(self, name: str, vip_required: int):
        if vip_required > getattr(self, '_current_vip_level', 0):
            return
        self.config.set_value("app/vip_theme", name)
        self.config.sync()
        self._reload_theme_section()

    def _reload_theme_section(self):
        for i in range(self._content_layout.count() - 1, -1, -1):
            item = self._content_layout.itemAt(i)
            if item is None:
                continue
            w = item.widget()
            if w is None:
                continue
            if isinstance(w, QLabel) and w.text() == "主题风格":
                w.deleteLater()
                self._content_layout.removeItem(item)
            elif isinstance(w, QFrame) and w.layout():
                has_theme = False
                for j in range(w.layout().count()):
                    child = w.layout().itemAt(j)
                    if child and child.widget() and isinstance(child.widget(), QWidget):
                        for k in range(child.widget().layout().count() if child.widget().layout() else 0):
                            inner = child.widget().layout().itemAt(k)
                            if inner and inner.widget() and isinstance(inner.widget(), QPushButton) and inner.widget().property("theme_name"):
                                has_theme = True
                                break
                if has_theme:
                    w.deleteLater()
                    self._content_layout.removeItem(item)

        self._build_theme_section()

    def showEvent(self, event):
        super().showEvent(event)
        self._load_all_data()

    def _load_all_data(self):
        username = self.config.get_username()
        if not username:
            return
        base = self.config.get_api_base_url()

        self._user_label.setText(f"👤 {username}")

        for action in ("vip", "points", "checkin_status", "tasks"):
            t = _MemberApiThread(action, base, username)
            t.finished.connect(lambda r, a=action: self._on_data(a, r))
            t.finished.connect(lambda: self._cleanup_thread(t))
            self._threads.append(t)
            t.start()

    def _cleanup_thread(self, thread):
        if thread in self._threads:
            self._threads.remove(thread)

    _VIP_DESCRIPTIONS = {
        0: "注册即享基础功能",
        1: "基础特权 · 银卡专属标识",
        2: "专属标识 · 解锁更多功能",
        3: "高级对话 · 尊享智能体验",
        4: "无限畅聊 · 钻石至尊服务",
        5: "全功能解锁 · 黑金至尊体验",
    }

    _VIP_GRADIENTS = {
        0: ("#9BA3B5", COLORS["surface_active"]),
        1: ("#B8C0CC", "#D0D4DC"),
        2: ("#FFD700", "#FFA500"),
        3: ("#E5E4E2", COLORS["text_muted"]),
        4: ("#B9F2FF", "#7EC8E3"),
        5: ("#1A1A2E", "#2D2B55"),
    }

    def _on_data(self, action: str, result: dict):
        if action == "vip":
            lv = result.get("vip_level", 0)
            name, color = self._VIP_LEVELS.get(lv, ("普通用户", "#9BA3B5"))
            self._vip_badge.setText(f"👑 {name}")

            grad = self._VIP_GRADIENTS.get(lv, ("#9BA3B5", COLORS["surface_active"]))
            self._vip_card.setStyleSheet(f"""
                QFrame {{
                    background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                        stop:0 {grad[0]}, stop:1 {grad[1]});
                    border: none; border-radius: 20px; padding: 0px;
                }}
            """)

            desc = self._VIP_DESCRIPTIONS.get(lv, "")
            self._vip_desc_label.setText(desc)

            exp = result.get("expire_time")
            self._vip_expire.setText(f"到期：{exp}" if exp else "")
            self._current_vip_level = lv
            self._reload_theme_section()

        elif action == "points":
            total = result.get("total_points", 0)
            lv = result.get("level", 1)
            exp = result.get("exp", 0)
            self._points_label.setText(f"积分：{total}")
            self._level_label.setText(f"等级：Lv.{lv}")

            needed = int(500 * (1.2 ** (lv - 1)))
            self._exp_bar.setMaximum(max(1, needed))
            self._exp_bar.setValue(min(exp, needed))
            self._exp_text.setText(f"{exp}/{needed}")

        elif action == "checkin_status":
            checked = result.get("checked_today", False)
            streak = result.get("streak", 0)
            self._streak_label.setText(f"连续签到：{streak} 天")
            if checked:
                self._checkin_btn.setText("✓ 已签到")
                self._checkin_btn.setEnabled(False)
            else:
                self._checkin_btn.setText("签到")
                self._checkin_btn.setEnabled(True)

        elif action == "tasks":
            self._clear_tasks()
            tasks = result.get("tasks", result) if isinstance(result, dict) else (result if isinstance(result, list) else [])
            for t in tasks:
                card = _TaskCard(t)
                card.claim_clicked.connect(self._claim_task)
                self._tasks_container.addWidget(card)

    def _clear_tasks(self):
        while self._tasks_container.count():
            child = self._tasks_container.takeAt(0)
            if child.widget():
                child.widget().deleteLater()

    def _do_checkin(self):
        username = self.config.get_username()
        if not username:
            return
        self._checkin_btn.setEnabled(False)
        t = _MemberApiThread("checkin", self.config.get_api_base_url(), username)
        t.finished.connect(self._on_checkin_result)
        t.finished.connect(lambda: self._cleanup_thread(t))
        self._threads.append(t)
        t.start()

    def _on_checkin_result(self, result: dict):
        if result.get("success"):
            self._checkin_btn.setText("✓ 已签到")
            streak = result.get("streak", 0)
            self._streak_label.setText(f"连续签到：{streak} 天")
        else:
            self._checkin_btn.setEnabled(True)
        self._load_all_data()

    def _claim_task(self, task_id: str):
        username = self.config.get_username()
        if not username:
            return
        t = _MemberApiThread("claim_task", self.config.get_api_base_url(), username, {"task_id": task_id})
        t.finished.connect(lambda r: self._load_all_data())
        t.finished.connect(lambda: self._cleanup_thread(t))
        self._threads.append(t)
        t.start()

    def _show_redeem_dialog(self):
        dlg = QDialog(self)
        dlg.setWindowTitle("兑换码")
        dlg.setMinimumWidth(380)
        dlg.setStyleSheet(f"""
            QDialog {{ background-color: {COLORS["surface"]}; }}
            QLineEdit {{
                border: 1.5px solid {COLORS["border"]}; border-radius: 10px;
                padding: 12px 16px; font-size: 15px;
            }}
            QLineEdit:focus {{ border: 1.5px solid {COLORS["primary"]}; }}
        """)
        layout = QVBoxLayout(dlg)
        layout.setSpacing(14)
        layout.setContentsMargins(24, 20, 24, 20)

        lbl = QLabel("请输入兑换码")
        lbl.setFont(QFont("Microsoft YaHei UI", 15, QFont.Weight.Bold))
        lbl.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        layout.addWidget(lbl)

        code_input = QLineEdit()
        code_input.setPlaceholderText("输入兑换码...")
        layout.addWidget(code_input)

        btns = QDialogButtonBox(QDialogButtonBox.StandardButton.Ok | QDialogButtonBox.StandardButton.Cancel)
        btns.accepted.connect(lambda: self._do_redeem(code_input.text(), dlg))
        btns.rejected.connect(dlg.reject)
        layout.addWidget(btns)

        dlg.exec()

    def _do_redeem(self, code: str, dlg: QDialog):
        code = code.strip()
        if not code:
            return
        username = self.config.get_username()
        if not username:
            return
        t = _MemberApiThread("redeem", self.config.get_api_base_url(), username, {"code": code})
        t.finished.connect(lambda r: self._on_redeem_result(r, dlg))
        t.finished.connect(lambda: self._cleanup_thread(t))
        self._threads.append(t)
        t.start()

    def _on_redeem_result(self, result: dict, dlg: QDialog):
        if result.get("success"):
            dlg.accept()
            self._load_all_data()
        else:
            msg = result.get("message", "兑换失败")
            lbl = dlg.findChild(QLabel)
            if lbl:
                lbl.setText(f"❌ {msg}")
                lbl.setStyleSheet(f"color: {COLORS['error']}; background: transparent;")

    def _do_recharge(self):
        username = self.config.get_username()
        if not username:
            return
        t = _MemberApiThread("recharge", self.config.get_api_base_url(), username)
        t.finished.connect(self._on_recharge_result)
        t.finished.connect(lambda: self._cleanup_thread(t))
        self._threads.append(t)
        t.start()

    def _on_recharge_result(self, result: dict):
        url = result.get("url")
        if url:
            import webbrowser
            webbrowser.open(url)
