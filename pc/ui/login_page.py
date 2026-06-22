import sys
import os

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QLabel, QLineEdit,
    QPushButton, QFrame, QGraphicsDropShadowEffect, QApplication
)
from PyQt6.QtCore import Qt, QThread, pyqtSignal, QTimer
from PyQt6.QtGui import QFont, QColor, QPainter, QLinearGradient

from config import ConfigManager
from api_client import AlinApiClient as ApiClient
from ui.styles import COLORS


class _ApiThread(QThread):
    finished = pyqtSignal(dict)

    def __init__(self, action: str, data: dict, api_base: str):
        super().__init__()
        self.action = action
        self.data = data
        self.api_base = api_base

    def run(self):
        try:
            client = ApiClient(self.api_base)
            if self.action == "login":
                result = client.login(self.data["username"], self.data["password"])
            else:
                result = client.register(
                    self.data["username"],
                    self.data["password"],
                    self.data["email"],
                )
            self.finished.emit(result if result else {"code": -1, "message": "网络请求失败"})
        except Exception as e:
            self.finished.emit({"code": -1, "message": str(e)})


class LoginPage(QWidget):
    login_success = pyqtSignal(int, str)
    register_success = pyqtSignal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.config = ConfigManager()
        self._is_register_mode = False
        self._api_thread: QThread | None = None
        self._init_ui()

    def paintEvent(self, event):
        painter = QPainter(self)
        gradient = QLinearGradient(0, 0, self.width(), self.height())
        gradient.setColorAt(0.0, QColor(COLORS["primary"]))
        gradient.setColorAt(1.0, QColor(COLORS["secondary"]))
        painter.fillRect(self.rect(), gradient)
        painter.end()

    def _init_ui(self):
        outer = QVBoxLayout(self)
        outer.setAlignment(Qt.AlignmentFlag.AlignCenter)

        self._logo_label = QLabel("ALin")
        self._logo_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._logo_label.setFont(QFont("Segoe UI", 48, QFont.Weight.Bold))
        self._logo_label.setStyleSheet("color: white; background: transparent;")
        outer.addWidget(self._logo_label, alignment=Qt.AlignmentFlag.AlignCenter)

        self._subtitle = QLabel("你的 AI 智能伴侣")
        self._subtitle.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._subtitle.setStyleSheet(
            f"color: rgba(255,255,255,0.8); font-size: 16px; background: transparent; margin-bottom: 30px;"
        )
        outer.addWidget(self._subtitle, alignment=Qt.AlignmentFlag.AlignCenter)

        self._card = QFrame()
        self._card.setFixedWidth(400)
        self._card.setStyleSheet(f"""
            QFrame {{
                background-color: {COLORS['glass_bg']};
                border: 1px solid {COLORS['glass_border']};
                border-radius: 20px;
                padding: 32px;
            }}
        """)
        shadow = QGraphicsDropShadowEffect()
        shadow.setBlurRadius(40)
        shadow.setOffset(0, 8)
        shadow.setColor(QColor(0, 0, 0, 60))
        self._card.setGraphicsEffect(shadow)

        card_layout = QVBoxLayout(self._card)
        card_layout.setSpacing(16)

        self._title_label = QLabel("欢迎回来")
        self._title_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._title_label.setFont(QFont("Microsoft YaHei UI", 22, QFont.Weight.Bold))
        self._title_label.setStyleSheet(f"color: {COLORS['text']}; background: transparent;")
        card_layout.addWidget(self._title_label)

        self._username_input = QLineEdit()
        self._username_input.setPlaceholderText("👤  用户名")
        self._username_input.setMinimumHeight(48)
        self._username_input.setStyleSheet(f"""
            QLineEdit {{
                border: 1.5px solid {COLORS['border']};
                border-radius: 12px;
                padding: 10px 16px;
                font-size: 14px;
                background-color: {COLORS['surface']};
                color: {COLORS['text']};
            }}
            QLineEdit:focus {{
                border: 1.5px solid {COLORS['primary']};
                background-color: {COLORS['surface_hover']};
            }}
        """)
        card_layout.addWidget(self._username_input)

        self._email_input = QLineEdit()
        self._email_input.setPlaceholderText("📧  邮箱地址")
        self._email_input.setMinimumHeight(48)
        self._email_input.setStyleSheet(f"""
            QLineEdit {{
                border: 1.5px solid {COLORS['border']};
                border-radius: 12px;
                padding: 10px 16px;
                font-size: 14px;
                background-color: {COLORS['surface']};
                color: {COLORS['text']};
            }}
            QLineEdit:focus {{
                border: 1.5px solid {COLORS['primary']};
                background-color: {COLORS['surface_hover']};
            }}
        """)
        self._email_input.hide()
        card_layout.addWidget(self._email_input)

        pw_row = QHBoxLayout()
        self._password_input = QLineEdit()
        self._password_input.setPlaceholderText("🔒  密码")
        self._password_input.setEchoMode(QLineEdit.EchoMode.Password)
        self._password_input.setMinimumHeight(48)
        self._password_input.setStyleSheet(f"""
            QLineEdit {{
                border: 1.5px solid {COLORS['border']};
                border-radius: 12px;
                padding: 10px 16px;
                font-size: 14px;
                background-color: {COLORS['surface']};
                color: {COLORS['text']};
            }}
            QLineEdit:focus {{
                border: 1.5px solid {COLORS['primary']};
                background-color: {COLORS['surface_hover']};
            }}
        """)
        pw_row.addWidget(self._password_input)

        self._toggle_pw_btn = QPushButton("👁")
        self._toggle_pw_btn.setFixedSize(48, 48)
        self._toggle_pw_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._toggle_pw_btn.setStyleSheet(f"""
            QPushButton {{
                background-color: transparent;
                color: {COLORS['text_secondary']};
                border: none;
                font-size: 18px;
                border-radius: 12px;
            }}
            QPushButton:hover {{
                background-color: {COLORS['surface_hover']};
            }}
        """)
        self._toggle_pw_btn.clicked.connect(self._toggle_password_visibility)
        pw_row.addWidget(self._toggle_pw_btn)
        card_layout.addLayout(pw_row)

        self._action_btn = QPushButton("登录")
        self._action_btn.setMinimumHeight(50)
        self._action_btn.setCursor(Qt.CursorShape.PointingHandCursor)
        self._action_btn.setStyleSheet(f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                    stop:0 {COLORS['primary']}, stop:1 {COLORS['secondary']});
                color: white;
                border: none;
                border-radius: 14px;
                font-size: 16px;
                font-weight: bold;
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                    stop:0 {COLORS['primary_dark']}, stop:1 {COLORS['secondary_dark']});
            }}
            QPushButton:disabled {{
                background: {COLORS['surface_active']};
                color: {COLORS['text_muted']};
            }}
        """)
        self._action_btn.clicked.connect(self._on_action)
        card_layout.addWidget(self._action_btn)

        self._switch_label = QLabel()
        self._switch_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._switch_label.setTextFormat(Qt.TextFormat.RichText)
        self._switch_label.setOpenExternalLinks(False)
        self._switch_label.linkActivated.connect(self._toggle_mode)
        self._switch_label.setStyleSheet("background: transparent;")
        self._update_switch_label()
        card_layout.addWidget(self._switch_label)

        self._msg_label = QLabel()
        self._msg_label.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._msg_label.setWordWrap(True)
        self._msg_label.setStyleSheet("""
            QLabel {
                background-color: transparent;
                padding: 8px;
                border-radius: 8px;
                font-size: 13px;
            }
        """)
        self._msg_label.hide()
        card_layout.addWidget(self._msg_label)

        outer.addWidget(self._card, alignment=Qt.AlignmentFlag.AlignCenter)

        self._username_input.returnPressed.connect(self._on_action)
        self._password_input.returnPressed.connect(self._on_action)
        self._email_input.returnPressed.connect(self._on_action)

    def _update_switch_label(self):
        if self._is_register_mode:
            self._switch_label.setText(
                f'<span style="color:{COLORS["text_secondary"]};">已有账号？</span>'
                f'<a href="#" style="color:{COLORS["primary"]}; text-decoration:none; font-weight:bold;">去登录</a>'
            )
        else:
            self._switch_label.setText(
                f'<span style="color:{COLORS["text_secondary"]};">没有账号？</span>'
                f'<a href="#" style="color:{COLORS["primary"]}; text-decoration:none; font-weight:bold;">注册</a>'
            )

    def _toggle_mode(self, _link):
        self._is_register_mode = not self._is_register_mode
        self._clear_message()

        if self._is_register_mode:
            self._title_label.setText("创建账号")
            self._action_btn.setText("注册")
            self._email_input.show()
        else:
            self._title_label.setText("欢迎回来")
            self._action_btn.setText("登录")
            self._email_input.hide()

        self._update_switch_label()

    def _toggle_password_visibility(self):
        if self._password_input.echoMode() == QLineEdit.EchoMode.Password:
            self._password_input.setEchoMode(QLineEdit.EchoMode.Normal)
            self._toggle_pw_btn.setText("🙈")
        else:
            self._password_input.setEchoMode(QLineEdit.EchoMode.Password)
            self._toggle_pw_btn.setText("👁")

    def _on_action(self):
        username = self._username_input.text().strip()
        password = self._password_input.text().strip()

        if not username or not password:
            self._show_message("请输入用户名和密码", is_error=True)
            return

        if self._is_register_mode:
            email = self._email_input.text().strip()
            if not email:
                self._show_message("请输入邮箱地址", is_error=True)
                return
            data = {"username": username, "password": password, "email": email}
            action = "register"
        else:
            data = {"username": username, "password": password}
            action = "login"

        self._set_loading(True)
        base = self.config.get_api_base_url()
        self._api_thread = _ApiThread(action, data, base)
        self._api_thread.finished.connect(self._on_api_result)
        self._api_thread.start()

    def _on_api_result(self, result: dict):
        self._set_loading(False)
        code = result.get("code", -1)
        msg = result.get("message", "未知错误")

        if self._is_register_mode:
            if code == 200:
                self._show_message("注册成功！请登录", is_error=False)
                QTimer.singleShot(1200, self._toggle_mode)
                self.register_success.emit()
            else:
                self._show_message(msg, is_error=True)
        else:
            if code == 200 and result.get("data"):
                uid = result["data"]["user_id"]
                uname = result["data"]["username"]
                self.config.set_user_id(str(uid))
                self.config.set_username(uname)
                self.config.sync()
                self._show_message("登录成功！", is_error=False)
                self.login_success.emit(uid, uname)
            else:
                self._show_message(msg, is_error=True)

    def _show_message(self, text: str, is_error: bool = False):
        if is_error:
            self._msg_label.setStyleSheet(f"""
                QLabel {{
                    background-color: rgba(239, 68, 68, 0.1);
                    color: {COLORS["error"]};
                    padding: 10px 16px;
                    border-radius: 10px;
                    font-size: 13px;
                    border: 1px solid rgba(239, 68, 68, 0.2);
                }}
            """)
        else:
            self._msg_label.setStyleSheet(f"""
                QLabel {{
                    background-color: rgba(16, 185, 129, 0.1);
                    color: {COLORS["success"]};
                    padding: 10px 16px;
                    border-radius: 10px;
                    font-size: 13px;
                    border: 1px solid rgba(16, 185, 129, 0.2);
                }}
            """)
        self._msg_label.setText(text)
        self._msg_label.show()
        QTimer.singleShot(4000, self._msg_label.hide)

    def _clear_message(self):
        self._msg_label.hide()
        self._msg_label.setText("")

    def _set_loading(self, loading: bool):
        self._action_btn.setEnabled(not loading)
        self._action_btn.setText("请稍候..." if loading else ("注册" if self._is_register_mode else "登录"))
