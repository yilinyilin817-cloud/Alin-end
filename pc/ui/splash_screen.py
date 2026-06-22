"""ALin Splash Screen v2.0

Redesigned with:
- Smooth gradient animation
- Logo scale-in effect
- Subtitle fade-in
- Loading dots animation
- Modern color palette
"""

import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from PyQt6.QtWidgets import QWidget, QVBoxLayout, QLabel
from PyQt6.QtCore import Qt, QTimer, pyqtSignal, QPropertyAnimation, QEasingCurve, QRect
from PyQt6.QtGui import QFont, QColor, QPainter, QLinearGradient, QBrush, QPixmap
from ui.styles import COLORS


class SplashScreen(QWidget):
    finished = pyqtSignal()

    def __init__(self, bg_image_path: str | None = None, parent=None):
        super().__init__(parent)
        self.setWindowFlags(
            Qt.WindowType.FramelessWindowHint | Qt.WindowType.WindowStaysOnTopHint
        )
        self.setAttribute(Qt.WidgetAttribute.WA_TranslucentBackground, False)
        self.setFixedSize(520, 400)

        self._angle = 0
        self._bg_image_path = bg_image_path
        self._bg_pixmap = None
        if bg_image_path and os.path.isfile(bg_image_path):
            self._bg_pixmap = QPixmap(bg_image_path)

        self._init_ui()
        self._start_animations()

    def _init_ui(self):
        layout = QVBoxLayout(self)
        layout.setContentsMargins(40, 80, 40, 80)
        layout.setAlignment(Qt.AlignmentFlag.AlignCenter)

        # Logo with better styling
        self._logo = QLabel("ALin")
        self._logo.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._logo.setFont(QFont("Segoe UI Variable", 56, QFont.Weight.Bold))
        self._logo.setStyleSheet("color: #FFFFFF; background: transparent;")
        layout.addWidget(self._logo)

        layout.addSpacing(12)

        # Subtitle
        self._subtitle = QLabel("AI 智能伴侣")
        self._subtitle.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._subtitle.setFont(QFont("Segoe UI Variable", 18, QFont.Weight.Normal))
        self._subtitle.setStyleSheet(
            "color: rgba(255, 255, 255, 0); background: transparent;"
        )
        layout.addWidget(self._subtitle)

        layout.addStretch()

        # Loading dots
        self._dots = QLabel("")
        self._dots.setAlignment(Qt.AlignmentFlag.AlignCenter)
        self._dots.setFont(QFont("Segoe UI Variable", 14))
        self._dots.setStyleSheet("color: rgba(255,255,255,0.7); background: transparent;")
        layout.addWidget(self._dots)

    def _start_animations(self):
        # Gradient rotation
        self._gradient_timer = QTimer(self)
        self._gradient_timer.timeout.connect(self._tick_gradient)
        self._gradient_timer.start(30)

        # Logo scale-in animation
        geo = self._logo.geometry()
        center = geo.center()
        start_rect = QRect(center.x() - 20, center.y() - 20, 40, 40)
        self._logo.setGeometry(start_rect)
        self._logo_anim = QPropertyAnimation(self._logo, b"geometry")
        self._logo_anim.setDuration(1000)
        self._logo_anim.setStartValue(start_rect)
        self._logo_anim.setEndValue(geo)
        self._logo_anim.setEasingCurve(QEasingCurve.Type.OutBack)
        self._logo_anim.start(QPropertyAnimation.DeletionPolicy.DeleteWhenStopped)

        # Subtitle fade-in
        QTimer.singleShot(500, self._fade_in_subtitle)

        # Loading dots
        self._dots_tick = 0
        self._dots_timer = QTimer(self)
        self._dots_timer.timeout.connect(self._tick_dots)
        self._dots_timer.start(400)

        # Auto dismiss
        QTimer.singleShot(2500, self._dismiss)

    def _tick_gradient(self):
        self._angle = (self._angle + 1.2) % 360
        self.update()

    def _fade_in_subtitle(self):
        self._sub_anim = QPropertyAnimation(self._subtitle, b"styleSheet")
        self._sub_anim.setDuration(800)
        self._sub_anim.setStartValue(
            "color: rgba(255, 255, 255, 0); background: transparent;"
        )
        self._sub_anim.setEndValue(
            "color: rgba(255, 255, 255, 220); background: transparent;"
        )
        self._sub_anim.start(QPropertyAnimation.DeletionPolicy.DeleteWhenStopped)

    def _tick_dots(self):
        self._dots_tick += 1
        count = self._dots_tick % 4
        self._dots.setText("加载中" + "." * count)

    def _dismiss(self):
        self._gradient_timer.stop()
        self._dots_timer.stop()
        self.finished.emit()
        self.close()

    def paintEvent(self, event):
        painter = QPainter(self)
        painter.setRenderHint(QPainter.RenderHint.Antialiasing)

        import math

        rad = math.radians(self._angle)
        cx, cy = self.width() / 2, self.height() / 2
        length = max(self.width(), self.height())
        x_off = math.cos(rad) * length
        y_off = math.sin(rad) * length

        # v2.0: Updated gradient colors
        c1 = QColor(COLORS["primary"])
        c2 = QColor(COLORS["secondary"])
        c3 = QColor(COLORS["accent"])

        gradient = QLinearGradient(cx - x_off, cy - y_off, cx + x_off, cy + y_off)
        gradient.setColorAt(0.0, c1)
        gradient.setColorAt(0.5, c2)
        gradient.setColorAt(1.0, c3)

        painter.fillRect(self.rect(), QBrush(gradient))

        if self._bg_pixmap:
            painter.setOpacity(0.25)
            scaled = self._bg_pixmap.scaled(
                self.size(),
                Qt.AspectRatioMode.KeepAspectRatioByExpanding,
                Qt.TransformationMode.SmoothTransformation,
            )
            x = (self.width() - scaled.width()) // 2
            y = (self.height() - scaled.height()) // 2
            painter.drawPixmap(x, y, scaled)
            painter.setOpacity(1.0)

        painter.end()


if __name__ == "__main__":
    from PyQt6.QtWidgets import QApplication

    app = QApplication(sys.argv)
    splash = SplashScreen()
    splash.finished.connect(lambda: print("Splash finished"))
    splash.show()
    sys.exit(app.exec())
