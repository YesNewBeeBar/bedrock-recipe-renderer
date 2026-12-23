"""桌面端启动入口：设置高 DPI、主题色、铺首次缓存，然后打开主窗口。"""
from __future__ import annotations

import sys

from PySide6.QtCore import Qt
from PySide6.QtWidgets import QApplication
from qfluentwidgets import setThemeColor

from fluent_ui import APP_VERSION, theme
from fluent_ui.controller import AppController
from fluent_ui.window import MainWindow
from mcrender_app import seed_caches


def main(argv=None) -> int:
    QApplication.setHighDpiScaleFactorRoundingPolicy(
        Qt.HighDpiScaleFactorRoundingPolicy.PassThrough)
    app = QApplication(argv if argv is not None else sys.argv)
    app.setApplicationName("合成表生成器")
    setThemeColor("#0067C0")
    try:
        seed_caches()            # 首次运行把内置缓存铺到数据目录（与旧界面一致）
    except Exception:
        pass

    controller = AppController()
    theme.apply(controller.appearance())
    window = MainWindow(controller)
    window.show()
    return app.exec()


__all__ = ["APP_VERSION", "main"]
