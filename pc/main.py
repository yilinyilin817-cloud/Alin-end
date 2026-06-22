import sys
import os

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from PyQt6.QtWidgets import QApplication
from PyQt6.QtCore import Qt
from PyQt6.QtGui import QFont

from security.protector import Protector


def _init_security():
    protector = Protector()
    protector.configure(
        enabled=True,
        strict_mode=False,
        monitor_interval=3.0,
    )

    if not protector.startup_check():
        sys.exit(1)

    protector.start_background_monitoring()
    return protector


def main():
    protector = _init_security()

    from ui.main_window import MainWindow
    from ui.splash_screen import SplashScreen
    from ui.styles import GLOBAL_STYLES, FONT_FAMILY

    QApplication.setHighDpiScaleFactorRoundingPolicy(
        Qt.HighDpiScaleFactorRoundingPolicy.PassThrough
    )
    app = QApplication(sys.argv)
    app.setApplicationName("ALin")
    app.setOrganizationName("ALin")

    # v2.0: Use new design system font
    font = QFont("Segoe UI Variable", 10)
    font.setStyleStrategy(QFont.StyleStrategy.PreferAntialias)
    app.setFont(font)

    app.setStyleSheet(GLOBAL_STYLES)

    window = MainWindow()

    splash = SplashScreen()
    splash.finished.connect(window.show)
    splash.show()

    sys.exit(app.exec())


if __name__ == "__main__":
    main()
