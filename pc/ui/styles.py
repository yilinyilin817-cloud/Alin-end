"""ALin PC UI Design System v2.0

Aesthetic: "Soft Glass Neo-Brutalism"
- Deep night sky blue base with neon coral/mint accents
- Frosted glass cards with subtle shadows
- Bold geometric shapes with generous rounded corners
- Dynamic gradient backgrounds with floating particles
- Pulse animations for status indicators
- Expanded sidebar (220px) with icon+text navigation

Typography: Segoe UI Variable + Cascadia Code
"""

from typing import Optional
from PyQt6.QtWidgets import QGraphicsDropShadowEffect, QWidget
from PyQt6.QtCore import QPropertyAnimation, QEasingCurve
from PyQt6.QtGui import QColor


# ============================================================
# Design Tokens
# ============================================================

COLORS = {
    # Primary palette - Deep indigo to violet
    "primary": "#818CF8",
    "primary_dark": "#6366F1",
    "primary_light": "#A5B4FC",
    "secondary": "#A78BFA",
    "secondary_dark": "#8B5CF6",

    # Accent colors - Neon coral & mint
    "accent": "#F472B6",
    "accent_coral": "#FB7185",
    "accent_mint": "#34D399",
    "accent_amber": "#FBBF24",

    # Background surfaces
    "bg": "#0F172A",
    "bg_elevated": "#1E293B",
    "surface": "#1E293B",
    "surface_hover": "#334155",
    "surface_active": "#475569",

    # Text
    "text": "#F8FAFC",
    "text_secondary": "#94A3B8",
    "text_muted": "#64748B",

    # Semantic
    "success": "#34D399",
    "warning": "#FBBF24",
    "error": "#F87171",
    "info": "#60A5FA",

    # Borders
    "border": "#334155",
    "border_light": "#475569",

    # Glass effect
    "glass_bg": "rgba(30, 41, 59, 0.7)",
    "glass_border": "rgba(148, 163, 184, 0.1)",

    # VIP tiers
    "vip_gold": "#FBBF24",
    "vip_silver": "#94A3B8",
    "vip_platinum": "#E2E8F0",
    "vip_diamond": "#67E8F9",
    "vip_black": "#0F172A",
}

LIGHT_COLORS = {
    "primary": "#6366F1",
    "primary_dark": "#4F46E5",
    "primary_light": "#818CF8",
    "secondary": "#8B5CF6",
    "secondary_dark": "#7C3AED",
    "accent": "#EC4899",
    "accent_coral": "#F43F5E",
    "accent_mint": "#10B981",
    "accent_amber": "#F59E0B",
    "bg": "#F8FAFC",
    "bg_elevated": "#FFFFFF",
    "surface": "#FFFFFF",
    "surface_hover": "#F1F5F9",
    "surface_active": "#E2E8F0",
    "text": "#0F172A",
    "text_secondary": "#64748B",
    "text_muted": "#94A3B8",
    "success": "#10B981",
    "warning": "#F59E0B",
    "error": "#EF4444",
    "info": "#3B82F6",
    "border": "#E2E8F0",
    "border_light": "#CBD5E1",
    "glass_bg": "rgba(255, 255, 255, 0.8)",
    "glass_border": "rgba(148, 163, 184, 0.2)",
}

VIP_THEMES = {
    0: {"name": "默认", "colors": ["#818CF8", "#A78BFA"]},
    1: {"name": "银卡", "colors": ["#94A3B8", "#64748B"]},
    2: {"name": "金卡", "colors": ["#FBBF24", "#F59E0B"]},
    3: {"name": "白金", "colors": ["#E2E8F0", "#94A3B8"]},
    4: {"name": "钻石", "colors": ["#67E8F9", "#22D3EE"]},
    5: {"name": "黑金", "colors": ["#0F172A", "#FBBF24"]},
}


# ============================================================
# Typography
# ============================================================

FONT_FAMILY = '"Segoe UI Variable", "Segoe UI", "Microsoft YaHei UI", sans-serif'
FONT_FAMILY_CODE = '"Cascadia Code", "JetBrains Mono", "Fira Code", monospace'
FONT_SIZE_XS = "11px"
FONT_SIZE_SM = "12px"
FONT_SIZE_BASE = "14px"
FONT_SIZE_LG = "16px"
FONT_SIZE_XL = "20px"
FONT_SIZE_2XL = "24px"
FONT_SIZE_3XL = "32px"


# ============================================================
# Spacing & Radius
# ============================================================

SPACING_XS = "4px"
SPACING_SM = "8px"
SPACING_BASE = "12px"
SPACING_LG = "16px"
SPACING_XL = "24px"
SPACING_2XL = "32px"

RADIUS_SM = "8px"
RADIUS_BASE = "12px"
RADIUS_LG = "16px"
RADIUS_XL = "20px"
RADIUS_2XL = "24px"
RADIUS_FULL = "9999px"


# ============================================================
# Shadows
# ============================================================

SHADOW_SM = "0 1px 2px rgba(0, 0, 0, 0.05)"
SHADOW_BASE = "0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -2px rgba(0, 0, 0, 0.1)"
SHADOW_LG = "0 10px 15px -3px rgba(0, 0, 0, 0.1), 0 4px 6px -4px rgba(0, 0, 0, 0.1)"
SHADOW_XL = "0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 8px 10px -6px rgba(0, 0, 0, 0.1)"
SHADOW_GLOW = "0 0 20px rgba(129, 140, 248, 0.3)"
SHADOW_GLOW_ACCENT = "0 0 20px rgba(244, 114, 182, 0.3)"


# ============================================================
# Global Stylesheet
# ============================================================

def _build_global_styles(C: dict) -> str:
    return f"""
/* === Base === */
QMainWindow {{
    background-color: {C["bg"]};
}}

QWidget {{
    font-family: {FONT_FAMILY};
    font-size: {FONT_SIZE_BASE};
    color: {C["text"]};
    background-color: transparent;
}}

/* === Buttons === */
QPushButton {{
    background-color: {C["primary"]};
    color: #FFFFFF;
    border: none;
    border-radius: {RADIUS_BASE};
    padding: {SPACING_BASE} {SPACING_XL};
    font-size: {FONT_SIZE_BASE};
    font-weight: 600;
    font-family: {FONT_FAMILY};
}}

QPushButton:hover {{
    background-color: {C["primary_dark"]};
}}

QPushButton:pressed {{
    background-color: {C["primary_dark"]};
    padding-top: {SPACING_LG};
    padding-bottom: 10px;
}}

QPushButton:disabled {{
    background-color: {C["surface_active"]};
    color: {C["text_muted"]};
}}

/* === Text Inputs === */
QLineEdit {{
    border: 1.5px solid {C["border"]};
    border-radius: {RADIUS_BASE};
    padding: {SPACING_BASE} {SPACING_LG};
    font-size: {FONT_SIZE_BASE};
    background-color: {C["surface"]};
    color: {C["text"]};
    font-family: {FONT_FAMILY};
    selection-background-color: {C["primary"]};
    selection-color: #FFFFFF;
}}

QLineEdit:focus {{
    border: 1.5px solid {C["primary"]};
    background-color: {C["surface_hover"]};
}}

QLineEdit::placeholder {{
    color: {C["text_muted"]};
}}

QLineEdit:hover {{
    border: 1.5px solid {C["border_light"]};
}}

QTextEdit {{
    border: 1.5px solid {C["border"]};
    border-radius: {RADIUS_BASE};
    padding: {SPACING_BASE} {SPACING_LG};
    font-size: {FONT_SIZE_BASE};
    background-color: {C["surface"]};
    color: {C["text"]};
    font-family: {FONT_FAMILY};
    selection-background-color: {C["primary"]};
    selection-color: #FFFFFF;
}}

QTextEdit:focus {{
    border: 1.5px solid {C["primary"]};
    background-color: {C["surface_hover"]};
}}

QTextEdit:hover {{
    border: 1.5px solid {C["border_light"]};
}}

/* === Scroll Areas === */
QScrollArea {{
    border: none;
    background-color: transparent;
}}

QScrollBar:vertical {{
    background: transparent;
    width: 6px;
    margin: 0;
    border-radius: 3px;
}}

QScrollBar::handle:vertical {{
    background: {C["surface_active"]};
    min-height: 30px;
    border-radius: 3px;
}}

QScrollBar::handle:vertical:hover {{
    background: {C["text_muted"]};
}}

QScrollBar::add-line:vertical,
QScrollBar::sub-line:vertical,
QScrollBar::add-page:vertical,
QScrollBar::sub-page:vertical {{
    background: transparent;
    height: 0;
}}

QScrollBar:horizontal {{
    background: transparent;
    height: 6px;
    margin: 0;
    border-radius: 3px;
}}

QScrollBar::handle:horizontal {{
    background: {C["surface_active"]};
    min-width: 30px;
    border-radius: 3px;
}}

QScrollBar::handle:horizontal:hover {{
    background: {C["text_muted"]};
}}

QScrollBar::add-line:horizontal,
QScrollBar::sub-line:horizontal,
QScrollBar::add-page:horizontal,
QScrollBar::sub-page:horizontal {{
    background: transparent;
    width: 0;
}}

/* === Labels === */
QLabel {{
    background-color: transparent;
    color: {C["text"]};
    font-family: {FONT_FAMILY};
}}

QLabel[wordWrap="true"] {{
    line-height: 150%;
    padding: 2px;
}}

/* === Frames === */
QFrame[frameShape="4"] {{
    color: {C["border"]};
    max-height: 1px;
}}

/* === ComboBox === */
QComboBox {{
    border: 1.5px solid {C["border"]};
    border-radius: {RADIUS_BASE};
    padding: {SPACING_SM} {SPACING_LG};
    font-size: {FONT_SIZE_BASE};
    background-color: {C["surface"]};
    color: {C["text"]};
    font-family: {FONT_FAMILY};
}}

QComboBox:focus {{
    border: 1.5px solid {C["primary"]};
}}

QComboBox:hover {{
    border: 1.5px solid {C["border_light"]};
}}

QComboBox::drop-down {{
    border: none;
    width: 30px;
}}

QComboBox::down-arrow {{
    image: none;
    border-left: 5px solid transparent;
    border-right: 5px solid transparent;
    border-top: 6px solid {C["text_secondary"]};
    margin-right: 10px;
}}

QComboBox QAbstractItemView {{
    background-color: {C["surface"]};
    border: 1px solid {C["border"]};
    border-radius: {RADIUS_SM};
    selection-background-color: {C["primary"]};
    selection-color: #FFFFFF;
    padding: {SPACING_XS};
    font-family: {FONT_FAMILY};
}}

/* === SpinBox === */
QSpinBox {{
    border: 1.5px solid {C["border"]};
    border-radius: {RADIUS_BASE};
    padding: {SPACING_SM} {SPACING_LG};
    font-size: {FONT_SIZE_BASE};
    background-color: {C["surface"]};
    color: {C["text"]};
    font-family: {FONT_FAMILY};
}}

QSpinBox:focus {{
    border: 1.5px solid {C["primary"]};
}}

/* === Tabs === */
QTabWidget::pane {{
    border: none;
    background-color: {C["surface"]};
    border-radius: {RADIUS_LG};
}}

QTabBar::tab {{
    background-color: transparent;
    color: {C["text_secondary"]};
    padding: {SPACING_BASE} {SPACING_XL};
    font-size: {FONT_SIZE_BASE};
    font-weight: 600;
    border-bottom: 2px solid transparent;
    margin-right: {SPACING_XS};
    font-family: {FONT_FAMILY};
}}

QTabBar::tab:selected {{
    color: {C["primary"]};
    border-bottom: 2px solid {C["primary"]};
}}

QTabBar::tab:hover {{
    color: {C["primary_light"]};
}}

/* === Progress Bar === */
QProgressBar {{
    border: none;
    border-radius: {RADIUS_SM};
    background-color: {C["surface_active"]};
    text-align: center;
    font-size: {FONT_SIZE_SM};
    color: {C["text"]};
    height: 8px;
    font-family: {FONT_FAMILY};
}}

QProgressBar::chunk {{
    border-radius: {RADIUS_SM};
    background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
        stop:0 {C["primary"]}, stop:1 {C["secondary"]});
}}

/* === Slider === */
QSlider::groove:horizontal {{
    border: none;
    height: 6px;
    background: {C["surface_active"]};
    border-radius: 3px;
}}

QSlider::handle:horizontal {{
    background: {C["primary"]};
    border: none;
    width: 16px;
    height: 16px;
    margin: -5px 0;
    border-radius: 8px;
}}

QSlider::handle:horizontal:hover {{
    background: {C["primary_light"]};
}}

QSlider::sub-page:horizontal {{
    background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
        stop:0 {C["primary"]}, stop:1 {C["secondary"]});
    border-radius: 3px;
}}

/* === CheckBox === */
QCheckBox {{
    spacing: {SPACING_SM};
    font-size: {FONT_SIZE_BASE};
    color: {C["text"]};
    font-family: {FONT_FAMILY};
}}

QCheckBox::indicator {{
    width: 18px;
    height: 18px;
    border: 1.5px solid {C["border_light"]};
    border-radius: 5px;
    background-color: {C["surface"]};
}}

QCheckBox::indicator:checked {{
    background-color: {C["primary"]};
    border-color: {C["primary"]};
}}

/* === MessageBox === */
QMessageBox {{
    background-color: {C["surface"]};
}}

QMessageBox QLabel {{
    color: {C["text"]};
    font-size: {FONT_SIZE_BASE};
    font-family: {FONT_FAMILY};
}}

QMessageBox QPushButton {{
    min-width: 80px;
}}

/* === ToolTip === */
QToolTip {{
    background-color: {C["bg_elevated"]};
    color: {C["text"]};
    border: 1px solid {C["border"]};
    border-radius: {RADIUS_SM};
    padding: 6px 12px;
    font-size: {FONT_SIZE_SM};
    font-family: {FONT_FAMILY};
}}

/* === Menu === */
QMenu {{
    background-color: {C["surface"]};
    border: 1px solid {C["border"]};
    border-radius: {RADIUS_BASE};
    padding: 6px;
}}

QMenu::item {{
    padding: 8px 28px 8px 16px;
    border-radius: {RADIUS_SM};
    color: {C["text"]};
    font-family: {FONT_FAMILY};
}}

QMenu::item:selected {{
    background-color: rgba(129, 140, 248, 0.15);
    color: {C["primary"]};
}}

QMenu::item:disabled {{
    color: {C["text_muted"]};
}}

QMenu::separator {{
    height: 1px;
    background-color: {C["border"]};
    margin: 4px 8px;
}}

/* === StackedWidget === */
QStackedWidget {{
    background-color: {C["bg"]};
}}
"""


GLOBAL_STYLES = _build_global_styles(COLORS)


def get_dark_global_styles() -> str:
    return _build_global_styles(COLORS)


def get_light_global_styles() -> str:
    return _build_global_styles(LIGHT_COLORS)


# ============================================================
# Dark Mode Toggle
# ============================================================

_is_dark_mode = True  # Dark mode is default


def toggle_dark_mode(is_dark: bool) -> str:
    global _is_dark_mode
    _is_dark_mode = is_dark
    if is_dark:
        return get_dark_global_styles()
    return get_light_global_styles()


def is_dark_mode() -> bool:
    return _is_dark_mode


# ============================================================
# Utility Functions
# ============================================================

def add_shadow(
    widget: QWidget,
    blur: int = 20,
    offset_y: int = 4,
    alpha: int = 40,
) -> QGraphicsDropShadowEffect:
    shadow = QGraphicsDropShadowEffect(widget)
    shadow.setBlurRadius(blur)
    shadow.setXOffset(0)
    shadow.setYOffset(offset_y)
    shadow.setColor(QColor(0, 0, 0, alpha))
    widget.setGraphicsEffect(shadow)
    return shadow


def get_glass_style(opacity: float = 0.7, blur: int = 16) -> str:
    a = int(opacity * 255)
    C = COLORS if is_dark_mode() else LIGHT_COLORS
    return f"""
        background-color: rgba({int(C["surface"].lstrip("#")[0:2], 16)},
                              {int(C["surface"].lstrip("#")[2:4], 16)},
                              {int(C["surface"].lstrip("#")[4:6], 16)}, {a});
        border: 1px solid {C["glass_border"]};
        border-radius: {RADIUS_LG}px;
    """


def get_gradient_button_style(
    color1: Optional[str] = None,
    color2: Optional[str] = None,
    radius: int = 14,
) -> str:
    C = COLORS if is_dark_mode() else LIGHT_COLORS
    c1 = color1 or C["primary"]
    c2 = color2 or C["secondary"]
    return f"""
        QPushButton {{
            background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                stop:0 {c1}, stop:1 {c2});
            color: white;
            border: none;
            border-radius: {radius}px;
            padding: {SPACING_BASE} {SPACING_XL};
            font-size: {FONT_SIZE_BASE};
            font-weight: 600;
            font-family: {FONT_FAMILY};
        }}
        QPushButton:hover {{
            background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
                stop:0 {c2}, stop:1 {c1});
        }}
        QPushButton:pressed {{
            padding-top: {SPACING_LG};
            padding-bottom: 10px;
        }}
        QPushButton:disabled {{
            background: {C["surface_active"]};
            color: {C["text_muted"]};
        }}
    """


def get_vip_gradient(level: int) -> str:
    theme = VIP_THEMES.get(level, VIP_THEMES[0])
    c1, c2 = theme["colors"]
    return (
        f"qlineargradient(x1:0, y1:0, x2:1, y2:1, "
        f"stop:0 {c1}, stop:1 {c2})"
    )


# ============================================================
# Bubble Styles (Chat)
# ============================================================

BUBBLE_STYLES = {
    "default": {
        "user_bg": ("#818CF8", "#A78BFA"),
        "ai_bg": ("#1E293B", "#334155"),
        "user_fg": "#FFFFFF",
        "ai_fg": "#F8FAFC",
    },
    "mint": {
        "user_bg": ("#34D399", "#10B981"),
        "ai_bg": ("#064E3B", "#065F46"),
        "user_fg": "#FFFFFF",
        "ai_fg": "#A7F3D0",
    },
    "pinkblue": {
        "user_bg": ("#F472B6", "#FB7185"),
        "ai_bg": ("#4C1D95", "#5B21B6"),
        "user_fg": "#FFFFFF",
        "ai_fg": "#FBCFE8",
    },
    "cyber": {
        "user_bg": ("#22D3EE", "#06B6D4"),
        "ai_bg": ("#0C0A09", "#1C1917"),
        "user_fg": "#0C0A09",
        "ai_fg": "#A5F3FC",
    },
    "blackgold": {
        "user_bg": ("#FBBF24", "#F59E0B"),
        "ai_bg": ("#0F172A", "#1E293B"),
        "user_fg": "#0F172A",
        "ai_fg": "#FBBF24",
    },
    "lavender": {
        "user_bg": ("#A78BFA", "#C084FC"),
        "ai_bg": ("#2E1065", "#4C1D95"),
        "user_fg": "#FFFFFF",
        "ai_fg": "#DDD6FE",
    },
    "aurora": {
        "user_bg": ("#818CF8", "#22D3EE"),
        "ai_bg": ("#0C0A09", "#1C1917"),
        "user_fg": "#FFFFFF",
        "ai_fg": "#A5B4FC",
    },
}


def get_bubble_style(is_user: bool, style: str = "default") -> str:
    cfg = BUBBLE_STYLES.get(style, BUBBLE_STYLES["default"])
    if is_user:
        bg = cfg["user_bg"]
        fg = cfg["user_fg"]
        align = "border-bottom-right-radius: 4px;"
    else:
        bg = cfg["ai_bg"]
        fg = cfg["ai_fg"]
        align = "border-bottom-left-radius: 4px;"
    c1, c2 = bg
    return f"""
        background: qlineargradient(x1:0, y1:0, x2:1, y2:1,
            stop:0 {c1}, stop:1 {c2});
        color: {fg};
        border-radius: {RADIUS_LG}px;
        {align}
        padding: {SPACING_BASE} {SPACING_LG};
        font-size: {FONT_SIZE_BASE};
    """


# ============================================================
# Sidebar Styles
# ============================================================

def get_sidebar_style(selected: bool = False) -> str:
    dark = is_dark_mode()
    C = COLORS if dark else LIGHT_COLORS

    if selected:
        return f"""
            QPushButton {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0,
                    stop:0 rgba(129, 140, 248, 0.25), stop:1 rgba(167, 139, 250, 0.15));
                color: {C["primary"]};
                border: none;
                border-radius: {RADIUS_BASE}px;
                padding: {SPACING_BASE} {SPACING_LG};
                font-size: {FONT_SIZE_SM};
                font-weight: 600;
                text-align: left;
                font-family: {FONT_FAMILY};
            }}
        """

    return f"""
        QPushButton {{
            background-color: transparent;
            color: {C["text_secondary"]};
            border: none;
            border-radius: {RADIUS_BASE}px;
            padding: {SPACING_BASE} {SPACING_LG};
            font-size: {FONT_SIZE_SM};
            text-align: left;
            font-family: {FONT_FAMILY};
        }}
        QPushButton:hover {{
            background-color: rgba(129, 140, 248, 0.1);
            color: {C["primary_light"]};
        }}
    """


# ============================================================
# Card Styles
# ============================================================

def get_card_style() -> str:
    C = COLORS if is_dark_mode() else LIGHT_COLORS
    return f"""
        QFrame {{
            background-color: {C["surface"]};
            border: 1px solid {C["border"]};
            border-radius: {RADIUS_LG}px;
            padding: {SPACING_LG};
        }}
        QFrame:hover {{
            border: 1px solid {C["border_light"]};
        }}
    """


def get_card_style_elevated() -> str:
    C = COLORS if is_dark_mode() else LIGHT_COLORS
    return f"""
        QFrame {{
            background-color: {C["surface"]};
            border: 1px solid {C["border"]};
            border-radius: {RADIUS_XL}px;
            padding: {SPACING_XL};
        }}
    """


# ============================================================
# Custom Themes
# ============================================================

CUSTOM_THEMES = {
    "默认": {
        "primary": "#818CF8",
        "secondary": "#A78BFA",
        "accent": "#F472B6",
        "vip_required": 0,
    },
    "薄荷绿": {
        "primary": "#34D399",
        "secondary": "#10B981",
        "accent": "#6EE7B7",
        "vip_required": 1,
    },
    "粉蓝流光": {
        "primary": "#F472B6",
        "secondary": "#A78BFA",
        "accent": "#FBCFE8",
        "vip_required": 1,
    },
    "赛博霓虹": {
        "primary": "#22D3EE",
        "secondary": "#06B6D4",
        "accent": "#A5F3FC",
        "vip_required": 2,
    },
    "黑金尊享": {
        "primary": "#FBBF24",
        "secondary": "#F59E0B",
        "accent": "#FDE68A",
        "vip_required": 3,
    },
    "薰衣草紫": {
        "primary": "#A78BFA",
        "secondary": "#8B5CF6",
        "accent": "#DDD6FE",
        "vip_required": 2,
    },
    "极光绿": {
        "primary": "#10B981",
        "secondary": "#059669",
        "accent": "#6EE7B7",
        "vip_required": 3,
    },
}
