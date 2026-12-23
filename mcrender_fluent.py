"""合成表生成器 · 桌面端入口。

界面在 ``fluent_ui`` 包里（PySide6 + PySide6-Fluent-Widgets）：
左侧页面栏有 主页 / 设置 / 关于 三页。渲染核心在 ``mcrender/``，业务逻辑在
``mcrender_app.py``，与界面分离。
"""
from __future__ import annotations

from fluent_ui.app import APP_VERSION, main

if __name__ == "__main__":
    raise SystemExit(main())
