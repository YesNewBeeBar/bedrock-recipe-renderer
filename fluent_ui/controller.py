"""界面控制器：配置、出图流水线、ZIP、在线更新。

页面只负责显示和转发点击；跨页共享的状态（路径、选项、忙闲、更新进度）都在这里，
通过信号通知各个页面。出图仍走 mcrender_app.Generator，与旧界面一致。
"""
from __future__ import annotations

import os
import shutil
import sys
import threading
import traceback
import zipfile

from PySide6.QtCore import QObject, QTimer, Signal
from PySide6.QtWidgets import QApplication

import updater
from fluent_ui import APP_VERSION, theme
from mcrender_app import Generator, app_dir, bundle_dir, load_config, save_config

BASE = app_dir()
GITHUB_URL = "https://github.com/YesNewBeeBar/bedrock-recipe-renderer"


class AppController(QObject):
    log_line = Signal(str)
    progress = Signal(int, int)        # 已完成, 总数
    busy_changed = Signal(bool)        # 是否正在出图
    finished = Signal(int)             # 本次生成的图片数
    update_event = Signal(dict)        # 在线更新的阶段事件，见 _emit_update

    def __init__(self, parent=None):
        super().__init__(parent)
        self.cfg = load_config()
        self.busy = False
        self._update_busy = False

        mode = theme.normalize(self.cfg)
        if self.cfg.get("appearance") != mode:
            self.cfg["appearance"] = mode
            save_config(self.cfg)
        self.cfg.setdefault("out_subdir", "合成表")

    # ------------------------------------------------------------------ 配置
    def appearance(self) -> str:
        return self.cfg.get("appearance", "system")

    def set_appearance(self, mode: str) -> None:
        if mode not in theme.APPEARANCE_MODES:
            return
        self.cfg["appearance"] = mode
        # 同步旧键，老版本或其它脚本读 theme 时仍能拿到解析后的结果
        self.cfg["theme"] = "dark" if theme.resolve_dark(mode) else "light"
        save_config(self.cfg)
        theme.apply(mode)

    def path(self, key: str) -> str:
        return str(self.cfg.get(key) or "")

    def set_path(self, key: str, value: str) -> None:
        self.cfg[key] = (value or "").strip()
        save_config(self.cfg)

    def option(self, key: str, default=None):
        value = self.cfg.get(key)
        return default if value is None else value

    def set_option(self, key: str, value) -> None:
        self.cfg[key] = value
        save_config(self.cfg)

    def out_hint(self) -> str:
        out = self.path("out")
        if not out:
            return "还没选出图目录"
        sub = self.cfg.get("out_subdir") or "合成表"
        if os.path.basename(os.path.normpath(out)) == sub:
            where = out
        else:
            where = os.path.join(out, sub)
        return f"图片会放在：{where}"

    # ------------------------------------------------------------------ 出图
    def generator(self) -> Generator:
        return Generator(self.cfg, log=self.log_line.emit)

    def start_all(self) -> None:
        bp = self.path("bp")
        if not bp:
            self.log_line.emit("! 还没选行为包 BP：先选它，或把 .mcaddon 拖进窗口")
            return
        self.start([bp])

    def start(self, paths: list) -> None:
        if self.busy:
            self.log_line.emit("· 还在出图，请等这一批完成")
            return
        if not (paths or []):
            return
        if not self.path("out"):
            self.log_line.emit("! 还没选出图目录：请先点「输出目录」的选择")
            return

        self.busy = True
        self.busy_changed.emit(True)
        self.progress.emit(0, 1)
        gen = self.generator()

        def work():
            count = 0
            try:
                total = len(paths)
                for i, p in enumerate(paths):
                    self.log_line.emit(f"\n=== 处理 {os.path.basename(p)} ===")
                    count += len(gen.run([p]))
                    self.progress.emit(i + 1, total)
            except Exception:
                self.log_line.emit("✗ 出图失败：\n" + traceback.format_exc())
            finally:
                gen.cleanup()
                self.busy = False
                self.busy_changed.emit(False)
                self.finished.emit(count)

        threading.Thread(target=work, daemon=True).start()

    # ------------------------------------------------------------------ 选择路径
    def pick_dir(self, parent, key: str) -> None:
        from PySide6.QtWidgets import QFileDialog

        start = self.path(key) or self.cfg.get("last_dir") or BASE
        chosen = QFileDialog.getExistingDirectory(parent, "选择文件夹", start)
        if chosen:
            self.set_path(key, os.path.normpath(chosen))

    def pick_files(self, parent) -> None:
        from PySide6.QtWidgets import QFileDialog

        files, _ = QFileDialog.getOpenFileNames(
            parent, "选择配方 / 压缩包", self.cfg.get("last_dir") or BASE,
            "配方或附加包 (*.json *.mcaddon *.mcpack *.zip);;所有文件 (*)")
        if files:
            self.cfg["last_dir"] = os.path.dirname(files[0])
            save_config(self.cfg)
            self.start(files)

    def pick_folder(self, parent) -> None:
        from PySide6.QtWidgets import QFileDialog

        folder = QFileDialog.getExistingDirectory(
            parent, "选择配方文件夹", self.cfg.get("last_dir") or BASE)
        if folder:
            self.start([folder])

    # ------------------------------------------------------------------ ZIP / 目录
    def _out_root(self) -> str:
        return self.generator().out_root()

    def export_zip(self) -> tuple[bool, str]:
        out = self._out_root()
        if not out or not os.path.isdir(out):
            return False, "还没有生成图片，先出一次图"
        target = os.path.join(os.path.dirname(out),
                              os.path.basename(out.rstrip("\\/"))) + ".zip"
        try:
            with zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED) as z:
                for root, _dirs, files in os.walk(out):
                    for name in files:
                        full = os.path.join(root, name)
                        z.write(full, os.path.relpath(full, os.path.dirname(out)))
        except Exception as exc:
            return False, f"导出 ZIP 失败：{exc}"
        return True, target

    def share_zip(self) -> tuple[bool, str]:
        target = self._zip_target()
        if not target or not os.path.isfile(target):
            ok, target = self.export_zip()
            if not ok:
                return False, target
        try:
            os.startfile(target)                 # 交给系统默认程序，方便再转发
        except Exception as exc:
            return False, f"无法打开 ZIP：{exc}"
        return True, target

    def _zip_target(self) -> str:
        out = self._out_root()
        if not out or not os.path.isdir(out):
            return ""
        return os.path.join(os.path.dirname(out),
                            os.path.basename(out.rstrip("\\/"))) + ".zip"

    def open_out(self) -> tuple[bool, str]:
        out = self._out_root()
        if out and os.path.isdir(out):
            try:
                os.startfile(out)
                return True, out
            except Exception as exc:
                return False, f"无法打开目录：{exc}"
        return False, "还没有生成图片，先出一次图"

    def sync_vanilla(self) -> None:
        self.cfg["vanilla_download"] = True
        save_config(self.cfg)
        self.log_line.emit("开始补全原版资源（下载缺失纹理）…")
        self.start([self.path("bp")] if self.path("bp") else [])

    def clear_cache(self) -> tuple[bool, str]:
        root = bundle_dir() if getattr(sys, "frozen", False) else BASE
        removed = 0
        for name in ("vanilla_cache", "wiki_cache"):
            path = os.path.join(root, name)
            if os.path.isdir(path):
                shutil.rmtree(path, ignore_errors=True)
                removed += 1
        return True, ("已清空本地纹理缓存" if removed else "本就没有可清的缓存")

    # ------------------------------------------------------------------ 在线更新
    def _emit_update(self, **payload) -> None:
        self.update_event.emit(payload)

    def check_update(self, silent: bool = False) -> None:
        if self._update_busy:
            if not silent:
                self.log_line.emit("· 正在检查更新，请稍候")
            return
        self._update_busy = True
        if not silent:
            self._emit_update(state="checking")
            self.log_line.emit("正在检查 GitHub 最新版本…")

        def work():
            try:
                info = updater.check(APP_VERSION, platform="windows")
            except Exception as exc:
                self._update_busy = False
                if not silent:
                    self.log_line.emit(f"✗ 检查更新失败：{exc}")
                    self._emit_update(state="error", message=str(exc))
                return
            latest = info.get("asset_version") or info.get("latest") or ""
            if not info.get("newer"):
                self._update_busy = False
                if not silent:
                    self.log_line.emit(f"已是最新版本（v{APP_VERSION}）")
                    self._emit_update(state="latest", version=latest)
                return

            asset = info.get("asset") or {}
            if not asset:
                self._update_busy = False
                msg = f"发现新版本 {latest}，但 release 里没有可用的安装包"
                self.log_line.emit("✗ " + msg)
                if not silent:
                    self._emit_update(state="error", message=msg)
                return

            size_mb = asset.get("size", 0) / 1048576
            self.log_line.emit(f"发现新版本 v{latest}（{size_mb:.1f} MB），开始下载…")
            self._emit_update(state="found", version=latest, size=asset.get("size", 0))
            self._download_and_run(asset, latest)

        threading.Thread(target=work, daemon=True).start()

    def _download_and_run(self, asset: dict, version: str) -> None:
        def progress(done, total):
            self._emit_update(state="downloading", version=version,
                              done=done, total=total)

        try:
            path = updater.download(asset["url"], name=asset["name"], progress=progress)
        except Exception as exc:
            self._update_busy = False
            self.log_line.emit(f"✗ 下载更新失败：{exc}")
            self._emit_update(state="error", message=f"下载失败：{exc}")
            return

        self.log_line.emit(f"✓ 更新包已下载：{path}")
        self._emit_update(state="launching", version=version, path=path)
        # 安装器见到 .installed 会跳过解压；先删掉标记才能覆盖安装
        stamp = os.path.join(os.environ.get("LOCALAPPDATA", ""), "BRR", ".installed")
        try:
            os.remove(stamp)
        except OSError:
            pass
        try:
            os.startfile(path)
        except Exception as exc:
            self._update_busy = False
            self.log_line.emit(f"✗ 无法启动安装器：{exc}")
            self._emit_update(state="error", message=f"无法启动安装器：{exc}")
            return
        # 安装器接管后本进程退出，避免 exe / dll 被占用无法替换
        QTimer.singleShot(1200, QApplication.quit)
