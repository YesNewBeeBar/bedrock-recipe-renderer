"""各页面共用的小部件：拖放卡、路径行、着色日志、版本徽标、提示条。"""
from __future__ import annotations

from PySide6.QtCore import Qt, Signal
from PySide6.QtGui import QColor, QTextCharFormat, QTextCursor
from PySide6.QtWidgets import QHBoxLayout, QLabel, QVBoxLayout, QWidget

from qfluentwidgets import (
    BodyLabel, CaptionLabel, CardWidget, FluentIcon as FIF, InfoBar, InfoBarPosition,
    LineEdit, PushButton, SubtitleLabel, TextEdit, isDarkTheme,
)


def toast(parent: QWidget, title: str, body: str = "", ok: bool = True) -> None:
    """右上角的 Fluent 提示条；窗口必须是 parent 的顶层窗口。"""
    window = parent.window() if parent is not None else None
    if window is None:
        return
    factory = InfoBar.success if ok else InfoBar.warning
    factory(title=title, content=body, orient=Qt.Horizontal, isClosable=True,
            position=InfoBarPosition.TOP_RIGHT, duration=3500, parent=window)


class VersionBadge(QLabel):
    """标题右侧的版本小徽标；深浅两套配色，随主题切换刷新。"""

    def __init__(self, text: str, parent=None):
        super().__init__(text, parent)
        self.setAlignment(Qt.AlignCenter)
        self._refresh_style()
        try:
            from qfluentwidgets.common.config import qconfig
            qconfig.themeChangedFinished.connect(self._refresh_style)
        except Exception:
            pass

    def _refresh_style(self) -> None:
        if isDarkTheme():
            self.setStyleSheet(
                "color: #60CDFF; background: rgba(96, 205, 255, 0.14);"
                " border-radius: 9px; padding: 2px 9px; font-size: 12px;")
        else:
            self.setStyleSheet(
                "color: #0067C0; background: rgba(0, 103, 192, 0.12);"
                " border-radius: 9px; padding: 2px 9px; font-size: 12px;")


class DropCard(CardWidget):
    """拖放区：文件或文件夹拖进来即出图；点一下也能选文件。"""

    dropped = Signal(list)
    clicked = Signal()

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setAcceptDrops(True)
        self.setFixedHeight(104)
        lay = QHBoxLayout(self)
        lay.setContentsMargins(20, 12, 20, 12)
        lay.setSpacing(16)

        self.icon = QLabel(self)
        self.icon.setPixmap(FIF.ADD.icon().pixmap(36, 36))
        self.icon.setFixedSize(40, 40)
        self.icon.setAlignment(Qt.AlignCenter)

        col = QVBoxLayout()
        col.setSpacing(2)
        self.title = SubtitleLabel("把配方或附加包拖到这里", self)
        self.sub = CaptionLabel("支持 .json / .mcaddon / .mcpack / .zip / 文件夹 · 也可以点这里选择文件", self)
        col.addStretch(1)
        col.addWidget(self.title)
        col.addWidget(self.sub)
        col.addStretch(1)

        lay.addWidget(self.icon)
        lay.addLayout(col, 1)

    def dragEnterEvent(self, e):
        if e.mimeData().hasUrls():
            e.acceptProposedAction()

    def dragMoveEvent(self, e):
        if e.mimeData().hasUrls():
            e.acceptProposedAction()

    def dropEvent(self, e):
        paths = [u.toLocalFile() for u in e.mimeData().urls() if u.isLocalFile()]
        if paths:
            e.acceptProposedAction()
            self.dropped.emit(paths)

    def mouseReleaseEvent(self, e):
        super().mouseReleaseEvent(e)
        self.clicked.emit()


class PathRow(QWidget):
    """一行：标签 + 路径输入框 + 选择按钮。"""

    def __init__(self, label: str, placeholder: str, on_browse, parent=None):
        super().__init__(parent)
        lay = QHBoxLayout(self)
        lay.setContentsMargins(0, 0, 0, 0)
        lay.setSpacing(10)
        self.label = BodyLabel(label, self)
        self.label.setFixedWidth(84)
        self.edit = LineEdit(self)
        self.edit.setPlaceholderText(placeholder)
        self.edit.setClearButtonEnabled(True)
        self.btn = PushButton("选择…", self)
        self.btn.clicked.connect(on_browse)
        lay.addWidget(self.label)
        lay.addWidget(self.edit, 1)
        lay.addWidget(self.btn)

    def value(self) -> str:
        return self.edit.text().strip()

    def set_value(self, value: str) -> None:
        self.edit.setText(value or "")


class LogView(TextEdit):
    """只读日志；按行首符号着色（成功绿、失败红、警告橙、说明灰）。"""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setReadOnly(True)
        self.setPlaceholderText("日志会显示在这里")

    @staticmethod
    def _color(line: str) -> str | None:
        dark = isDarkTheme()
        head = line.lstrip()
        if head.startswith("✓"):
            return "#6CCB5F" if dark else "#0F7B0F"
        if head.startswith(("✗", "!!")) or "Traceback" in head:
            return "#FF99A4" if dark else "#C42B1C"
        if head.startswith("!"):
            return "#E8A33D" if dark else "#9D5D00"
        if head.startswith("·"):
            return "#9A9A9A" if dark else "#6E6E6E"
        return None

    def append_line(self, text: str) -> None:
        line = str(text).rstrip("\n")
        cursor = self.textCursor()
        cursor.movePosition(QTextCursor.MoveOperation.End)
        if self.toPlainText():
            cursor.insertText("\n")
        fmt = QTextCharFormat()
        color = self._color(line)
        if color:
            fmt.setForeground(QColor(color))
        cursor.insertText(line, fmt)
        self.setTextCursor(cursor)
        self.ensureCursorVisible()
        bar = self.verticalScrollBar()
        bar.setValue(bar.maximum())
