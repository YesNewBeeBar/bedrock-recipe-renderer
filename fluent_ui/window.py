"""主窗口：左侧页面栏（主页 / 设置 / 关于）+ 右侧内容区。"""
from __future__ import annotations

import os

from PySide6.QtCore import QTimer, Qt
from PySide6.QtGui import QIcon
from PySide6.QtWidgets import QApplication

from qfluentwidgets import FluentIcon as FIF, FluentWindow, NavigationItemPosition, isDarkTheme

from fluent_ui import APP_VERSION, theme
from fluent_ui.controller import AppController
from fluent_ui.pages.about import AboutPage
from fluent_ui.pages.home import HomePage
from fluent_ui.pages.settings import SettingsPage
from mcrender_app import icon_path


class MainWindow(FluentWindow):
    def __init__(self, controller: AppController):
        super().__init__()
        self.controller = controller
        self.setObjectName("mainWindow")
        self.setWindowTitle(f"合成表生成器 v{APP_VERSION}")
        self.resize(1080, 840)
        self.setMinimumSize(940, 660)

        ip = icon_path()
        if ip and os.path.isfile(ip):
            self.setWindowIcon(QIcon(ip))

        self.home_page = HomePage(controller, self)
        self.settings_page = SettingsPage(controller, self)
        self.about_page = AboutPage(controller, self)

        self.addSubInterface(self.home_page, FIF.HOME, "主页", NavigationItemPosition.TOP)
        self.addSubInterface(self.settings_page, FIF.SETTING, "设置", NavigationItemPosition.TOP)
        self.addSubInterface(self.about_page, FIF.INFO, "关于", NavigationItemPosition.BOTTOM)

        try:
            self.navigationInterface.setExpandWidth(220)
            self.navigationInterface.setMinimumExpandWidth(1100)
        except Exception:
            pass
        try:
            self.setMicaEffectEnabled(True)
        except Exception:
            pass

        # 拖到窗口任意位置都能出图
        self.setAcceptDrops(True)

        # 跟随系统：定时看系统深色模式是否变了
        self._theme_timer = QTimer(self)
        self._theme_timer.timeout.connect(self._poll_system_theme)
        self._theme_timer.start(1500)

        QTimer.singleShot(1500, lambda: controller.check_update(True))

    # ------------------------------------------------------------------ 系统主题
    def _poll_system_theme(self) -> None:
        mode = self.controller.appearance()
        if mode != "system":
            return
        want_dark = theme.system_is_dark()
        if want_dark != isDarkTheme():
            theme.apply("system")
            self.update()

    # ------------------------------------------------------------------ 拖放
    def dragEnterEvent(self, event):
        if event.mimeData().hasUrls():
            event.acceptProposedAction()

    def dropEvent(self, event):
        paths = [u.toLocalFile() for u in event.mimeData().urls() if u.isLocalFile()]
        if paths:
            event.acceptProposedAction()
            self.switchTo(self.home_page)
            self.controller.start(paths)
