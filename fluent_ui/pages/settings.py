"""设置页：外观模式与出图选项。改动立即写入 config.json 并生效。"""
from __future__ import annotations

from PySide6.QtCore import Qt
from PySide6.QtWidgets import QVBoxLayout, QWidget

from qfluentwidgets import (
    CaptionLabel, ComboBox, FluentIcon as FIF, ScrollArea, SettingCard,
    SettingCardGroup, SwitchButton, TitleLabel,
)

from fluent_ui import theme
from fluent_ui.theme import APPEARANCE_LABELS, APPEARANCE_MODES


class SettingsPage(QWidget):
    def __init__(self, controller, parent=None):
        super().__init__(parent)
        self.controller = controller
        self.setObjectName("settingsPage")
        self.setStyleSheet("QWidget#settingsPage { background: transparent; }")
        self._build()

    def _build(self) -> None:
        outer = QVBoxLayout(self)
        outer.setContentsMargins(0, 0, 0, 0)

        scroll = ScrollArea(self)
        scroll.setWidgetResizable(True)
        scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarAlwaysOff)
        scroll.enableTransparentBackground()
        scroll.setStyleSheet("QScrollArea { background: transparent; border: none; }")

        body = QWidget()
        body.setObjectName("settingsBody")
        body.setStyleSheet("QWidget#settingsBody { background: transparent; }")
        v = QVBoxLayout(body)
        v.setContentsMargins(30, 22, 30, 24)
        v.setSpacing(6)

        title = TitleLabel("设置", body)
        caption = CaptionLabel("改动立即生效，并会记住你的选择", body)
        v.addWidget(title)
        v.addWidget(caption)
        v.addSpacing(10)

        # ---- 外观
        g_look = SettingCardGroup("外观", body)
        self.cb_appearance = ComboBox(g_look)
        self.cb_appearance.addItems([APPEARANCE_LABELS[m] for m in APPEARANCE_MODES])
        self.cb_appearance.setFixedWidth(150)
        current = self.controller.appearance()
        self.cb_appearance.setCurrentText(APPEARANCE_LABELS.get(current, "跟随系统"))
        self.cb_appearance.currentTextChanged.connect(self._on_appearance)
        look_card = SettingCard(FIF.BRIGHTNESS, "应用外观", "跟随系统 / 浅色 / 深色", g_look)
        look_card.hBoxLayout.addWidget(self.cb_appearance, 0, Qt.AlignRight)
        look_card.hBoxLayout.addSpacing(16)
        g_look.addSettingCard(look_card)
        v.addWidget(g_look, 0, Qt.AlignTop)

        # ---- 出图
        g_render = SettingCardGroup("出图", body)
        self.cb_layout = self._add_combo(
            g_render, FIF.LAYOUT, "版式", "modern：标题居中；classic：标题靠左（游戏原生比例）",
            ["modern", "classic"], self.controller.option("layout", "modern"))
        self.cb_scale = self._add_combo(
            g_render, FIF.ZOOM, "缩放", "每个 GUI 单位输出多少像素；默认 4",
            ["2", "3", "4", "6", "8"], str(self.controller.option("scale", 4)))
        self.cb_shade = self._add_combo(
            g_render, FIF.BRUSH, "方块阴影", "vanilla：游戏原版明暗；reference：按参考截图调校",
            ["vanilla", "reference"], self.controller.option("cube_shading", "vanilla"))
        self.cb_wiki = self._add_combo(
            g_render, FIF.PHOTO, "Wiki 图标", "auto：只对特殊渲染的方块用 wiki 图；always；never",
            ["auto", "always", "never"], self.controller.option("wiki_icons", "auto"))

        local_card = SettingCard(FIF.WIFI, "只用本地（不联网）",
                                 "勾选后完全离线：只查本地包与缓存，不发任何网络请求", g_render)
        self.sw_local = SwitchButton(local_card)
        self.sw_local.setOnText("开")
        self.sw_local.setOffText("关")
        self.sw_local.setChecked(bool(self.controller.option("local_only", False)))
        self.sw_local.checkedChanged.connect(
            lambda checked: self.controller.set_option("local_only", bool(checked)))
        local_card.hBoxLayout.addWidget(self.sw_local, 0, Qt.AlignRight)
        local_card.hBoxLayout.addSpacing(16)
        g_render.addSettingCard(local_card)
        v.addSpacing(8)
        v.addWidget(g_render, 0, Qt.AlignTop)
        v.addStretch(1)

        scroll.setWidget(body)
        outer.addWidget(scroll)

    def _add_combo(self, group, icon, title, desc, values, current) -> ComboBox:
        card = SettingCard(icon, title, desc, group)
        combo = ComboBox(card)
        combo.addItems(values)
        combo.setFixedWidth(150)
        if current not in values:
            current = values[0]
        combo.setCurrentText(current)
        card.hBoxLayout.addWidget(combo, 0, Qt.AlignRight)
        card.hBoxLayout.addSpacing(16)
        group.addSettingCard(card)
        key = {"版式": "layout", "缩放": "scale", "方块阴影": "cube_shading",
               "Wiki 图标": "wiki_icons"}[title]
        if key == "scale":
            combo.currentTextChanged.connect(
                lambda text: self.controller.set_option("scale", int(text or 4)))
        else:
            combo.currentTextChanged.connect(
                lambda text, k=key: self.controller.set_option(k, text))
        return combo

    def _on_appearance(self, label: str) -> None:
        for mode, text in APPEARANCE_LABELS.items():
            if text == label:
                self.controller.set_appearance(mode)
                return
