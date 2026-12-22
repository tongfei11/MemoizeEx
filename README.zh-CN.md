<p align="center"><img src="assets/icon.png" alt="MemoizeEx 图标" width="96" height="96"></p>

<h1 align="center">MemoizeEx</h1>

<p align="center">
  <a href="README.md">English</a> | <strong>简体中文</strong>
</p>

基于 [bgwastu/memoize](https://github.com/bgwastu/memoize) 定制的 Android 原生 [Memos](https://github.com/usememos/memos) 客户端（已裁剪 macOS 代码与相关说明，专注于 Android 端体验）。

## 主要特性

- **原生 Markdown 编辑器**：语法高亮、输入法上方格式工具栏、列表自动续行、待办复选框点击切换，以及右上角常驻的 **撤销 / 重做**
- **Markdown 预览样式链接**：隐藏原始语法与实际地址（`[标题](地址)` 仅显示带样式的 `标题`，`<地址>` 隐藏尖括号）；粘贴裸链接时自动抓取网页标题，点击弹出菜单支持「编辑 / 刷新标题 / 浏览器打开」
- **空间（Spaces）与视图（Views）**：支持 Memos 26.10+ 空间列表、新建/编辑空间图标、按空间/无空间/服务端视图筛选
- **图片、附件与位置**：卡片媒体网格、全屏灯箱预览、位置信息添加；离线原图持久保存，并兼容 Memos 上传处理图片后返回不同大小的情况
- **可见性与分享**：支持私密 / 登录可见 / 空间成员可见 / 公开四种可见性切换，以及公开链接一键复制与分享
- **离线优先同步**：自动本地保存、后台同步、本地全文搜索、多级标签筛选、置顶、归档与可配置上限的历史恢复版本
- **系统集成**：桌面小组件、接收系统分享内容（文字/图片/文件）、中文化界面
- **广泛兼容性**：同时兼容 Memos 0.31（`/api/v1`）和 26.10+（`/api`），支持 HTTPS 与局域网 HTTP

## 应用截图

### English（现有基准截图）

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshot-android-notes-dark.png">
    <img src="assets/screenshot-android-notes.png" alt="MemoizeEx 笔记列表（英文）" width="280">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshot-android-editor-dark.png">
    <img src="assets/screenshot-android-editor.png" alt="MemoizeEx Markdown 编辑器（英文）" width="280">
  </picture>
</p>

### 简体中文

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshot-android-notes-zh-dark.png">
    <img src="assets/screenshot-android-notes-zh.png" alt="MemoizeEx 笔记列表（中文）" width="280">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/screenshot-android-editor-zh-dark.png">
    <img src="assets/screenshot-android-editor-zh.png" alt="MemoizeEx Markdown 编辑器（中文）" width="280">
  </picture>
</p>

## 安装使用

前往 [GitHub Releases](https://github.com/tongfei11/MemoizeEx/releases) 下载最新 APK。

- **系统要求**：Android 13+（API 33+）
- **桌面小组件**：内置笔记列表小组件
- **连接方式**：打开「设置」，填写 Memos 服务器地址（支持 HTTPS 或局域网 HTTP）及 Access Token

## 外接键盘快捷键

在 Android 上使用物理键盘编辑时支持以下行快捷键：

| 快捷键 | 功能 |
| --- | --- |
| Ctrl+Z / Ctrl+Shift+Z（Ctrl+Y） | 撤销 / 重做 |
| Ctrl+] / Ctrl+[ | 增加缩进 / 减少缩进 |
| Alt+↑ / Alt+↓ | 上移 / 下移当前行 |
| Shift+Alt+↑ / Shift+Alt+↓ | 向上 / 向下复制当前行 |
| Shift+Ctrl+K / Ctrl+L | 删除行 / 选中行 |
| Ctrl+Enter / Shift+Ctrl+Enter | 在下方 / 上方插入新行 |
| Tab / Shift+Tab | 缩进/反缩进选中行或光标处列表 |
| Enter | 自动续行 Markdown 列表 |

## 本地构建

环境要求：JDK 21 与 Android SDK（`compileSdk 37.1`、`build-tools 37.0.0`）。

```bash
android/gradlew -p android assembleDebug
```

运行单元测试：

```bash
android/gradlew -p android testDebugUnitTest
```

## 开源协议

MIT 协议 — 基于 [bgwastu/memoize](https://github.com/bgwastu/memoize) 修改，详见 [LICENSE](LICENSE)。
