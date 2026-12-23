"""主页：选择输入、开始出图、看日志。

路径和出图按钮都在这一页；画质、外观等选项挪到了设置页，版本与更新在关于页。
"""
from __future__ import annotations

import os

from PySide6.QtCore import Qt
from PySide6.QtGui import QPixmap
from PySide6.QtWidgets import QHBoxLayout, QLabel, QVBoxLayout, QWidget

from qfluentwidgets import (
    CaptionLabel, CardWidget, FluentIcon as FIF, PrimaryPushButton,
    ProgressBar, PushButton, TitleLabel,
)

from fluent_ui import APP_VERSION
from fluent_ui.controller import BASE
from fluent_ui.widgets import DropCard, LogView, PathRow, VersionBadge, toast
from mcrender_app import icon_path

PATH_ROWS = (
    ("bp", "行为包 BP", "选择行为包文件夹（含 manifest.json）"),
    ("rp", "资源包 RP", "选择资源包文件夹（含 textures/）"),
    ("out", "输出目录", "选一个目录，图片会放在它下面的「合成表」里"),
    ("vanilla", "原版包", "可选：自己指定原版包（留空用内置素材）"),
)


class HomePage(QWidget):
    def __init__(self, controller, parent=None):
        super().__init__(parent)
        self.controller = controller
        self.setObjectName("homePage")
        self.setStyleSheet("QWidget#homePage { background: transparent; }")
        self.rows: dict[str, PathRow] = {}
        self._build()
        self._refresh_hint()

        controller.log_line.connect(self.log_view.append_line)
        controller.progress.connect(self._on_progress)
        controller.busy_changed.connect(self._on_busy)
        controller.finished.connect(self._on_finished)

    # ------------------------------------------------------------------ 构建
    def _build(self) -> None:
        root = QVBoxLayout(self)
        root.setContentsMargins(30, 22, 30, 22)
        root.setSpacing(12)

        # 标题栏：应用图标 + 名称 + 副标题 + 版本
        head = QHBoxLayout()
        head.setSpacing(12)
        logo = QLabel(self)
        ip = icon_path()
        if ip and os.path.isfile(ip):
            logo.setPixmap(QPixmap(ip).scaled(40, 40, Qt.KeepAspectRatio,
                                               Qt.SmoothTransformation))
        logo.setFixedSize(42, 42)
        col = QVBoxLayout()
        col.setSpacing(0)
        col.addWidget(TitleLabel("合成表生成器", self))
        col.addWidget(CaptionLabel("基岩版配方 → 游戏内界面 PNG", self))
        head.addWidget(logo)
        head.addLayout(col)
        head.addStretch(1)
        head.addWidget(VersionBadge(f"v{APP_VERSION}", self))
        root.addLayout(head)

        # 拖放区
        self.drop = DropCard(self)
        self.drop.dropped.connect(self._on_dropped)
        self.drop.clicked.connect(self._pick_files)
        root.addWidget(self.drop)

        # 路径卡：四行路径
        paths = CardWidget(self)
        pl = QVBoxLayout(paths)
        pl.setContentsMargins(16, 12, 16, 12)
        pl.setSpacing(6)
        for key, label, placeholder in PATH_ROWS:
            row = PathRow(label, placeholder,
                          lambda _=False, k=key: self._pick_dir(k), paths)
            row.edit.editingFinished.connect(lambda k=key, r=row: self._commit_row(k, r))
            self.rows[key] = row
            pl.addWidget(row)
        self.hint = CaptionLabel("", paths)
        pl.addWidget(self.hint)
        root.addWidget(paths)

        # 主操作行
        acts = QHBoxLayout()
        acts.setSpacing(8)
        self.btn_start = PrimaryPushButton(FIF.PLAY, "开始出图（当前 BP + RP 的全部配方）", self)
        self.btn_start.clicked.connect(self.controller.start_all)
        self.btn_zip = PushButton(FIF.ZIP_FOLDER, "导出 ZIP", self)
        self.btn_zip.clicked.connect(self._export_zip)
        self.btn_share = PushButton(FIF.SHARE, "分享 ZIP", self)
        self.btn_share.clicked.connect(self._share_zip)
        self.btn_open = PushButton(FIF.FOLDER, "打开输出文件夹", self)
        self.btn_open.clicked.connect(self._open_out)
        acts.addWidget(self.btn_start, 2)
        for btn in (self.btn_zip, self.btn_share, self.btn_open):
            acts.addWidget(btn, 1)
        root.addLayout(acts)

        # 次级操作行：选配方文件 / 选配方文件夹 / 补全资源 / 清缓存
        more = QHBoxLayout()
        more.setSpacing(8)
        for text, slot in (("选择配方文件…", self._pick_files),
                           ("选择配方文件夹…", self._pick_folder),
                           ("补全原版资源（下载全部纹理）", self._sync_vanilla),
                           ("删除本地纹理缓存", self._clear_cache)):
            btn = PushButton(text, self)
            btn.clicked.connect(slot)
            more.addWidget(btn)
        more.addStretch(1)
        root.addLayout(more)

        # 进度 + 日志
        self.bar = ProgressBar(self)
        self.bar.setValue(0)
        root.addWidget(self.bar)
        self.log_view = LogView(self)
        root.addWidget(self.log_view, 1)

        self.log_view.append_line(f"合成表生成器 v{APP_VERSION} 就绪。")
        self.log_view.append_line("出图会直接写你选的目录（其下建「合成表」）。")

    # ------------------------------------------------------------------ 路径
    def _pick_dir(self, key: str) -> None:
        self.controller.pick_dir(self, key)
        row = self.rows[key]
        row.set_value(self.controller.path(key))
        self._refresh_hint()

    def _commit_row(self, key: str, row: PathRow) -> None:
        self.controller.set_path(key, row.value())
        self._refresh_hint()

    def _refresh_hint(self) -> None:
        for key, row in self.rows.items():
            row.set_value(self.controller.path(key))
        self.hint.setText(self.controller.out_hint())

    # ------------------------------------------------------------------ 操作
    def _pick_files(self) -> None:
        self.controller.pick_files(self)

    def _pick_folder(self) -> None:
        self.controller.pick_folder(self)

    def _on_dropped(self, paths: list) -> None:
        self.controller.start(list(paths))

    def _export_zip(self) -> None:
        ok, msg = self.controller.export_zip()
        if ok:
            toast(self, "已导出 ZIP", msg, ok=True)
            self.log_view.append_line(f"✓ 已导出 ZIP：{msg}")
        else:
            toast(self, "导出失败", msg, ok=False)

    def _share_zip(self) -> None:
        ok, msg = self.controller.share_zip()
        if not ok:
            toast(self, "分享失败", msg, ok=False)

    def _open_out(self) -> None:
        ok, msg = self.controller.open_out()
        if not ok:
            toast(self, "没有可打开的目录", msg, ok=False)

    def _sync_vanilla(self) -> None:
        if not self.controller.path("out"):
            toast(self, "还没选输出目录", "先选输出目录，再补全原版资源", ok=False)
            return
        self.controller.sync_vanilla()

    def _clear_cache(self) -> None:
        from qfluentwidgets import MessageBox

        box = MessageBox("确认", "删除本地下载的原版纹理缓存？\n（已内置的素材不受影响）", self.window())
        if not box.exec():
            return
        ok, msg = self.controller.clear_cache()
        toast(self, "已删除" if ok else "失败", msg, ok=ok)
        self.log_view.append_line("· " + msg)

    # ------------------------------------------------------------------ 信号
    def _on_progress(self, done: int, total: int) -> None:
        self.bar.setValue(int(done * 100 / max(1, total)))

    def _on_busy(self, busy: bool) -> None:
        self.btn_start.setEnabled(not busy)

    def _on_finished(self, count: int) -> None:
        self.bar.setValue(100 if count else 0)
        out = self.controller._out_root()
        if count:
            toast(self, "完成", f"共生成 {count} 张 → {out}", ok=True)
        else:
            toast(self, "没有生成图片", "请检查日志里的提示", ok=False)
        self._refresh_hint()
