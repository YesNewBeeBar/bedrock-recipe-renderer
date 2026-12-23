"""外观模式：跟随系统 / 浅色 / 深色。

配置写 ``appearance``（``system`` / ``light`` / ``dark``）。
早期版本只存 ``theme``（``dark`` / ``light``），读到旧配置时迁成固定外观，
不把用户已经做过的选择改回跟随系统。
"""
from __future__ import annotations

from qfluentwidgets import Theme, setTheme

import gui_theme

APPEARANCE_MODES = ("system", "light", "dark")
APPEARANCE_LABELS = {"system": "跟随系统", "light": "浅色", "dark": "深色"}


def normalize(cfg: dict) -> str:
    mode = cfg.get("appearance")
    if mode in APPEARANCE_MODES:
        return mode
    legacy = cfg.get("theme")
    if legacy in ("dark", "light"):
        return legacy
    return "system"


def system_is_dark() -> bool:
    return bool(gui_theme.system_is_dark())


def resolve_dark(mode: str) -> bool:
    if mode == "dark":
        return True
    if mode == "light":
        return False
    return system_is_dark()


def apply(mode: str) -> bool:
    """把模式应用到整个 Qt 应用；返回实际是否为深色。"""
    dark = resolve_dark(mode)
    setTheme(Theme.DARK if dark else Theme.LIGHT)
    return dark
