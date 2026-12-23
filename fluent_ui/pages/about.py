"""关于页：应用信息、检查更新、GitHub 仓库链接、开源软件许可。"""
from __future__ import annotations

import os

from PySide6.QtCore import Qt, QTimer, QUrl, Signal
from PySide6.QtGui import QDesktopServices, QPixmap
from PySide6.QtWidgets import (
    QApplication, QHBoxLayout, QLabel, QVBoxLayout, QWidget,
)

from qfluentwidgets import (
    CaptionLabel, CardWidget, FluentIcon as FIF, PrimaryPushButton,
    PushButton, ScrollArea, StrongBodyLabel, TextEdit, TitleLabel, ToolButton,
)

from fluent_ui import APP_VERSION
from fluent_ui.controller import GITHUB_URL
from fluent_ui.widgets import toast
from mcrender_app import icon_path

LICENSE_TEXT = """MIT License

Copyright (c) 2026 NewBee

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
"""


class _ClickableRow(QWidget):
    clicked = Signal()

    def mouseReleaseEvent(self, event):
        super().mouseReleaseEvent(event)
        if event.button() == Qt.LeftButton:
            self.clicked.emit()


class AboutPage(QWidget):
    def __init__(self, controller, parent=None):
        super().__init__(parent)
        self.controller = controller
        self.setObjectName("aboutPage")
        self.setStyleSheet("QWidget#aboutPage { background: transparent; }")
        self._build()
        controller.update_event.connect(self._on_update_event)

    def _build(self) -> None:
        outer = QVBoxLayout(self)
        outer.setContentsMargins(0, 0, 0, 0)

        scroll = ScrollArea(self)
        scroll.setWidgetResizable(True)
        scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarAlwaysOff)
        scroll.enableTransparentBackground()
        scroll.setStyleSheet("QScrollArea { background: transparent; border: none; }")

        body = QWidget()
        body.setObjectName("aboutBody")
        body.setStyleSheet("QWidget#aboutBody { background: transparent; }")
        v = QVBoxLayout(body)
        v.setContentsMargins(30, 22, 30, 24)
        v.setSpacing(12)

        v.addWidget(TitleLabel("关于", body))

        # 应用信息卡
        info = CardWidget(body)
        il = QHBoxLayout(info)
        il.setContentsMargins(20, 18, 20, 18)
        il.setSpacing(16)
        logo = QLabel(info)
        ip = icon_path()
        if ip and os.path.isfile(ip):
            logo.setPixmap(QPixmap(ip).scaled(64, 64, Qt.KeepAspectRatio,
                                               Qt.SmoothTransformation))
        logo.setFixedSize(68, 68)
        col = QVBoxLayout()
        col.setSpacing(2)
        col.addWidget(TitleLabel("合成表生成器", info))
        col.addWidget(CaptionLabel(f"版本 v{APP_VERSION} · MIT License", info))
        col.addWidget(CaptionLabel("把基岩版附加包的配方渲染成游戏内界面风格的 PNG 图片", info))
        il.addWidget(logo)
        il.addLayout(col)
        il.addStretch(1)
        v.addWidget(info)

        # 更新与仓库
        row = QHBoxLayout()
        row.setSpacing(10)
        self.btn_check = PrimaryPushButton(FIF.UPDATE, "检查更新", body)
        self.btn_check.setFixedWidth(160)
        self.btn_check.clicked.connect(lambda: self.controller.check_update(False))
        self.btn_repo = PushButton(FIF.GITHUB, "访问 GitHub 仓库", body)
        self.btn_repo.setFixedWidth(200)
        self.btn_repo.clicked.connect(self._open_repo)
        row.addWidget(self.btn_check)
        row.addWidget(self.btn_repo)
        row.addStretch(1)
        v.addLayout(row)

        self.update_status = CaptionLabel("", body)
        v.addWidget(self.update_status)

        # 开源软件许可（折叠卡片）
        self.license_card = CardWidget(body)
        ll = QVBoxLayout(self.license_card)
        ll.setContentsMargins(0, 0, 0, 0)
        ll.setSpacing(0)
        header = _ClickableRow(self.license_card)
        hl = QHBoxLayout(header)
        hl.setContentsMargins(16, 8, 12, 8)
        hl.setSpacing(10)
        doc = QLabel(header)
        doc.setPixmap(FIF.DOCUMENT.icon().pixmap(16, 16))
        doc.setFixedSize(18, 18)
        self.license_title = StrongBodyLabel("开源软件许可", header)
        self.btn_copy = PushButton(FIF.COPY, "复制", header)
        self.btn_copy.setFixedWidth(96)
        self.btn_copy.clicked.connect(self._copy_license)
        self.btn_arrow = ToolButton(FIF.CHEVRON_RIGHT_MED, header)
        self.btn_arrow.setFixedSize(32, 32)
        self.btn_arrow.clicked.connect(self._toggle_license)
        hl.addWidget(doc)
        hl.addWidget(self.license_title)
        hl.addStretch(1)
        hl.addWidget(self.btn_copy)
        hl.addWidget(self.btn_arrow)
        ll.addWidget(header)
        header.clicked.connect(self._toggle_license)

        self.license_body = TextEdit(self.license_card)
        self.license_body.setReadOnly(True)
        self.license_body.setPlainText(LICENSE_TEXT.strip("\n"))
        self.license_body.setFixedHeight(250)
        self.license_body.setVisible(False)
        ll.addWidget(self.license_body)
        v.addWidget(self.license_card)
        v.addStretch(1)

        scroll.setWidget(body)
        outer.addWidget(scroll)

    # ------------------------------------------------------------------ 动作
    def _open_repo(self) -> None:
        if not QDesktopServices.openUrl(QUrl(GITHUB_URL)):
            toast(self, "打不开浏览器", GITHUB_URL, ok=False)

    def _copy_license(self) -> None:
        QApplication.clipboard().setText(LICENSE_TEXT.strip("\n"))
        self.btn_copy.setText("已复制")
        QTimer.singleShot(1200, lambda: self.btn_copy.setText("复制"))

    def _toggle_license(self) -> None:
        show = not self.license_body.isVisible()
        self.license_body.setVisible(show)
        self.btn_arrow.setIcon(FIF.CHEVRON_DOWN_MED if show else FIF.CHEVRON_RIGHT_MED)

    # ------------------------------------------------------------------ 更新事件
    def _on_update_event(self, event: dict) -> None:
        state = event.get("state")
        if state == "checking":
            self.update_status.setText("正在检查更新…")
            self.btn_check.setEnabled(False)
        elif state == "latest":
            self.update_status.setText(f"已是最新版本（v{APP_VERSION}）")
            self.btn_check.setEnabled(True)
        elif state == "found":
            self.update_status.setText(f"发现新版本 v{event.get('version')}，开始下载…")
            self.btn_check.setEnabled(False)
        elif state == "downloading":
            total = event.get("total") or 0
            done = event.get("done") or 0
            if total > 0:
                self.update_status.setText(
                    f"正在下载 v{event.get('version')}：{done * 100 // total}%")
            else:
                self.update_status.setText(
                    f"正在下载 v{event.get('version')}：{done / 1048576:.1f} MB")
        elif state == "launching":
            self.update_status.setText("下载完成，即将启动安装器…")
        elif state == "error":
            self.update_status.setText(f"检查更新失败：{event.get('message')}")
            self.btn_check.setEnabled(True)
